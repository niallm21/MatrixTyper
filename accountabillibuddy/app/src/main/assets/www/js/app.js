/* ═══════════════════════════════════════════════
   Accountabillibuddy v0.2 — the dopamine update
   Every reward triggers off ONE thing only: a real
   check-in on a real goal. No engagement for its
   own sake; the addiction points at showing up.
   ═══════════════════════════════════════════════ */
'use strict';

const STORE_KEY = 'abb.state.v1';
const LOG_KEY = 'abb.log.v1';
const APP_VERSION = '0.9.0';
const MILESTONES = [3, 7, 14, 30, 60, 100];
const $ = (sel) => document.querySelector(sel);

/* ── flight recorder ───────────────────────────
   A private on-device diary of how the app FEELS
   in use: timings, dwell, hesitation, sessions.
   Nothing leaves the phone until the user builds
   and sends the report themselves. */
const openedAt = Date.now();
let LOG = (() => {
  try { return JSON.parse(localStorage.getItem(LOG_KEY)) || { events: [], notes: [] }; }
  catch { return { events: [], notes: [] }; }
})();
function track(e, props) {
  LOG.events.push(Object.assign({ t: Date.now(), e }, props || {}));
  if (LOG.events.length > 1500) LOG.events.splice(0, LOG.events.length - 1500);
  try { localStorage.setItem(LOG_KEY, JSON.stringify(LOG)); } catch { /* full */ }
}
track('app_open', { v: APP_VERSION });
document.addEventListener('visibilitychange', () => {
  if (document.visibilityState === 'hidden') {
    track('session_end', { dur: Date.now() - openedAt });
  } else {
    track('app_resume');
  }
});

/* ── sticker catalog ───────────────────────────
   Variable-ratio reward: every check-in earns a
   sticker; RARITY is the variable part. Pity rule
   guarantees a rare+ at least every 7 check-ins. */
const RARITY = {
  common:   { label: 'common',   weight: 55, early: 45 },
  uncommon: { label: 'uncommon', weight: 30, early: 32 },
  rare:     { label: 'rare',     weight: 12, early: 18 },
  precious: { label: 'precious', weight: 3,  early: 5  },
};
const STICKERS = [
  // common — everyday scrapbook flora & bits
  ['c1', '🌼', 'little daisy', 'common'], ['c2', '🌿', 'pressed fern', 'common'],
  ['c3', '🍓', 'sweet berry', 'common'], ['c4', '🍋', 'zesty lemon', 'common'],
  ['c5', '🌷', 'spring tulip', 'common'], ['c6', '🐞', 'lucky ladybug', 'common'],
  ['c7', '🍄', 'forest cap', 'common'], ['c8', '🌻', 'sunny\'s twin', 'common'],
  ['c9', '☕', 'morning cup', 'common'], ['c10', '🧵', 'gold thread', 'common'],
  ['c11', '🍂', 'autumn leaf', 'common'], ['c12', '🫐', 'blueberries', 'common'],
  // uncommon — little companions
  ['u1', '🦔', 'brave hedgehog', 'uncommon'], ['u2', '🐝', 'busy bee', 'uncommon'],
  ['u3', '🐢', 'steady turtle', 'uncommon'], ['u4', '🦆', 'pond duck', 'uncommon'],
  ['u5', '🍰', 'victory cake', 'uncommon'], ['u6', '🌈', 'after the rain', 'uncommon'],
  ['u7', '🎈', 'red balloon', 'uncommon'], ['u8', '🧸', 'old friend', 'uncommon'],
  ['u9', '🪴', 'growing thing', 'uncommon'], ['u10', '📚', 'well-read', 'uncommon'],
  // rare — foil-edged
  ['r1', '🌙', 'paper moon', 'rare'], ['r2', '⭐', 'gold star', 'rare'],
  ['r3', '🦋', 'foil butterfly', 'rare'], ['r4', '🕊️', 'peace dove', 'rare'],
  ['r5', '🍯', 'amber honey', 'rare'], ['r6', '🎻', 'tiny violin', 'rare'],
  ['r7', '🗝️', 'brass key', 'rare'],
  // precious — holographic
  ['p1', '👑', 'the crown', 'precious'], ['p2', '🏆', 'the trophy', 'precious'],
  ['p3', '💫', 'shooting star', 'precious'], ['p4', '🔮', 'crystal ball', 'precious'],
  ['p5', '🪞', 'magic mirror', 'precious'],
].map(([id, emoji, name, rarity]) => ({ id, emoji, name, rarity }));
const BY_ID = Object.fromEntries(STICKERS.map((s) => [s.id, s]));

/* named sets give the collection an arc — always a NEXT completable thing */
const SETS = [
  { key: 'garden', name: 'the garden', ids: ['c1', 'c2', 'c3', 'c4', 'c5', 'c6'] },
  { key: 'cozy', name: 'cozy corner', ids: ['c7', 'c8', 'c9', 'c10', 'c11', 'c12'] },
  { key: 'friends', name: 'little companions', ids: ['u1', 'u2', 'u3', 'u4', 'u5', 'u6', 'u7', 'u8', 'u9', 'u10'] },
  { key: 'foil', name: 'gold foil', ids: ['r1', 'r2', 'r3', 'r4', 'r5', 'r6', 'r7'] },
  { key: 'treasure', name: 'treasures', ids: ['p1', 'p2', 'p3', 'p4', 'p5'] },
];
function setProgress(set) {
  return set.ids.filter((id) => (S.stickers[id] || 0) > 0).length;
}
/* a completed set shakes a treasure loose (except treasures themselves) */
function checkSetCompletion() {
  for (const set of SETS) {
    if (setProgress(set) === set.ids.length && !S.celebrated.includes('set-' + set.key)) {
      S.celebrated.push('set-' + set.key); save();
      track('set_complete', { set: set.key });
      if (set.key !== 'treasure') {
        const pool = STICKERS.filter((s) => s.rarity === 'precious');
        const pick = pool[Math.floor(Math.random() * pool.length)];
        S.stickers[pick.id] = (S.stickers[pick.id] || 0) + 1; save();
        setTimeout(() => openReveal(pick,
          `“${set.name}” is complete! a treasure slipped out —`), 700);
      } else {
        confetti();
      }
      return;
    }
  }
}

/* ── quest pool (weekly, deterministic pick) ── */
const QUESTS = [
  { id: 'early3', text: 'stamp before your target time 3×', goal: 3,
    count: (d) => d.filter((x) => x.youEarly).length },
  { id: 'notes2', text: 'leave 2 notes on your pages', goal: 2,
    count: (d) => d.filter((x) => x.youNote).length },
  { id: 'both5', text: 'you + Sunny both stamp, 5 days', goal: 5,
    count: (d) => d.filter((x) => x.you && x.buddy).length },
  { id: 'first3', text: 'beat Sunny to the page 3×', goal: 3,
    count: (d) => d.filter((x) => x.you && x.buddy && x.you < x.buddy).length },
  { id: 'weekend', text: 'stamp Saturday AND Sunday', goal: 2,
    count: (d) => d.filter((x) => x.you && (x._dow === 0 || x._dow === 6)).length },
];

/* ── titles: identity progression ───────────── */
const TITLES = [
  [100, 'legend of the book'], [60, 'unstoppable'], [30, 'keeper of pages'],
  [15, 'the regular'], [7, 'one week strong'], [3, 'getting started'], [1, 'day one'],
];

/* ── state ─────────────────────────────────── */
let S = load();
function load() {
  try { return migrate(JSON.parse(localStorage.getItem(STORE_KEY))); }
  catch { return null; }
}
function migrate(s) {
  if (!s) return null;
  s.stickers = s.stickers || {};           // id -> count
  s.pity = s.pity || 0;                    // check-ins since last rare+
  s.questRewards = s.questRewards || {};   // weekKey -> true
  s.celebrated = s.celebrated || [];
  s.why = s.why || '';                     // the promise note
  if (s.reminder === undefined) s.reminder = true;
  if (s.proofRequired === undefined) s.proofRequired = false;
  if (!s.deviceId) s.deviceId = 'd' + Math.random().toString(36).slice(2, 12);
  s.server = s.server || { url: '', key: '' };
  s.pair = s.pair || null;                 // {id, code, partnerName, lastEventId}
  s.small = s.small || '';                 // the smallest version that still counts
  s.schedule = s.schedule || [0, 1, 2, 3, 4, 5, 6];  // active weekdays (Sun=0)
  s.dayEnd = s.dayEnd || 0;                // "my day ends at" hour (0–4am)
  s.goalNudge = s.goalNudge || '';         // weekKey when a goal suggestion was muted
  return s;
}
/* tell the Android shell to schedule (or clear) the daily notification */
function syncReminder() {
  if (!window.ABBNative) return;
  try {
    if (S.reminder) {
      const [h, m] = S.time.split(':').map(Number);
      window.ABBNative.setReminder(h, m);
    } else {
      window.ABBNative.clearReminder();
    }
  } catch { /* bridge unavailable (browser preview) */ }
}
function save() {
  try { localStorage.setItem(STORE_KEY, JSON.stringify(S)); }
  catch {
    /* quota — shed oldest photos until it fits */
    const keys = Object.keys(S.days).filter((k) => S.days[k].photo).sort();
    while (keys.length) {
      delete S.days[keys.shift()].photo;
      try { localStorage.setItem(STORE_KEY, JSON.stringify(S)); return; } catch { /* next */ }
    }
  }
}
function freshState(name, goal, cat, time) {
  return migrate({
    name, goal, cat, time,
    createdAt: dateKey(new Date()),
    days: {}, sound: true, haptics: true, celebrated: [],
  });
}

