"use strict";

const serpapi = require("./serpapi");
const ebay = require("./ebay");
const demo = require("./demo");

// A provider is { name, available(): boolean, search(query, location): Promise<Offer[]> }.
// Adding a retailer (Walmart, Best Buy, Kroger, ...) means adding one adapter file here.
const REGISTRY = [serpapi, ebay];

function activeProviders() {
  const live = REGISTRY.filter((p) => p.available());
  return live.length ? live : [demo];
}

const PROVIDER_TIMEOUT_MS = 12000;

function withTimeout(promise, ms, label) {
  return Promise.race([
    promise,
    new Promise((_, reject) =>
      setTimeout(() => reject(new Error(`${label} timed out after ${ms}ms`)), ms)
    ),
  ]);
}

async function searchAll(query, location) {
  const providers = activeProviders();
  const results = await Promise.allSettled(
    providers.map((p) => withTimeout(p.search(query, location), PROVIDER_TIMEOUT_MS, p.name))
  );

  const offers = [];
  const errors = [];
  results.forEach((r, i) => {
    if (r.status === "fulfilled") offers.push(...r.value);
    else errors.push({ provider: providers[i].name, error: String(r.reason.message || r.reason) });
  });

  return { offers, providers: providers.map((p) => p.name), errors };
}

module.exports = { activeProviders, searchAll };
