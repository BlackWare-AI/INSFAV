# INSFAV 6.0.0 — INSFAV Plus port audit

This document records the feature-by-feature audit used for PR #53. It deliberately distinguishes code already present in INSFAV from changes ported by this PR. Plus branding, signing, release automation, and package identity are not migration targets.

## Ported in PR #53

### Favorites and image history
- Favorite-account metadata remains in the existing INSFAV backup JSON format, using the Plus-compatible metadata key.
- Original HD profile images are retained in `.thumbnails/HDarchive` with content hashing and duplicate protection.
- The HD viewer exposes the favorite action; matrix long-press uses the inward heart feedback without replacing the existing list/matrix renderer.
- Replaced 256px WebP thumbnails are archived before the previous file is discarded.

### Queue behavior and fetcher lifecycle
- Accounts with verified readable local thumbnails are excluded from new queue work; missing accounts are ordered newest-first.
- Keep Awake is explicit opt-in. It is represented by a partial wake lock and a notification action.
- Process recovery receives a fresh run token only when the previous run was armed and the user has not paused or bulk-disabled retrieval.
- Account-level activity/outcomes are surfaced in the ongoing notification.
- A bounded background worker yield is distinct from the configured working-window end; the next run can be scheduled without reporting a false outside-hours pause.

## Already present in the INSFAV baseline; retained, not copied

The Plus PR #24 performance work was compared against the INSFAV target branch. These corresponding foundations were already present:
- Search-result memoization in `web/core.js` / the generated core asset.
- `MatchedSummary` generation-based caching for matched-thumbnail counts.
- `StatusTasks` coalescing for replaceable status requests while commands remain serialized.
- `Store` index generations, durable `IndexJournal` batching/reuse, settings-write deduplication, and index snapshot recovery.
- Bulk `QueueStore.images()` reads used by `FetcherCatalog.seed()`, avoiding per-account point reads during catalog synchronization.
- The Plus PR #8 queue changes are also reflected in the target: eligible accounts are dispatched newest-first, and cancellation of active profile setup poisons the provider so Resume does not reuse a cancelled session.
- Folder matrix layout preferences and the separate folder-grid renderer, including persistence in settings backup.

These were verified in the current INSFAV branch and were not overwritten with Plus copies.

## Not transplanted as-is

- Plus-only app/repository identity, launcher artwork, package identifiers, signing material, secrets, release publication workflows, and Plus build numbering.
- Unmerged Plus pull requests and release-only workflow changes.
- Plus's separate inventory query/cache UI where the INSFAV baseline uses its existing Fetcher resolution/catalog screens; no parallel screen or replacement renderer is introduced.
- Broad source-file replacements where the two repositories have diverged.

## Verification status

- Web bundle generation, source/asset consistency, and core JavaScript tests have passed on the latest CI attempts.
- Android verification and Instagram session-durability workflows are running on the current PR head; the Gradle task must complete before the latest Java changes can be considered verified.
- PR #53 remains a draft. No merge or release has been triggered.