/* ── date helpers ──────────────────────────── */
function dateKey(d) {
  return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') +
    '-' + String(d.getDate()).padStart(2, '0');
}
function addDays(d, n) { const x = new Date(d); x.setDate(x.getDate() + n); return x; }
/* the user's "now", shifted so a 1am stamp can still belong to yesterday's page */
function nowEff() { return new Date(Date.now() - ((S && S.dayEnd) || 0) * 3600 * 1000); }
function todayKey() { return dateKey(nowEff()); }
function dayIsScheduled(key) {
  return S.schedule.includes(new Date(key + 'T12:00').getDay());
}
/* every scheduled day from the scrapbook's start through today, in order */
function scheduledKeys() {
  const out = [];
  for (let d = new Date(S.createdAt + 'T12:00'); dateKey(d) <= todayKey(); d = addDays(d, 1)) {
    if (dayIsScheduled(dateKey(d))) out.push(dateKey(d));
  }
  return out;
}
function niceDate(d) {
  return d.toLocaleDateString(undefined, { weekday: 'long', month: 'long', day: 'numeric' });
}
function shortDate(key) {
  const d = new Date(key + 'T12:00');
  return d.toLocaleDateString(undefined, { month: 'short', day: 'numeric' });
}
/* Monday-start key of the week a date belongs to */
function weekKey(d) {
  const x = new Date(d); x.setDate(x.getDate() - ((x.getDay() + 6) % 7));
  return dateKey(x);
}
function weekDays() {
  const start = new Date(weekKey(nowEff()) + 'T12:00'), out = [];
  for (let i = 0; i < 7; i++) {
    const key = dateKey(addDays(start, i));
    if (key > todayKey()) break;
    const day = { ...(S.days[key] || {}) };
    day._dow = addDays(start, i).getDay();
    out.push(day);
  }
  return out;
}

/* ── buddy simulation (Sunny) ──────────────── */
const BUDDY_NOTES = [
  'did mine before breakfast — your turn! ☀️',
  'kept it small today, but kept it. proud of us.',
  'nearly skipped, then pictured our page empty. nope!',
  'done!! the hardest part was starting, as always.',
  'stamped! meet you here tomorrow 🌻',
  'that\'s another one in the book for me. go get yours!',
  'showed up sleepy. still counts. still proud.',
  'our streak made me do it. peer pressure, but wholesome.',
  'done early today — felt amazing. rooting for you!',
  'ticked mine off during lunch. the page looks lonely with one stamp…',
  'rain, zero motivation, did it anyway. your move 😄',
  'if you\'ve done it, stamp it! if not — five tiny minutes, go!',
];
const REACTIONS = ['❤️', '🎉', '⭐', '🥳', '💛'];
function hashStr(s) {
  let h = 2166136261;
  for (let i = 0; i < s.length; i++) { h ^= s.charCodeAt(i); h = Math.imul(h, 16777619); }
  return h >>> 0;
}
function buddyCheckinDate(key) {
  const [hh, mm] = S.time.split(':').map(Number);
  const offset = (hashStr(key + '🌻') % 121) - 25;
  const d = new Date(key + 'T12:00'); d.setHours(hh, mm + offset, 0, 0);
  return d;
}
function buddyNoteFor(key) { return BUDDY_NOTES[hashStr(key) % BUDDY_NOTES.length]; }

/* once a week (deterministic day), Sunny leaves a gift sticker on the page */
function giftFor(key) {
  const d = new Date(key + 'T12:00');
  const giftDow = hashStr(weekKey(d) + 'giftday') % 7;
  if (d.getDay() !== giftDow) return null;
  const pool = STICKERS.filter((s) => s.rarity === 'uncommon' || s.rarity === 'rare');
  return pool[hashStr(key + 'gift') % pool.length].id;
}
function syncBuddy() {
  if (S.pair) return;                       // a real buddy replaces Sunny
  const start = new Date(S.createdAt + 'T12:00');
  for (let d = start; dateKey(d) <= todayKey(); d = addDays(d, 1)) {
    const key = dateKey(d);
    if (!dayIsScheduled(key)) continue;     // Sunny rests when you rest
    const day = (S.days[key] = S.days[key] || {});
    if (!day.buddy && new Date() >= buddyCheckinDate(key)) {
      day.buddy = buddyCheckinDate(key).getTime();
      day.buddyNote = buddyNoteFor(key);
      day.gift = giftFor(key);
      if (key === todayKey() && document.body.dataset.ready) { renderHome(true); chime(); }
    }
    /* Sunny reacts to your stamp a couple of minutes later */
    if (day.you && !day.react && Date.now() >= (day.reactAt || 0)) {
      if (!day.reactAt) {
        day.reactAt = day.you + 60000 + (hashStr(key + 'r') % 120000);
      } else {
        day.react = REACTIONS[hashStr(key + '💛') % REACTIONS.length];
        if (key === todayKey() && document.body.dataset.ready) { renderHome(); chime(); }
      }
    }
  }
  save();
}

/* ── the flame, the stars & the mend ritual ──
   THE FLAME 🔥 — consecutive kept promises on YOUR scheduled days. Only your
   own miss can break it (freezes and mends protect it). Loss aversion attaches
   only where you have agency: a buddy's miss can pause progress, never destroy
   yours.
   TOGETHER STARS ★ — lifetime count of days you BOTH stamped. Never lost,
   never breakable: relationship depth, not pressure.
   A single missed scheduled day (freezes exhausted) can be MENDED: stamp the
   next 3 scheduled days and the tear is stitched — the flame survives. */
function mendedDays() {
  const keys = scheduledKeys();
  const out = {};
  keys.forEach((key, i) => {
    if (key === todayKey()) return;
    if ((S.days[key] || {}).you) return;
    const next3 = keys.slice(i + 1, i + 4);
    if (next3.length === 3 && next3.every((k) => (S.days[k] || {}).you)) out[key] = true;
  });
  return out;
}
function computeStreaks() {
  const keys = scheduledKeys();
  const mended = mendedDays();
  let flame = 0, stars = 0, freezes = 0, earnedRun = 0, totalStamps = 0, maxFlame = 0;
  let smalls7 = 0, fullRun = 0;
  const frozen = {};
  let lastBreak = null;                      // {key, flameBefore} of most recent tear
  const last7 = keys.slice(-7);
  keys.forEach((key) => {
    const day = S.days[key] || {}, isToday = key === todayKey();
    if (day.you) {
      flame++; earnedRun++; totalStamps++;
      if (day.buddy) stars++;
      if (earnedRun % 7 === 0 && freezes < 3) freezes++;
      maxFlame = Math.max(maxFlame, flame);
      if (day.youSmall) { fullRun = 0; if (last7.includes(key)) smalls7++; }
      else fullRun++;
    } else if (isToday) {
      /* today isn't a miss yet */
    } else if (freezes > 0) {
      freezes--; frozen[key] = true; earnedRun = 0; fullRun = 0;
    } else if (mended[key]) {
      earnedRun = 0; fullRun = 0;            // stitched: the flame survives
    } else {
      lastBreak = { key, flameBefore: flame };
      flame = 0; earnedRun = 0; fullRun = 0;
    }
  });
  /* bonus stamps on rest days: count for totals and stars, never required */
  for (const [key, day] of Object.entries(S.days)) {
    if (day.you && !dayIsScheduled(key)) {
      totalStamps++;
      if (day.buddy) stars++;
    }
  }
  /* repair in progress? only the most recent tear, only a 1-day gap,
     only while the 3 mending scheduled days are still being collected */
  let repair = null;
  if (lastBreak && lastBreak.flameBefore >= 2) {
    const idx = keys.indexOf(lastBreak.key);
    const after = keys.slice(idx + 1, idx + 4);
    let done = 0, clean = true;
    for (const k of after) {
      if ((S.days[k] || {}).you) done++;
      else if (k < todayKey()) { clean = false; break; }
    }
    if (clean && done < 3) repair = { done, needed: 3, prev: lastBreak.flameBefore };
  }
  return { flame, stars, freezes, frozen, totalStamps, mended, repair,
    smalls7, fullRun,
    /* legacy aliases so render code reads naturally */
    pair: flame, maxPair: maxFlame };
}
function titleFor(totalStamps) {
  const t = TITLES.find(([n]) => totalStamps >= n);
  return t ? t[1] : '';
}

