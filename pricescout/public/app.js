"use strict";

const $ = (sel) => document.querySelector(sel);

const form = $("#search-form");
const queryInput = $("#query");
const zipInput = $("#zip");
const radiusSelect = $("#radius");
const searchBtn = $("#search-btn");
const geoBtn = $("#geo-btn");
const locationHint = $("#location-hint");
const results = $("#results");
const skeleton = $("#skeleton");
const emptyState = $("#empty-state");
const errorBox = $("#error-box");
const demoBanner = $("#demo-banner");

let geo = null; // { lat, lng } from the browser, used when no ZIP is given

const money = (n) =>
  n.toLocaleString("en-US", { style: "currency", currency: "USD" });

function show(el, on) {
  el.hidden = !on;
}

function setError(msg) {
  errorBox.textContent = msg || "";
  show(errorBox, Boolean(msg));
}

geoBtn.addEventListener("click", () => {
  if (!navigator.geolocation) {
    locationHint.textContent = "Geolocation isn't available in this browser — enter a ZIP instead.";
    return;
  }
  locationHint.textContent = "Locating…";
  navigator.geolocation.getCurrentPosition(
    (pos) => {
      geo = { lat: pos.coords.latitude, lng: pos.coords.longitude };
      zipInput.value = "";
      locationHint.textContent = "Using your current location.";
    },
    () => {
      locationHint.textContent = "Couldn't get your location — enter a ZIP instead.";
    },
    { timeout: 8000 }
  );
});

zipInput.addEventListener("input", () => {
  if (zipInput.value) {
    geo = null;
    locationHint.textContent = "";
  }
});

form.addEventListener("submit", async (e) => {
  e.preventDefault();
  const q = queryInput.value.trim();
  if (!q) return;

  setError("");
  show(emptyState, false);
  show(results, false);
  show(skeleton, true);
  searchBtn.disabled = true;
  searchBtn.textContent = "Searching…";

  const params = new URLSearchParams({ q, radius: radiusSelect.value });
  if (zipInput.value.trim()) params.set("zip", zipInput.value.trim());
  else if (geo) {
    params.set("lat", geo.lat);
    params.set("lng", geo.lng);
  }

  try {
    const res = await fetch(`/api/search?${params}`);
    const data = await res.json();
    if (!res.ok) throw new Error(data.error || `Search failed (HTTP ${res.status})`);
    render(data);
  } catch (err) {
    setError(err.message);
    show(emptyState, true);
  } finally {
    show(skeleton, false);
    searchBtn.disabled = false;
    searchBtn.textContent = "Search";
  }
});

function offerPlace(offer) {
  const bits = [];
  if (offer.distanceMiles != null) bits.push(`${offer.distanceMiles} mi away`);
  else if (offer.kind === "local") bits.push("nearby");
  if (offer.location && (offer.location.city || offer.location.state)) {
    bits.push([offer.location.city, offer.location.state].filter(Boolean).join(", "));
  } else if (offer.kind === "online") {
    bits.push("online");
  }
  return bits.join(" · ");
}

function renderBestCard(cardEl, offer, emptyText) {
  const body = cardEl.querySelector(".best-body");
  if (!offer) {
    body.innerHTML = `<p class="best-empty">${emptyText}</p>`;
    return;
  }
  const ship =
    offer.shipping > 0
      ? ` <span title="includes shipping">incl. ${money(offer.shipping)} shipping</span>`
      : offer.kind === "online"
        ? " · free shipping"
        : "";
  body.innerHTML = `
    <p class="best-price">${money(offer.total)}</p>
    <p class="best-meta"><span class="best-seller">${esc(offer.seller)}</span> · ${esc(offerPlace(offer))}${ship}</p>
  `;
}

function renderList(listEl, offers, best, bestNearby) {
  if (!offers.length) {
    listEl.innerHTML = `<li class="list-empty">No offers in this group.</li>`;
    return;
  }
  listEl.innerHTML = offers
    .map((o) => {
      let badge = "";
      if (best && o.id === best.id) badge = `<span class="badge badge-best">Best price</span>`;
      else if (bestNearby && o.id === bestNearby.id) badge = `<span class="badge badge-near">Best nearby</span>`;
      const shipping =
        o.shipping > 0
          ? `<span class="offer-shipping">${money(o.price)} + ${money(o.shipping)} shipping</span>`
          : "";
      const link = o.url ? ` · <a href="${esc(o.url)}" target="_blank" rel="noopener">view</a>` : "";
      const sub = [offerPlace(o), o.note].filter(Boolean).join(" · ");
      return `
        <li class="offer">
          <div class="offer-main">
            <div class="offer-seller">${esc(o.seller)}${badge}</div>
            <div class="offer-sub">${esc(sub)}${link}</div>
          </div>
          <div class="offer-price-block">
            <span class="offer-total">${money(o.total)}</span>
            ${shipping}
          </div>
        </li>`;
    })
    .join("");
}

function render(data) {
  show(demoBanner, Boolean(data.demo));

  const near = data.searchedNear;
  $("#nearby-heading").textContent =
    near && near.city ? `Near ${near.city}, ${near.state}` : "Near you";

  renderBestCard(
    $("#card-overall"),
    data.bestOverall,
    "No offers found — try different wording."
  );
  renderBestCard(
    $("#card-nearby"),
    data.bestNearby,
    "Nothing found within your radius — the overall pick still has you covered."
  );

  const overallCard = $("#card-overall");
  const oldChip = overallCard.querySelector(".savings-chip");
  if (oldChip) oldChip.remove();
  if (data.overallSavings > 0.5) {
    const chip = document.createElement("span");
    chip.className = "savings-chip";
    chip.textContent = `Saves ${money(data.overallSavings)} vs. the best local price`;
    overallCard.querySelector(".best-body").appendChild(chip);
  }

  renderList($("#nearby-list"), data.nearby, data.bestOverall, data.bestNearby);
  renderList($("#elsewhere-list"), data.elsewhere, data.bestOverall, null);

  if (data.providerErrors && data.providerErrors.length) {
    setError(
      "Some providers failed: " +
        data.providerErrors.map((e) => `${e.provider} (${e.error})`).join("; ")
    );
  }

  show(results, true);
}

function esc(s) {
  return String(s ?? "").replace(/[&<>"']/g, (c) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  })[c]);
}
