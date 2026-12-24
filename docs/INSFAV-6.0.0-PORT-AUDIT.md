# INSFAV 6.0.0 — INSFAV Plus port audit

This document records the feature-by-feature audit used for PR #53. It distinguishes changes ported in this PR from equivalent behavior already present in INSFAV. Plus branding, signing, release automation, and package identity are not migration targets.

## Ported in PR #53

### Favorites and image history
- Favorite-account metadata remains in the existing INSFAV backup JSON format, using the Plus-compatible metadata key.
- Original HD profile images are retained in `.thumbnails/HDarchive` with content hashing and duplicate protection.
- The HD viewer exposes the favorite action; matrix long-press uses inward heart feedback without replacing the existing list/matrix renderer.
- Replaced 256px WebP thumbnails are archived before the previous file is discarded.

### Queue behavior and fetcher lifecycle
- Accounts with verified readable local thumbnails are excluded from new queue work; missing accounts are ordered newest-first.
- Keep Awake is explicit opt-in and represented by a partial wake lock and notification action.
- Process recovery receives a fresh run token only when the previous run was armed and the user has not paused or bulk-disabled retrieval.
- Account-level activity/outcomes are surfaced in the ongoing notification.
- A bounded background worker yield is distinct from the configured working-window end; the next run can be scheduled without a false outside-hours pause.
- Recovery and notification controls preserve INSFAV's manual-run authorization, Pause/Stop actions, and bulk-disable behavior.

## Already present in the INSFAV baseline; retained, not copied

The Plus PR #24 performance work was compared against the INSFAV target branch. Corresponding foundations already present include:
- Search-result memoization in `web/core.js` / the generated core asset.
- `MatchedSummary` generation-based caching for matched-thumbnail counts.
- `StatusTasks` coalescing for replaceable status requests while commands remain serialized.
- `Store` index generations, durable `IndexJournal` batching/reuse, settings-write deduplication, and index snapshot recovery.
- Bulk `QueueStore.images()` reads used by `FetcherCatalog.seed()`, avoiding per-account point reads during catalog synchronization.
- Newest-first eligible queue dispatch and cancellation poisoning so Resume does not reuse a cancelled provider session.
- Folder matrix layout preferences and the separate folder-grid renderer, including persistence in settings backup.
- Background HD conversion/recovery through INSFAV's existing `HdThumbnailJobs` path.

These foundations were retained rather than duplicated. The actual missing homepage authentication preflight was removed from bulk profile retrieval; per-profile login, challenge, access-wall and rate-limit failures continue through existing provider policies.

## Session, HD, interaction and settings audit

- Persistent WebView sessions, manual/Netscape cookie handling, HD viewing without a local thumbnail, verified HD reuse, saved-cookie refresh, security-wall handling, and app-specific update/recovery controls were compared against the Plus changes. The equivalent INSFAV implementations were retained.
- Folder matrix modes, archive round-trip metadata, focus restoration, text selection, list/avatar modes and AMOLED presentation were audited. Existing INSFAV behavior was retained; the compact notification progress/account-completion treatment was adapted separately.
- No broad source replacement or security-boundary weakening was used.

## Explicit exclusions

- Plus-only app/repository identity, launcher artwork, package identifiers, signing material, secrets, release publication workflows, and Plus build numbering.
- Unmerged Plus pull requests and release-only workflow changes.
- Plus's separate inventory query/cache UI where INSFAV uses its existing Fetcher resolution/catalog screens.
- Broad source-file replacements where the repositories have diverged.

## Current verification — PR head `596025a884440f88bc558f96f09283e73989b51d`

- Android verification workflow run **51621276233**: passed. Web bundle generation/consistency, core JavaScript tests, historical native benchmark, 15,000-file rescan benchmark, debug/release assembly, lint, unit tests, Android test APK assembly, rescan comparison, and browser UI/counter regressions all passed.
- Browser regression output: **147 UI**, **61 scroll/AMOLED**, and **70 matrix/language** checks passed. The bottom-navigation diagnostic confirmed one information navigation button and a separate favorites filter control.
- Android 14 (API 34) emulator pool: passed. Matrix, UI polish, scroll controls and rescan gates passed; the app launched into the resumed activity and no app crash was detected.
- The 15,000-file device rescan preserved source bytes and timestamps and made zero source writes. Cold scan: **72.0 s**; warm scan: **5.8 s**, with **15,000 reused entries and zero warm image opens**.
- Instagram session verification workflow run **51621276248**: passed, including offline WebView persistence across process loss, app update and reboot.
- Latest emulator instrumentation summary: **375 tests, 0 failures, 0 errors, 0 skipped**.
- The emulator report explicitly does not represent a physical-device run or a live Instagram account test; those remain manual verification items.

PR #53 remains a draft. No merge or release has been triggered.