/* ── sticker drop engine ───────────────────── */
function rollSticker(early, small) {
  let tiers = small
    ? [['common', 70], ['uncommon', 25], ['rare', 4], ['precious', 1]]
    : Object.entries(RARITY).map(([k, v]) => [k, early ? v.early : v.weight]);
  if (S.pity >= 6) tiers = tiers.filter(([k]) => k === 'rare' || k === 'precious');
  const total = tiers.reduce((a, [, w]) => a + w, 0);
  let r = Math.random() * total, tier = tiers[tiers.length - 1][0];
  for (const [k, w] of tiers) { if ((r -= w) < 0) { tier = k; break; } }
  const pool = STICKERS.filter((s) => s.rarity === tier);
  const pick = pool[Math.floor(Math.random() * pool.length)];
  S.pity = (tier === 'rare' || tier === 'precious') ? 0 : S.pity + 1;
  S.stickers[pick.id] = (S.stickers[pick.id] || 0) + 1;
  return pick;
}
function grantSticker(day, early, small) {
  const s = rollSticker(early, small);
  /* stick along the page margins so it never covers the note field or buttons */
  const leftSide = Math.random() < 0.5;
  day.sticker = {
    id: s.id,
    x: leftSide ? 1 + Math.random() * 8 : 76 + Math.random() * 10,
    y: 34 + Math.random() * 46,
    rot: -18 + Math.random() * 36,
  };
  save();
  return s;
}

/* ── real buddy sync (Supabase REST dialect) ──
   Append-only events polled every ~25s. The pair
   code is the beta credential; real auth comes
   with the production backend. */
async function sb(path, opts = {}) {
  const res = await fetch(S.server.url.replace(/\/$/, '') + '/rest/v1/' + path, {
    method: opts.method || 'GET',
    headers: {
      apikey: S.server.key, Authorization: 'Bearer ' + S.server.key,
      'Content-Type': 'application/json', Prefer: 'return=representation',
    },
    body: opts.body ? JSON.stringify(opts.body) : undefined,
  });
  if (!res.ok) throw new Error('server ' + res.status);
  return res.json();
}
function pushEvent(type, payload) {
  if (!S.pair) return;
  sb('events', { method: 'POST', body: {
    pair_id: S.pair.id, device_id: S.deviceId, day: todayKey(), type, payload,
  } }).catch(() => track('sync_push_fail', { type }));
}
async function syncPartner() {
  if (!S.pair) return;
  try {
    if (!S.pair.partnerName) {
      const members = await sb(`members?pair_id=eq.${S.pair.id}`);
      const partner = members.find((m) => m.device_id !== S.deviceId);
      if (partner) { S.pair.partnerName = partner.name; save(); renderHome(); }
    }
    const evs = await sb(
      `events?pair_id=eq.${S.pair.id}&id=gt.${S.pair.lastEventId || 0}&order=id.asc`);
    let changed = false;
    for (const e of evs) {
      S.pair.lastEventId = Math.max(S.pair.lastEventId || 0, e.id);
      if (e.device_id === S.deviceId) continue;
      const day = (S.days[e.day] = S.days[e.day] || {});
      if (e.type === 'checkin') { day.buddy = e.payload.ts; day.buddyNote = e.payload.note || day.buddyNote; }
      if (e.type === 'note') day.buddyNote = e.payload.text;
      if (e.type === 'photo') day.buddyPhoto = e.payload.thumb;
      if (e.type === 'react') {
        const target = (S.days[e.payload.day] = S.days[e.payload.day] || {});
        target.react = e.payload.emoji;
      }
      changed = true;
    }
    if (changed) {
      save();
      if (document.body.dataset.ready) { renderHome(true); chime(); }
    }
  } catch { track('sync_pull_fail'); }
}
async function createPair() {
  const code = Array.from({ length: 6 }, () =>
    'ABCDEFGHJKMNPQRSTUVWXYZ23456789'[Math.floor(Math.random() * 31)]).join('');
  const [pair] = await sb('pairs', { method: 'POST', body: { code } });
  await sb('members', { method: 'POST', body: {
    pair_id: pair.id, device_id: S.deviceId, name: S.name, goal: S.goal } });
  S.pair = { id: pair.id, code, partnerName: null, lastEventId: 0 };
  save(); pushTodayState(); track('pair_created');
  return code;
}
async function joinPair(code) {
  const pairs = await sb(`pairs?code=eq.${code}`);
  if (!pairs.length) throw new Error('no such code');
  await sb('members', { method: 'POST', body: {
    pair_id: pairs[0].id, device_id: S.deviceId, name: S.name, goal: S.goal } });
  S.pair = { id: pairs[0].id, code, partnerName: null, lastEventId: 0 };
  save(); pushTodayState(); track('pair_joined');
  return syncPartner();
}
/* after pairing, share today's page so the buddy isn't looking at blanks */
function pushTodayState() {
  const day = S.days[todayKey()] || {};
  if (day.you) pushEvent('checkin', { ts: day.you, note: day.youNote || '' });
  if (day.youNote) pushEvent('note', { text: day.youNote });
  if (day.photo) pushEvent('photo', { thumb: makeThumb(day.photo) });
}
function makeThumb(dataUrl) { return dataUrl; }  // photos are already 480px jpegs

/* ── audio & haptics ───────────────────────── */
let AC = null;
function ctx() { return (AC = AC || new (window.AudioContext || window.webkitAudioContext)()); }
function thunk() {
  if (!S.sound) return;
  try {
    const c = ctx(), t = c.currentTime;
    const o = c.createOscillator(), g = c.createGain();
    o.type = 'sine'; o.frequency.setValueAtTime(120, t);
    o.frequency.exponentialRampToValueAtTime(45, t + 0.12);
    g.gain.setValueAtTime(0.6, t); g.gain.exponentialRampToValueAtTime(0.001, t + 0.18);
    o.connect(g).connect(c.destination); o.start(t); o.stop(t + 0.2);
    const buf = c.createBuffer(1, c.sampleRate * 0.06, c.sampleRate);
    const ch = buf.getChannelData(0);
    for (let i = 0; i < ch.length; i++) ch[i] = (Math.random() * 2 - 1) * (1 - i / ch.length);
    const n = c.createBufferSource(), ng = c.createGain(), f = c.createBiquadFilter();
    n.buffer = buf; f.type = 'lowpass'; f.frequency.value = 900;
    ng.gain.setValueAtTime(0.25, t); ng.gain.exponentialRampToValueAtTime(0.001, t + 0.06);
    n.connect(f).connect(ng).connect(c.destination); n.start(t);
  } catch { /* audio unavailable */ }
}
function chime() {
  if (!S.sound) return;
  try {
    const c = ctx(), t = c.currentTime;
    [[660, 0], [880, 0.13]].forEach(([hz, dt]) => {
      const o = c.createOscillator(), g = c.createGain();
      o.type = 'triangle'; o.frequency.value = hz;
      g.gain.setValueAtTime(0.0001, t + dt);
      g.gain.exponentialRampToValueAtTime(0.18, t + dt + 0.02);
      g.gain.exponentialRampToValueAtTime(0.001, t + dt + 0.5);
      o.connect(g).connect(c.destination); o.start(t + dt); o.stop(t + dt + 0.55);
    });
  } catch { /* audio unavailable */ }
}
function peelSound() {
  if (!S.sound) return;
  try {
    const c = ctx(), t = c.currentTime;
    const buf = c.createBuffer(1, c.sampleRate * 0.25, c.sampleRate);
    const ch = buf.getChannelData(0);
    for (let i = 0; i < ch.length; i++) ch[i] = (Math.random() * 2 - 1) * (i / ch.length) * 0.6;
    const n = c.createBufferSource(), f = c.createBiquadFilter(), g = c.createGain();
    n.buffer = buf; f.type = 'bandpass'; f.frequency.setValueAtTime(1200, t);
    f.frequency.exponentialRampToValueAtTime(4200, t + 0.22);
    g.gain.value = 0.22;
    n.connect(f).connect(g).connect(c.destination); n.start(t);
  } catch { /* audio unavailable */ }
}
function sparkle(rarity) {
  if (!S.sound) return;
  try {
    const c = ctx(), t = c.currentTime;
    const notes = rarity === 'precious' ? [523, 659, 784, 1047] :
                  rarity === 'rare' ? [523, 659, 784] : [523, 659];
    notes.forEach((hz, i) => {
      const o = c.createOscillator(), g = c.createGain();
      o.type = 'sine'; o.frequency.value = hz;
      const dt = i * 0.09;
      g.gain.setValueAtTime(0.0001, t + dt);
      g.gain.exponentialRampToValueAtTime(0.14, t + dt + 0.02);
      g.gain.exponentialRampToValueAtTime(0.001, t + dt + 0.6);
      o.connect(g).connect(c.destination); o.start(t + dt); o.stop(t + dt + 0.65);
    });
  } catch { /* audio unavailable */ }
}
function buzz(ms) { if (S.haptics && navigator.vibrate) navigator.vibrate(ms); }

