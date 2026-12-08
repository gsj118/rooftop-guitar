"""Package the desktop game with Electron for macOS without extracting the runtime."""

import argparse
import hashlib
import json
import plistlib
import shutil
import stat
import struct
import tempfile
import urllib.request
import zipfile
from copy import copy
from pathlib import Path


ELECTRON_VERSION = "45.6.1"
RUNTIME_HASHES = {
    "arm64": "dc75a922132e76691ab5fbbbd35c57faf0f584752ceb047cdb1cd207b3711eec",
    "x64": "038b5d278513e9044f99d6848cb6fbe1fdf86665fc6ac620e4f08e8956130352",
}
CPU_TYPES = {"arm64": 0x0100000C, "x64": 0x01000007}
DESKTOP = Path(__file__).resolve().parent
RUNTIME_BUNDLE = "Electron.app"
APP_BUNDLE = "RooftopGuitar.app"
PAYLOAD = f"{APP_BUNDLE}/Contents/Resources/app"


def runtime_archive(architecture, cache):
    name = f"electron-v{ELECTRON_VERSION}-darwin-{architecture}.zip"
    archive = cache / name
    expected = RUNTIME_HASHES[architecture]
    if archive.exists():
        with archive.open("rb") as stream:
            if hashlib.file_digest(stream, "sha256").hexdigest() != expected:
                raise ValueError(f"Electron runtime checksum mismatch: {archive}")
        return archive

    cache.mkdir(parents=True, exist_ok=True)
    url = f"https://github.com/electron/electron/releases/download/v{ELECTRON_VERSION}/{name}"
    with tempfile.NamedTemporaryFile(dir=cache, suffix=".download", delete=False) as download:
        temporary = Path(download.name)
    try:
        request = urllib.request.Request(url, headers={"User-Agent": "RooftopGuitar-packager"})
        with urllib.request.urlopen(request, timeout=120) as remote, temporary.open("wb") as local:
            shutil.copyfileobj(remote, local)
        with temporary.open("rb") as stream:
            if hashlib.file_digest(stream, "sha256").hexdigest() != expected:
                raise ValueError(f"Downloaded Electron runtime checksum mismatch: {name}")
        temporary.replace(archive)
    finally:
        temporary.unlink(missing_ok=True)
    return archive


def payload_files():
    sources = [DESKTOP / "package.json"]
    for folder in ("src", "assets"):
        sources.extend(sorted(path for path in (DESKTOP / folder).rglob("*") if path.is_file()))
    for path in sources:
        if path.is_symlink() or not path.resolve().is_relative_to(DESKTOP):
            raise ValueError(f"Unexpected external payload path: {path}")
    return sources


def staged_name(name):
    existing_prefix = f"{RUNTIME_BUNDLE}/"
    return f"{APP_BUNDLE}/{name.removeprefix(existing_prefix)}" if name.startswith(existing_prefix) else name


def copy_runtime(runtime, output):
    for original in runtime.infolist():
        copied = copy(original)
        copied.filename = staged_name(original.filename)
        copied.orig_filename = copied.filename
        # Passing ZipInfo directly preserves the original POSIX function bits,
        # including directories, executable content and framework symlinks.
        with runtime.open(original) as reading, output.open(copied, "w") as writing:
            shutil.copyfileobj(reading, writing)


def copy_payload(output, sources):
    for source in sources:
        name = f"{PAYLOAD}/{source.relative_to(DESKTOP).as_posix()}"
        entry = zipfile.ZipInfo(name)
        entry.create_system = 3
        entry.external_attr = (stat.S_IFREG | 0o644) << 16
        entry.compress_type = zipfile.ZIP_DEFLATED
        with source.open("rb") as reading, output.open(entry, "w") as writing:
            shutil.copyfileobj(reading, writing)


def verify(archive, runtime, architecture, sources):
    with zipfile.ZipFile(archive) as result:
        executable = f"{APP_BUNDLE}/Contents/MacOS/Electron"
        executable_mode = result.getinfo(executable).external_attr >> 16
        with result.open(executable) as binary:
            magic, cpu = struct.unpack("<II", binary.read(8))
        if magic != 0xFEEDFACF or cpu != CPU_TYPES[architecture] or not executable_mode & 0o111:
            raise ValueError(f"Unexpected macOS executable format or permissions: {executable}")
        plist = plistlib.loads(result.read(f"{APP_BUNDLE}/Contents/Info.plist"))
        if plist["CFBundleExecutable"] != "Electron":
            raise ValueError("The application property list points at a different executable")

        symlinks = 0
        for original in runtime.infolist():
            packaged = result.getinfo(staged_name(original.filename))
            if (packaged.external_attr, packaged.file_size, packaged.CRC) != (
                original.external_attr, original.file_size, original.CRC
            ):
                raise ValueError(f"Electron runtime metadata or content changed: {original.filename}")
            if stat.S_ISLNK(original.external_attr >> 16):
                symlinks += 1
        if symlinks == 0:
            raise ValueError("The Electron frameworks are missing their symbolic links")
        for path in sources:
            with path.open("rb") as source, result.open(f"{PAYLOAD}/{path.relative_to(DESKTOP).as_posix()}") as packaged:
                if hashlib.file_digest(source, "sha256").digest() != hashlib.file_digest(packaged, "sha256").digest():
                    raise ValueError(f"Payload mismatch: {path}")
        broken = result.testzip()
        if broken:
            raise ValueError(f"ZIP integrity check failed: {broken}")
        return symlinks, plist["LSMinimumSystemVersion"]


def build(architecture, runtime_dir, output_dir):
    official = runtime_archive(architecture, runtime_dir)
    sources = payload_files()
    final = output_dir / f"RooftopGuitar-mac-{architecture}.zip"
    output_dir.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(dir=output_dir, suffix=".zip.tmp", delete=False) as zipped:
        temporary = Path(zipped.name)
    try:
        with zipfile.ZipFile(official) as runtime:
            with zipfile.ZipFile(temporary, "w") as result:
                copy_runtime(runtime, result)
                copy_payload(result, sources)
            symlinks, minimum = verify(temporary, runtime, architecture, sources)
        temporary.replace(final)
    finally:
        temporary.unlink(missing_ok=True)
    print(f"{final}: {len(sources)} app files, {symlinks} framework symlinks, macOS {minimum}+")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--arch", choices=RUNTIME_HASHES)
    parser.add_argument("--runtime-dir", type=Path, default=DESKTOP / "dist" / "electron-runtime")
    parser.add_argument("--output-dir", type=Path, default=DESKTOP / "dist")
    args = parser.parse_args()
    package = json.loads((DESKTOP / "package.json").read_text(encoding="utf-8"))
    if package["devDependencies"]["electron"] != ELECTRON_VERSION:
        raise ValueError("Update the pinned runtime archives when changing the Electron version")
    for architecture in (args.arch,) if args.arch else RUNTIME_HASHES:
        build(architecture, args.runtime_dir, args.output_dir)


if __name__ == "__main__":
    main()
