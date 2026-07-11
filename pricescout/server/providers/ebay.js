"use strict";

// eBay Browse API (https://developer.ebay.com). Free developer keys.
// Enable by setting EBAY_CLIENT_ID and EBAY_CLIENT_SECRET.

const CLIENT_ID = process.env.EBAY_CLIENT_ID;
const CLIENT_SECRET = process.env.EBAY_CLIENT_SECRET;
const ENV = process.env.EBAY_ENV === "sandbox" ? "sandbox." : "";

let cachedToken = null; // { value, expiresAt }

async function getToken() {
  if (cachedToken && Date.now() < cachedToken.expiresAt - 60_000) return cachedToken.value;
  const res = await fetch(`https://api.${ENV}ebay.com/identity/v1/oauth2/token`, {
    method: "POST",
    headers: {
      "Content-Type": "application/x-www-form-urlencoded",
      Authorization: `Basic ${Buffer.from(`${CLIENT_ID}:${CLIENT_SECRET}`).toString("base64")}`,
    },
    body: "grant_type=client_credentials&scope=https%3A%2F%2Fapi.ebay.com%2Foauth%2Fapi_scope",
  });
  if (!res.ok) throw new Error(`eBay auth HTTP ${res.status}`);
  const data = await res.json();
  cachedToken = { value: data.access_token, expiresAt: Date.now() + data.expires_in * 1000 };
  return cachedToken.value;
}

function shippingCost(item) {
  const opt = (item.shippingOptions || [])[0];
  if (!opt || !opt.shippingCost) return null;
  return Number(opt.shippingCost.value);
}

async function search(query, location) {
  const token = await getToken();
  const params = new URLSearchParams({
    q: query,
    limit: "25",
    sort: "price",
    filter: "buyingOptions:{FIXED_PRICE},itemLocationCountry:US",
  });
  const res = await fetch(
    `https://api.${ENV}ebay.com/buy/browse/v1/item_summary/search?${params}`,
    {
      headers: {
        Authorization: `Bearer ${token}`,
        "X-EBAY-C-MARKETPLACE-ID": "EBAY_US",
        ...(location && location.zip
          ? { "X-EBAY-C-ENDUSERCTX": `contextualLocation=country=US,zip=${location.zip}` }
          : {}),
      },
    }
  );
  if (!res.ok) throw new Error(`eBay search HTTP ${res.status}`);
  const data = await res.json();

  return (data.itemSummaries || []).map((item) => ({
    id: `ebay-${item.itemId}`,
    title: item.title,
    seller: item.seller ? `eBay · ${item.seller.username}` : "eBay",
    provider: "ebay",
    price: Number(item.price.value),
    shipping: shippingCost(item),
    currency: item.price.currency || "USD",
    kind: "online",
    distanceMiles: null,
    location: item.itemLocation
      ? { city: item.itemLocation.city || null, state: item.itemLocation.stateOrProvince || null }
      : null,
    url: item.itemWebUrl,
    note: item.condition || null,
  }));
}

module.exports = {
  name: "ebay",
  available: () => Boolean(CLIENT_ID && CLIENT_SECRET),
  search,
};