/* ── screens & nav ─────────────────────────── */
function show(name) {
  ['onboarding', 'home', 'journal', 'stickers', 'settings'].forEach((s) => {
    $('#screen-' + s).hidden = s !== name;
  });
  $('#tabbar').hidden = name === 'onboarding';
  document.querySelectorAll('.tab').forEach((t) =>
    t.classList.toggle('active', t.dataset.screen === name));
  track('screen', { s: name });
  if (name === 'home') renderHome();
  if (name === 'journal') renderJournal();
  if (name === 'stickers') renderStickerBook();
  if (name === 'settings') renderSettings();
}
document.querySelectorAll('.tab').forEach((t) =>
  t.addEventListener('click', () => { buzz(10); show(t.dataset.screen); }));

/* ── onboarding ────────────────────────────── */
let obStep = 0, obCat = 'other';
function obShow(n) {
  obStep = n;
  document.querySelectorAll('.ob-step').forEach((el) => (el.hidden = +el.dataset.step !== n));
  document.querySelectorAll('.ob-progress i').forEach((el, i) => el.classList.toggle('on', i <= n));
}
$('#ob-cats').addEventListener('click', (e) => {
  const chip = e.target.closest('.chip'); if (!chip) return;
  obCat = chip.dataset.cat;
  document.querySelectorAll('#ob-cats .chip').forEach((c) => c.classList.toggle('on', c === chip));
});
document.querySelectorAll('[data-next]').forEach((b) => b.addEventListener('click', () => {
  if (obStep === 0 && !$('#ob-name').value.trim()) return $('#ob-name').focus();
  if (obStep === 1 && !$('#ob-goal').value.trim()) return $('#ob-goal').focus();
  obShow(obStep + 1);
}));
$('[data-finish]').addEventListener('click', () => {
  S = freshState(
    $('#ob-name').value.trim(), $('#ob-goal').value.trim(),
    obCat, $('#ob-time').value || '07:30');
  S.small = $('#ob-small').value.trim();
  save(); obShow(3);
});
$('[data-start]').addEventListener('click', () => { syncBuddy(); syncReminder(); show('home'); });

/* ── home ──────────────────────────────────── */
function stampHTML(ts, opts = {}) {
  const time = new Date(ts).toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit' });
  const cls = 'stamp' + (opts.buddy ? ' buddy' : '') + (opts.late ? ' late' : '') +
    (opts.early ? ' early' : '') + (opts.small ? ' small' : '') + (opts.animate ? ' animate' : '');
  const word = opts.small ? 'small step' :
    (opts.late ? 'made it' : (opts.early ? 'early bird' : 'showed up'));
  return `<div class="${cls}"><span class="big-check">${opts.small ? '🌱' : '✓'}</span>` +
    `<span class="stamp-word">${word}</span><span class="stamp-time">${time}</span></div>`;
}
function flameTier(pair) {
  return pair >= 30 ? 't4' : pair >= 14 ? 't3' : pair >= 7 ? 't2' : pair >= 3 ? 't2' : pair >= 1 ? 't1' : 't0';
}

