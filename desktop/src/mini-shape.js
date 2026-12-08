const { nativeImage } = require('electron');
const path = require('node:path');

// The room, player, and status bounds match mini.css.
const miniSize = { width: 300, height: 288 };
const ROOM = { width: 300, height: 240 };
const contours = new Map();

function contour(asset) {
  if (!contours.has(asset)) {
    const file = path.join(__dirname, '../assets/widget', `${asset}.png`);
    const image = nativeImage.createFromPath(file).resize({ width: ROOM.width, height: ROOM.height, quality: 'good' });
    contours.set(asset, image.toBitmap());
  }
  return contours.get(asset);
}

function roundedRect(x, y, width, height, radius) {
  const rows = [{ x, y: y + radius, width, height: height - radius * 2 }];
  for (let offset = 0; offset < radius; offset += 1) {
    const inset = radius - Math.floor(Math.sqrt(radius ** 2 - (radius - offset - 0.5) ** 2));
    rows.push({ x: x + inset, y: y + offset, width: width - inset * 2, height: 1 });
    rows.push({ x: x + inset, y: y + height - offset - 1, width: width - inset * 2, height: 1 });
  }
  return rows;
}

function miniShape(appearance, trackId, hasStatus) {
  const { width, height } = ROOM;
  const room = { rooftop_venue: 'rooftop-greenhouse', basement_studio: 'basement-studio' }[appearance.venue] ?? 'practice-room';
  const light = appearance.light === 'moonlight' || trackId === 'stars' ? 'night' : 'day';
  const outfit = appearance.outfit === 'moss_cardigan' ? 'moss' : 'default';
  const guitar = appearance.guitar === 'walnut_acoustic' ? 'walnut' : 'default';
  const assets = [`${room}-${light}`, `performer-${outfit}-${guitar}-rest`];
  if (appearance.furniture === 'potted_fern') assets.push('decor-fern');
  if (appearance.mate === 'local_cat') assets.push('decor-cat');
  const layers = assets.map(contour);
  const rectangles = roundedRect(6, 229, 288, 59, 12);
  if (hasStatus) rectangles.push({ x: 8, y: 195, width: 284, height: 36 });
  for (let row = 0; row < height; row += 1) {
    let start = -1;
    for (let col = 0; col <= width; col += 1) {
      const alpha = (row * width + col) * 4 + 3;
      const visible = col < width && layers.some((data) => data[alpha] >= 112);
      if (visible && start === -1) start = col;
      if (!visible && start !== -1) {
        rectangles.push({ x: start, y: row, width: col - start, height: 1 });
        start = -1;
      }
    }
  }
  return rectangles;
}

module.exports = { miniShape, miniSize };
