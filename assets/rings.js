/*
 * Sol-1 tree rings.
 *
 * The whole picture is one thing: a single spiral of growth rings with the day count at its heart.
 * The spiral gets longer every day. For the first month the trunk grows outward; after that the
 * rings pack closer, the way a tree's do. Each tracker id seeds its own slightly irregular shape.
 *
 * android/app/src/main/java/com/thatmre/sol1/art/Rings.kt is a line-for-line port of this file,
 * using the same seeded random numbers in the same order, so a tracker looks the same on the site,
 * in the app and on the widget. Keep the two in step: same call order, same constants.
 */
(function (root) {
  'use strict';

  const TAU = Math.PI * 2;

  const COLORS = {
    ground: '#0d0f0b',
    number: '#ede6d6',
    // birch, oak, moss, cedar
    woods: ['#d8cdb4', '#c9a26b', '#9db07a', '#c4876a'],
  };

  const FONT = 'SolNumber';

  // ---------- deterministic randomness ----------

  /** FNV-1a, 32 bit. */
  function hash(s) {
    let h = 0x811c9dc5 | 0;
    for (let i = 0; i < s.length; i++) {
      h ^= s.charCodeAt(i);
      h = Math.imul(h, 0x01000193);
    }
    return h | 0;
  }

  /** mulberry32. Returns a function giving floats in [0, 1). */
  function rng(seed) {
    let a = seed | 0;
    return function () {
      a = (a + 0x6d2b79f5) | 0;
      let t = Math.imul(a ^ (a >>> 15), 1 | a);
      t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }

  function woodFor(seed) {
    return COLORS.woods[(seed >>> 0) % 4];
  }

  function hexA(hex, a) {
    const n = parseInt(hex.slice(1), 16);
    return 'rgba(' + ((n >> 16) & 255) + ',' + ((n >> 8) & 255) + ',' + (n & 255) + ',' + a + ')';
  }

  // ---------- growth ----------

  const MAX_TURNS = 30;
  /** Turns of the spiral that fit before the rings start packing closer. */
  const OPEN_TURNS = 6;
  const PER_TURN = 72;
  /** How lumpy the outline is, and how far the heart sits off centre, as shares of the radius. */
  const WOBBLE = 0.075;
  const LEAN = 0.14;

  /** How many times the spiral has wound after this many days. Days may be fractional. */
  function turnsFor(days) {
    return Math.min(MAX_TURNS, 0.75 + 1.1 * Math.pow(Math.max(0, days), 0.43));
  }

  function smooth(x) {
    const t = Math.min(1, Math.max(0, x));
    return t * t * (3 - 2 * t);
  }

  /**
   * The spiral as a ribbon: two edges of points, plus where its growing tip is.
   * R is the outer radius available, core is the share of R kept clear for the number.
   *
   * Three things keep it from looking drawn with a compass, all seeded by the tracker:
   * the outline is lumpy and the lumps carry from one ring to the next; good and lean years
   * make the rings wider and narrower; and the rings lean to one side, away from the heart.
   */
  function spiral(cx, cy, R, core, seed, days) {
    const r = rng(seed);
    const amp = [], ph = [], drift = [];
    let sum = 0;
    for (let k = 1; k <= 5; k++) {
      const a = (0.5 + r()) / k;
      amp.push(a);
      sum += a;
      ph.push(r() * TAU);
      drift.push((r() - 0.5) * 0.5);
    }
    for (let k = 0; k < 5; k++) amp[k] /= sum;
    const g1 = r() * TAU, g2 = r() * TAU;
    const lean = r() * TAU;
    const wp = r() * TAU;

    // growth rate through the years, and its running total (the integral of rate)
    const A1 = 0.5, F1 = 1.9, A2 = 0.3, F2 = 0.7;
    const rate = (t) => 1 + A1 * Math.sin(F1 * t + g1) + A2 * Math.sin(F2 * t + g2);
    const grown = (t) => t + (A1 * (Math.cos(g1) - Math.cos(F1 * t + g1))) / F1 + (A2 * (Math.cos(g2) - Math.cos(F2 * t + g2))) / F2;

    const T = turnsFor(days);
    const r0 = R * core;
    const band = ((R * 0.97) / (1 + WOBBLE) - r0) / (1 + LEAN);
    const spacing = band / Math.max(OPEN_TURNS, grown(T));
    const n = Math.max(8, Math.ceil(T * PER_TURN));
    const lx0 = Math.cos(lean), ly0 = Math.sin(lean);

    const px = new Array(n + 1), py = new Array(n + 1), pw = new Array(n + 1);
    let lw = 0;
    for (let i = 0; i <= n; i++) {
      const t = (T * i) / n;
      const phi = t * TAU - Math.PI / 2;
      let wob = 0;
      for (let k = 0; k < 5; k++) wob += amp[k] * Math.sin((k + 1) * phi + ph[k] + drift[k] * t);
      const out = spacing * grown(t);
      const rad = (r0 + out) * (1 + WOBBLE * wob);
      px[i] = cx + lx0 * out * LEAN + rad * Math.cos(phi);
      py[i] = cy + ly0 * out * LEAN + rad * Math.sin(phi);
      let w = spacing * 0.4 * (0.5 + 0.5 * rate(t + 0.5)) * (0.85 + 0.15 * Math.sin(t * 5.3 + wp));
      w = Math.min(R * 0.03, Math.max(R * 0.005, w));
      if (w > lw) lw = w;
      pw[i] = w * smooth(t / 0.3) * (0.3 + 0.7 * smooth((T - t) / 0.2));
    }

    const lx = new Array(n + 1), ly = new Array(n + 1), rx = new Array(n + 1), ry = new Array(n + 1);
    for (let i = 0; i <= n; i++) {
      const a = Math.max(0, i - 1), b = Math.min(n, i + 1);
      let tx = px[b] - px[a], ty = py[b] - py[a];
      const len = Math.sqrt(tx * tx + ty * ty) || 1;
      tx /= len;
      ty /= len;
      const h = pw[i] / 2;
      lx[i] = px[i] - ty * h;
      ly[i] = py[i] + tx * h;
      rx[i] = px[i] + ty * h;
      ry[i] = py[i] - tx * h;
    }
    return { n: n, lx: lx, ly: ly, rx: rx, ry: ry, tipX: px[n], tipY: py[n], lw: lw, r0: r0, turns: T };
  }

  // ---------- drawing ----------

  /**
   * Draws the rings and the number around (cx, cy).
   * o: seed, color (hex), R, days (may be fractional), number (string or null),
   *    core (0..1, optional), dim (bool: number and bud shown quiet, for a habit not yet done today)
   */
  function drawRings(ctx, cx, cy, o) {
    const R = o.R;
    const core = o.core === undefined ? 0.4 : o.core;
    const s = spiral(cx, cy, R, core, o.seed, o.days);

    ctx.beginPath();
    ctx.moveTo(s.lx[0], s.ly[0]);
    for (let i = 1; i <= s.n; i++) ctx.lineTo(s.lx[i], s.ly[i]);
    for (let i = s.n; i >= 0; i--) ctx.lineTo(s.rx[i], s.ry[i]);
    ctx.closePath();
    // heartwood is quieter, the newest wood is brightest
    const g = ctx.createRadialGradient(cx, cy, s.r0, cx, cy, R);
    g.addColorStop(0, hexA(o.color, 0.5));
    g.addColorStop(1, hexA(o.color, 1));
    ctx.fillStyle = g;
    ctx.fill();

    // the bud at the growing tip: open while today is still to do
    const bud = Math.max(s.lw * 0.9, R * 0.016);
    ctx.beginPath();
    ctx.arc(s.tipX, s.tipY, bud, 0, TAU);
    if (o.dim) {
      ctx.fillStyle = COLORS.ground;
      ctx.fill();
      ctx.strokeStyle = o.color;
      ctx.lineWidth = Math.max(1, bud * 0.5);
      ctx.stroke();
    } else {
      ctx.fillStyle = o.color;
      ctx.fill();
    }

    if (o.number === null || o.number === undefined) return;
    const text = String(o.number);
    let size = s.r0 * 1.12;
    ctx.font = size + 'px ' + FONT;
    const maxW = s.r0 * 1.5;
    const tw = ctx.measureText(text).width;
    if (tw > maxW) {
      size *= maxW / tw;
      ctx.font = size + 'px ' + FONT;
    }
    ctx.textAlign = 'center';
    ctx.textBaseline = 'alphabetic';
    const m = ctx.measureText(text);
    const base = cy + (m.actualBoundingBoxAscent - m.actualBoundingBoxDescent) / 2;
    ctx.fillStyle = hexA(COLORS.number, o.dim ? 0.45 : 1);
    ctx.fillText(text, cx, base);
  }

  /**
   * A whole widget: nothing but the rings and the number. W and H are in dp.
   * Normally the number sits at the heart of the rings. On a short, wide strip that would make
   * it too small to read, so there the rings sit beside a larger number.
   * o: seed, color, days, number, dim
   */
  function drawWidget(ctx, W, H, o) {
    const strip = H < 100 && W / H > 1.9;
    if (!strip || o.number === null || o.number === undefined) {
      const R = Math.min(W, H) * 0.5 * 0.9;
      drawRings(ctx, W / 2, H / 2, { seed: o.seed, color: o.color, R: R, days: o.days, number: o.number, core: 0.44, dim: o.dim });
      return;
    }
    const R = H * 0.5 * 0.86;
    const text = String(o.number);
    const size = H * 0.56;
    ctx.font = size + 'px ' + FONT;
    const tw = ctx.measureText(text).width;
    const gap = H * 0.22;
    const x0 = (W - (2 * R + gap + tw)) / 2;
    drawRings(ctx, x0 + R, H / 2, { seed: o.seed, color: o.color, R: R, days: o.days, number: null, core: 0.2, dim: o.dim });
    ctx.font = size + 'px ' + FONT;
    ctx.textAlign = 'left';
    ctx.textBaseline = 'alphabetic';
    const m = ctx.measureText(text);
    ctx.fillStyle = hexA(COLORS.number, o.dim ? 0.45 : 1);
    ctx.fillText(text, x0 + 2 * R + gap, H / 2 + (m.actualBoundingBoxAscent - m.actualBoundingBoxDescent) / 2);
  }

  root.Sol1Rings = {
    COLORS, FONT, hash, rng, woodFor, hexA, turnsFor, spiral, drawRings, drawWidget,
  };
})(typeof window !== 'undefined' ? window : globalThis);