function renderHome(animateBuddy = false) {
  const key = todayKey(), day = S.days[key] || {}, st = computeStreaks();

  $('#today-day').textContent =
    nowEff().toLocaleDateString(undefined, { weekday: 'long' }).toLowerCase();
  $('#today-date').textContent =
    nowEff().toLocaleDateString(undefined, { month: 'long', day: 'numeric' }).toLowerCase();
  $('#goal-line').textContent = `${S.name} · ${S.goal}`;
  $('#title-line').textContent = titleFor(st.totalStamps);
  $('#streak-num').textContent = st.flame;
  $('#star-num').textContent = st.stars;
  const badge = $('#streak-badge');
  badge.className = 'streak-badge ' + flameTier(st.flame);
  badge.classList.toggle('zero', st.flame === 0);
  const [hh, mm] = S.time.split(':');
  $('#target-time').textContent = `${+hh}:${mm}`;

  /* rest day? the page relaxes: stamping is a bonus, never a demand */
  const restDay = !dayIsScheduled(key);
  $('#checkin-hint').innerHTML = restDay
    ? 'rest day — a stamp today is a bonus 🌙'
    : `target: <span id="target-time">${+hh}:${mm}</span>`;

  /* small-stamp button: only when a small version exists and no stamp yet */
  const smallBtn = $('#btn-checkin-small');
  smallBtn.hidden = !S.small || !!day.you;
  if (S.small) $('#small-label').textContent = S.small;

  /* crown: who reached the page first today? */
  const youFirst = day.you && day.buddy && day.you < day.buddy;
  const buddyFirst = day.you && day.buddy && day.buddy < day.you;

  /* you */
  const youPhoto = $('#you-photo');
  if (day.you) {
    const stampCls = day.photo ? ' on-photo' : '';
    youPhoto.innerHTML =
      (day.photo ? `<img src="${day.photo}" alt="today's proof">` : '') +
      stampHTML(day.you, { late: day.youLate, early: day.youEarly, small: day.youSmall })
        .replace('class="stamp', 'class="stamp' + stampCls) +
      (youFirst ? '<span class="crown">👑</span>' : '') +
      (day.react ? `<span class="react-doodle">${day.react}</span>` : '');
    $('#checkin-zone').classList.add('done');
    $('#note-field').style.display = '';
    $('#you-note').value = day.youNote || '';
  } else {
    youPhoto.innerHTML = '<div class="empty-hint script">waiting for<br>your stamp…</div>';
    $('#checkin-zone').classList.remove('done');
    $('#note-field').style.display = 'none';
  }
  $('#you-label').textContent = S.name ? S.name.toLowerCase() : 'you';

  /* buddy */
  const buddyName = S.pair ? (S.pair.partnerName || 'your buddy') : 'Sunny 🌻';
  document.querySelector('#slot-buddy .polaroid-label').textContent = buddyName;
  const bp = $('#buddy-photo');
  if (day.buddy) {
    bp.innerHTML =
      (day.buddyPhoto ? `<img src="${day.buddyPhoto}" alt="buddy's proof">` : '') +
      stampHTML(day.buddy, { buddy: true, animate: animateBuddy })
        .replace('class="stamp', 'class="stamp' + (day.buddyPhoto ? ' on-photo' : '')) +
      (buddyFirst ? '<span class="crown">👑</span>' : '');
    $('#buddy-note').hidden = !day.buddyNote;
    $('#buddy-note-text').textContent = (S.pair ? '💬 ' : '🌻 ') + (day.buddyNote || '');
    /* cheer a real buddy by tapping their stamp (once a day) */
    if (S.pair && !day.cheerSent) {
      bp.style.cursor = 'pointer';
      bp.onclick = () => {
        const emoji = REACTIONS[Math.floor(Math.random() * REACTIONS.length)];
        pushEvent('react', { day: todayKey(), emoji });
        day.cheerSent = true; save();
        chime(); buzz(20); track('cheer_sent');
        const h = document.createElement('div');
        h.className = 'cheer-hint script'; h.textContent = `you cheered ${emoji} — they'll see it!`;
        $('#buddy-note').after(h);
        setTimeout(() => h.remove(), 3500);
        bp.onclick = null;
      };
    } else { bp.onclick = null; }
    /* unclaimed gift waits on Sunny's polaroid (practice mode only) */
    if (!S.pair && day.gift && !day.giftClaimed) {
      const g = document.createElement('button');
      g.className = 'gift-tag'; g.textContent = '🎁'; g.id = 'gift-tag';
      g.setAttribute('aria-label', 'open Sunny\'s gift');
      bp.appendChild(g);
      g.addEventListener('click', () => {
        track('gift_open');
        openReveal(BY_ID[day.gift], 'Sunny left this on your page…', 'gift');
        buzz(15);
      });
    }
  } else {
    bp.innerHTML = `<div class="empty-hint script">${S.pair
      ? 'waiting for<br>' + escapeHTML((S.pair.partnerName || 'your buddy').split(' ')[0]) + '…'
      : 'Sunny hasn\'t<br>stamped yet'}</div>`;
    $('#buddy-note').hidden = true;
  }

  /* today's stickers on the page */
  const layer = $('#sticker-layer'); layer.innerHTML = '';
  [day.sticker, day.giftSticker].filter(Boolean).forEach((placed) => {
    const s = BY_ID[placed.id];
    if (!s) return;
    const el = document.createElement('div');
    el.className = 'sticker-frame ' + s.rarity;
    el.style.left = placed.x + '%'; el.style.top = placed.y + '%';
    el.style.transform = `rotate(${placed.rot}deg)`;
    el.textContent = s.emoji;
    layer.appendChild(el);
  });

  /* each day's polaroids sit a little differently — pages feel hand-placed */
  const tilt = hashStr(key + 'tilt');
  $('#today-page').style.setProperty('--tiltA', (-3.4 + (tilt % 5) * 0.7).toFixed(1) + 'deg');
  $('#today-page').style.setProperty('--tiltB', (1.2 + ((tilt >> 3) % 5) * 0.6).toFixed(1) + 'deg');

  /* daily washi tape — palette grows with your best-ever streak */
  const washiColors = ['#D9A0A8', '#A8BFA0', '#92A8C4'];
  if (st.maxPair >= 7) washiColors.push('#C97B5D', '#E8A83C');
  if (st.maxPair >= 30) washiColors.push('#B9A8D0', '#E8938C');
  const washis = document.querySelectorAll('#today-page .washi');
  washis.forEach((w, i) => {
    w.style.background = washiColors[(hashStr(key) + i * 3) % washiColors.length];
  });

  /* the seal moment: both stamped → the day is sealed together (once).
     Deferred while an overlay is up so the moment is never wasted. */
  const overlayOpen = ['#proof-ask', '#camera', '#reveal', '#celebrate']
    .some((sel) => !$(sel).hidden);
  const ceremonyOver = !day.you || Date.now() - day.you > 3500;
  if (day.you && day.buddy && !day.sealed && !overlayOpen && ceremonyOver) {
    day.sealed = true; save();
    const seal = document.createElement('div');
    seal.className = 'day-seal';
    seal.innerHTML = '<span>★</span><em>sealed together</em>';
    $('#today-page').appendChild(seal);
    chime(); buzz([20, 40, 20]);
    track('day_sealed');
    setTimeout(() => seal.remove(), 2800);
  }

  /* evening tension: the flame is on the line — and your own words.
     Real-clock evening; never on a rest day. */
  const tension = !restDay && !day.you && new Date().getHours() >= 18;
  $('#tension-line').hidden = !tension;
  if (tension) {
    const line = st.flame > 0
      ? `today's page is still open… 🔥 ${st.flame} on the line`
      : 'today\'s page is still open…';
    $('#tension-line').innerHTML = escapeHTML(line) +
      (S.why ? `<span class="why-quote">you wrote: “${escapeHTML(S.why)}”</span>` : '');
  }
  badge.classList.toggle('tension', tension && st.flame > 0);

  /* mend ritual progress — with your own why, at motivation's lowest point */
  const oldRepair = $('#repair-line'); if (oldRepair) oldRepair.remove();
  if (st.repair) {
    const r = document.createElement('div');
    r.className = 'repair-line'; r.id = 'repair-line';
    r.innerHTML =
      `<span class="script">🪡 mend the tear: stamp ${st.repair.needed} days in a row ` +
      `and your ${st.repair.prev}-day flame lives on</span>` +
      (S.why ? `<span class="why-quote script">you wrote: “${escapeHTML(S.why)}”</span>` : '') +
      `<div class="repair-bar"><i style="width:${(st.repair.done / st.repair.needed) * 100}%"></i></div>`;
    $('#today-page').after(r);
  }

  /* promise-note prompt (once, after the first few days) */
  $('#why-card').hidden = !!S.why || st.totalStamps < 2;

  /* adaptive goal sizing: the app notices and says the quiet part kindly */
  const adjust = $('#adjust-card');
  const wk = weekKey(nowEff());
  adjust.hidden = true;
  if (S.goalNudge !== wk && $('#why-card').hidden) {
    if (S.small && st.smalls7 >= 3) {
      adjust.hidden = false;
      $('#adjust-lead').textContent = 'the small version seems to be the real goal lately —';
      $('#adjust-do').textContent = `make "${S.small}" the official goal`;
      $('#adjust-do').onclick = () => {
        S.goal = S.small; S.goalNudge = wk; save();
        track('goal_shrunk'); buzz(15); renderHome();
      };
    } else if (st.fullRun >= 14) {
      adjust.hidden = false;
      $('#adjust-lead').textContent = '14 full stamps straight — this goal might be outgrown.';
      $('#adjust-do').textContent = 'grow the goal';
      $('#adjust-do').onclick = () => {
        S.goalNudge = wk; save(); track('goal_grow_open');
        show('settings'); $('#set-goal').focus();
      };
    }
    $('#adjust-skip').onclick = () => {
      S.goalNudge = wk; save(); renderHome();
    };
  }

  renderWeekStrip(st);
  renderSeals(st);
  renderQuests();
  $('#freeze-line').textContent =
    st.freezes > 0
      ? `❄️ ${st.freezes} streak freeze${st.freezes > 1 ? 's' : ''} banked — a missed day won't break you`
      : 'check in 7 days in a row to earn a streak freeze ❄️';
}

function renderWeekStrip(st) {
  const strip = $('#week-strip'); strip.innerHTML = '';
  for (let i = 6; i >= 0; i--) {
    const d = addDays(nowEff(), -i), key = dateKey(d), day = S.days[key] || {};
    const el = document.createElement('div');
    el.className = 'day-dot';
    let mark = '';
    if (day.you && day.buddy) { el.classList.add('both'); mark = '★'; }
    else if (st.frozen[key]) { el.classList.add('froze'); mark = '❄'; }
    else if (st.mended[key]) { el.classList.add('mend'); mark = '🪡'; }
    else if (day.you || day.buddy) { el.classList.add('half'); mark = day.youSmall ? '🌱' : '✓'; }
    else if (!dayIsScheduled(key)) { el.classList.add('rest'); mark = '·'; }
    else if (key >= S.createdAt && key < todayKey()) { el.classList.add('miss'); }
    if (i === 0) el.classList.add('today');
    el.innerHTML = `<div class="dot">${mark}</div>` +
      d.toLocaleDateString(undefined, { weekday: 'narrow' });
    strip.appendChild(el);
  }
}

function renderSeals(st) {
  const row = $('#seal-row'); row.innerHTML = '';
  MILESTONES.filter((m) => st.pair >= m).forEach((m) => {
    const s = document.createElement('div');
    s.className = 'wax-seal'; s.textContent = m; s.title = `${m}-day pair streak`;
    row.appendChild(s);
  });
}

