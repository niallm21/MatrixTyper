# Accountabillibuddy — Roadmap to a Real, Store-Listed App

The path from today's sideloaded beta to the App Store and Play Store, in the
order that actually de-risks it. Rule of thumb throughout: **don't gate learning
on the stores** — the beta teaches us what to ship; the stores are distribution,
not validation.

---

## Where we are today (v0.6)

- Full product loop working: pair check-ins, photo proof, streaks/mends,
  stickers/quests, notifications, real two-device sync via pair codes.
- Android-only, WebView shell, sideloaded APK, signed with a dev key.
- Backend: Supabase REST schema exists; needs the user-created project.
- Explicitly beta-grade: pair code = credential, photos inline in DB rows,
  no accounts.

---

## Phase A — Live beta with real people (this week)

**Goal: you + girlfriend + a handful of friends using it daily, feedback
reports flowing.**

| # | Task | Who |
|---|---|---|
| A1 | Create free Supabase project, run `dev-server/supabase-schema.sql`, send URL + anon key | **You (~5 min)** |
| A2 | Ship v0.6.x APK with server config baked in | Me |
| A3 | Distribute APK to 3–10 trusted testers (chat attachment / link) | You |
| A4 | Weekly: everyone sends feedback reports → tuning builds | Both |

Cost: $0. Timeline: same day as A1.

---

## Phase B — Production foundations (the React Native rebuild)

**Goal: one codebase that is store-eligible on BOTH platforms.** The WebView
shell can technically enter the Play Store, but Apple rejects thin web wrappers
(guideline 4.2 "minimum functionality") — and iOS is where habit/wellness apps
make most of their revenue. RN + Expo was our chosen stack; nothing built so far
is wasted: the design system (palette, fonts, layouts), the entire mechanics
logic, the event schema, and the Supabase schema all port directly.

### B1. Unblock builds (you, once)
- **Either** allow `dl.google.com` in this environment's network policy
  (Claude Code web → environment settings → network access) for local builds,
- **or (recommended anyway)** create a free **Expo account** → EAS Build compiles
  signed iOS + Android store binaries in the cloud — no Mac ever needed, and it
  manages the iOS certificates that are otherwise painful.

### B2. App rebuild (me)
- Expo + TypeScript port of the UI: Reanimated for stamp/peel physics, Rive for
  the hero animations, expo-notifications, expo-camera, expo-haptics.
- Feature parity checklist against v0.6, then the wishlist that WebView blocked:
  buddy-stamped push ("Maya just stamped!"), home-screen widget (streak flame),
  live page-turn transitions.

### B3. Backend hardening (me, on your Supabase project)
- **Supabase Auth** (email or phone OTP) replaces pair-code-as-credential;
  pair codes become invitations only.
- **Row Level Security**: users read/write only their own pair's rows.
- **Storage buckets** for proof photos (signed URLs) instead of base64 in rows.
- **Edge Functions**: server-side streak validation (anti-tamper), notification
  fan-out (buddy stamped → push via FCM/APNs), scheduled reminder sends.
- **Realtime channels**: buddy's stamp lands live, no polling.
- **Matching queue** (from the master plan §6) once strangers sign up:
  goal/timezone/consistency-tier matching + the rematch rescue flow.
- Abuse basics that stores require for user-generated content: block, report,
  photo moderation queue.

Cost: Supabase free tier → $25/mo Pro when photos/users grow; EAS free tier to
start. Timeline: the port is a few focused build sessions; hardening similar.

---

## Phase C — Store readiness (parallel with late B)

### Non-code requirements (mostly you, I draft everything)
| Item | Detail | Cost |
|---|---|---|
| Apple Developer Program | developer.apple.com enrollment, personal or LLC | $99/yr |
| Google Play Console | one-time registration | $25 |
| Privacy policy + Terms | I draft; must live at a public URL (GitHub Pages is fine, $0) | $0 |
| In-app account deletion | Required by BOTH stores now — built in B3 | — |
| Data Safety (Play) & Privacy Nutrition Labels (Apple) | I fill from our real data flows | — |
| Content rating questionnaires | Health/lifestyle, likely 12+/Teen given chat + photos | — |
| App name/trademark check | "accountabilibuddy" has South Park origin + existing small products — decide final name BEFORE listing (renames after launch hurt) | ~$0–300 if trademarked |

### Store-review realities to plan around (not surprises, just rules)
- **UGC rules**: photo sharing + chat between users means both stores require
  report/block + a moderation story. Built in B3; must be visible in-app.
- **Play closed-testing gate**: new personal Play accounts must run a closed
  test with ~12+ testers for 14 days before production access. Our Phase A
  testers roll straight into this — the beta IS the compliance step.
- **Apple review**: typically 1–3 days; camera/notification permission strings
  must explain the scrapbook honestly; expect one rejection round as normal.
- **TestFlight**: iOS beta channel before public launch (up to 10k testers).

### Launch sequence
1. **Play closed test** (14 days, our beta group) + **TestFlight** simultaneously.
2. Fix what the wider group surfaces; store listing assets (I generate
   screenshots/copy; you approve).
3. **Play production + App Store release** — soft launch, no marketing push.
4. Marketing later, from the master plan: one goal vertical first.

---

## Phase D — After launch (from the master plan, unchanged)

Premium cosmetics → commitment-stakes pilot → super-buddy marketplace (Phase 3
of the master plan, once rating data exists and Layer 0–4 anti-gaming is live).

---

## The critical path, compressed

```
YOU: Supabase project ──► beta live (days)
YOU: Expo account (+ dl.google.com) ──► RN port + backend hardening (weeks)
YOU: Apple $99 + Play $25 + name decision ──► closed test / TestFlight (2 wks)
                                          ──► store launch
```

**Total cash to launch: ~$125–150.** Everything else is build time.

### What only you can ever do
Accounts (Supabase, Expo, Apple, Google), payments, the final name call,
hosting the privacy policy, and being the first real buddy. Every line of code,
config, SQL, store copy, and legal draft: me.
