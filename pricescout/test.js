"use strict";

// Minimal test suite for PriceScout's ranking pipeline and demo provider.
// Run: node pricescout/test.js

const assert = require("assert");
const { rankOffers, similarity, tokens } = require("./server/lib/normalize");
const demo = require("./server/providers/demo");
const { haversineMiles } = require("./server/lib/geo");

let passed = 0;
function test(name, fn) {
  return Promise.resolve()
    .then(fn)
    .then(() => {
      passed++;
      console.log(`  ok   ${name}`);
    })
    .catch((err) => {
      console.error(`  FAIL ${name}\n       ${err.message}`);
      process.exitCode = 1;
    });
}

const offer = (over) => ({
  id: Math.random().toString(36).slice(2),
  title: "Widget",
  seller: "Store",
  provider: "test",
  price: 10,
  shipping: 0,
  currency: "USD",
  kind: "online",
  distanceMiles: null,
  location: null,
  url: null,
  note: null,
  ...over,
});

(async () => {
  await test("ranks by total cost (price + shipping)", () => {
    const r = rankOffers([
      offer({ id: "a", price: 10, shipping: 8 }),
      offer({ id: "b", price: 12, shipping: 0 }),
    ]);
    assert.strictEqual(r.bestOverall.id, "b");
    assert.strictEqual(r.bestOverall.total, 12);
  });

  await test("splits nearby vs elsewhere by radius", () => {
    const r = rankOffers(
      [
        offer({ id: "near", kind: "local", distanceMiles: 5, price: 20 }),
        offer({ id: "far", kind: "local", distanceMiles: 80, price: 15 }),
        offer({ id: "web", kind: "online", price: 18 }),
      ],
      { radiusMiles: 25 }
    );
    assert.deepStrictEqual(r.nearby.map((o) => o.id), ["near"]);
    assert.strictEqual(r.bestNearby.id, "near");
    assert.strictEqual(r.bestOverall.id, "far");
    assert.strictEqual(r.overallSavings, 5);
  });

  await test("dedupes near-identical listings from the same seller, keeping cheapest", () => {
    const r = rankOffers([
      offer({ id: "x", seller: "Shop", title: "Apple AirPods Pro 2nd Generation", price: 200 }),
      offer({ id: "y", seller: "Shop", title: "Apple AirPods Pro (2nd Generation)", price: 190 }),
      offer({ id: "z", seller: "Other", title: "Apple AirPods Pro 2nd Generation", price: 195 }),
    ]);
    assert.strictEqual(r.count, 2);
    assert.strictEqual(r.bestOverall.id, "y");
  });

  await test("drops offers with invalid prices", () => {
    const r = rankOffers([offer({ price: NaN }), offer({ price: 0 }), offer({ price: 5 })]);
    assert.strictEqual(r.count, 1);
  });

  await test("title similarity behaves sensibly", () => {
    assert.ok(similarity(tokens("DeWalt 20V Max Drill"), tokens("DeWalt Drill 20V MAX")) >= 0.85);
    assert.ok(similarity(tokens("DeWalt 20V Max Drill"), tokens("Makita circular saw")) < 0.5);
  });

  await test("demo provider returns stable, valid offers", async () => {
    const loc = { city: "Austin", state: "TX", zip: "73301", lat: 30.26, lng: -97.74 };
    const a = await demo.search("air fryer", loc);
    const b = await demo.search("air fryer", loc);
    assert.ok(a.length >= 5, "expected several offers");
    assert.deepStrictEqual(a.map((o) => o.total), b.map((o) => o.total), "must be deterministic");
    assert.ok(a.some((o) => o.kind === "local") && a.some((o) => o.kind === "online"));
    for (const o of a) assert.ok(o.price > 0 && o.seller && o.title);
  });

  await test("haversine distance is roughly correct (SF → Seattle ≈ 680 mi)", () => {
    const d = haversineMiles({ lat: 37.77, lng: -122.41 }, { lat: 47.61, lng: -122.33 });
    assert.ok(d > 650 && d < 700, `got ${d}`);
  });

  console.log(`\n${passed} test(s) passed${process.exitCode ? ", with failures" : ""}.`);
})();
