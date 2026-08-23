# Accountabillibuddy — Concept v2 (the logic rethink)

A stress-test of the v0.6 mechanics and the redesign that fixes them. Each item
names the flaw, the principle, and the new rule.

---

## 1. The flame and the stars (fixing the shared-streak injustice)

**Flaw:** the pair streak died when EITHER person missed — so a flaky buddy
could destroy weeks of your work. That violates the design's own fairness rule
(never punish what the user can't control) and it's the #1 rage-quit generator
in every buddy app that tried shared streaks.

**Also broken:** with real sync, "shared fate" streaks diverge anyway (each
device computes its own view of the pair), so the concept was quietly a lie.

**New model — two numbers with different jobs:**
- **Your flame 🔥** = consecutive *kept promises*: scheduled days where YOU
  stamped. Only YOUR miss can break it (freezes and mends still protect it).
  All loss-aversion mechanics (tension state, "6 on the line") attach here,
  because here you have agency.
- **Together stars ★** = lifetime count of days you BOTH stamped. Never
  decreases, never breaks — relationship depth, not pressure. Star milestones
  (10/25/50/100) celebrate the pair; the day both stamp, the page gets a gold
  **seal moment** (co-op reward replacing zero-sum framing as the emotional
  center; the crown race stays as light flavor).

**Principle: loss aversion on what you control; accumulation on what you share.**

## 2. The small stamp (killing the all-or-nothing trap)

**Flaw:** one-bit check-ins mean a bad day offers only "full success" or
"failure" — the intraday version of the what-the-hell effect.

**New rule:** at onboarding you define the goal AND *"the smallest version that
still counts"* (e.g. "5 minutes"). On hard days a second, quieter button stamps
a **small step 🌱**: keeps the flame alive, visibly different (dashed ring),
lower sticker odds, doesn't count as early-bird. Consistency is sacred; volume
is negotiable.

**Adaptive goal sizing (the app learns):**
- 3+ small stamps in your last 7 scheduled days → gentle card: *"the small
  version seems to be the real goal — make it official?"* (One tap swaps it.
  A goal you keep beats a goal you admire.)
- 14 straight full stamps → *"ready to grow the goal?"*

## 3. Schedules (goals aren't all daily)

**Flaw:** the model could only represent daily goals; "gym Mon/Wed/Fri" — the
most common real goal shape — was unrepresentable, so 4 rest days looked like
4 misses.

**New rule:** you choose your **active days** (default: all 7). The flame counts
scheduled days only. Rest days show as quiet dashes — no guilt, no freeze
consumed. A voluntary stamp on a rest day is a **bonus**: counts for totals,
stars and stickers, never required. Freezes, mends, and quest targets all
scale to the schedule (a 3-day/week goal gets 3-day quest targets).
Declared-in-advance rest is legitimate; after-the-fact excuses are what mends
are for — the transparency IS the honesty mechanism.

## 4. The day boundary (respecting real lives)

**Flaw:** midnight cutoffs call a 12:15am stamp after a 11:30pm workout a miss.

**New rule:** "my day ends at…" setting (midnight to 4am). All day math shifts
by it. Default midnight; night owls move it.

## 5. Notifications that know things

**Flaw:** the reminder fired even when you'd already stamped — the cardinal sin
of notification design (teaches users to ignore you).

**New rules:** check-in tells the native side "done today," and reminders
check before firing. Added: a **second-chance evening nudge** (20:30) that fires
only if the day is still open. Backend phase adds the strongest trigger of all:
"your buddy just stamped" push.

## 6. Sticker sets (an economy with an arc)

**Flaw:** one flat pool inflates — by day 60 commons are noise.

**New rule:** the catalog becomes five named **sets** (the garden · cozy corner ·
little companions · gold foil · treasures). The book shows per-set progress;
completing a set is a celebration and shakes a treasure loose. Collection gets
chapters, so there's always a *next* completable thing. (Later: seasonal sets,
gifting dupes to your buddy — scarcity makes generosity mean something.)

## 7. Smaller logic fixes shipped with this pass

- The **why note** now also appears during a mend — motivation's lowest moment.
- Sunny respects your schedule (no practice-buddy stamps on rest days).
- Quest pool filters to feasibility (no weekend quest if weekends unscheduled).
- Milestone celebrations attach to the flame (fair), star milestones to the pair.

## Deferred (needs backend or more thought)

- **N-per-week cadence** ("any 3 days") — needs week-window streak semantics;
  weekday schedules cover most cases meanwhile.
- **Vacation/sick passes** (declared in advance, buddy-visible, capped).
- **Pair agreements** at matching: "when I miss, push me hard / be gentle" —
  the intensity contract, shown to the buddy at the right moments.
- **Weekly reflection spread** (Sunday ritual, two prompts each).
- Buddy-stamped realtime push; matching queue; all of ROADMAP Phase B.