/* ── quests ────────────────────────────────── */
/* targets scale to the user's schedule — a 3-day/week goal gets 3-day quests */
function questGoal(q) {
  const sc = S.schedule.length;
  if (q.id === 'both5') return Math.min(5, sc);
  if (q.id === 'early3' || q.id === 'first3') return Math.min(3, sc);
  if (q.id === 'weekend') {
    return [0, 6].filter((d) => S.schedule.includes(d)).length || 2;
  }
  return q.goal;
}
function questFeasible(q) {
  if (q.id === 'weekend') return S.schedule.includes(0) || S.schedule.includes(6);
  return true;
}
function activeQuests() {
  const pool = QUESTS.filter(questFeasible);
  const wk = weekKey(nowEff()), h = hashStr(wk);
  const picks = [];
  for (let i = 0; picks.length < Math.min(3, pool.length); i++) {
    const q = pool[(h + i * 7) % pool.length];
    if (!picks.includes(q)) picks.push(q);
  }
  return picks;
}
function buddyFirstName() {
  return S.pair ? escapeHTML((S.pair.partnerName || 'your buddy').split(' ')[0]) : 'Sunny';
}
function renderQuests() {
  const days = weekDays(), wk = weekKey(nowEff());
  const list = $('#quest-list'); list.innerHTML = '';
  const bn = buddyFirstName();
  let allDone = true;
  activeQuests().forEach((q) => {
    const goal = questGoal(q);
    const n = Math.min(q.count(days), goal), done = n >= goal;
    allDone = allDone && done;
    const el = document.createElement('div');
    el.className = 'quest' + (done ? ' done' : '');
    el.innerHTML =
      `<div class="quest-row"><span>${q.text.replace('Sunny', bn).replace(/\d+×|5 days/,
        (m) => m.replace(/\d+/, goal))}</span>` +
      `<span class="${done ? 'q-done' : ''}">${done ? '✓ done' : n + '/' + goal}</span></div>` +
      `<div class="qbar"><i style="width:${(n / goal) * 100}%"></i></div>`;
    list.appendChild(el);
  });

  /* race tally: who got to the page first this week */
  const youWins = days.filter((d) => d.you && d.buddy && d.you < d.buddy).length;
  const buddyWins = days.filter((d) => d.you && d.buddy && d.buddy < d.you).length;
  $('#race-tally').textContent = `first to the page — you ${youWins} · ${bn} ${buddyWins}`;

  /* golden week reward: all three quests → precious sticker */
  if (allDone && !S.questRewards[wk]) {
    S.questRewards[wk] = true; save();
    track('golden_week');
    const pool = STICKERS.filter((s) => s.rarity === 'precious');
    const pick = pool[Math.floor(Math.random() * pool.length)];
    S.stickers[pick.id] = (S.stickers[pick.id] || 0) + 1; save();
    setTimeout(() => openReveal(pick, 'golden week! all three quests done —'), 600);
  }
  if (S.questRewards[wk]) {
    const g = document.createElement('div');
    g.className = 'golden-week script'; g.textContent = '✨ golden week — all quests complete ✨';
    list.appendChild(g);
  }
}

/* ── check-in (full or small) ──────────────── */
function doCheckin(small) {
  const key = todayKey();
  const day = (S.days[key] = S.days[key] || {});
  if (day.you) return;
  const now = new Date();
  const [hh, mm] = S.time.split(':').map(Number);
  const target = new Date(); target.setHours(hh, mm, 0, 0);
  day.you = now.getTime();
  day.youSmall = !!small;
  day.youEarly = !small && now <= target;   // shaping rewards the full version
  day.youLate = now - target > 4 * 3600 * 1000;
  const sticker = grantSticker(day, day.youEarly, small);
  save();
  track('checkin', {
    sinceOpen: now.getTime() - openedAt,
    vsTargetMin: Math.round((now - target) / 60000),
    early: !!day.youEarly, late: !!day.youLate, small: !!small,
    rarity: sticker.rarity,
  });
  pushEvent('checkin', { ts: day.you, note: '', small: !!small });
  /* the reminder must never fire for a day that's already stamped */
  try { if (window.ABBNative) window.ABBNative.markDoneToday(dateKey(new Date())); }
  catch { /* browser preview */ }
  thunk(); buzz(35);
  renderHome();
  const stamp = $('#you-photo .stamp');
  if (stamp) { stamp.classList.add('animate'); dustPuff($('#you-photo')); }
  /* proof first, then the anticipation gap and the reveal */
  setTimeout(() => proofFlow(sticker), 700);
}
$('#btn-checkin').addEventListener('click', () => doCheckin(false));
$('#btn-checkin-small').addEventListener('click', () => doCheckin(true));

/* ── live photo proof ──────────────────────────
   Camera only, live only: there is deliberately no
   gallery path, so yesterday's photo can't become
   today's proof. The watermark is burned in at
   capture. The real verifier is the buddy who sees
   it every day. */
let camStream = null, afterProof = null;
function proofFlow(sticker) {
  afterProof = () => setTimeout(() =>
    openReveal(sticker, 'a sticker fell out of today\'s page…'), 400);
  if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
    afterProof(); afterProof = null; return;   // no camera (browser preview)
  }
  if (S.proofRequired) { startCamera(); return; }
  $('#proof-ask').hidden = false;
}
$('#proof-yes').addEventListener('click', () => {
  $('#proof-ask').hidden = true; startCamera();
});
$('#proof-skip').addEventListener('click', () => {
  $('#proof-ask').hidden = true;
  track('proof_skipped');
  if (afterProof) { afterProof(); afterProof = null; }
});
function startCamera() {
  navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' }, audio: false })
    .then((stream) => {
      camStream = stream;
      $('#cam-video').srcObject = stream;
      $('#camera').hidden = false;
      track('camera_open');
    })
    .catch(() => {
      track('camera_denied');
      if (afterProof) { afterProof(); afterProof = null; }
    });
}
function stopCamera() {
  if (camStream) { camStream.getTracks().forEach((t) => t.stop()); camStream = null; }
  $('#camera').hidden = true;
}
$('#cam-cancel').addEventListener('click', () => {
  stopCamera(); track('proof_cancelled');
  if (afterProof) { afterProof(); afterProof = null; }
});
$('#cam-shutter').addEventListener('click', () => {
  const video = $('#cam-video');
  if (!video.videoWidth) return;
  const W = 480, H = Math.round(480 * video.videoHeight / video.videoWidth);
  const c = $('#cam-canvas'); c.width = W; c.height = H;
  const g = c.getContext('2d');
  g.drawImage(video, 0, 0, W, H);
  /* burn the watermark in at capture — date · time · goal · LIVE */
  const bar = 30;
  g.fillStyle = 'rgba(24,20,16,.55)'; g.fillRect(0, H - bar, W, bar);
  g.fillStyle = '#FFF6E0'; g.font = '600 13px sans-serif';
  const now = new Date();
  g.fillText(
    now.toLocaleDateString(undefined, { month: 'short', day: 'numeric' }) + ' · ' +
    now.toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit' }) + ' · ' +
    S.goal.slice(0, 30) + ' · ● LIVE', 8, H - 10);
  const day = (S.days[todayKey()] = S.days[todayKey()] || {});
  day.photo = c.toDataURL('image/jpeg', 0.62);
  day.photoAt = now.getTime();
  prunePhotos(); save();
  stopCamera();
  thunk(); buzz(25);
  track('proof_taken');
  pushEvent('photo', { thumb: day.photo });
  renderHome();
  if (afterProof) { afterProof(); afterProof = null; }
});
/* photos are the heavy part of storage — keep the freshest 30 */
function prunePhotos() {
  const keys = Object.keys(S.days).filter((k) => S.days[k].photo).sort();
  while (keys.length > 30) delete S.days[keys.shift()].photo;
}

$('#you-note').addEventListener('change', () => {
  const day = (S.days[todayKey()] = S.days[todayKey()] || {});
  day.youNote = $('#you-note').value.slice(0, 120); save();
  pushEvent('note', { text: day.youNote });
  renderQuests();
});

function dustPuff(container) {
  for (let i = 0; i < 8; i++) {
    const p = document.createElement('span');
    p.className = 'dust';
    const a = (i / 8) * Math.PI * 2;
    p.style.left = '50%'; p.style.top = '50%';
    p.style.setProperty('--dx', Math.cos(a) * (30 + Math.random() * 20) + 'px');
    p.style.setProperty('--dy', Math.sin(a) * (30 + Math.random() * 20) + 'px');
    container.appendChild(p);
    setTimeout(() => p.remove(), 600);
  }
}

/* ── sticker reveal flow ───────────────────── */
let pendingSticker = null, pendingKind = null, revealShownAt = 0, peeledAt = 0;
function openReveal(sticker, lead, kind) {
  pendingSticker = sticker; pendingKind = kind || 'drop';
  revealShownAt = Date.now();
  $('#reveal-lead').textContent = lead;
  $('#mystery').hidden = false;
  $('#reveal-result').hidden = true;
  $('#reveal').hidden = false;
}
$('#mystery').addEventListener('click', () => {
  const s = pendingSticker; if (!s) return;
  peeledAt = Date.now();
  track('peel', { dwell: peeledAt - revealShownAt, kind: pendingKind, rarity: s.rarity });
  peelSound(); buzz(20);
  $('#mystery').hidden = true;
  const frame = $('#reveal-sticker');
  frame.className = 'sticker-frame big ' + s.rarity;
  frame.textContent = s.emoji;
  $('#reveal-name').textContent = s.name;
  const tag = $('#reveal-rarity');
  tag.className = 'rarity-tag ' + s.rarity;
  tag.textContent = RARITY[s.rarity].label + (s.rarity === 'precious' ? ' ✦' : '');
  $('#reveal-result').hidden = false;
  sparkle(s.rarity);
  if (s.rarity === 'precious') confetti();
});
$('#reveal-stick').addEventListener('click', () => {
  if (pendingKind === 'gift' && pendingSticker) {
    const day = (S.days[todayKey()] = S.days[todayKey()] || {});
    day.giftClaimed = true;
    S.stickers[pendingSticker.id] = (S.stickers[pendingSticker.id] || 0) + 1;
    const leftSide = Math.random() < 0.5;
    day.giftSticker = {
      id: pendingSticker.id,
      x: leftSide ? 1 + Math.random() * 8 : 76 + Math.random() * 10,
      y: 34 + Math.random() * 46,
      rot: -18 + Math.random() * 36,
    };
    save();
  }
  track('stick', { admire: Date.now() - peeledAt, kind: pendingKind });
  $('#reveal').hidden = true; pendingSticker = null; pendingKind = null;
  buzz(15); renderHome(); maybeCelebrate(); checkSetCompletion();
});

