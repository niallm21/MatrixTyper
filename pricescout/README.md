# PriceScout

Find the cheapest option for anything — near you, and overall (online or in another state).

Zero dependencies: plain Node.js (18+) on the backend, vanilla HTML/CSS/JS on the front. No build step.

## Run

```sh
node pricescout/server/index.js
# → http://localhost:4310
```

With no API keys configured it runs on a built-in **demo provider** (deterministic, realistic offers) so the full UI and ranking pipeline work out of the box.

## Live prices

PriceScout deliberately does **not** use an LLM to find prices. LLM web search is slow, costly, and can hallucinate numbers — the opposite of what a "cheapest possible" app needs. Instead, structured shopping APIs return exact prices, and the server fans out to all configured providers in parallel:

| Provider | Covers | Enable with |
|---|---|---|
| Google Shopping (via [SerpAPI](https://serpapi.com)) | most major retailers, incl. nearby in-store offers | `SERPAPI_KEY` |
| [eBay Browse API](https://developer.ebay.com) (free keys) | eBay marketplace, US | `EBAY_CLIENT_ID`, `EBAY_CLIENT_SECRET` |

```sh
SERPAPI_KEY=xxx node pricescout/server/index.js
```

Adding a retailer (Walmart, Best Buy, Kroger, …) is one adapter file in `server/providers/` returning the shared offer shape — register it in `server/providers/index.js`.

## How ranking works

1. Every provider returns offers in one normalized shape.
2. Near-duplicate listings are collapsed with lightweight token-similarity matching (no LLM needed for this either; an LLM or embeddings could later improve cross-retailer product matching).
3. Offers are ranked by **true total cost** = price + shipping.
4. Results split into *near you* (local offers within your radius, located via ZIP → lat/lng through the keyless Zippopotam.us API, or browser geolocation) and *online & further away*. The best of each is surfaced, with a "you'd save $X" comparison.

## Use it on your phone

PriceScout is an installable PWA. Host it anywhere (a `Dockerfile` is included — Render/Fly/Railway free tiers work; set your provider keys as environment variables there), open the URL in Chrome on Android, and choose **Install app** from the ⋮ menu. It gets a home-screen icon and runs in its own window, and every deployed update reaches the installed app automatically — no APK sideloading.

## Test

```sh
node pricescout/test.js
```
