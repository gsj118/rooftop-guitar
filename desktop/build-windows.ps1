[CmdletBinding()]
param(
    [string]$ElectronArchive
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem

$version = '45.6.1'
$archiveName = "electron-v$version-win32-x64.zip"
$archiveSha256 = 'E7677A96D51A3C6F4EB6B3D9FC68600F50720E31B9D9CE2F5AFAB1BBE091348D'
$releaseName = 'RooftopGuitar-win-x64'

function Confirm-ArchiveHash([string]$Path) {
    $actual = (Get-FileHash -LiteralPath $Path -Algorithm SHA256).Hash
    if ($actual -ne $archiveSha256) {
        throw "SHA-256 mismatch for Electron archive: $Path"
    }
}

if ($ElectronArchive) {
    $ElectronArchive = (Resolve-Path -LiteralPath $ElectronArchive).ProviderPath
} else {
    $cache = Join-Path ([IO.Path]::GetTempPath()) 'rooftop-guitar-desktop-build'
    $ElectronArchive = Join-Path $cache $archiveName
    if (-not (Test-Path -LiteralPath $ElectronArchive -PathType Leaf)) {
        [IO.Directory]::CreateDirectory($cache) | Out-Null
        $download = Join-Path $cache "electron-$([guid]::NewGuid()).download"
        try {
            $url = "https://github.com/electron/electron/releases/download/v$version/$archiveName"
            Invoke-WebRequest -Uri $url -UseBasicParsing -OutFile $download
            Confirm-ArchiveHash $download
            [IO.File]::Move($download, $ElectronArchive)
        } finally {
            if (Test-Path -LiteralPath $download) { Remove-Item -LiteralPath $download -Force }
        }
    }
}
Confirm-ArchiveHash $ElectronArchive

function Assert-ChildPath([string]$Path, [string]$Parent) {
    $absolute = [IO.Path]::GetFullPath($Path)
    $prefix = [IO.Path]::GetFullPath($Parent).TrimEnd([char[]]'\/') + [IO.Path]::DirectorySeparatorChar
    if (-not $absolute.StartsWith($prefix, [StringComparison]::OrdinalIgnoreCase)) {
        throw "Build path is outside its parent directory: $absolute"
    }
    if (Test-Path -LiteralPath $absolute) {
        $item = Get-Item -LiteralPath $absolute -Force
        if ($item.Attributes -band [IO.FileAttributes]::ReparsePoint) {
            throw "Build path resolves through a reparse point: $absolute"
        }
    }
}

$dist = Join-Path $PSScriptRoot 'dist'
Assert-ChildPath $dist $PSScriptRoot
[IO.Directory]::CreateDirectory($dist) | Out-Null
$stage = Join-Path $dist ".build-$([guid]::NewGuid())"
$stagedRelease = Join-Path $stage $releaseName
$stagedZip = Join-Path $stage "$releaseName.zip"
$backup = Join-Path $stage 'previous-release'
$zipBackup = Join-Path $stage 'previous-release.zip'
$release = Join-Path $dist $releaseName
$zip = Join-Path $dist "$releaseName.zip"

Assert-ChildPath $release $dist
Assert-ChildPath $zip $dist
Assert-ChildPath $stage $dist
Assert-ChildPath $stagedRelease $stage
Assert-ChildPath $backup $stage

$published = $false
[IO.Directory]::CreateDirectory($stage) | Out-Null
try {
    [IO.Compression.ZipFile]::ExtractToDirectory($ElectronArchive, $stagedRelease)
    $runtime = Join-Path $stagedRelease 'electron.exe'
    $executable = Join-Path $stagedRelease 'RooftopGuitar.exe'
    [IO.File]::Move($runtime, $executable)

    $resources = Join-Path $stagedRelease 'resources'
    $bundledApp = Join-Path $resources 'app'
    [IO.Directory]::CreateDirectory($bundledApp) | Out-Null
    $defaultApp = Join-Path $resources 'default_app.asar'
    if (Test-Path -LiteralPath $defaultApp) { Remove-Item -LiteralPath $defaultApp -Force }
    foreach ($name in @('package.json', 'src', 'assets')) {
        Copy-Item -LiteralPath (Join-Path $PSScriptRoot $name) -Destination $bundledApp -Recurse
    }
    [IO.Compression.ZipFile]::CreateFromDirectory(
        $stagedRelease, $stagedZip, [IO.Compression.CompressionLevel]::Optimal, $true
    )

    if ([IO.Directory]::Exists($release)) { [IO.Directory]::Move($release, $backup) }
    try {
        [IO.Directory]::Move($stagedRelease, $release)
        if ([IO.File]::Exists($zip)) {
            [IO.File]::Replace($stagedZip, $zip, $zipBackup)
        } else {
            [IO.File]::Move($stagedZip, $zip)
        }
    } catch {
        if ([IO.Directory]::Exists($release) -and -not [IO.Directory]::Exists($stagedRelease)) {
            [IO.Directory]::Move($release, $stagedRelease)
        }
        if ([IO.Directory]::Exists($backup)) { [IO.Directory]::Move($backup, $release) }
        throw
    }
    $published = $true
} finally {
    if ($published -or -not [IO.Directory]::Exists($backup)) {
        Assert-ChildPath $stage $dist
        Remove-Item -LiteralPath $stage -Recurse -Force
    }
}

[PSCustomObject]@{
    Executable = Join-Path $release 'RooftopGuitar.exe'
    Zip = $zip
}
