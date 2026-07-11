"use strict";

// ZIP resolution via the free, keyless Zippopotam.us API, with a tiny
// offline fallback table so the app still works with no network at all.
const ZIP_FALLBACK = {
  10001: { city: "New York", state: "NY", lat: 40.7506, lng: -73.9971 },
  60601: { city: "Chicago", state: "IL", lat: 41.8858, lng: -87.6229 },
  73301: { city: "Austin", state: "TX", lat: 30.2672, lng: -97.7431 },
  90210: { city: "Beverly Hills", state: "CA", lat: 34.0901, lng: -118.4065 },
  94103: { city: "San Francisco", state: "CA", lat: 37.7726, lng: -122.4099 },
  98101: { city: "Seattle", state: "WA", lat: 47.6101, lng: -122.3344 },
};

const zipCache = new Map();

async function lookupZip(zip) {
  if (!/^\d{5}$/.test(zip)) return null;
  if (zipCache.has(zip)) return zipCache.get(zip);

  let result = null;
  try {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 4000);
    const res = await fetch(`https://api.zippopotam.us/us/${zip}`, { signal: controller.signal });
    clearTimeout(timer);
    if (res.ok) {
      const data = await res.json();
      const place = data.places && data.places[0];
      if (place) {
        result = {
          zip,
          city: place["place name"],
          state: place["state abbreviation"],
          lat: Number(place.latitude),
          lng: Number(place.longitude),
        };
      }
    }
  } catch {
    // fall through to offline table
  }
  if (!result && ZIP_FALLBACK[zip]) result = { zip, ...ZIP_FALLBACK[zip] };
  if (result) zipCache.set(zip, result);
  return result;
}

function haversineMiles(a, b) {
  const R = 3958.8;
  const toRad = (d) => (d * Math.PI) / 180;
  const dLat = toRad(b.lat - a.lat);
  const dLng = toRad(b.lng - a.lng);
  const s =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(a.lat)) * Math.cos(toRad(b.lat)) * Math.sin(dLng / 2) ** 2;
  return 2 * R * Math.asin(Math.sqrt(s));
}

module.exports = { lookupZip, haversineMiles };
