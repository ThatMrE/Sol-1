/*
 * Sol-1 biopunk art.
 *
 * One drawing vocabulary for everything: growth rings, mycelium, spores, ransom-note labels,
 * torn paper, tape and stickers. The Android app draws the same shapes with android.graphics in
 * android/app/src/main/java/com/thatmre/sol1/art/Organism.kt, using the same seeded random
 * numbers, so an organism looks the same on the site, in the app and on the widget.
 * Keep the two files in step: same call order, same constants.
 */
(function (root) {
  'use strict';

  const TAU = Math.PI * 2;

  const COLORS = {
    soil: '#0b0e09',
    humus: '#151b0f',
    moss: '#4a6b2a',
    bone: '#efe9d6',
    magenta: '#ff2d87',
    tape: '#f4e9a6',
    species: ['#bdff2e', '#2ef2d0', '#ffb224', '#b07cff'],
  };

  const FONTS = { display: 'SolWet', body: 'SolElite', marker: 'SolMarker', heavy: 'SolAnton' };

  const MILESTONES = [1, 3, 7, 14, 21, 30, 60, 90, 100, 180, 200, 365, 500, 730, 1000, 1825, 3650];

  const STAGES = [
    [0, 'SEED'], [1, 'SPORE'], [3, 'SPROUT'], [7, 'SEEDLING'], [14, 'ROOTED'], [21, 'TENDRIL'],
    [30, 'BLOOM'], [60, 'THICKET'], [90, 'CANOPY'], [100, 'GROVE'], [180, 'HEARTWOOD'],
    [200, 'ELDER'], [365, 'FOREST'], [500, 'WILDLAND'], [730, 'ANCIENT'], [1000, 'LEGEND'],
    [1825, 'MYTH'], [3650, 'EVERGREEN'],
  ];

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

  function speciesFor(seed) {
    return COLORS.species[(seed >>> 0) % 4];
  }

  // ---------- growth model ----------

  function stageFor(days) {
    let name = STAGES[0][1];
    for (const [d, n] of STAGES) if (days >= d) name = n;
    return name;
  }

  function ringsFor(days) {
    let n = 0;
    for (const m of MILESTONES) if (m <= days) n++;
    return n;
  }

  function milestone(days) {
    let next = MILESTONES.find((m) => m > days);
    if (next === undefined) next = (Math.floor(days / 365) + 1) * 365;
    let prev = 0;
    for (const m of MILESTONES) if (m <= days) prev = m;
    const progress = next === prev ? 1 : Math.min(1, Math.max(0, (days - prev) / (next - prev)));
    return { next, prev, toGo: next - days, progress };
  }

  // ---------- path helpers ----------

  /** Points evenly spaced along a rounded rectangle, with a normal for each. */
  function rrectPoints(x, y, w, h, r, n) {
    r = Math.min(r, w / 2, h / 2);
    const sw = w - 2 * r;
    const sh = h - 2 * r;
    const arc = (Math.PI * r) / 2;
    const total = 2 * sw + 2 * sh + 4 * arc;
    const lens = [sw, arc, sh, arc, sw, arc, sh, arc];
    const at = (seg, t) => {
      let a;
      switch (seg) {
        case 0: return { x: x + r + sw * t, y: y, nx: 0, ny: -1 };
        case 1: a = -Math.PI / 2 + (t * Math.PI) / 2; return { x: x + w - r + r * Math.cos(a), y: y + r + r * Math.sin(a), nx: Math.cos(a), ny: Math.sin(a) };
        case 2: return { x: x + w, y: y + r + sh * t, nx: 1, ny: 0 };
        case 3: a = (t * Math.PI) / 2; return { x: x + w - r + r * Math.cos(a), y: y + h - r + r * Math.sin(a), nx: Math.cos(a), ny: Math.sin(a) };
        case 4: return { x: x + w - r - sw * t, y: y + h, nx: 0, ny: 1 };
        case 5: a = Math.PI / 2 + (t * Math.PI) / 2; return { x: x + r + r * Math.cos(a), y: y + h - r + r * Math.sin(a), nx: Math.cos(a), ny: Math.sin(a) };
        case 6: return { x: x, y: y + h - r - sh * t, nx: -1, ny: 0 };
        default: a = Math.PI + (t * Math.PI) / 2; return { x: x + r + r * Math.cos(a), y: y + r + r * Math.sin(a), nx: Math.cos(a), ny: Math.sin(a) };
      }
    };
    const pts = [];
    for (let k = 0; k < n; k++) {
      let s = ((k + 0.5) * total) / n;
      let seg = 0;
      while (seg < 7 && s > lens[seg]) {
        s -= lens[seg];
        seg++;
      }
      const t = lens[seg] > 0 ? Math.min(1, s / lens[seg]) : 0;
      pts.push(at(seg, t));
    }
    return pts;
  }

  /** A wobbly closed ring around (cx, cy). Starts at the top and runs clockwise. */
  function ringPoints(cx, cy, rx, ry, n, wobble, r) {
    const pts = [];
    for (let k = 0; k < n; k++) {
      const a = -Math.PI / 2 + (TAU * k) / n;
      const f = 1 + wobble * (r() * 2 - 1);
      pts.push({ x: cx + rx * f * Math.cos(a), y: cy + ry * f * Math.sin(a) });
    }
    return pts;
  }

  /** Closed Catmull-Rom spline through pts, as canvas Bezier segments. */
  function splinePath(ctx, pts) {
    const n = pts.length;
    ctx.moveTo(pts[0].x, pts[0].y);
    for (let i = 0; i < n; i++) {
      const p0 = pts[(i - 1 + n) % n];
      const p1 = pts[i];
      const p2 = pts[(i + 1) % n];
      const p3 = pts[(i + 2) % n];
      ctx.bezierCurveTo(
        p1.x + (p2.x - p0.x) / 6, p1.y + (p2.y - p0.y) / 6,
        p2.x - (p3.x - p1.x) / 6, p2.y - (p3.y - p1.y) / 6,
        p2.x, p2.y,
      );
    }
    ctx.closePath();
  }

  /** The same spline sampled into a polyline, so a fraction of it can be stroked. */
  function sampleSpline(pts, perSeg) {
    const n = pts.length;
    const out = [];
    for (let i = 0; i < n; i++) {
      const p0 = pts[(i - 1 + n) % n];
      const p1 = pts[i];
      const p2 = pts[(i + 1) % n];
      const p3 = pts[(i + 2) % n];
      const c1x = p1.x + (p2.x - p0.x) / 6, c1y = p1.y + (p2.y - p0.y) / 6;
      const c2x = p2.x - (p3.x - p1.x) / 6, c2y = p2.y - (p3.y - p1.y) / 6;
      for (let j = 0; j < perSeg; j++) {
        const t = j / perSeg, u = 1 - t;
        out.push({
          x: u * u * u * p1.x + 3 * u * u * t * c1x + 3 * u * t * t * c2x + t * t * t * p2.x,
          y: u * u * u * p1.y + 3 * u * u * t * c1y + 3 * u * t * t * c2y + t * t * t * p2.y,
        });
      }
    }
    return out;
  }

  function cardPoints(x, y, w, h, radius, seed, jitter) {
    const r = rng(seed);
    const perimeter = 2 * (w + h);
    const n = Math.max(12, Math.round(perimeter / 26));
    const pts = rrectPoints(x, y, w, h, radius, n);
    for (const p of pts) {
      const j = jitter * (r() * 2 - 1);
      p.x += p.nx * j;
      p.y += p.ny * j;
    }
    return pts;
  }

  // ---------- small drawing pieces ----------

  function drawGrain(ctx, x, y, w, h, seed, count, alpha) {
    const r = rng(seed);
    for (let i = 0; i < count; i++) {
      const px = x + r() * w;
      const py = y + r() * h;
      const light = r() < 0.5;
      ctx.fillStyle = light ? 'rgba(239,233,214,' + alpha + ')' : 'rgba(0,0,0,' + alpha * 1.6 + ')';
      ctx.fillRect(px, py, 1.2, 1.2);
    }
  }

  /** One mycelium thread: a wandering line that forks. Caller sets strokeStyle and lineWidth. */
  function hypha(ctx, r, x, y, ang, len, depth, tipRadius) {
    const step = 7;
    const n = Math.max(2, Math.floor(len / step));
    let px = x, py = y, a = ang;
    const forks = [];
    ctx.beginPath();
    ctx.moveTo(px, py);
    for (let i = 0; i < n; i++) {
      a += (r() - 0.5) * 0.55;
      px += Math.cos(a) * step;
      py += Math.sin(a) * step;
      ctx.lineTo(px, py);
      if (depth > 0 && r() < 0.16) {
        forks.push([px, py, a + (r() < 0.5 ? -1 : 1) * (0.5 + r() * 0.7), len * 0.55]);
      }
    }
    ctx.stroke();
    if (tipRadius > 0) {
      ctx.beginPath();
      ctx.arc(px, py, tipRadius, 0, TAU);
      ctx.fill();
    }
    for (const f of forks) hypha(ctx, r, f[0], f[1], f[2], f[3], depth - 1, tipRadius);
  }

  /** The app background: soil, a faint mycelium net, grain. */
  function drawSoil(ctx, w, h, seed) {
    ctx.fillStyle = COLORS.soil;
    ctx.fillRect(0, 0, w, h);
    const r = rng(seed);
    ctx.strokeStyle = 'rgba(74,107,42,0.20)';
    ctx.fillStyle = 'rgba(74,107,42,0.30)';
    ctx.lineWidth = 1;
    for (let i = 0; i < 8; i++) {
      hypha(ctx, r, r() * w, r() * h, r() * TAU, 90 + r() * 140, 4, 1.6);
    }
    drawGrain(ctx, 0, 0, w, h, seed + 7, Math.floor((w * h) / 240), 0.07);
  }

  function drawTape(ctx, cx, cy, w, h, rot, seed) {
    const r = rng(seed);
    ctx.save();
    ctx.translate(cx, cy);
    ctx.rotate(rot);
    ctx.beginPath();
    const teeth = 5;
    const dy = h / teeth;
    ctx.moveTo(-w / 2, -h / 2);
    ctx.lineTo(w / 2, -h / 2);
    for (let i = 1; i <= teeth; i++) ctx.lineTo(w / 2 + (i % 2 === 0 ? 0 : 2.5 + r()), -h / 2 + dy * i);
    ctx.lineTo(-w / 2, h / 2);
    for (let i = teeth - 1; i >= 0; i--) ctx.lineTo(-w / 2 + (i % 2 === 0 ? 0 : -(2.5 + r())), -h / 2 + dy * i);
    ctx.closePath();
    ctx.fillStyle = 'rgba(244,233,166,0.62)';
    ctx.fill();
    ctx.strokeStyle = 'rgba(0,0,0,0.18)';
    ctx.lineWidth = 1;
    ctx.stroke();
    ctx.restore();
  }

  /** Outline of a strip of torn paper: ragged top and bottom, slightly uneven ends. */
  function tornPoints(x, y, w, h, seed) {
    const r = rng(seed);
    const nx = Math.max(2, Math.round(w / 9));
    const pts = [{ x: x, y: y + 2 + r() * 2 }];
    for (let i = 1; i <= nx; i++) pts.push({ x: x + (w * i) / nx, y: y + r() * 4 });
    pts.push({ x: x + w - r() * 2, y: y + h * 0.5 });
    for (let i = nx; i >= 0; i--) pts.push({ x: x + (w * i) / nx, y: y + h - r() * 4 });
    pts.push({ x: x + r() * 2, y: y + h * 0.5 });
    return pts;
  }

  /** A strip of torn xerox paper. Typed text goes on top of it. */
  function drawPaper(ctx, x, y, w, h, seed) {
    const pts = tornPoints(x, y, w, h, seed);
    const trace = (ox, oy) => {
      ctx.beginPath();
      ctx.moveTo(pts[0].x + ox, pts[0].y + oy);
      for (let i = 1; i < pts.length; i++) ctx.lineTo(pts[i].x + ox, pts[i].y + oy);
      ctx.closePath();
    };
    trace(2, 3);
    ctx.fillStyle = 'rgba(0,0,0,0.55)';
    ctx.fill();
    trace(0, 0);
    ctx.fillStyle = COLORS.bone;
    ctx.fill();
    drawGrain(ctx, x, y, w, h, seed + 3, Math.floor((w * h) / 120), 0.05);
  }

  /** A cut-corner sticker with a hard shadow. Returns its width and height. */
  function drawSticker(ctx, text, cx, cy, size, rot, bg, fg, family, shadow) {
    ctx.save();
    ctx.font = size + 'px ' + family;
    const tw = ctx.measureText(text).width;
    const w = tw + size * 1.2;
    const h = size * 1.55;
    const cut = h * 0.3;
    ctx.translate(cx, cy);
    ctx.rotate(rot);
    const poly = (ox, oy) => {
      ctx.beginPath();
      ctx.moveTo(-w / 2 + cut + ox, -h / 2 + oy);
      ctx.lineTo(w / 2 + ox, -h / 2 + oy);
      ctx.lineTo(w / 2 + ox, h / 2 - cut + oy);
      ctx.lineTo(w / 2 - cut + ox, h / 2 + oy);
      ctx.lineTo(-w / 2 + ox, h / 2 + oy);
      ctx.lineTo(-w / 2 + ox, -h / 2 + cut + oy);
      ctx.closePath();
    };
    const d = Math.max(2, size * 0.2);
    poly(d, d);
    ctx.fillStyle = shadow;
    ctx.fill();
    poly(0, 0);
    ctx.fillStyle = bg;
    ctx.fill();
    ctx.fillStyle = fg;
    ctx.textAlign = 'center';
    ctx.textBaseline = 'alphabetic';
    const m = ctx.measureText(text);
    const asc = m.actualBoundingBoxAscent;
    const desc = m.actualBoundingBoxDescent;
    ctx.fillText(text, 0, (asc - desc) / 2);
    ctx.restore();
    return { w: w, h: h };
  }

  /**
   * Ransom-note lettering: every letter its own scrap. Lays the letters out first so the whole
   * label can be shrunk to fit maxW, then draws it. Returns the drawn width.
   */
  function ransomLayout(ctx, text, size, seed) {
    const r = rng(seed);
    const fams = [FONTS.heavy, FONTS.body, FONTS.marker, FONTS.heavy];
    const items = [];
    let cx = 0;
    const up = text.toUpperCase();
    for (let i = 0; i < up.length; i++) {
      const ch = up[i];
      if (ch === ' ') {
        cx += size * 0.35;
        continue;
      }
      const fi = Math.floor(r() * 4);
      const bi = Math.floor(r() * 4);
      const sz = size * (0.86 + r() * 0.3);
      const rot = (r() - 0.5) * 0.2;
      const lift = (r() - 0.5) * size * 0.12;
      ctx.font = sz + 'px ' + fams[fi];
      const tw = ctx.measureText(ch).width;
      const bw = tw + size * 0.34;
      items.push({ ch: ch, fam: fams[fi], bi: bi, sz: sz, rot: rot, lift: lift, bw: bw, x: cx });
      cx += bw + size * 0.05;
    }
    return { items: items, width: cx };
  }

  function drawRansom(ctx, text, x, y, size, seed, maxW) {
    let lay = ransomLayout(ctx, text, size, seed);
    if (maxW && lay.width > maxW) {
      size *= maxW / lay.width;
      lay = ransomLayout(ctx, text, size, seed);
    }
    const bgs = [COLORS.bone, COLORS.species[seed >>> 0 & 3], COLORS.magenta, COLORS.soil];
    const fgs = [COLORS.soil, COLORS.soil, COLORS.bone, COLORS.bone];
    ctx.save();
    ctx.translate(x, y);
    for (const it of lay.items) {
      const bh = size * 1.28;
      ctx.save();
      ctx.translate(it.x + it.bw / 2, it.lift);
      ctx.rotate(it.rot);
      ctx.fillStyle = bgs[it.bi];
      ctx.fillRect(-it.bw / 2, -bh / 2, it.bw, bh);
      if (it.bi === 3) {
        ctx.strokeStyle = COLORS.bone;
        ctx.lineWidth = 1.2;
        ctx.strokeRect(-it.bw / 2, -bh / 2, it.bw, bh);
      }
      ctx.fillStyle = fgs[it.bi];
      ctx.font = it.sz + 'px ' + it.fam;
      ctx.textAlign = 'center';
      ctx.textBaseline = 'alphabetic';
      const m = ctx.measureText(it.ch);
      ctx.fillText(it.ch, 0, (m.actualBoundingBoxAscent - m.actualBoundingBoxDescent) / 2);
      ctx.restore();
    }
    ctx.restore();
    return lay.width;
  }

  /** The habit grid: 28 days as spores. */
  function drawSporeGrid(ctx, x, y, cell, grid, color, seed) {
    const r = rng(seed);
    for (let i = 0; i < grid.length; i++) {
      const cx = x + (i % 14) * cell + cell / 2;
      const cy = y + Math.floor(i / 14) * cell + cell / 2;
      const rad = cell * (0.28 + r() * 0.08);
      const pts = ringPoints(cx, cy, rad, rad, 8, 0.18, r);
      ctx.beginPath();
      splinePath(ctx, pts);
      if (grid[i]) {
        ctx.fillStyle = color;
        ctx.fill();
      } else {
        ctx.strokeStyle = 'rgba(74,107,42,0.9)';
        ctx.lineWidth = 1.2;
        ctx.stroke();
      }
    }
  }

  // ---------- cards ----------

  /**
   * The living card: hard shadow, wobbly body, mycelium inside, bone outline.
   * Returns nothing; draws within (x, y, w, h) plus the shadow offset to the lower right.
   */
  function drawCardBg(ctx, x, y, w, h, o) {
    const seed = o.seed;
    const color = o.color;
    const radius = o.radius === undefined ? 26 : o.radius;
    const jitter = o.jitter === undefined ? 3.2 : o.jitter;
    const d = o.shadow === undefined ? 6 : o.shadow;
    const pts = cardPoints(x, y, w, h, radius, seed, jitter);

    ctx.save();
    ctx.translate(d, d);
    ctx.beginPath();
    splinePath(ctx, pts);
    ctx.fillStyle = color;
    ctx.fill();
    ctx.restore();

    ctx.beginPath();
    splinePath(ctx, pts);
    ctx.fillStyle = COLORS.humus;
    ctx.fill();

    ctx.save();
    ctx.beginPath();
    splinePath(ctx, pts);
    ctx.clip();
    const r = rng(seed + 11);
    ctx.strokeStyle = 'rgba(74,107,42,0.40)';
    ctx.fillStyle = 'rgba(74,107,42,0.55)';
    ctx.lineWidth = 1;
    const count = o.hyphae === undefined ? 6 : o.hyphae;
    for (let i = 0; i < count; i++) {
      hypha(ctx, r, x + r() * w, y + r() * h, r() * TAU, 70 + r() * 110, 3, 1.5);
    }
    drawGrain(ctx, x, y, w, h, seed + 5, Math.floor((w * h) / 150), 0.06);
    ctx.restore();

    ctx.beginPath();
    splinePath(ctx, pts);
    ctx.strokeStyle = COLORS.bone;
    ctx.lineWidth = o.border === undefined ? 2 : o.border;
    ctx.lineJoin = 'round';
    ctx.stroke();
  }

  // ---------- the organism ----------

  /**
   * Rings, glow, numeral and spores around (cx, cy).
   * o: seed, color, R (outer radius), number, unit, rings, progress, phase (0..1, optional),
   *    detail (0 compact, 1 full)
   */
  function drawHero(ctx, cx, cy, o) {
    const R = o.R;
    const seed = o.seed;
    const color = o.color;
    const detail = o.detail === undefined ? 1 : o.detail;
    const phase = o.phase || 0;
    const breathe = 1 + 0.012 * Math.sin(phase * TAU);
    const r0 = R * (o.core === undefined ? 0.44 : o.core);
    const shown = Math.min(o.rings, 7);
    const step = (R - r0) / (shown + 1);
    const lw = Math.max(1.4, R * 0.016);

    // bioluminescent glow
    const g = ctx.createRadialGradient(cx, cy, 0, cx, cy, R * 1.05);
    g.addColorStop(0, hexA(color, 0.30));
    g.addColorStop(0.55, hexA(color, 0.10));
    g.addColorStop(1, hexA(color, 0));
    ctx.fillStyle = g;
    ctx.beginPath();
    ctx.arc(cx, cy, R * 1.05, 0, TAU);
    ctx.fill();

    // mycelium reaching out from the core
    const rm = rng(seed + 31);
    ctx.strokeStyle = 'rgba(74,107,42,0.75)';
    ctx.fillStyle = 'rgba(189,255,46,0.0)';
    ctx.lineWidth = Math.max(1, R * 0.008);
    const arms = detail > 0.5 ? 9 : 6;
    for (let k = 0; k < arms; k++) {
      const a = (TAU * k) / arms + (rm() - 0.5) * 0.5;
      hypha(ctx, rm, cx + Math.cos(a) * r0 * 0.9, cy + Math.sin(a) * r0 * 0.9, a, R * (0.75 + rm() * 0.35), 2, 0);
    }

    // finished rings, oldest inside
    const rr = rng(seed + 57);
    for (let i = 0; i < shown; i++) {
      const rad = (r0 + (i + 1) * step) * breathe;
      const wob = 0.03 + 0.009 * i;
      const pts = ringPoints(cx, cy, rad, rad * 0.97, 26, wob, rr);
      ctx.save();
      ctx.translate(lw * 0.9, -lw * 0.6);
      ctx.beginPath();
      splinePath(ctx, pts);
      ctx.strokeStyle = 'rgba(255,45,135,0.40)';
      ctx.lineWidth = lw * 0.8;
      ctx.stroke();
      ctx.restore();
      ctx.beginPath();
      splinePath(ctx, pts);
      ctx.strokeStyle = hexA(color, 0.95 - (0.35 * i) / Math.max(1, shown));
      ctx.lineWidth = lw * (1.15 - 0.05 * i);
      ctx.lineJoin = 'round';
      ctx.stroke();
    }

    // the ring that is growing now: dotted track, live arc, glowing tip
    const grow = (r0 + (shown + 1) * step) * breathe;
    const gp = ringPoints(cx, cy, grow, grow * 0.97, 26, 0.04 + 0.009 * shown, rr);
    ctx.save();
    ctx.setLineDash([lw * 0.9, lw * 2.6]);
    ctx.beginPath();
    splinePath(ctx, gp);
    ctx.strokeStyle = 'rgba(239,233,214,0.35)';
    ctx.lineWidth = lw;
    ctx.stroke();
    ctx.restore();
    const samples = sampleSpline(gp, 8);
    const upto = Math.max(1, Math.floor(samples.length * Math.min(1, Math.max(0.02, o.progress))));
    ctx.beginPath();
    ctx.moveTo(samples[0].x, samples[0].y);
    for (let i = 1; i <= upto && i < samples.length; i++) ctx.lineTo(samples[i].x, samples[i].y);
    ctx.strokeStyle = COLORS.magenta;
    ctx.lineWidth = lw * 2.1;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    ctx.stroke();
    const tip = samples[Math.min(upto, samples.length - 1)];
    const tg = ctx.createRadialGradient(tip.x, tip.y, 0, tip.x, tip.y, lw * 6);
    tg.addColorStop(0, 'rgba(255,45,135,0.9)');
    tg.addColorStop(1, 'rgba(255,45,135,0)');
    ctx.fillStyle = tg;
    ctx.beginPath();
    ctx.arc(tip.x, tip.y, lw * 6, 0, TAU);
    ctx.fill();
    ctx.fillStyle = COLORS.bone;
    ctx.beginPath();
    ctx.arc(tip.x, tip.y, lw * 1.7, 0, TAU);
    ctx.fill();
    ctx.lineCap = 'butt';

    // spores drifting past the edge
    const rs = rng(seed + 83);
    const nSpores = Math.round((8 + o.rings * 2) * (0.5 + detail * 0.5));
    for (let i = 0; i < nSpores; i++) {
      const a = rs() * TAU;
      const d = grow + step * 0.4 + rs() * R * 0.22;
      const px = cx + Math.cos(a) * d;
      const py = cy + Math.sin(a) * d * 0.97;
      const sz = R * (0.012 + rs() * 0.026);
      const kind = rs();
      if (kind < 0.55) {
        ctx.fillStyle = color;
        ctx.beginPath();
        ctx.arc(px, py, sz, 0, TAU);
        ctx.fill();
      } else if (kind < 0.8) {
        ctx.strokeStyle = COLORS.bone;
        ctx.lineWidth = Math.max(1, sz * 0.5);
        ctx.beginPath();
        ctx.arc(px, py, sz * 1.5, 0, TAU);
        ctx.stroke();
      } else {
        ctx.fillStyle = COLORS.magenta;
        ctx.beginPath();
        ctx.arc(px, py, sz * 0.9, 0, TAU);
        ctx.fill();
      }
    }

    // the number
    const text = String(o.number);
    let size = r0 * 1.62;
    ctx.font = size + 'px ' + FONTS.display;
    const maxW = r0 * 1.75;
    const tw = ctx.measureText(text).width;
    if (tw > maxW) {
      size *= maxW / tw;
      ctx.font = size + 'px ' + FONTS.display;
    }
    ctx.textAlign = 'center';
    ctx.textBaseline = 'alphabetic';
    const m = ctx.measureText(text);
    const base = cy + (m.actualBoundingBoxAscent - m.actualBoundingBoxDescent) / 2 - size * 0.04;
    ctx.save();
    ctx.translate(cx, cy);
    ctx.rotate(-0.045);
    ctx.translate(-cx, -cy);
    const off = size * 0.045;
    ctx.fillStyle = COLORS.magenta;
    ctx.fillText(text, cx + off, base + off);
    ctx.fillStyle = COLORS.bone;
    ctx.fillText(text, cx, base);
    ctx.restore();

    // the unit, typed
    const usize = Math.max(8, r0 * 0.25);
    ctx.font = usize + 'px ' + FONTS.body;
    ctx.fillStyle = COLORS.bone;
    ctx.textAlign = 'center';
    if ('letterSpacing' in ctx) ctx.letterSpacing = usize * 0.18 + 'px';
    ctx.fillText(String(o.unit).toUpperCase(), cx, cy + r0 * 0.95);
    if ('letterSpacing' in ctx) ctx.letterSpacing = '0px';
  }

  function hexA(hex, a) {
    const n = parseInt(hex.slice(1), 16);
    return 'rgba(' + ((n >> 16) & 255) + ',' + ((n >> 8) & 255) + ',' + (n & 255) + ',' + a + ')';
  }

  // ---------- the widget ----------

  /**
   * A whole widget in one picture. W and H are device pixels; o.density is pixels per dp, so
   * layout decisions use real dp sizes while the artwork scales with the widget.
   * o: seed, color, name, number, unit, rings, progress, stage, next (string),
   *    habit (bool), done (bool), phase, density
   */
  function drawWidget(ctx, W, H, o) {
    const dens = o.density || 1;
    const wDp = W / dens;
    const hDp = H / dens;
    const s = dens * Math.min(1.8, Math.max(0.75, Math.min(wDp, hDp) / 150));
    const d = 5 * s;
    const cardX = 2 * s;
    const cardY = 2 * s;
    const cardW = W - d - 4 * s;
    const cardH = H - d - 4 * s;
    const ratio = wDp / hDp;
    const strip = hDp < 95 && ratio > 2.0;
    const wide = !strip && ratio > 1.5;
    const tiny = !strip && !wide && Math.min(wDp, hDp) < 105;
    const base = {
      seed: o.seed, color: o.color, number: o.number, unit: o.unit, rings: o.rings, progress: o.progress,
      detail: 0, phase: o.phase, core: 0.54,
    };

    drawCardBg(ctx, cardX, cardY, cardW, cardH, {
      seed: o.seed, color: o.color, radius: 22 * s, jitter: 2.4 * s, shadow: d, border: Math.max(1.5, 1.6 * s), hyphae: 3,
    });

    if (strip) {
      const size = cardH * 0.66;
      ctx.font = size + 'px ' + FONTS.display;
      const text = String(o.number);
      const tw = ctx.measureText(text).width;
      const m = ctx.measureText(text);
      const nx = cardX + cardH * 0.28 + tw / 2;
      const by = cardY + cardH / 2 + (m.actualBoundingBoxAscent - m.actualBoundingBoxDescent) / 2 - size * 0.03;
      ctx.textAlign = 'center';
      ctx.textBaseline = 'alphabetic';
      ctx.fillStyle = COLORS.magenta;
      ctx.fillText(text, nx + size * 0.04, by + size * 0.04);
      ctx.fillStyle = COLORS.bone;
      ctx.fillText(text, nx, by);
      const tx = cardX + cardH * 0.28 + tw + cardH * 0.28;
      const room = cardX + cardW - tx - 8 * s;
      drawRansom(ctx, o.name, tx, cardY + cardH * 0.34, cardH * 0.24, o.seed, room);
      ctx.fillStyle = 'rgba(239,233,214,0.85)';
      ctx.font = cardH * 0.17 + 'px ' + FONTS.body;
      ctx.textAlign = 'left';
      ctx.fillText(String(o.unit).toUpperCase(), tx, cardY + cardH * 0.74);
      return;
    }

    if (wide) {
      const R = cardH * 0.45;
      drawHero(ctx, cardX + cardH * 0.52, cardY + cardH * 0.5, Object.assign({ R: R }, base));
      const tx = cardX + cardH * 1.08;
      const room = cardX + cardW - tx - 8 * s;
      drawRansom(ctx, o.name, tx, cardY + cardH * 0.24, 13 * s, o.seed, room);
      ctx.fillStyle = COLORS.bone;
      ctx.font = 15 * s + 'px ' + FONTS.marker;
      ctx.textAlign = 'left';
      ctx.fillText(o.stage, tx, cardY + cardH * 0.52);
      if (o.habit && !o.done) {
        const sz = 10 * s;
        ctx.font = sz + 'px ' + FONTS.heavy;
        const sw = ctx.measureText('WATER IT').width + sz * 1.2;
        drawSticker(ctx, 'WATER IT', tx + sw / 2, cardY + cardH * 0.76, sz, -0.05, COLORS.species[1], COLORS.soil, FONTS.heavy, COLORS.magenta);
      } else {
        ctx.font = 10 * s + 'px ' + FONTS.body;
        ctx.fillStyle = 'rgba(239,233,214,0.75)';
        ctx.fillText(o.next, tx, cardY + cardH * 0.72);
      }
      return;
    }

    if (tiny) {
      drawHero(ctx, cardX + cardW / 2, cardY + cardH * 0.5, Object.assign({ R: Math.min(cardW, cardH) * 0.47 }, base));
      return;
    }

    const R = Math.min(cardW * 0.47, cardH * 0.41);
    drawHero(ctx, cardX + cardW / 2, cardY + cardH * 0.50, Object.assign({ R: R }, base));
    drawRansom(ctx, o.name, cardX + 10 * s, cardY + 9 * s, 11.5 * s, o.seed, cardW - 28 * s);
    if (o.habit && !o.done) {
      drawSticker(ctx, 'WATER IT', cardX + cardW / 2, cardY + cardH - 15 * s, 11 * s, -0.04, COLORS.species[1], COLORS.soil, FONTS.heavy, COLORS.magenta);
    } else {
      ctx.fillStyle = COLORS.bone;
      ctx.font = 11 * s + 'px ' + FONTS.marker;
      ctx.textAlign = 'center';
      ctx.fillText(o.next, cardX + cardW / 2, cardY + cardH - 9 * s);
    }
  }

  root.Sol1Art = {
    COLORS, FONTS, MILESTONES,
    hash, rng, speciesFor, stageFor, ringsFor, milestone,
    drawSoil, drawGrain, drawTape, tornPoints, drawPaper, drawSticker, drawRansom, ransomLayout, drawSporeGrid,
    drawCardBg, drawHero, drawWidget, hexA,
  };
})(typeof window !== 'undefined' ? window : globalThis);
