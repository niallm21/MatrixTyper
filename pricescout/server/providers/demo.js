"use strict";

// Demo provider: deterministic, realistic-looking offers generated from the
// query text. Active only when no live provider keys are configured, so the
// UI and ranking logic can be exercised end-to-end with zero setup.

const LOCAL_STORES = [
  "Walmart Supercenter",
  "Target",
  "Best Buy",
  "Costco Wholesale",
  "Home Depot",
  "Walgreens",
  "Ace Hardware",
  "Local Discount Outlet",
];

const ONLINE_SELLERS = [
  { seller: "Amazon", shipFree: true },
  { seller: "eBay", shipFree: false },
  { seller: "Walmart.com", shipFree: true },
  { seller: "Newegg", shipFree: false },
  { seller: "B&H Photo", shipFree: true },
];

const OTHER_STATES = ["NV", "OR", "DE", "MT", "NH", "AZ", "FL"];
const OTHER_CITIES = ["Reno", "Portland", "Wilmington", "Bozeman", "Concord", "Tucson", "Orlando"];

// Small deterministic PRNG seeded from the query so results are stable per search.
function makeRng(seedText) {
  let h = 2166136261;
  for (const ch of seedText.toLowerCase()) {
    h ^= ch.charCodeAt(0);
    h = Math.imul(h, 16777619);
  }
  return () => {
    h = Math.imul(h ^ (h >>> 15), 2246822519);
    h = Math.imul(h ^ (h >>> 13), 3266489917);
    return ((h ^= h >>> 16) >>> 0) / 4294967296;
  };
}

async function search(query, location) {
  const rng = makeRng(query);
  const base = 8 + rng() * 400; // plausible base price for the item
  const city = (location && location.city) || "your area";
  const state = (location && location.state) || null;
  const offers = [];

  const localCount = 4 + Math.floor(rng() * 4);
  for (let i = 0; i < localCount; i++) {
    const store = LOCAL_STORES[Math.floor(rng() * LOCAL_STORES.length)];
    offers.push({
      id: `demo-local-${i}`,
      title: query,
      seller: store,
      provider: "demo",
      price: round2(base * (0.92 + rng() * 0.25)),
      shipping: 0,
      currency: "USD",
      kind: "local",
      distanceMiles: round1(0.4 + rng() * 18),
      location: { city, state },
      url: null,
      note: rng() > 0.15 ? "In stock" : "Low stock",
    });
  }

  for (let i = 0; i < ONLINE_SELLERS.length; i++) {
    const s = ONLINE_SELLERS[i];
    if (rng() < 0.2) continue;
    offers.push({
      id: `demo-online-${i}`,
      title: query,
      seller: s.seller,
      provider: "demo",
      price: round2(base * (0.82 + rng() * 0.3)),
      shipping: s.shipFree ? 0 : round2(3 + rng() * 9),
      currency: "USD",
      kind: "online",
      distanceMiles: null,
      location: null,
      url: null,
      note: s.shipFree ? "Free shipping" : null,
    });
  }

  // Occasionally a store in another state undercuts everyone — the case the
  // "overall" section exists for.
  if (rng() > 0.35) {
    const idx = Math.floor(rng() * OTHER_STATES.length);
    offers.push({
      id: "demo-outofstate",
      title: query,
      seller: "Regional Liquidators",
      provider: "demo",
      price: round2(base * (0.68 + rng() * 0.12)),
      shipping: round2(5 + rng() * 10),
      currency: "USD",
      kind: "online",
      distanceMiles: null,
      location: { city: OTHER_CITIES[idx], state: OTHER_STATES[idx] },
      url: null,
      note: "Ships from out of state",
    });
  }

  // Simulate a little network latency so loading states are visible.
  await new Promise((r) => setTimeout(r, 350 + rng() * 400));
  return offers;
}

function round2(n) {
  return Number(n.toFixed(2));
}
function round1(n) {
  return Number(n.toFixed(1));
}

module.exports = {
  name: "demo",
  available: () => true,
  search,
};
