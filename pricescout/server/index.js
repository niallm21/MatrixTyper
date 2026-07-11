#!/usr/bin/env node
"use strict";

const http = require("http");
const path = require("path");
const fs = require("fs");
const { URL } = require("url");

const { activeProviders, searchAll } = require("./providers");
const { rankOffers } = require("./lib/normalize");
const { lookupZip } = require("./lib/geo");

const PORT = Number(process.env.PORT || 4310);
const PUBLIC_DIR = path.join(__dirname, "..", "public");

const MIME = {
  ".html": "text/html; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".svg": "image/svg+xml",
  ".json": "application/json; charset=utf-8",
  ".png": "image/png",
  ".ico": "image/x-icon",
};

function sendJson(res, status, body) {
  const data = JSON.stringify(body);
  res.writeHead(status, {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store",
  });
  res.end(data);
}

function serveStatic(req, res) {
  let pathname = new URL(req.url, "http://localhost").pathname;
  if (pathname === "/") pathname = "/index.html";
  const filePath = path.join(PUBLIC_DIR, path.normalize(pathname));
  if (!filePath.startsWith(PUBLIC_DIR)) {
    res.writeHead(403);
    return res.end("Forbidden");
  }
  fs.readFile(filePath, (err, data) => {
    if (err) {
      res.writeHead(404, { "Content-Type": "text/plain" });
      return res.end("Not found");
    }
    res.writeHead(200, {
      "Content-Type": MIME[path.extname(filePath)] || "application/octet-stream",
    });
    res.end(data);
  });
}

async function handleSearch(url, res) {
  const q = (url.searchParams.get("q") || "").trim();
  if (!q) return sendJson(res, 400, { error: "Missing query (?q=)" });

  const zip = (url.searchParams.get("zip") || "").trim();
  const radius = Math.min(Math.max(Number(url.searchParams.get("radius")) || 25, 1), 200);

  let location = null;
  if (zip) {
    location = await lookupZip(zip);
    if (!location) return sendJson(res, 400, { error: `Could not resolve ZIP code "${zip}".` });
  } else {
    const lat = Number(url.searchParams.get("lat"));
    const lng = Number(url.searchParams.get("lng"));
    if (Number.isFinite(lat) && Number.isFinite(lng)) {
      location = { lat, lng, city: null, state: null, zip: null };
    }
  }

  const { offers, providers, errors } = await searchAll(q, location);
  const ranked = rankOffers(offers, { location, radiusMiles: radius });

  sendJson(res, 200, {
    query: q,
    location,
    radiusMiles: radius,
    providers,
    providerErrors: errors,
    demo: providers.length === 1 && providers[0] === "demo",
    ...ranked,
  });
}

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, "http://localhost");
  try {
    if (url.pathname === "/api/search") return await handleSearch(url, res);
    if (url.pathname === "/api/status") {
      return sendJson(res, 200, { providers: activeProviders().map((p) => p.name) });
    }
    if (url.pathname === "/api/zip") {
      const location = await lookupZip((url.searchParams.get("zip") || "").trim());
      return sendJson(res, location ? 200 : 404, location || { error: "ZIP not found" });
    }
    return serveStatic(req, res);
  } catch (err) {
    console.error(err);
    sendJson(res, 500, { error: "Internal error", detail: String(err.message || err) });
  }
});

server.listen(PORT, () => {
  const names = activeProviders().map((p) => p.name).join(", ");
  console.log(`PriceScout running at http://localhost:${PORT}`);
  console.log(`Active price providers: ${names}`);
  if (names === "demo") {
    console.log("Tip: set SERPAPI_KEY (and/or EBAY_CLIENT_ID + EBAY_CLIENT_SECRET) to search live prices.");
  }
});
