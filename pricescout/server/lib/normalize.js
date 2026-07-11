"use strict";

// Offer shape produced by every provider:
// {
//   id, title, seller, provider,
//   price (number), shipping (number|null = unknown), currency,
//   kind: "local" | "online",
//   distanceMiles (local only, number|null),
//   location: { city, state } | null,
//   url, note
// }

const STOPWORDS = new Set(["the", "a", "an", "for", "with", "and", "of", "in", "new"]);

function tokens(title) {
  return new Set(
    String(title)
      .toLowerCase()
      .replace(/[^a-z0-9 ]+/g, " ")
      .split(/\s+/)
      .filter((t) => t.length > 1 && !STOPWORDS.has(t))
  );
}

function similarity(aTokens, bTokens) {
  if (!aTokens.size || !bTokens.size) return 0;
  let overlap = 0;
  for (const t of aTokens) if (bTokens.has(t)) overlap++;
  return overlap / Math.min(aTokens.size, bTokens.size);
}

// Collapse near-identical listings from the same seller, keeping the cheapest.
// Lightweight token-overlap matching — no LLM needed for this tier of dedupe.
function dedupe(offers) {
  const kept = [];
  for (const offer of offers) {
    const offerTokens = tokens(offer.title);
    const dup = kept.find(
      (k) =>
        k.seller === offer.seller &&
        k.kind === offer.kind &&
        // Same chain at a different distance = a different store branch, not a duplicate.
        k.distanceMiles === offer.distanceMiles &&
        similarity(offerTokens, k._tokens) >= 0.85
    );
    if (!dup) {
      kept.push({ ...offer, _tokens: offerTokens });
    } else if (totalCost(offer) < totalCost(dup)) {
      Object.assign(dup, offer, { _tokens: offerTokens });
    }
  }
  return kept.map(({ _tokens, ...offer }) => offer);
}

function totalCost(offer) {
  return offer.price + (offer.shipping || 0);
}

function rankOffers(offers, { location, radiusMiles = 25 } = {}) {
  const cleaned = dedupe(
    offers.filter((o) => Number.isFinite(o.price) && o.price > 0)
  ).map((o) => ({ ...o, total: Number(totalCost(o).toFixed(2)) }));

  cleaned.sort((a, b) => a.total - b.total);

  const nearby = cleaned.filter(
    (o) => o.kind === "local" && (o.distanceMiles == null || o.distanceMiles <= radiusMiles)
  );
  const elsewhere = cleaned.filter((o) => !nearby.includes(o));

  const bestNearby = nearby[0] || null;
  const bestOverall = cleaned[0] || null;

  return {
    bestOverall,
    bestNearby,
    // How much you save by going with the overall best instead of the local best.
    overallSavings:
      bestOverall && bestNearby && bestOverall !== bestNearby
        ? Number((bestNearby.total - bestOverall.total).toFixed(2))
        : 0,
    nearby,
    elsewhere,
    count: cleaned.length,
    searchedNear: location ? { city: location.city, state: location.state, zip: location.zip } : null,
  };
}

module.exports = { rankOffers, totalCost, tokens, similarity };