/* ── milestones & mend celebrations ────────── */
const STAR_MILESTONES = [10, 25, 50, 100];
function maybeCelebrate() {
  const st = computeStreaks();
  /* a tear was just stitched shut (3rd mending scheduled day is today) */
  const sk = scheduledKeys();
  const justMended = Object.keys(st.mended)
    .find((k) => sk[sk.indexOf(k) + 3] === todayKey() &&
                 !S.celebrated.includes('mend-' + k));
  if (justMended) {
    S.celebrated.push('mend-' + justMended); save();
    track('celebrate', { kind: 'mend' });
    $('#celebrate-seal').textContent = '🪡';
    $('#celebrate-title').textContent = 'the tear is mended!';
    $('#celebrate-text').textContent =
      `Three days in a row — the missed page is stitched shut and your ${st.flame}-day ` +
      'flame lives on. Broken-and-repaired is a better story than never-broken.';
    $('#celebrate').hidden = false;
    chime(); buzz([30, 60, 30]); confetti();
    return;
  }
  /* flame milestones: YOUR consistency */
  const hit = MILESTONES.filter((m) => st.flame >= m && !S.celebrated.includes(m)).pop();
  if (hit) {
    S.celebrated.push(hit); save();
    track('celebrate', { kind: 'milestone', n: hit });
    $('#celebrate-seal').textContent = hit;
    $('#celebrate-title').textContent = { 3: 'three days!', 7: 'a whole week!', 14: 'two weeks!',
      30: 'a month!!', 60: 'sixty days!', 100: 'one hundred!' }[hit] || hit + ' days!';
    $('#celebrate-text').textContent =
      `${hit} kept promises in a row. Your flame, your doing — nobody can take it back.` +
      (hit === 7 || hit === 30 ? ' New washi tape unlocked for your pages!' : '');
    $('#celebrate').hidden = false;
    chime(); buzz([30, 60, 30]); confetti();
    return;
  }
  /* star milestones: days you BOTH showed — never lost, only grown */
  const starHit = STAR_MILESTONES.filter((m) =>
    st.stars >= m && !S.celebrated.includes('stars-' + m)).pop();
  if (starHit) {
    S.celebrated.push('stars-' + starHit); save();
    track('celebrate', { kind: 'stars', n: starHit });
    $('#celebrate-seal').textContent = '★';
    $('#celebrate-title').textContent = `${starHit} days together!`;
    $('#celebrate-text').textContent =
      `${starHit} pages where you both showed up. Stars can't break and can't burn out — ` +
      'they only accumulate.';
    $('#celebrate').hidden = false;
    chime(); buzz([30, 60, 30]); confetti();
  }
}
$('#celebrate-close').addEventListener('click', () => {
  $('#celebrate').hidden = true;
  renderHome();                              // deferred seal moment fires here
  setTimeout(maybeCelebrate, 350);           // queued milestones each get their turn
});
function confetti() {
  const colors = ['#DBA6AD', '#A9BFA1', '#93A9C5', '#E8A83C', '#C15F3C', '#B9A8D0'];
  for (let i = 0; i < 42; i++) {
    const c = document.createElement('div');
    c.className = 'confetti' + (i % 3 === 0 ? ' round' : '');
    c.style.left = Math.random() * 100 + 'vw';
    c.style.background = colors[i % colors.length];
    c.style.animationDuration = 2.2 + Math.random() * 1.8 + 's';
    c.style.animationDelay = Math.random() * 0.6 + 's';
    document.body.appendChild(c);
    setTimeout(() => c.remove(), 5000);
  }
}

/* ── sticker book (grouped into sets) ──────── */
function renderStickerBook() {
  const owned = Object.keys(S.stickers).filter((id) => S.stickers[id] > 0);
  $('#collect-progress').textContent =
    `${owned.length} of ${STICKERS.length} collected — every check-in earns one`;
  const grid = $('#sticker-grid'); grid.innerHTML = '';
  SETS.forEach((set) => {
    const got = setProgress(set), full = got === set.ids.length;
    const head = document.createElement('div');
    head.className = 'set-head' + (full ? ' full' : '');
    head.innerHTML = `<span class="script set-name">${set.name}</span>` +
      `<span class="set-count">${full ? '✦ complete' : got + ' / ' + set.ids.length}</span>`;
    grid.appendChild(head);
    set.ids.forEach((id) => {
      const s = BY_ID[id], n = S.stickers[id] || 0;
      const cell = document.createElement('div');
      cell.className = 'cell' + (n ? '' : ' locked');
      cell.innerHTML =
        `<div class="sticker-frame ${n ? s.rarity : ''}" style="position:relative">` +
        `${n ? s.emoji : '?'}` +
        `${n > 1 ? `<span class="count">×${n}</span>` : ''}</div>` +
        `<div class="cell-name">${n ? s.name : '· · ·'}</div>`;
      grid.appendChild(cell);
    });
  });
}

