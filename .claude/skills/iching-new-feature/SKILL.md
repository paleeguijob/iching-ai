---
name: iching-new-feature
description: Use when starting a new feature or roadmap phase in the iching-ai app (e.g. "เริ่มทำ phase 2", "ทำ feature ใหม่", "เหลือ feature ไหนยังไม่ได้ทำ", "เขียน spec ให้ดูก่อน"), especially one that needs a spec, coin pricing, 3D art from Gemini, or UI mockups the owner must approve before code.
---

# iching-ai: new feature, from idea to approved plan

## Overview

The owner decides; Claude researches, proposes, and shows. Every step ends with
**one decision for the owner**, Claude's recommendation marked, before the next
step starts. Nothing is coded until the full spec is approved and committed on
a feature branch. Talk to the owner in Thai.

This skill wraps `superpowers:brainstorming` → `superpowers:writing-plans`
with this app's own order of decisions, files, and rules. Invoke those skills
at the steps below; this skill decides the order and the project specifics.

## The steps

| # | Step | Owner decides | Output |
|---|------|---------------|--------|
| 0 | Where are we | which phase to start | status table |
| 1 | Understand + main idea | which concept (ก/ข/ค) | — |
| 2 | Price | coins / quota rule | — |
| 3 | Mood mockup | visual direction | `.superpowers/brainstorm/.../*.html` |
| 4 | 3D art prompts | owner gens in Gemini | `docs/design/<feature>-art.md` |
| 5 | Check delivered art | regenerate or pass | contact sheet |
| 6 | Full-flow mockup | pass / fix per screen | every screen, real art |
| 7 | Premium, ads, quota | rule ก/ข/ค | — |
| 8 | Build approach | architecture + rounds | — |
| 9 | Full spec | approve | `docs/superpowers/specs/YYYY-MM-DD-<feature>-design.md` |
| 10 | Branch, commit, plan | — | `feat/<feature>` + `docs/superpowers/plans/...` |

### 0. Where are we
Read `docs/specs/2026-12-11-home-features-roadmap.md`, `docs/RELEASE.md`
(last sections = per-feature launch checklists), `git log main`, and grep the
code. Report ✅ done / ⏳ code done but not launched / ❌ not started (with each
phase's entry gate), plus open decisions the spec left to the owner.

### 1. Understand, then the main idea
Invoke `superpowers:brainstorming`. Read `PRODUCT.md` and the store-release
spec (`docs/specs/2026-10-31-store-release-product-spec.md`) for coins/quota.
Restate the goal in one paragraph. Name findings that clash with the owner's
wish (e.g. "the roadmap phase has nothing to pay for"). List what can be
reused (pua toss, I Ching cast, coins, journal, daily push). Offer **3
concepts ก/ข/ค** with ข้อดี/ข้อเสีย, mark the one you pick. When the owner
wants "wow, worth the coins", the paid part must be a personal reading that
cites the scripture, not free content.

### 2. Price
Offer 3 pricing models (e.g. 1 coin normal order / 3 coins coins-only / free
until the climax then 2 coins). Say what each forces into the feature (a
pricier reading must be longer and deeper).

### 3. Mood mockup
Ask before opening the browser. Pull colours from `ZenColors` in
`frontend/core/designsystem`. Build one HTML page in the brainstorm content
dir showing the **same screen** in 3 moods; animate what will animate
(smoke, flame). Open it with `mcp__Claude_Browser__preview_start`, screenshot
to check it, then `show_pane`. Recommend one.

### 4. 3D art prompts
The app's art is 3D renders the owner makes in Gemini. Follow
`docs/design/home-3d-art.md` and `docs/design/3d-art-catalog.md`: attach
`onb_welcome.png` as the style reference, end every prompt with
`on a pure white background`, background removed afterwards. Write
copy-paste-ready prompts to `docs/design/<feature>-art.md`, including the
Home entry tile. State each image's display size (a compact Home tile shows
art at 76 dp, so a bold silhouette). Decide and tell the owner:
- no deity figures (cute gods can offend believers); the priest/nakphrot leads
- anything that animates (incense, smoke, flame) is drawn by code; the image
  is the still object
- objects placed separately get a base image first; attach it to later gens
  so scale and camera match
- reuse existing art where it fits (list which)

### 5. Check delivered art
Owner drops PNGs in `~/Downloads/iching resource/`. For each: `sips` size and
alpha (expect 768×768, transparent), a PIL contact sheet on light **and** dark
backgrounds, ~6% margin, no text, no floor shadow, style matches. Flag files
over ~300 KB (compress with `pngquant` when importing into the app, never
touch Downloads). Table: file → verdict.

### 6. Full-flow mockup
Copy the real art into the brainstorm dir; build every screen from the Home
tile to the last screen, phone-sized, in order. Check each screen in the
browser before sending. List what you changed from the old spec or added
yourself. Owner passes or fixes screen by screen.

### 7. Premium, ads, quota
Restate today's rule (free: ads ≤ 3/day; Premium: 5 readings/day; order
day allowance → ad → coin; 10 coins = 29 THB) and the money per use vs AI cost
(must stay ≤ 0.10 THB). Offer ก/ข/ค. Every option refunds on AI failure.

### 8. Build approach
Read the backend (`backend/functions/src/core/api.ts`, `quota.ts`) before
proposing. Default: a **separate feature** (`frontend/feature/<x>`, new
`/<x>/*` endpoints, own prompt, own kill switch `<x>Enabled` in
`config/runtime`), like siamsi. Never add branches to `/divine`'s charging
path; it is the main revenue path. Count back from the target date (store
review time) and split into rounds: round 1 = what must ship by the date.

### 9. Full spec
Write `docs/superpowers/specs/YYYY-MM-DD-<feature>-design.md` with these
sections, in Thai: ที่มา · เป้าหมาย / สิ่งที่ไม่ทำ / สิ่งที่ถือว่าล้มเหลว ·
ทางที่พิจารณาและที่เลือก · every screen (as passed) · charging rule table and
per-state copy · prompt structure · festival/content · data and server ·
Analytics events · art and strings · round-1 step plan · round 2 ·
acceptance checks · what the builder may decide · **decisions the spec writer
made** (numbered, for the owner to check). Open it with `show_pane`. Don't
commit while on `main`; ask to approve.

### 10. Branch, commit, plan
On approval: `git switch -c feat/<feature>`, commit the spec and art-prompt
file, then invoke `superpowers:writing-plans` (plans go in
`docs/superpowers/plans/`).

## Rules that apply to every feature here
- No "for entertainment"/AI wording on oracle screens or share cards (memory: quiet disclaimers).
- Every Thai/English string change goes to the L10n sheet; English stays hidden until checked.
- Ship behind a server kill switch, default `false`; deploy functions first,
  release the app, turn it on after the store version is live.
- Add a launch checklist section to `docs/RELEASE.md` (deploy, release
  Android+iOS, device test incl. large font + TalkBack, switch on, Analytics events).
- Verify with normal tests + emulator/real iPhone, never the full release set.

## Common mistakes
- Asking several decisions in one message; or one decision without a recommendation.
- Writing the spec before the owner has seen and passed the mockups.
- Mockups with placeholder art when the real art exists.
- Committing on `main`, or starting code before the spec is approved.
- Treating a roadmap phase as fixed when it can't meet the owner's goal: say so in step 1.
