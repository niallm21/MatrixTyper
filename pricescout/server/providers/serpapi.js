"use strict";

// Google Shopping via SerpAPI (https://serpapi.com). One key covers most major
// retailers' listed prices, both online and "nearby" in-store offers.
// Enable by setting SERPAPI_KEY.

const KEY = process.env.SERPAPI_KEY;

function parseShipping(offer) {
  const text = String(offer.delivery || "").toLowerCase();
  if (!text) return null;
  if (text.includes("free")) return 0;
  const m = text.match(/\$([\d.]+)/);
  return m ? Number(m[1]) : null;
}

function isLocal(offer) {
  const text = `${offer.delivery || ""} ${offer.store_availability || ""}`.toLowerCase();
  return /nearby|in store|pick ?up|pickup/.test(text);
}

async function search(query, location) {
  const params = new URLSearchParams({
    engine: "google_shopping",
    q: query,
    api_key: KEY,
    gl: "us",
    hl: "en",
    num: "40",
  });
  if (location && location.city && location.state) {
    params.set("location", `${location.city}, ${location.state}, United States`);
  }

  const res = await fetch(`https://serpapi.com/search.json?${params}`);
  if (!res.ok) throw new Error(`SerpAPI HTTP ${res.status}`);
  const data = await res.json();
  if (data.error) throw new Error(`SerpAPI: ${data.error}`);

  return (data.shopping_results || []).map((item, i) => {
    const local = isLocal(item);
    return {
      id: `serpapi-${item.product_id || i}`,
      title: item.title,
      seller: item.source || "Unknown seller",
      provider: "google-shopping",
      price: Number(item.extracted_price),
      shipping: parseShipping(item),
      currency: "USD",
      kind: local ? "local" : "online",
      distanceMiles: null, // Google marks proximity but not exact distance
      location: local && location ? { city: location.city, state: location.state } : null,
      url: item.product_link || item.link || null,
      note: item.delivery || null,
    };
  });
}

module.exports = {
  name: "google-shopping",
  available: () => Boolean(KEY),
  search,
};
