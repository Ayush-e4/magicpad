// MagicPad sample film. window.seek(t) draws the frame at t seconds; render.py calls it
// once per frame and screenshots the page.
const DURATION = 72.5;
const $ = (id) => document.getElementById(id);

// ---------- helpers ----------
const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
const lerp = (a, b, k) => a + (b - a) * k;
const prog = (t, a, b) => clamp((t - a) / (b - a));
const outCubic = (k) => 1 - Math.pow(1 - k, 3);
const inOutCubic = (k) => (k < 0.5 ? 4 * k * k * k : 1 - Math.pow(-2 * k + 2, 3) / 2);
const outBack = (k) => { const c = 1.6; return 1 + (c + 1) * Math.pow(k - 1, 3) + c * Math.pow(k - 1, 2); };
// visible between a and b, with fades of fi and fo seconds
const vis = (t, a, b, fi = 0.5, fo = 0.5) => Math.min(prog(t, a, a + fi), 1 - prog(t, b - fo, b));
// an element that rises into place at time a and leaves at b
function rise(el, t, a, b, dy = 40, dur = 0.6) {
  const k = outCubic(prog(t, a, a + dur));
  const o = Math.min(k, 1 - prog(t, b - 0.4, b));
  el.style.opacity = o;
  el.style.transform = `translateY(${(1 - k) * dy}px)`;
}
function pop(el, t, a, b, dur = 0.55, from = 0.6) {
  const k = prog(t, a, a + dur);
  const s = from + (1 - from) * outBack(k);
  el.style.opacity = Math.min(clamp(k * 3), 1 - prog(t, b - 0.4, b));
  el.style.transform = `scale(${s})`;
}

// ---------- images that change per frame ----------
const pending = [];
function setSrc(img, src) {
  if (img.dataset.src === src) return;
  img.dataset.src = src;
  img.src = src;
  pending.push(img.decode().catch(() => {}));
}
const frame = (clip, s, max) => `frames/${clip}/${String(Math.max(1, Math.min(max, Math.floor(s * 30) + 1))).padStart(5, "0")}.jpg`;
// piecewise playback: [film time, source time] pairs; plays at 1x from each pair
function srcAt(segs, t) {
  let seg = segs[0];
  for (const s of segs) if (t >= s[0]) seg = s;
  return seg[1] + Math.max(0, t - seg[0]) * (seg.length > 2 ? seg[2] : 1);
}
const ONB = [[0, 2.2, 0], [7.7, 2.2], [17.5, 20.6], [23.0, 32.9], [26.2, 50.4], [56.9, 53.9], [58.9, 57.2], [60.4, 78.2]];
const PAIR = [[0, 2.0], [31.0, 2.0]];

