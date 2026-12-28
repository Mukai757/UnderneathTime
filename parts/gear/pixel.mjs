// Minimal RGBA pixel surface. No game assets or third-party libraries are required.
import { deflateSync, crc32 } from 'node:zlib';
import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname } from 'node:path';
const uint = value => {
  const out = Buffer.alloc(4);
  out.writeUInt32BE(value);
  return out;
};
function chunk(name, bytes) {
  const data = Buffer.concat([Buffer.from(name), bytes]);
  return Buffer.concat([uint(bytes.length), data, uint(crc32(data))]);
}
export class Canvas {
  constructor(w = 32, h = 32) {
    this.w = w;
    this.h = h;
    this.pixels = new Array(w * h).fill(null);
  }
  p(x, y, colour) {
    x = Math.round(x);
    y = Math.round(y);
    if (x >= 0 && y >= 0 && x < this.w && y < this.h) this.pixels[y * this.w + x] = colour;
  }
  get(x, y) { return this.pixels[y * this.w + x]; }
  box(x, y, width, height, colour) {
    for (let iy = 0; iy < height; iy++) for (let ix = 0; ix < width; ix++) this.p(x + ix, y + iy, colour);
  }
  line(x, y, x2, y2, colour, radius = 0) {
    const n = Math.max(Math.abs(x2 - x), Math.abs(y2 - y), 1);
    for (let i = 0; i <= n; i++) this.box(x + (x2 - x) * i / n - radius, y + (y2 - y) * i / n - radius, 1 + radius * 2, 1 + radius * 2, colour);
  }
  path(points, colour, radius = 0, close = false) {
    for (let i = 1; i < points.length; i++) this.line(...points[i - 1], ...points[i], colour, radius);
    if (close) this.line(...points.at(-1), ...points[0], colour, radius);
  }
  poly(points, fill, stroke, border = 0) {
    const from = Math.min(...points.map(p => p[1]));
    const to = Math.max(...points.map(p => p[1]));
    for (let y = from; y <= to; y++) {
      const stops = [];
      for (let i = 0; i < points.length; i++) {
        const [x1,y1] = points[i];
        const [x2,y2] = points[(i + 1) % points.length];
        if ((y1 <= y && y2 > y) || (y2 <= y && y1 > y)) stops.push(x1 + (y - y1) * (x2 - x1) / (y2 - y1));
      }
      stops.sort((a,b) => a-b);
      for (let i = 0; i < stops.length - 1; i += 2) for (let x = Math.ceil(stops[i]); x <= stops[i+1]; x++) this.p(x, y, fill);
    }
    this.path(points, stroke ?? fill, border, true);
  }
  circle(x, y, r, colour) {
    for (let iy = Math.floor(y-r); iy <= y+r; iy++) for (let ix = Math.floor(x-r); ix <= x+r; ix++)
      if ((ix-x)**2 + (iy-y)**2 <= r**2) this.p(ix, iy, colour);
  }
  stamp(surface, dx, dy, scale = 1) {
    for (let y = 0; y < surface.h; y++) for (let x = 0; x < surface.w; x++) {
      const c = surface.get(x, y);
      if (c != null) this.box(dx + x * scale, dy + y * scale, scale, scale, c);
    }
  }
  save(name) {
    const lines = Buffer.alloc((this.w * 4 + 1) * this.h);
    for (let i = 0; i < this.pixels.length; i++) {
      const c = this.pixels[i];
      if (!c) continue;
      if (!/^[0-9a-fA-F]{6}$/.test(c)) throw Error('Invalid RGB ' + c);
      const o = 1 + 4 * i + Math.floor(i / this.w);
      lines.writeUIntBE(parseInt(c, 16), o, 3);
      lines[o + 3] = 255;
    }
    const header = Buffer.concat([uint(this.w), uint(this.h), Buffer.from([8,6,0,0,0])]);
    const bytes = Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]), chunk('IHDR',header),
      chunk('IDAT',deflateSync(lines, {level: 9})), chunk('IEND',Buffer.alloc(0))]);
    mkdirSync(dirname(name), { recursive: true });
    writeFileSync(name, bytes);
  }
}