/* ── journal ───────────────────────────────── */
function renderJournal() {
  const list = $('#journal-list'); list.innerHTML = '';
  const st = computeStreaks();
  const keys = [];
  for (let d = new Date(S.createdAt + 'T12:00'); dateKey(d) <= todayKey(); d = addDays(d, 1))
    keys.push(dateKey(d));
  keys.reverse();
  if (keys.length <= 1 && !(S.days[keys[0]] || {}).you) {
    list.innerHTML = '<p class="journal-empty">Your story starts with today\'s first stamp.</p>';
    return;
  }
  let curMonth = null;
  keys.forEach((key) => {
    const month = key.slice(0, 7);
    if (month !== curMonth) {
      curMonth = month;
      const mdays = keys.filter((k) => k.startsWith(month)).map((k) => S.days[k] || {});
      const stamps = mdays.filter((d) => d.you).length;
      const both = mdays.filter((d) => d.you && d.buddy).length;
      const skn = mdays.filter((d) => d.sticker || d.giftSticker).length;
      const mc = document.createElement('div');
      mc.className = 'month-card';
      mc.innerHTML =
        `<div class="washi washi-rose"></div>` +
        `<div class="month-name script">${new Date(key + 'T12:00')
          .toLocaleDateString(undefined, { month: 'long', year: 'numeric' }).toLowerCase()}</div>` +
        `<div class="month-stats">` +
        `<span class="mstat">🖋️ ${stamps} stamps</span>` +
        `<span class="mstat">★ ${both} together</span>` +
        `<span class="mstat">🌼 ${skn} stickers</span>` +
        `</div>`;
      list.appendChild(mc);
    }
    const day = S.days[key] || {};
    const sk = (day.sticker && BY_ID[day.sticker.id]) ||
               (day.giftSticker && BY_ID[day.giftSticker.id]);
    const el = document.createElement('div');
    el.className = 'journal-day' + (!dayIsScheduled(key) && !day.you ? ' rest' : '');
    const youCls = day.you ? 'on' : (st.frozen[key] ? 'froze' : '');
    const youMark = day.you ? (day.youSmall ? '🌱' : '✓') :
      (st.frozen[key] ? '❄' : (st.mended[key] ? '🪡' : (!dayIsScheduled(key) ? '–' : '·')));
    el.innerHTML =
      `<div class="jd-date script">${shortDate(key)}</div>` +
      `<div class="mini-stamps">` +
      `<div class="mini ${youCls}">${youMark}</div>` +
      `<div class="mini buddy ${day.buddy ? 'on' : ''}">${day.buddy ? '✓' : '·'}</div>` +
      `${sk ? `<div class="mini" title="${sk.name}">${sk.emoji}</div>` : ''}` +
      `${day.photo ? `<div class="mini photo" style="background-image:url(${day.photo})"></div>` : ''}` +
      `</div>` +
      `<div class="jd-note">${day.youNote ? '“' + escapeHTML(day.youNote) + '”' : ''}</div>`;
    list.appendChild(el);
  });
}
function escapeHTML(s) {
  return s.replace(/[&<>"']/g, (c) =>
    ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

/* ── settings ──────────────────────────────── */
function renderSettings() {
  $('#set-name').value = S.name; $('#set-goal').value = S.goal;
  $('#set-small').value = S.small;
  $('#set-time').value = S.time; $('#set-why').value = S.why;
  $('#set-dayend').value = String(S.dayEnd);
  document.querySelectorAll('#set-schedule .sched-chip').forEach((c) =>
    c.classList.toggle('on', S.schedule.includes(+c.dataset.dow)));
  $('#set-reminder').checked = S.reminder;
  $('#set-proof').checked = S.proofRequired;
  $('#set-sound').checked = S.sound; $('#set-haptics').checked = S.haptics;
  $('#fb-count').textContent =
    `${LOG.events.length} moments captured · ${LOG.notes.length} notes jotted`;
  $('#srv-url').value = S.server.url; $('#srv-key').value = S.server.key;
  $('#pair-setup').hidden = !!S.pair;
  $('#pair-active').hidden = !S.pair;
  if (S.pair) {
    $('#pair-code-show').textContent = S.pair.code;
    $('#pair-status').textContent = S.pair.partnerName
      ? `paired with ${S.pair.partnerName} — everything on this page is real now`
      : 'pair created — share the code below with your buddy';
  } else {
    $('#pair-status').textContent =
      'practice mode — Sunny is filling in until a real buddy joins';
  }
}
function saveServerInputs() {
  S.server.url = $('#srv-url').value.trim();
  S.server.key = $('#srv-key').value.trim();
  save();
  if (!S.server.url || !S.server.key) {
    alert('Server URL and key first — ask the maker for yours.');
    return false;
  }
  return true;
}
$('#pair-create').addEventListener('click', async () => {
  if (!saveServerInputs()) return;
  try {
    await createPair();
    renderSettings(); buzz(20);
  } catch { alert('Could not reach the server — check the URL and key.'); }
});
$('#pair-join').addEventListener('click', async () => {
  if (!saveServerInputs()) return;
  const code = $('#pair-code-in').value.trim().toUpperCase();
  if (code.length !== 6) return $('#pair-code-in').focus();
  try {
    await joinPair(code);
    renderSettings(); renderHome(); buzz(20);
  } catch { alert('That code didn\'t match a pair — double-check it.'); }
});
$('#pair-leave').addEventListener('click', () => {
  if (confirm('Disconnect from your buddy? Your scrapbook stays; theirs does too.')) {
    S.pair = null; save(); track('pair_left');
    renderSettings(); renderHome();
  }
});
$('#set-schedule').addEventListener('click', (e) => {
  const chip = e.target.closest('.sched-chip'); if (!chip) return;
  const dow = +chip.dataset.dow;
  const next = S.schedule.includes(dow)
    ? S.schedule.filter((d) => d !== dow) : [...S.schedule, dow].sort();
  if (!next.length) return;                 // at least one active day
  S.schedule = next; save(); renderSettings();
});
$('#btn-save-settings').addEventListener('click', () => {
  S.name = $('#set-name').value.trim() || S.name;
  S.goal = $('#set-goal').value.trim() || S.goal;
  S.small = $('#set-small').value.trim();
  S.time = $('#set-time').value || S.time;
  S.why = $('#set-why').value.trim();
  S.dayEnd = +$('#set-dayend').value || 0;
  S.reminder = $('#set-reminder').checked;
  S.proofRequired = $('#set-proof').checked;
  S.sound = $('#set-sound').checked; S.haptics = $('#set-haptics').checked;
  save(); syncReminder(); buzz(15); show('home');
});
$('#why-save').addEventListener('click', () => {
  const v = $('#why-input').value.trim();
  if (!v) return $('#why-input').focus();
  S.why = v; save(); buzz(15); renderHome();
});
$('#btn-reset').addEventListener('click', () => {
  if (confirm('Start over? Your whole scrapbook will be erased.')) {
    localStorage.removeItem(STORE_KEY); location.reload();
  }
});

/* ── feedback & report ─────────────────────── */
function fmtT(t) {
  const d = new Date(t);
  return String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0') +
    ' ' + String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
}
function sec(ms) { return (ms / 1000).toFixed(1) + 's'; }
function avg(a) { return a.length ? a.reduce((x, y) => x + y, 0) / a.length : 0; }

function buildReport() {
  const st = computeStreaks();
  const ev = LOG.events;
  const by = (name) => ev.filter((e) => e.e === name);
  const sessions = by('session_end').map((e) => e.dur);
  const checkins = by('checkin');
  const peels = by('peel');
  const screens = {};
  by('screen').forEach((e) => (screens[e.s] = (screens[e.s] || 0) + 1));
  const daysActive = new Set(ev.map((e) => new Date(e.t).toDateString())).size;
  const mendCount = Object.keys(st.mended).length;
  const distinct = Object.keys(S.stickers).filter((k) => S.stickers[k] > 0).length;

  const lines = [];
  lines.push('══ ACCOUNTABILLIBUDDY FEEDBACK REPORT ══');
  lines.push(`version ${APP_VERSION} · generated ${fmtT(Date.now())}`);
  lines.push(`viewport ${innerWidth}x${innerHeight} · ${navigator.userAgent.slice(0, 80)}`);
  lines.push('');
  lines.push('── scrapbook state ──');
  lines.push(`goal: "${S.goal}" (${S.cat}) · target ${S.time} · reminder ${S.reminder ? 'on' : 'off'}`);
  lines.push(`since ${S.createdAt} · stamps ${st.totalStamps} · flame ${st.flame} (best ${st.maxPair})` +
    ` · stars ${st.stars} · schedule ${S.schedule.length}d/wk · small "${S.small || '-'}"`);
  lines.push(`freezes ${st.freezes} · mends ${mendCount} · stickers ${distinct}/${STICKERS.length} distinct` +
    ` · golden weeks ${Object.keys(S.questRewards).length}`);
  lines.push(`why note: ${S.why ? '"' + S.why + '"' : '(not set)'}`);
  lines.push('');
  lines.push('── behavior ──');
  lines.push(`days with app opened: ${daysActive} · sessions logged: ${sessions.length}` +
    ` · avg session ${sec(avg(sessions))}`);
  if (checkins.length) {
    lines.push(`check-ins: ${checkins.length} · avg ${sec(avg(checkins.map((c) => c.sinceOpen)))} after open` +
      ` · avg ${Math.round(avg(checkins.map((c) => c.vsTargetMin)))}min vs target` +
      ` · early-bird ${checkins.filter((c) => c.early).length}/${checkins.length}`);
  }
  if (peels.length) {
    lines.push(`sticker peels: ${peels.length} · avg dwell before peel ${sec(avg(peels.map((p) => p.dwell)))}` +
      ` · max ${sec(Math.max(...peels.map((p) => p.dwell)))}`);
  }
  lines.push('screen visits: ' + Object.entries(screens).map(([k, v]) => `${k} ${v}`).join(' · '));
  lines.push('');
  lines.push('── your jotted notes ──');
  if (!LOG.notes.length) lines.push('(none yet)');
  LOG.notes.forEach((n) => lines.push(`${fmtT(n.t)}  "${n.text}"`));
  lines.push('');
  lines.push(`── last events (${Math.min(ev.length, 60)} of ${ev.length}) ──`);
  ev.slice(-60).forEach((e) => {
    const extra = Object.entries(e).filter(([k]) => k !== 't' && k !== 'e')
      .map(([k, v]) => `${k}=${typeof v === 'number' && v > 999 ? sec(v) : v}`).join(' ');
    lines.push(`${fmtT(e.t)}  ${e.e}${extra ? '  ' + extra : ''}`);
  });
  return lines.join('\n');
}

$('#fb-add').addEventListener('click', () => {
  const text = $('#fb-note').value.trim();
  if (!text) return $('#fb-note').focus();
  LOG.notes.push({ t: Date.now(), text });
  track('note_jotted', { len: text.length });
  $('#fb-note').value = '';
  renderSettings(); buzz(15);
});
$('#fb-export').addEventListener('click', () => {
  const report = buildReport();
  track('report_built');
  $('#report-text').value = report;
  $('#report-modal').hidden = false;
  try { navigator.clipboard.writeText(report); }
  catch { $('#report-text').select(); try { document.execCommand('copy'); } catch { /* manual */ } }
});
$('#report-close').addEventListener('click', () => ($('#report-modal').hidden = true));

/* ── boot ──────────────────────────────────── */
if (!S) { show('onboarding'); obShow(0); }
else { syncBuddy(); syncPartner(); syncReminder(); show('home'); }
document.body.dataset.ready = '1';
setInterval(() => { syncBuddy(); syncPartner(); }, 25 * 1000);
document.addEventListener('visibilitychange', () => {
  if (document.visibilityState === 'visible' && S) { syncBuddy(); syncPartner(); }
});