// ---------- gesture scene ----------
const G = [
  { t0: 39.4, chip: "1 finger", t: "Point and tap", s: "Tap anywhere to click." },
  { t0: 42.8, chip: "2 fingers", t: "Scroll", s: "With momentum, like a real trackpad." },
  { t0: 46.2, chip: "2 fingers", t: "Pinch to zoom", s: "Or twist to rotate." },
  { t0: 49.6, chip: "3 fingers", t: "Mission Control", s: "Swipe up to see every window." },
  { t0: 53.0, chip: "3 fingers", t: "Switch Spaces", s: "Swipe left and right." },
];
function tips(list) {  // list of [x, y, alpha] in pad-screen pixels (884 x 408)
  for (let i = 0; i < 3; i++) {
    const el = $("tip" + i), p = list[i];
    if (!p || p[2] <= 0) { el.style.opacity = 0; continue; }
    el.style.opacity = p[2];
    el.style.left = p[0] + "px";
    el.style.top = p[1] + "px";
  }
}
function row(n, cx, cy, gap = 92) {
  return Array.from({ length: n }, (_, i) => [cx + (i - (n - 1) / 2) * gap, cy + (n === 3 && i === 1 ? -14 : 0)]);
}
function gestures(t) {
  // label
  let gi = 0;
  G.forEach((g, i) => { if (t >= g.t0) gi = i; });
  const g = G[gi];
  const lab = $("glabel"), into = prog(t, g.t0, g.t0 + 0.45);
  if ($("gt").textContent !== g.t) { $("gt").textContent = g.t; $("gs").textContent = g.s; $("gchip").textContent = g.chip; }
  const sceneO = vis(t, 39.0, 57.2, 0.5, 0.6);
  lab.style.opacity = sceneO * (gi === 0 ? 1 : outCubic(into));
  lab.style.transform = `translateY(${(1 - outCubic(gi === 0 ? prog(t, 39.2, 39.8) : into)) * 24}px)`;

  const win = $("win"), doc = $("doc"), cur = $("cur6"), rip = $("rip");
  let cursor = [300, 430], click = 0, scroll = 0, zoom = 1, mc = 0, space = 0;
  let tl = [];
  rip.style.opacity = 0;

  // 1. point and tap
  {
    const m = inOutCubic(prog(t, 39.8, 41.1));
    cursor = [lerp(300, 690, m), lerp(430, 260, m)];
    if (t >= 39.6 && t < 41.25) tl = [[lerp(300, 580, m), lerp(270, 150, m), vis(t, 39.6, 41.25, 0.15, 0.15)]];
    if (t >= 41.55 && t < 41.8) tl = [[580, 150, 1]];
    const r = prog(t, 41.6, 42.2);
    if (r > 0 && r < 1) { rip.style.opacity = 1 - r; rip.style.left = "580px"; rip.style.top = "150px"; rip.style.transform = `scale(${0.6 + r * 1.6})`; }
    click = t > 41.6 && t < 41.85 ? 1 : 0;
  }
  // 2. scroll: two flicks
  {
    const f1 = prog(t, 43.2, 43.5), f2 = prog(t, 44.2, 44.5);
    if (t >= 43.1 && t < 43.55) tl = row(2, 430, lerp(300, 140, f1)).map((p) => [...p, 1]);
    if (t >= 44.1 && t < 44.55) tl = row(2, 430, lerp(300, 140, f2)).map((p) => [...p, 1]);
    scroll = 170 * outCubic(prog(t, 43.25, 44.3)) + 150 * outCubic(prog(t, 44.25, 45.4));
  }
  // 3. pinch out, then back in
  {
    const o = inOutCubic(prog(t, 46.6, 47.5)), c = inOutCubic(prog(t, 48.3, 49.1));
    const d = t < 48.0 ? lerp(60, 210, o) : lerp(210, 60, c);
    if ((t >= 46.5 && t < 47.6) || (t >= 48.2 && t < 49.2)) tl = [[442 - d * 0.8, 204 + d * 0.5, 1], [442 + d * 0.8, 204 - d * 0.5, 1]];
    zoom = 1 + 0.75 * o - 0.75 * c;
  }
  // 4. mission control: three up, hold, three down
  {
    const u = prog(t, 50.0, 50.5), dn = prog(t, 51.7, 52.2);
    if (t >= 49.9 && t < 50.6) tl = row(3, 442, lerp(300, 110, u)).map((p) => [...p, 1]);
    if (t >= 51.6 && t < 52.3) tl = row(3, 442, lerp(110, 300, dn)).map((p) => [...p, 1]);
    mc = outCubic(prog(t, 50.05, 50.75)) - inOutCubic(prog(t, 51.75, 52.45));
  }
  // 5. spaces: three left
  {
    const l = prog(t, 53.5, 54.1);
    if (t >= 53.4 && t < 54.2) tl = row(3, lerp(640, 240, l), 220).map((p) => [...p, 1]);
    space = inOutCubic(prog(t, 53.55, 54.4));
  }
  tips(tl);

  // the Mac window
  doc.style.transform = `translateY(${-scroll}px) scale(${zoom})`;
  const s = 1 - 0.45 * mc, W = 1040, H = 600;
  win.style.transform = `translate(${(W * (1 - s)) / 2 - space * 1140}px, ${20 * mc}px) scale(${s})`;
  win.style.transformOrigin = "0 0";
  $("gh1").style.transform = `translate(${mc * 520}px, ${mc * 270}px)`;
  $("gh1").style.opacity = mc;
  $("gh2").style.transform = `translate(${-mc * 470}px, ${mc * 230}px)`;
  $("gh2").style.opacity = mc;
  $("space2").style.transform = `translateX(${(1 - space) * 1140}px)`;
  cur.style.transform = `translate(${cursor[0]}px, ${cursor[1]}px) scale(${click ? 0.82 : 1})`;
}

