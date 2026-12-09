package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.R
import java.io.ByteArrayOutputStream

object OfflineHtmlExporter {

    private const val FALLBACK_ICON_DATA_URI =
        "data:image/svg+xml;utf8,%3Csvg%20xmlns%3D'http%3A%2F%2Fwww.w3.org%2F2000%2Fsvg'%20viewBox%3D'0%200%2064%2064'%3E%3Crect%20width%3D'64'%20height%3D'64'%20rx%3D'14'%20fill%3D'%23080C18'%2F%3E%3Cpolygon%20points%3D'32%2C10%2052%2C32%2032%2C54%2012%2C32'%20fill%3D'%23ffdf2b'%20stroke%3D'%2300f0ff'%20stroke-width%3D'3'%2F%3E%3C%2Fsvg%3E"

    private fun resolveAppIconDataUri(context: Context?): String {
        if (context != null) {
            try {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                val decoded = BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.gem_match3_icon_1796732960059,
                    opts
                )
                if (decoded != null) {
                    val scaled = Bitmap.createScaledBitmap(decoded, 128, 128, true)
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
                    if (scaled !== decoded) scaled.recycle()
                    decoded.recycle()
                    val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    return "data:image/png;base64,$b64"
                }
            } catch (_: Throwable) {
                // Fall through to compact inline gem SVG icon
            }
        }
        return FALLBACK_ICON_DATA_URI
    }

    fun buildOfflineHtml(context: Context? = null): String {
        val iconUri = resolveAppIconDataUri(context)
        return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
<title>Match3 Shuffle</title>
<meta name="application-name" content="Match3 Shuffle" />
<meta name="apple-mobile-web-app-title" content="Match3 Shuffle" />
<link rel="icon" type="image/png" href="$iconUri" />
<link rel="apple-touch-icon" href="$iconUri" />
<style>
  :root {
    --bg: #090b14;
    --surface: #111629;
    --surface-2: #18203b;
    --well-a: #161d36;
    --well-b: #12172c;
    --border: #283563;
    --cyan: #00f0ff;
    --magenta: #ff2e93;
    --lime: #a3ff12;
    --gold: #ffd166;
    --text: #f4f7ff;
    --muted: #9aa7d1;
  }
  * { box-sizing: border-box; user-select: none; -webkit-tap-highlight-color: transparent; }
  html, body {
    width: 100%;
    height: 100%;
    margin: 0;
    padding: 0;
    overflow: hidden;
    overscroll-behavior: none;
  }
  body {
    height: 100dvh;
    width: 100dvw;
    background: radial-gradient(circle at 50% 20%, #131932 0%, #090b14 70%);
    color: var(--text);
    font-family: system-ui, -apple-system, Segoe UI, Roboto, sans-serif;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: clamp(8px, 2vmin, 20px);
  }
  .shell {
    --board-size: min(calc(100dvw - 24px), calc(100dvh - 156px), 680px);
    width: 100%;
    height: 100%;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: clamp(8px, 1.5vh, 14px);
  }
  .side-panel {
    width: var(--board-size);
    display: flex;
    flex-direction: column;
    gap: clamp(6px, 1.2vh, 10px);
    flex-shrink: 0;
  }
  .topbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }
  .chip {
    font-size: 0.65rem;
    font-weight: 700;
    letter-spacing: 0.08em;
    padding: 6px 10px;
    border-radius: 12px;
    border: 1px solid var(--border);
    background: var(--surface);
    color: var(--cyan);
    display: inline-flex;
    align-items: center;
    justify-content: center;
  }
  .chip.verified { color: var(--lime); }
  .actions { display: flex; gap: 8px; align-items: center; }
  button.icon-btn {
    width: 44px;
    height: 44px;
    padding: 0;
    border-radius: 12px;
    border: 1px solid var(--border);
    background: var(--surface);
    color: var(--text);
    font-weight: 700;
    cursor: pointer;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    transition: transform 0.12s ease, border-color 0.15s ease;
  }
  button.icon-btn:hover { border-color: var(--cyan); }
  button.icon-btn:active { transform: scale(0.96); }
  .hud {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 8px;
  }
  .stat {
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 14px;
    padding: clamp(5px, 1vh, 9px) 6px;
    text-align: center;
  }
  .stat-label {
    display: flex;
    align-items: center;
    justify-content: center;
  }
  .stat-val {
    font-size: clamp(0.9rem, 2.2vmin, 1.15rem);
    font-weight: 800;
    font-variant-numeric: tabular-nums;
    margin-top: 2px;
  }
  .val-cyan { color: var(--cyan); }
  .val-gold { color: var(--gold); }
  .val-magenta { color: var(--magenta); }
  .val-lime { color: var(--lime); }
  .board-wrap {
    position: relative;
    width: var(--board-size);
    height: var(--board-size);
    flex-shrink: 0;
    background: var(--surface);
    border: 1.5px solid var(--border);
    border-radius: 20px;
    padding: 8px;
    box-shadow: 0 0 36px rgba(0, 240, 255, 0.10), inset 0 0 24px rgba(0, 0, 0, 0.55);
    touch-action: none;
  }
  @media (min-aspect-ratio: 6/5) and (min-width: 500px) {
    .shell {
      --side-w: clamp(175px, 23vw, 260px);
      --board-size: min(calc(100dvh - 28px), calc(100dvw - var(--side-w) - 48px), 820px);
      flex-direction: row;
      gap: clamp(14px, 2.4vw, 28px);
    }
    .side-panel {
      width: var(--side-w);
    }
    .hud {
      grid-template-columns: repeat(2, 1fr);
    }
  }
  .grid-bg {
    position: relative;
    width: 100%;
    height: 100%;
    display: grid;
    grid-template-columns: repeat(8, 1fr);
    grid-template-rows: repeat(8, 1fr);
    gap: 3px;
  }
  .cell-well {
    border-radius: 9px;
    background: var(--well-a);
  }
  .cell-well.odd { background: var(--well-b); }
  .tile-layer {
    position: absolute;
    inset: 8px;
    pointer-events: none;
    overflow: hidden;
    border-radius: 12px;
  }
  .tile {
    position: absolute;
    width: calc(100% / 8);
    height: calc(100% / 8);
    padding: 4px;
    will-change: transform, opacity;
    transition: transform 0.22s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.18s ease;
    pointer-events: auto;
    cursor: pointer;
  }
  .tile-inner {
    width: 100%;
    height: 100%;
    border-radius: 11px;
    display: flex;
    align-items: center;
    justify-content: center;
    position: relative;
    transition: transform 0.14s ease, box-shadow 0.14s ease;
  }
  .tile.selected .tile-inner {
    transform: scale(1.12);
    box-shadow: 0 0 0 2.5px var(--cyan), 0 0 18px rgba(0, 240, 255, 0.7);
    background: rgba(0, 240, 255, 0.12);
  }
  .tile.exploding .tile-inner {
    transform: scale(0.15);
    opacity: 0;
  }
  .tile.special-flame .tile-inner {
    box-shadow: 0 0 0 2px #ff7a00, 0 0 14px rgba(255, 122, 0, 0.75);
  }
  .tile.special-starburst .tile-inner {
    box-shadow: 0 0 0 2px var(--cyan), 0 0 14px rgba(0, 240, 255, 0.85);
  }
  .tile.special-hypernova .tile-inner {
    box-shadow: 0 0 0 2px var(--magenta), 0 0 16px rgba(255, 46, 147, 0.9);
    background: radial-gradient(circle, rgba(255,46,147,0.35), rgba(0,240,255,0.18));
  }
  .banner {
    position: absolute;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(9, 11, 20, 0.75);
    border-radius: 20px;
    color: var(--cyan);
    opacity: 0;
    pointer-events: none;
    transition: opacity 0.2s ease;
  }
  .banner.show { opacity: 1; }
  .popup {
    position: absolute;
    font-weight: 900;
    font-size: clamp(0.8rem, 2vmin, 1rem);
    color: var(--gold);
    text-shadow: 0 0 10px rgba(0, 0, 0, 0.95), 0 0 10px rgba(255, 209, 102, 0.7);
    pointer-events: none;
    animation: floatUp 0.75s ease forwards;
  }
  @keyframes floatUp {
    0% { transform: translate(-50%, 0) scale(0.8); opacity: 0; }
    20% { transform: translate(-50%, -10px) scale(1.1); opacity: 1; }
    100% { transform: translate(-50%, -44px) scale(0.95); opacity: 0; }
  }
</style>
</head>
<body>
<div class="shell">
  <div class="side-panel">
    <div class="topbar">
      <div class="actions">
        <span class="chip verified" id="integrityBadge" title="Match3 Shuffle">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor"><path d="M12 2L4 5v6.09c0 5.05 3.41 9.76 8 10.91 4.59-1.15 8-5.86 8-10.91V5l-8-3zm-1.06 13.54L7.4 12l1.41-1.41 2.12 2.12 4.24-4.24 1.41 1.41-5.64 5.66z"/></svg>
        </span>
      </div>
      <div class="actions">
        <button class="icon-btn" id="newGameBtn" aria-label="New Game">
          <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M17.65 6.35A7.958 7.958 0 0012 4c-4.42 0-7.99 3.58-7.99 8s3.57 8 7.99 8c3.73 0 6.84-2.55 7.73-6h-2.08A5.99 5.99 0 0112 18c-3.31 0-6-2.69-6-6s2.69-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z"/></svg>
        </button>
      </div>
    </div>

    <div class="hud">
      <div class="stat"><div class="stat-label" style="color:var(--cyan)"><svg viewBox="0 0 24 24" width="15" height="15" fill="currentColor"><path d="M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z"/></svg></div><div class="stat-val val-cyan" id="scoreVal">0</div></div>
      <div class="stat"><div class="stat-label" style="color:var(--gold)"><svg viewBox="0 0 24 24" width="15" height="15" fill="currentColor"><path d="M19 5h-2V3H7v2H5c-1.1 0-2 .9-2 2v1c0 2.55 1.92 4.63 4.39 4.94.63 1.5 1.98 2.63 3.61 2.96V19H7v2h10v-2h-4v-3.1c1.63-.33 2.98-1.46 3.61-2.96C19.08 12.63 21 10.55 21 8V7c0-1.1-.9-2-2-2z"/></svg></div><div class="stat-val val-gold" id="bestVal">0</div></div>
      <div class="stat"><div class="stat-label" style="color:var(--magenta)"><svg viewBox="0 0 24 24" width="15" height="15" fill="currentColor"><path d="M11 21h-1l1-7H7.5c-.58 0-.57-.32-.38-.66.19-.34.05-.08.07-.12C8.48 10.94 10.42 7.54 13 3h1l-1 7h3.5c.49 0 .56.33.47.51l-.07.15C12.96 17.55 11 21 11 21z"/></svg></div><div class="stat-val val-magenta" id="comboVal">1×</div></div>
      <div class="stat"><div class="stat-label" style="color:var(--lime)"><svg viewBox="0 0 24 24" width="15" height="15" fill="currentColor"><path d="M10.59 9.17L5.41 4 4 5.41l5.17 5.17 1.42-1.41zM14.5 4l2.04 2.04L4 18.59 5.41 20 17.96 7.46 20 9.5V4h-5.5zm.33 9.41l-1.41 1.41 3.13 3.13L14.5 20H20v-5.5l-2.04 2.04-3.13-3.13z"/></svg></div><div class="stat-val val-lime" id="shuffleVal">0</div></div>
    </div>
  </div>

  <div class="board-wrap" id="boardWrap">
    <div class="grid-bg" id="gridBg"></div>
    <div class="tile-layer" id="tileLayer"></div>
    <div class="banner" id="shuffleBanner">
      <svg viewBox="0 0 24 24" width="42" height="42" fill="currentColor"><path d="M10.59 9.17L5.41 4 4 5.41l5.17 5.17 1.42-1.41zM14.5 4l2.04 2.04L4 18.59 5.41 20 17.96 7.46 20 9.5V4h-5.5zm.33 9.41l-1.41 1.41 3.13 3.13L14.5 20H20v-5.5l-2.04 2.04-3.13-3.13z"/></svg>
    </div>
  </div>
</div>

<script>
(() => {
  const N = 8;
  const FRUITS = 7;
  let nextTileId = 1;
  let board = [];
  let selected = null;
  let locked = false;
  let score = 0;
  let best = 0;
  let shuffles = 0;
  let combo = 1;
  let sessionSecret = Math.floor(Math.random() * 1e9) ^ 0x5f3759df;
  let verifiedChain = 0x13579bdf;

  const STORAGE_KEY = 'match3_shuffle_offline_v1';

  function signScore(val) {
    let h = 2166136261 ^ sessionSecret;
    const s = String(val) + '|M3S_OFFLINE';
    for (let i = 0; i < s.length; i++) {
      h ^= s.charCodeAt(i);
      h = Math.imul(h, 16777619);
    }
    return (h >>> 0).toString(16);
  }

  function loadBest() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return 0;
      const parsed = JSON.parse(raw);
      if (parsed && typeof parsed.best === 'number' && parsed.sig === signLocal(parsed.best)) {
        return parsed.best;
      }
      localStorage.removeItem(STORAGE_KEY);
      return 0;
    } catch { return 0; }
  }

  function signLocal(v) {
    let h = 0x811c9dc5;
    const s = 'M3S_LOCAL|' + v;
    for (let i = 0; i < s.length; i++) {
      h ^= s.charCodeAt(i);
      h = Math.imul(h, 16777619);
    }
    return (h >>> 0).toString(16);
  }

  function saveBest(v) {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify({ best: v, sig: signLocal(v) }));
    } catch {}
  }

  function fruitSvg(type, special) {
    const svgs = [
      // 0 Crimson Ruby (Octagon Emerald Cut)
      '<svg viewBox="0 0 64 64" width="86%" height="86%"><defs><linearGradient id="g0" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#ff8aa3"/><stop offset="50%" stop-color="#ff1e4d"/><stop offset="100%" stop-color="#7d001e"/></linearGradient></defs><polygon points="21,8 43,8 56,21 56,43 43,56 21,56 8,43 8,21" fill="url(#g0)" stroke="#ff9db2" stroke-width="2"/><polygon points="25,18 39,18 46,25 46,39 39,46 25,46 18,39 18,25" fill="#ff1e4d" fill-opacity="0.7" stroke="#ffffff" stroke-opacity="0.55" stroke-width="1.5"/><path d="M21 8l4 10M43 8l-4 10M56 21l-10 4M56 43l-10-4M43 56l-4-10M21 56l4-10M8 43l10-4M8 21l10 4" stroke="#ffffff" stroke-opacity="0.35" stroke-width="1.3"/><circle cx="22" cy="22" r="2.8" fill="#ffffff" opacity="0.9"/></svg>',
      // 1 Golden Citrine (Diamond Rhombus Cut)
      '<svg viewBox="0 0 64 64" width="86%" height="86%"><defs><linearGradient id="g1" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#fff59d"/><stop offset="50%" stop-color="#ffdf2b"/><stop offset="100%" stop-color="#9c5d00"/></linearGradient></defs><polygon points="32,6 57,32 32,58 7,32" fill="url(#g1)" stroke="#fff7b0" stroke-width="2"/><polygon points="32,17 46,32 32,47 18,32" fill="#ffdf2b" fill-opacity="0.72" stroke="#ffffff" stroke-opacity="0.6" stroke-width="1.5"/><path d="M32 6v41M32 47v11M7 32h50" stroke="#ffffff" stroke-opacity="0.32" stroke-width="1.3"/><circle cx="25" cy="24" r="2.8" fill="#ffffff" opacity="0.9"/></svg>',
      // 2 Royal Emerald (Hexagon Cut)
      '<svg viewBox="0 0 64 64" width="86%" height="86%"><defs><linearGradient id="g2" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#80ffbf"/><stop offset="50%" stop-color="#00e676"/><stop offset="100%" stop-color="#005226"/></linearGradient></defs><polygon points="32,7 54,19 54,45 32,57 10,45 10,19" fill="url(#g2)" stroke="#9cffce" stroke-width="2"/><polygon points="32,17 45,24 45,40 32,47 19,40 19,24" fill="#00e676" fill-opacity="0.72" stroke="#ffffff" stroke-opacity="0.55" stroke-width="1.5"/><path d="M32 7v10M54 19l-9 5M54 45l-9-5M32 57V47M10 45l9-5M10 19l9 5" stroke="#ffffff" stroke-opacity="0.35" stroke-width="1.3"/><circle cx="24" cy="23" r="2.8" fill="#ffffff" opacity="0.9"/></svg>',
      // 3 Ice Sapphire (Trilliant Cut)
      '<svg viewBox="0 0 64 64" width="86%" height="86%"><defs><linearGradient id="g3" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#8cd3ff"/><stop offset="50%" stop-color="#1a8cff"/><stop offset="100%" stop-color="#002975"/></linearGradient></defs><polygon points="32,8 57,52 7,52" fill="url(#g3)" stroke="#9edbff" stroke-width="2" stroke-linejoin="round"/><polygon points="32,20 45,44 19,44" fill="#1a8cff" fill-opacity="0.75" stroke="#ffffff" stroke-opacity="0.58" stroke-width="1.5" stroke-linejoin="round"/><path d="M32 8v12M57 52l-12-8M7 52l12-8" stroke="#ffffff" stroke-opacity="0.38" stroke-width="1.3"/><circle cx="28" cy="29" r="2.7" fill="#ffffff" opacity="0.9"/></svg>',
      // 4 Violet Amethyst (Pear / Teardrop Cut)
      '<svg viewBox="0 0 64 64" width="86%" height="86%"><defs><linearGradient id="g4" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#e0b3ff"/><stop offset="52%" stop-color="#b44cff"/><stop offset="100%" stop-color="#3e0075"/></linearGradient></defs><path d="M32 7C46 23 54 33 50 45c-4 11-12 13-18 13s-14-2-18-13C10 33 18 23 32 7z" fill="url(#g4)" stroke="#e5c2ff" stroke-width="2"/><path d="M32 18c8 9 13 15 11 23-2 7-6 9-11 9s-9-2-11-9c-2-8 3-14 11-23z" fill="#b44cff" fill-opacity="0.72" stroke="#ffffff" stroke-opacity="0.55" stroke-width="1.4"/><path d="M32 7v11M14 45l7-4M50 45l-7-4" stroke="#ffffff" stroke-opacity="0.35" stroke-width="1.3"/><circle cx="25" cy="31" r="2.7" fill="#ffffff" opacity="0.9"/></svg>',
      // 5 Fire Amber (Round Brilliant Cut)
      '<svg viewBox="0 0 64 64" width="86%" height="86%"><defs><radialGradient id="g5" cx="35%" cy="35%"><stop offset="0%" stop-color="#ffbe73"/><stop offset="55%" stop-color="#ff7300"/><stop offset="100%" stop-color="#8a2700"/></radialGradient></defs><circle cx="32" cy="32" r="24" fill="url(#g5)" stroke="#ffc885" stroke-width="2"/><polygon points="32,19 41,23 45,32 41,41 32,45 23,41 19,32 23,23" fill="#ff7300" fill-opacity="0.65" stroke="#ffffff" stroke-opacity="0.55" stroke-width="1.4"/><path d="M32 8l-9 15M32 8l9 15M56 32l-15-9M56 32l-15 9M32 56l9-15M32 56l-9-15M8 32l15 9M8 32l15-9" stroke="#ffffff" stroke-opacity="0.32" stroke-width="1.2"/><circle cx="23" cy="23" r="3" fill="#ffffff" opacity="0.9"/></svg>',
      // 6 Prism Tourmaline (Pentagon Shield Cut)
      '<svg viewBox="0 0 64 64" width="86%" height="86%"><defs><linearGradient id="g6" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#ff85c8"/><stop offset="52%" stop-color="#ff1493"/><stop offset="100%" stop-color="#700041"/></linearGradient></defs><polygon points="32,7 56,25 47,54 17,54 8,25" fill="url(#g6)" stroke="#ff9cd4" stroke-width="2" stroke-linejoin="round"/><polygon points="32,19 45,29 40,44 24,44 19,29" fill="#ff1493" fill-opacity="0.72" stroke="#ffffff" stroke-opacity="0.55" stroke-width="1.5" stroke-linejoin="round"/><path d="M32 7v12M56 25l-11 4M47 54l-7-10M17 54l7-10M8 25l11 4" stroke="#ffffff" stroke-opacity="0.35" stroke-width="1.3"/><circle cx="25" cy="26" r="2.8" fill="#ffffff" opacity="0.9"/></svg>'
    ];
    if (special === 3) {
      return '<svg viewBox="0 0 64 64" width="88%" height="88%"><defs><radialGradient id="hg"><stop offset="0%" stop-color="#fff"/><stop offset="45%" stop-color="#00f0ff"/><stop offset="100%" stop-color="#ff2e93"/></radialGradient></defs><circle cx="32" cy="32" r="21" fill="url(#hg)" stroke="#fff" stroke-width="2.5"/><circle cx="32" cy="32" r="9" fill="#090b14" stroke="#ffd166" stroke-width="2"/></svg>';
    }
    return svgs[type];
  }

  function neuralAdaptiveFruit(grid, targetR, targetC, validMoves) {
    const counts = new Array(FRUITS).fill(0);
    const pairs = new Array(FRUITS).fill(0);
    for (let r = 0; r < N; r++) {
      for (let c = 0; c < N; c++) {
        const t = grid[r][c];
        if (!t) continue;
        counts[t.fruit]++;
        if (c + 1 < N && grid[r][c + 1] && grid[r][c + 1].fruit === t.fruit) pairs[t.fruit]++;
        if (r + 1 < N && grid[r + 1][c] && grid[r + 1][c].fruit === t.fruit) pairs[t.fruit]++;
      }
    }
    const logits = [];
    for (let i = 0; i < FRUITS; i++) {
      const fCount = counts[i] / 64;
      const fPair = Math.min(1, pairs[i] / 32);
      const h1 = Math.max(0, 0.35 - 2.2 * fCount + 1.6 * fPair - 0.35 * Math.min(1, validMoves / 12));
      const h2 = Math.max(0, 2.5 * fCount - 0.38);
      let l = 0.1 + 1.4 * h1 - 1.6 * h2;
      if (targetR + 1 < N && grid[targetR + 1][targetC] && grid[targetR + 1][targetC].fruit === i) l -= 0.25;
      logits.push(l);
    }
    const maxL = Math.max(...logits);
    const exps = logits.map(v => Math.exp((v - maxL) / 0.85));
    const sum = exps.reduce((a, b) => a + b, 0);
    let r = Math.random() * sum;
    for (let i = 0; i < FRUITS; i++) {
      r -= exps[i];
      if (r <= 0) return i;
    }
    return Math.floor(Math.random() * FRUITS);
  }

  function initGrid() {
    const gridBg = document.getElementById('gridBg');
    gridBg.innerHTML = '';
    for (let r = 0; r < N; r++) {
      for (let c = 0; c < N; c++) {
        const well = document.createElement('div');
        well.className = 'cell-well' + ((r + c) % 2 ? ' odd' : '');
        gridBg.appendChild(well);
      }
    }
  }

  function findMatches(g, anchors = []) {
    const hRuns = [];
    const vRuns = [];
    for (let r = 0; r < N; r++) {
      let c = 0;
      while (c < N) {
        if (g[r][c].special === 3) { c++; continue; }
        let e = c + 1;
        while (e < N && g[r][e].fruit === g[r][c].fruit && g[r][e].special !== 3) e++;
        if (e - c >= 3) hRuns.push({ h: true, cells: Array.from({ length: e - c }, (_, k) => [r, c + k]) });
        c = e;
      }
    }
    for (let c = 0; c < N; c++) {
      let r = 0;
      while (r < N) {
        if (g[r][c].special === 3) { r++; continue; }
        let e = r + 1;
        while (e < N && g[e][c].fruit === g[r][c].fruit && g[e][c].special !== 3) e++;
        if (e - r >= 3) vRuns.push({ h: false, cells: Array.from({ length: e - r }, (_, k) => [r + k, c]) });
        r = e;
      }
    }
    const all = [...hRuns, ...vRuns];
    const used = new Array(all.length).fill(false);
    const groups = [];
    for (let i = 0; i < all.length; i++) {
      if (used[i]) continue;
      used[i] = true;
      const [fr, fc] = all[i].cells[0];
      const fruit = g[fr][fc].fruit;
      const q = [i];
      const set = new Set();
      let hasH = false, hasV = false, maxLen = 0;
      while (q.length) {
        const cur = q.shift();
        if (all[cur].h) hasH = true; else hasV = true;
        if (all[cur].cells.length > maxLen) maxLen = all[cur].cells.length;
        for (const [r, c] of all[cur].cells) set.add(r + ',' + c);
        for (let j = 0; j < all.length; j++) {
          if (!used[j]) {
            const [or, oc] = all[j].cells[0];
            if (g[or][oc].fruit === fruit && all[j].cells.some(([r, c]) => set.has(r + ',' + c))) {
              used[j] = true;
              q.push(j);
            }
          }
        }
      }
      const positions = [...set].map(k => k.split(',').map(Number));
      const special = maxLen >= 5 ? 3 : (hasH && hasV ? 2 : (maxLen === 4 ? 1 : 0));
      let anchor = positions[0];
      for (const [ar, ac] of anchors) {
        if (set.has(ar + ',' + ac)) { anchor = [ar, ac]; break; }
      }
      groups.push({ positions, fruit, special, anchor });
    }
    return groups;
  }

  function findValidMoves(g) {
    const moves = [];
    const dirs = [[0, 1], [1, 0]];
    for (let r = 0; r < N; r++) {
      for (let c = 0; c < N; c++) {
        for (const [dr, dc] of dirs) {
          const nr = r + dr, nc = c + dc;
          if (nr >= N || nc >= N) continue;
          if (g[r][c].special === 3 || g[nr][nc].special === 3) {
            moves.push([[r, c], [nr, nc]]);
            continue;
          }
          if (g[r][c].fruit === g[nr][nc].fruit) continue;
          const tmp = g[r][c]; g[r][c] = g[nr][nc]; g[nr][nc] = tmp;
          const m = findMatches(g);
          g[nr][nc] = g[r][c]; g[r][c] = tmp;
          if (m.length > 0) moves.push([[r, c], [nr, nc]]);
        }
      }
    }
    return moves;
  }

  function createStartBoard() {
    for (let attempt = 0; attempt < 30; attempt++) {
      const g = Array.from({ length: N }, () => Array(N).fill(null));
      for (let r = 0; r < N; r++) {
        for (let c = 0; c < N; c++) {
          const bad = new Set();
          if (c >= 2 && g[r][c - 1].fruit === g[r][c - 2].fruit) bad.add(g[r][c - 1].fruit);
          if (r >= 2 && g[r - 1][c].fruit === g[r - 2][c].fruit) bad.add(g[r - 1][c].fruit);
          const choices = [];
          for (let f = 0; f < FRUITS; f++) if (!bad.has(f)) choices.push(f);
          g[r][c] = { id: nextTileId++, fruit: choices[Math.floor(Math.random() * choices.length)], special: 0 };
        }
      }
      if (findMatches(g).length === 0 && findValidMoves(g).length >= 2) return g;
    }
    return smartShuffle(Array.from({ length: N }, (_, r) => Array.from({ length: N }, (_, c) => ({ id: nextTileId++, fruit: (r * 2 + c) % FRUITS, special: 0 }))));
  }

  function smartShuffle(g) {
    const flat = g.flat();
    for (let attempt = 0; attempt < 25; attempt++) {
      const arr = [...flat].sort(() => Math.random() - 0.5);
      const cand = Array.from({ length: N }, (_, r) => arr.slice(r * N, (r + 1) * N));
      if (findMatches(cand).length === 0 && findValidMoves(cand).length >= 2) return cand;
    }
    return createStartBoard();
  }

  function renderBoard(explodingSet = new Set(), spawnRows = new Map()) {
    const layer = document.getElementById('tileLayer');
    const existing = new Map();
    for (const el of layer.children) {
      if (el.dataset.id) existing.set(Number(el.dataset.id), el);
    }
    const activeIds = new Set();
    for (let r = 0; r < N; r++) {
      for (let c = 0; c < N; c++) {
        const tile = board[r][c];
        activeIds.add(tile.id);
        let el = existing.get(tile.id);
        const sig = tile.fruit + '_' + tile.special;
        if (!el) {
          el = document.createElement('div');
          el.className = 'tile';
          el.dataset.id = tile.id;
          el.dataset.sig = sig;
          el.innerHTML = '<div class="tile-inner">' + fruitSvg(tile.fruit, tile.special) + '</div>';
          const startRow = spawnRows.has(tile.id) ? spawnRows.get(tile.id) : r;
          el.style.transform = 'translate(' + (c * 100) + '%, ' + (startRow * 100) + '%)';
          el.addEventListener('pointerdown', onTilePointerDown);
          layer.appendChild(el);
          if (Math.abs(startRow - r) > 0.01) {
            requestAnimationFrame(() => {
              requestAnimationFrame(() => {
                el.style.transform = 'translate(' + (c * 100) + '%, ' + (r * 100) + '%)';
              });
            });
          }
        } else {
          el.style.transform = 'translate(' + (c * 100) + '%, ' + (r * 100) + '%)';
          if (el.dataset.sig !== sig) {
            el.dataset.sig = sig;
            el.firstChild.innerHTML = fruitSvg(tile.fruit, tile.special);
          }
        }
        el.dataset.r = r;
        el.dataset.c = c;
        el.classList.toggle('selected', selected && selected[0] === r && selected[1] === c);
        el.classList.toggle('exploding', explodingSet.has(r + ',' + c));
        el.classList.toggle('special-flame', tile.special === 1);
        el.classList.toggle('special-starburst', tile.special === 2);
        el.classList.toggle('special-hypernova', tile.special === 3);
      }
    }
    for (const [id, el] of existing) {
      if (!activeIds.has(id)) el.remove();
    }
    document.getElementById('scoreVal').textContent = score.toLocaleString();
    document.getElementById('bestVal').textContent = best.toLocaleString();
    document.getElementById('comboVal').textContent = combo + '×';
    document.getElementById('shuffleVal').textContent = shuffles;
  }

  let dragStart = null;
  function setupBoardPointer() {
    const wrap = document.getElementById('boardWrap');
    wrap.addEventListener('pointerdown', e => {
      if (locked) return;
      e.preventDefault();
      const layer = document.getElementById('tileLayer');
      const rect = layer.getBoundingClientRect();
      const col = Math.max(0, Math.min(N - 1, Math.floor(((e.clientX - rect.left) / rect.width) * N)));
      const row = Math.max(0, Math.min(N - 1, Math.floor(((e.clientY - rect.top) / rect.height) * N)));
      dragStart = { id: e.pointerId, r: row, c: col, x: e.clientX, y: e.clientY, handled: false };
      if (wrap.setPointerCapture) {
        try { wrap.setPointerCapture(e.pointerId); } catch {}
      }
    });
    const trySwipe = e => {
      if (!dragStart || dragStart.id !== e.pointerId || dragStart.handled || locked) return false;
      const dx = e.clientX - dragStart.x;
      const dy = e.clientY - dragStart.y;
      const layer = document.getElementById('tileLayer');
      const thresh = Math.max(8, (layer.getBoundingClientRect().width / N) * 0.18);
      if (Math.hypot(dx, dy) > thresh) {
        dragStart.handled = true;
        const nr = dragStart.r + (Math.abs(dy) > Math.abs(dx) ? (dy > 0 ? 1 : -1) : 0);
        const nc = dragStart.c + (Math.abs(dx) >= Math.abs(dy) ? (dx > 0 ? 1 : -1) : 0);
        if (nr >= 0 && nr < N && nc >= 0 && nc < N) {
          selected = null;
          attemptSwap([dragStart.r, dragStart.c], [nr, nc]);
        }
        return true;
      }
      return false;
    };
    wrap.addEventListener('pointermove', e => {
      if (trySwipe(e)) e.preventDefault();
    });
    const endPointer = e => {
      if (!dragStart || dragStart.id !== e.pointerId) return;
      trySwipe(e);
      const wasHandled = dragStart.handled;
      const r = dragStart.r, c = dragStart.c;
      dragStart = null;
      if (wasHandled || locked) return;
      if (!selected) {
        selected = [r, c];
        renderBoard();
      } else if (selected[0] === r && selected[1] === c) {
        selected = null;
        renderBoard();
      } else if (Math.abs(selected[0] - r) + Math.abs(selected[1] - c) === 1) {
        const from = selected;
        selected = null;
        attemptSwap(from, [r, c]);
      } else {
        selected = [r, c];
        renderBoard();
      }
    };
    wrap.addEventListener('pointerup', endPointer);
    wrap.addEventListener('pointercancel', () => { dragStart = null; });
  }
  function onTilePointerDown() {}

  const sleep = ms => new Promise(res => setTimeout(res, ms));

  function spawnPopup(r, c, pts) {
    const wrap = document.getElementById('boardWrap');
    const pop = document.createElement('div');
    pop.className = 'popup';
    pop.textContent = '+' + pts + (combo > 1 ? ' x' + combo : '');
    pop.style.left = ((c + 0.5) / N * 100) + '%';
    pop.style.top = ((r + 0.3) / N * 100) + '%';
    wrap.appendChild(pop);
    setTimeout(() => pop.remove(), 750);
  }

  async function attemptSwap(a, b) {
    if (locked) return;
    locked = true;
    const tmp = board[a[0]][a[1]];
    board[a[0]][a[1]] = board[b[0]][b[1]];
    board[b[0]][b[1]] = tmp;
    const layer = document.getElementById('tileLayer');
    for (const el of layer.children) {
      if (Number(el.dataset.id) === tmp.id) el.style.zIndex = '3';
      else if (Number(el.dataset.id) === board[a[0]][a[1]].id) el.style.zIndex = '2';
      else el.style.zIndex = '';
    }
    renderBoard();
    await sleep(220);

    const hasHyper = board[a[0]][a[1]].special === 3 || board[b[0]][b[1]].special === 3;
    const groups = findMatches(board, [a, b]);
    if (!hasHyper && groups.length === 0) {
      const rev = board[a[0]][a[1]];
      board[a[0]][a[1]] = board[b[0]][b[1]];
      board[b[0]][b[1]] = rev;
      renderBoard();
      await sleep(220);
      for (const el of layer.children) el.style.zIndex = '';
      locked = false;
      return;
    }
    for (const el of layer.children) el.style.zIndex = '';

    combo = 1;
    let firstAnchors = [a, b];
    while (true) {
      const cleared = new Set();
      const creations = new Map();
      let bonus = 0;

      if (firstAnchors.length === 2) {
        const [p1, p2] = firstAnchors;
        const t1 = board[p1[0]][p1[1]], t2 = board[p2[0]][p2[1]];
        if (t1.special === 3 || t2.special === 3) {
          cleared.add(p1[0] + ',' + p1[1]);
          cleared.add(p2[0] + ',' + p2[1]);
          const target = t1.special === 3 ? t2.fruit : t1.fruit;
          for (let r = 0; r < N; r++) {
            for (let c = 0; c < N; c++) {
              if ((t1.special === 3 && t2.special === 3) || board[r][c].fruit === target) {
                cleared.add(r + ',' + c);
              }
            }
          }
          bonus += 500;
        }
      }

      const stepGroups = findMatches(board, firstAnchors);
      firstAnchors = [];
      if (stepGroups.length === 0 && cleared.size === 0) break;

      for (const g of stepGroups) {
        for (const [r, c] of g.positions) cleared.add(r + ',' + c);
        if (g.special > 0) {
          creations.set(g.anchor[0] + ',' + g.anchor[1], { id: nextTileId++, fruit: g.fruit, special: g.special });
        }
      }

      const queue = [...cleared];
      const visited = new Set();
      while (queue.length) {
        const key = queue.shift();
        if (visited.has(key)) continue;
        visited.add(key);
        const [r, c] = key.split(',').map(Number);
        const sp = board[r][c].special;
        if (sp === 1) {
          bonus += 150;
          for (let dr = -1; dr <= 1; dr++) for (let dc = -1; dc <= 1; dc++) {
            const nr = r + dr, nc = c + dc;
            if (nr >= 0 && nr < N && nc >= 0 && nc < N && !cleared.has(nr + ',' + nc)) {
              cleared.add(nr + ',' + nc); queue.push(nr + ',' + nc);
            }
          }
        } else if (sp === 2) {
          bonus += 250;
          for (let k = 0; k < N; k++) {
            if (!cleared.has(r + ',' + k)) { cleared.add(r + ',' + k); queue.push(r + ',' + k); }
            if (!cleared.has(k + ',' + c)) { cleared.add(k + ',' + c); queue.push(k + ',' + c); }
          }
        }
      }

      const pts = (cleared.size * 50 + creations.size * 120 + bonus) * combo;
      score += pts;
      verifiedChain ^= (pts + combo);
      if (score > best) { best = score; saveBest(best); }

      const finalClear = new Set([...cleared].filter(k => !creations.has(k)));
      const anchorPt = stepGroups.length ? stepGroups[0].anchor : [3, 3];
      spawnPopup(anchorPt[0], anchorPt[1], pts);
      renderBoard(finalClear);
      await sleep(210);

      const spawnRows = new Map();
      for (const [k, tile] of creations) {
        const [r, c] = k.split(',').map(Number);
        spawnRows.set(tile.id, r);
        board[r][c] = tile;
      }
      for (const k of finalClear) {
        const [r, c] = k.split(',').map(Number);
        board[r][c] = null;
      }

      for (let c = 0; c < N; c++) {
        const col = [];
        for (let r = N - 1; r >= 0; r--) if (board[r][c]) col.push(board[r][c]);
        let wr = N - 1;
        for (const t of col) board[wr--][c] = t;
        const emptyCount = wr + 1;
        while (wr >= 0) {
          const id = nextTileId++;
          board[wr][c] = { id, fruit: neuralAdaptiveFruit(board, wr, c, 4), special: 0 };
          spawnRows.set(id, wr - emptyCount);
          wr--;
        }
      }
      renderBoard(new Set(), spawnRows);
      await sleep(230);
      combo++;
    }

    if (findValidMoves(board).length === 0) {
      shuffles++;
      document.getElementById('shuffleBanner').classList.add('show');
      await sleep(450);
      board = smartShuffle(board);
      renderBoard();
      await sleep(300);
      document.getElementById('shuffleBanner').classList.remove('show');
    }
    combo = 1;
    renderBoard();
    locked = false;
  }

  function startNewGame() {
    if (locked) return;
    score = 0;
    combo = 1;
    shuffles = 0;
    selected = null;
    board = createStartBoard();
    renderBoard();
  }

  best = loadBest();
  initGrid();
  setupBoardPointer();
  board = createStartBoard();
  renderBoard();
  document.getElementById('newGameBtn').addEventListener('click', startNewGame);
})();
</script>
</body>
</html>
""".trimIndent()
    }
}
