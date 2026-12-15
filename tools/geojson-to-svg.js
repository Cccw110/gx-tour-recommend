/**
 * 将广西 14 地市行政边界 GeoJSON 转换为前端可直接使用的 SVG path 数据。
 * 投影：等距圆柱投影 + 纬度余弦修正（适合中纬度区域，形变小）。
 * 输出：frontend/src/assets/guangxiMap.js
 */
const fs = require('fs');
const path = require('path');

const SRC = path.join(__dirname, 'guangxi-geo.json');
const OUT = path.join(__dirname, '..', 'frontend', 'src', 'assets', 'guangxiMap.js');

const geo = JSON.parse(fs.readFileSync(SRC, 'utf8'));

const WIDTH = 760;      // 目标视野宽度
const PADDING = 16;     // 四周留白

// 收集所有坐标用于计算范围
let lngMin = Infinity, lngMax = -Infinity, latMin = Infinity, latMax = -Infinity;
function scan(coords) {
  if (typeof coords[0] === 'number') {
    const [lng, lat] = coords;
    if (lng < lngMin) lngMin = lng;
    if (lng > lngMax) lngMax = lng;
    if (lat < latMin) latMin = lat;
    if (lat > latMax) latMax = lat;
  } else {
    coords.forEach(scan);
  }
}
geo.features.forEach((f) => scan(f.geometry.coordinates));

const latMid = (latMin + latMax) / 2;
const kx = Math.cos((latMid * Math.PI) / 180);
const rawW = (lngMax - lngMin) * kx;
const scale = (WIDTH - PADDING * 2) / rawW;
const rawH = (latMax - latMin) * scale;
const HEIGHT = Math.round(rawH + PADDING * 2);

const project = ([lng, lat]) => [
  Number((PADDING + (lng - lngMin) * kx * scale).toFixed(2)),
  Number((PADDING + (latMax - lat) * scale).toFixed(2)),
];

// 环 -> SVG path 字符串（保留 2 位小数压缩体积）
function ringToPath(ring) {
  return ring
    .map((pt, i) => {
      const [x, y] = project(pt);
      return `${i === 0 ? 'M' : 'L'}${x} ${y}`;
    })
    .join('') + 'Z';
}

function geometryToPath(geom) {
  if (geom.type === 'Polygon') {
    return geom.coordinates.map(ringToPath).join('');
  }
  if (geom.type === 'MultiPolygon') {
    return geom.coordinates.map((poly) => poly.map(ringToPath).join('')).join('');
  }
  return '';
}

// adcode -> 拼音 key（用于 CSS 类名 / map_path_key）
const KEY_MAP = {
  450100: 'nanning',
  450200: 'liuzhou',
  450300: 'guilin',
  450400: 'wuzhou',
  450500: 'beihai',
  450600: 'fangchenggang',
  450700: 'qinzhou',
  450800: 'guigang',
  450900: 'yulin',
  451000: 'baise',
  451100: 'hezhou',
  451200: 'hechi',
  451300: 'laibin',
  451400: 'chongzuo',
};

const cities = geo.features.map((f) => {
  const adcode = f.properties.adcode;
  const key = KEY_MAP[adcode] || String(adcode);
  // label 位置优先使用 centroid，其次 center
  const c = f.properties.centroid || f.properties.center;
  const [lx, ly] = project(c);
  return {
    adcode,
    key,
    name: f.properties.name,
    path: geometryToPath(f.geometry),
    label: { x: lx, y: ly },
    center: f.properties.center,
    centroid: f.properties.centroid,
  };
});

// 保持固定顺序（北→南、西→东大致顺序，便于阅读）
const order = ['baise', 'hechi', 'guilin', 'hezhou', 'liuzhou', 'laibin', 'wuzhou', 'nanning', 'guigang', 'yulin', 'chongzuo', 'qinzhou', 'fangchenggang', 'beihai'];
cities.sort((a, b) => order.indexOf(a.key) - order.indexOf(b.key));

const banner = `/**
 * 广西壮族自治区 14 个地级市行政边界（自动生成，请勿手动编辑）
 * 数据来源：DataV.GeoAtlas 公开行政区划边界
 * 生成脚本：tools/geojson-to-svg.js
 * 投影响应：等距圆柱 + 纬度余弦修正，viewBox 0 0 ${WIDTH} ${HEIGHT}
 */
`;

const body = `export const VIEW_BOX = '0 0 ${WIDTH} ${HEIGHT}';
export const MAP_WIDTH = ${WIDTH};
export const MAP_HEIGHT = ${HEIGHT};

/** 投影参数：与 map_path_key 无关，供把景点经纬度投到 SVG 坐标系使用 */
export const PROJECTION = {
  lngMin: ${lngMin},
  latMax: ${latMax},
  kx: ${Number(kx.toFixed(8))},
  scale: ${Number(scale.toFixed(8))},
  padding: ${PADDING},
};

/** 经纬度 -> SVG 坐标 */
export function project(lng, lat) {
  return {
    x: PROJECTION.padding + (lng - PROJECTION.lngMin) * PROJECTION.kx * PROJECTION.scale,
    y: PROJECTION.padding + (PROJECTION.latMax - lat) * PROJECTION.scale,
  };
}

export const CITIES = ${JSON.stringify(cities, null, 2)};

export default { VIEW_BOX, MAP_WIDTH, MAP_HEIGHT, PROJECTION, project, CITIES };
`;

fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, banner + body, 'utf8');

console.log(`OK  cities=${cities.length}  viewBox=0 0 ${WIDTH} ${HEIGHT}`);
console.log('names:', cities.map((c) => c.name).join(' / '));
console.log('label sample:', JSON.stringify(cities[0].label));