// ---------- the frame ----------
function seek(t) {
  pending.length = 0;

  // backgrounds
  const macO = Math.max(1 - prog(t, 12.3, 12.9), vis(t, 38.6, 57.4, 0.6, 0.6));
  $("bgmac").style.opacity = macO;
  if (macO > 0) {
    let f = Math.floor(t * 12) % 298; if (f >= 149) f = 297 - f;
    setSrc($("bgimg"), `bg/${String(f + 1).padStart(4, "0")}.jpg`);
    $("bgimg").style.transform = `scale(${1.04 + 0.03 * Math.sin(t / 3)})`;
  }
  $("bglight").style.opacity = Math.max(vis(t, 17.0, 39.0, 0.6, 0.5), vis(t, 56.8, 66.9, 0.5, 0.2));
  $("blob1").style.transform = `translate(${Math.sin(t / 4) * 60}px, ${Math.cos(t / 5) * 40}px)`;
  $("blob2").style.transform = `translate(${Math.cos(t / 6) * 70}px, ${Math.sin(t / 4) * 50}px)`;
  $("blob3").style.transform = `translate(${Math.sin(t / 5) * 50}px, ${Math.cos(t / 3) * 30}px)`;
  $("bgviolet").style.opacity = Math.max(vis(t, 12.8, 17.6, 0.01, 0.6), prog(t, 66.7, 66.8));

  // violet wipes (out of the phone, into the brand moment and the end card)
  const w1 = prog(t, 12.0, 12.85), w2 = prog(t, 66.0, 66.8);
  const wipe = $("wipe");
  if ((w1 > 0 && w1 < 1) || (w2 > 0 && w2 < 1)) {
    const k = inOutCubic(w1 > 0 && w1 < 1 ? w1 : w2);
    const cx = w1 > 0 && w1 < 1 ? 1446 : 1466, cy = 540;
    wipe.style.opacity = 1;
    wipe.style.clipPath = `circle(${k * 2300}px at ${cx}px ${cy}px)`;
  } else wipe.style.opacity = 0;

  // 1. hook
  $("s1").style.opacity = 1 - prog(t, 6.0, 6.5);
  rise($("h1"), t, 0.3, 99, 36);
  rise($("h2"), t, 2.3, 99, 36);
  rise($("h3"), t, 4.2, 99, 36);

  // 2. pocket
  $("s2").style.opacity = vis(t, 6.6, 12.1, 0.1, 0.5);
  rise($("p1"), t, 7.2, 99, 40);
  rise($("p2"), t, 8.5, 99, 40);

  // 3. brand
  $("s3").style.opacity = vis(t, 12.6, 17.5, 0.05, 0.5);
  {
    const k = prog(t, 12.6, 13.15);
    $("logo").style.transform = `scale(${0.5 + 0.5 * outBack(k)})`;
    $("logo").style.opacity = clamp(k * 3);
    $("mpath").style.strokeDasharray = 100;
    $("mpath").style.strokeDashoffset = 100 * (1 - inOutCubic(prog(t, 13.0, 13.75)));
    const d = outBack(prog(t, 13.7, 14.05));
    $("mdot").style.transformOrigin = "46px 45px";
    $("mdot").style.transform = `scale(${d})`;
    rise($("word"), t, 14.0, 99, 50);
    rise($("tag"), t, 14.6, 99, 30);
  }

  // 4. setup
  $("s4").style.opacity = vis(t, 17.5, 31.0, 0.4, 0.4);
  rise($("k4"), t, 17.7, 99, 20);
  rise($("st1"), t, 18.0, 99, 40);
  rise($("st2"), t, 23.2, 99, 40);
  rise($("st3"), t, 26.6, 99, 40);
  for (const [id, a, b] of [["st1", 18.0, 23.2], ["st2", 23.2, 26.6], ["st3", 26.6, 99]]) {
    const on = t >= a && t < b;
    $(id).style.filter = on || t < a ? "none" : "saturate(0.2) opacity(0.45)";
  }

  // 5. pairing
  $("s5").style.opacity = vis(t, 31.0, 38.8, 0.4, 0.5);
  rise($("k5"), t, 31.2, 99, 20);
  rise($("t5"), t, 31.4, 99, 40);
  {
    const a = prog(t, 33.6, 34.15), out = prog(t, 36.2, 36.6);
    $("alert").style.opacity = Math.min(clamp(a * 3), 1 - out);
    $("alert").style.transform = `scale(${(0.85 + 0.15 * outBack(a)) * (1 - 0.1 * out)})`;
    const press = t > 35.75 && t < 36.0;
    $("allow").style.transform = `scale(${press ? 0.95 : 1})`;
    $("allow").style.filter = press ? "brightness(.85)" : "none";
    const m = inOutCubic(prog(t, 34.6, 35.6));
    const cur = $("cur5");
    cur.style.opacity = vis(t, 34.5, 36.4, 0.2, 0.3);
    cur.style.transform = `translate(${lerp(900, 760, m)}px, ${lerp(980, 812, m)}px) scale(${press ? 0.85 : 1})`;
    pop($("paired"), t, 36.55, 38.8);
  }

  // 6. gestures
  $("s6").style.opacity = vis(t, 38.9, 57.2, 0.5, 0.6);
  if (t > 38.5 && t < 57.5) gestures(t);
  {
    const inn = outCubic(prog(t, 38.9, 39.7)), out = prog(t, 56.6, 57.2);
    const pl = $("pl");
    pl.style.opacity = Math.min(inn, 1 - out);
    pl.style.transformOrigin = "0 0";
    pl.style.transform = `translate(${1290}px, ${560 + (1 - inn) * 80}px) scale(0.62)`;
  }

  // 7. design
  $("s7").style.opacity = vis(t, 57.0, 66.6, 0.4, 0.4);
  rise($("k7"), t, 57.4, 99, 20);
  rise($("t7"), t, 57.6, 99, 50);
  rise($("s7s"), t, 58.4, 99, 30);
  pop($("c71"), t, 61.3, 99);
  pop($("c72"), t, 61.9, 99);
  pop($("c73"), t, 62.5, 99);

  // 8. end
  $("s8").style.opacity = prog(t, 66.4, 66.8);
  pop($("elogo"), t, 66.6, 99, 0.6, 0.5);
  rise($("eword"), t, 67.0, 99, 40);
  rise($("etag"), t, 67.5, 99, 30);
  rise($("echips"), t, 68.1, 99, 30);
  rise($("eurl"), t, 68.6, 99, 30);

  // the portrait phone, travelling between scenes
  {
    const ph = $("ph");
    let x = 1230, y = 86, o = 0, r = 0, s = 1;
    if (t < 12.9) {           // rises out of the pocket
      const k = prog(t, 7.0, 8.0);
      y = lerp(1200, 86, outBack(k)); r = lerp(-8, 0, outCubic(k)); o = k > 0 ? 1 : 0;
    } else if (t >= 17.5 && t < 38.9) {   // setup and pairing
      const k = outCubic(prog(t, 17.6, 18.4));
      x = 1250; y = 86 + (1 - k) * 90; o = Math.min(k, 1 - prog(t, 38.5, 38.9)); s = 1 - 0.08 * prog(t, 38.4, 38.9);
    } else if (t >= 57.0 && t < 66.8) {   // design
      const k = outCubic(prog(t, 57.2, 58.0));
      x = 1250; y = 86 + (1 - k) * 90; o = k;
    }
    ph.style.opacity = o;
    ph.style.transform = `translate(${x}px, ${y}px) rotate(${r}deg) scale(${s})`;
    if (o > 0) {
      if (t >= 31.0 && t < 38.9) setSrc($("phimg"), frame("pair", srcAt(PAIR, t), 420));
      else setSrc($("phimg"), frame("onb", srcAt(ONB, t), 3000));
    }
  }
  return Promise.all(pending);
}

window.DURATION = DURATION;
window.seek = seek;
seek(Number(new URLSearchParams(location.search).get("t") || 0));
