# In-App Review reminder (Android) — design

Date: 2026-09-23  
Apps: PlayerApp (Music), AudioBook  
API: Google Play In-App Review only (no custom rating dialog)

## Goal

Ask satisfied Android users to rate the app via the official Play In-App Review flow, without cluttering Settings/About and without pushing a custom “please rate us” UI.

## Non-goals

- Desktop (`PlayerDesktop`) — out of scope
- Changing AudioBook About “Rate on Play” button or `audiobook_show_rate_app`
- Custom soft-prompt / market:// deep link as primary UX (no fallback dialog if Play hides the system UI)
- Opening Play Store listing from this feature

## Product rules

| Rule | Value |
|------|--------|
| Min cold starts | `launchCount >= 2` |
| Positive signal | Lifetime cumulative time in `PlaybackPlayer.State.Playing` ≥ **120_000 ms** |
| Max API attempts | **2** |
| Gap between attempts | ≥ **60 days** after attempt 1 before attempt 2 |
| After attempt 2 | Never call again |
| Kill-switch | Remote Config, **default ON** |

RC keys (separate from About):

- Music: `music_in_app_review_enabled` (default `true`)
- AudioBook: `audiobook_in_app_review_enabled` (default `true`)

About / `audiobook_show_rate_app` stays independent (still default `false` in code).

## Eligibility (all must hold)

1. RC flag `true`
2. `attemptCount < 2`
3. If `attemptCount == 1`: `now >= lastAttemptAtMillis + 60 days`
4. `launchCount >= 2`
5. `qualifiedPlayback == true` (120s cumulative Playing reached)

## Architecture

### Module

New KMP module: `core:platform:in_app_review`  
(same layering pattern as `core:platform:billing` / `permission`)

```
apps:PlayerApp / apps:AudioBook
  → core:platform:in_app_review
      → core:data:storage:preferences
      → core:base:data:playback (observe Playing only; no UI)
```

Desktop does **not** depend on this module.

### Components

| Piece | Where | Role |
|-------|--------|------|
| `InAppReviewStore` | commonMain | Persist launchCount, playingMsAccumulated / qualified flag, attemptCount, lastAttemptAtMillis |
| `InAppReviewController` | commonMain | Pure rules: `onColdStart()`, `onPlayingElapsed(deltaMs)`, `canRequest(now, rcEnabled)`, `recordAttempt(now)` |
| `InAppReviewLauncher` | expect/actual | `suspend fun launch(activity): Boolean` — Android uses Play `ReviewManager`; desktop unused |
| RC wrapper | each app | Fetch/activate boolean kill-switch (mirror existing RateApp RC style; defaults `true`) |
| Wiring | each `ApplicationGraph` + `MainActivity` | Create controller; feed playback; call launcher when eligible |

### Persistence keys (prefs, app-private)

Suggested keys (namespaced):

- `in_app_review_launch_count` (Int)
- `in_app_review_playing_ms` (Long) — until qualified, then can stop writing
- `in_app_review_qualified` (Boolean)
- `in_app_review_attempt_count` (Int)
- `in_app_review_last_attempt_at` (Long, epoch ms)

### Playback accumulation

- Observe `PlaybackPlayer.state` (and/or tick while Playing).
- Add wall-clock deltas only while state is `Playing`.
- Pause / stop / ended: stop accumulating (do not reset lifetime total).
- Once `playingMs >= 120_000`, set `qualified = true` and stop further accumulation writes.
- Shared across music and audiobook engines: both apps already expose a `PlaybackPlayer`.

### Launch counting

- Increment once per process cold start in `Application.onCreate` (or graph init), not per Activity recreation.
- First install session → count `1`; next process start → `2` → launch gate opens.

### When to call Play API

1. Eligibility becomes true while the app is in foreground, **or**
2. `MainActivity.onResume` while already eligible.

Guards:

- At most **one launch attempt per process** (in-memory latch), even if resume fires often.
- Require a visible `Activity` (Review API needs it).
- Do not block UI; run request/launch on main as Play requires, failures logged only.

### Attempt accounting

| Outcome | Count as attempt? |
|---------|-------------------|
| `requestReviewFlow` fails | **No** — may retry later same/next session |
| Flow obtained and `launchReviewFlow` started | **Yes** — bump attemptCount + lastAttemptAt, regardless of whether Play shows UI (quota is opaque) |
| Activity gone / cancelled before launch | **No** |

We never know if the system dialog appeared; treating a successful `launchReviewFlow` start as the attempt matches Play guidance and avoids hammering the API.

## App wiring

### PlayerApp

- Depend on `:core:platform:in_app_review`
- Graph owns controller + RC repo + launcher
- On create: `onColdStart()`
- Collect player Playing time → `onPlayingElapsed`
- `MainActivity`: when resumed + `canRequest` → `launch` → `recordAttempt` on success

### AudioBook

- Same pattern; separate RC key / Firebase project
- Do **not** change About / `RateAppConfigRepository`

### Analytics (lightweight)

Add one action per app analytics set (or common):

- `in_app_review_requested` — when we start `launchReviewFlow` successfully

Optional (nice-to-have, not required for v1): `in_app_review_eligible_skipped_rc` — skip if noisy.

## Dependencies

- Play: `com.google.android.play:review-ktx` (version pinned in `Dependencies.kt` / Version catalog style already used)
- No new UI strings for the system dialog
- No Compose / Decompose screens for this feature

## Error handling

- All Play / RC failures: log (`Log.e` / `w`), never crash
- RC fetch fail → use last activated value or in-code default `true`
- Missing Play Store / sideload: request fails → no attempt counted

## Testing

| Layer | What |
|-------|------|
| `commonTest` | Controller state machine: gates, 60-day gap, max 2 attempts, 120s qualify, launch count |
| Manual / internal track | Real dialog only on Play-distributed build; debug: force prefs + log “would launch” |
| QA impact | Add checks for both apps: after 2nd start + 2 min play, request attempted; RC off disables; About button unchanged |

Debug aid (optional in debug/qa): do **not** ship a user-facing “rate now” debug button in v1 unless needed for QA; prefs can be pre-seeded in instrumentation later.

## Risks / Play constraints

- Play may silently no-op the dialog (quota / quality). Our logic still records an attempt after `launchReviewFlow` starts — by design.
- Testing on `assembleDebug` sideload often never shows UI — document for QA (use internal app sharing / Play install).

## Rollout

1. Land code with RC default `true`
2. Ship release; monitor analytics `in_app_review_requested`
3. If needed, set RC to `false` per app without a new binary

## Open decisions — closed

| Topic | Decision |
|-------|----------|
| Approach | Shared `core:platform:in_app_review` |
| UX | In-App Review API only |
| Trigger | 2nd cold start + 120s cumulative Playing |
| Retries | 2nd try after 60 days, then stop |
| About | Untouched; separate RC kill-switch |
| Scope | Both Android apps |
