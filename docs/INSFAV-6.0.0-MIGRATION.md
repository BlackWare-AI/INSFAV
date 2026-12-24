# INSFAV 6.0.0 migration baseline

## Goal

Bring the applicable, merged INSFAV Plus improvements into the original INSFAV application without changing INSFAV's package identity, signing identity, existing user data, or established behavior.

Target release: **6.0.0**  
Target version code: **24** (the current published source is 5.0.0 / 23).

This baseline PR is intentionally draft. It records the migration scope and release target; it does not claim that Plus functionality has already been ported.

## Porting rules

- Treat INSFAV Plus pull requests as the authoritative change history, but port only the merged application changes.
- Compare each source diff with the current INSFAV implementation before editing. Do not replace whole files merely because the Plus version is newer.
- Preserve INSFAV's package name, application ID, signing certificate, storage locations, backup compatibility, and release workflow credentials.
- Keep Plus-only branding, package separation, signing/publication machinery, and release artifacts out of INSFAV.
- Preserve current behavior where INSFAV already has an equivalent implementation.
- Add regression tests for every migrated behavior. Run web bundle consistency, JavaScript/browser tests, Android unit tests, lint, build, and API 35 emulator checks where supported.
- Do not merge or publish until every batch has been compared against the corresponding Plus implementation and all required checks pass.

## Migration batches

### Batch 1 — Favorites and original HD archive
Source: Plus PRs #52–#55.

- Persistent favorite usernames.
- Favorite state in standard JSON import/export, without placing image bytes in JSON.
- HD Viewer favorite control and favorites-only filter.
- Matrix avatar long-press favorite action, preserving ordinary tap-to-open behavior.
- Archive original, unmodified HD response bytes under the selected .thumbnails/HDarchive directory.
- SHA-256 duplicate suppression and preservation of changed-photo history.
- Crash-safe archive writes and Android WebView touch handling.
- Port the inward-growing heart confirmation and the final one-second hold threshold, including the layering and fast-scroll placeholder behavior only where compatible with INSFAV's current matrix implementation.

### Batch 2 — Thumbnail replacement history
Source: Plus PR #45.

- Preserve replaced valid 256×256 WebP files under .thumbnails/Archive.
- Verify archived bytes before removing temporary recovery data.
- Extend the existing write journal without breaking legacy journal recovery.
- Keep the main thumbnail path pointing to the latest image.

### Batch 3 — Fetcher lifecycle and notification improvements
Source: Plus PRs #46 and #48, plus relevant earlier Fetcher PRs.

- Current-account progress and clear completion state in notifications.
- Functional, persisted Keep Awake control.
- Resume only previously authorized, non-paused queues after process recreation.
- Keep explicit Pause, Stop, and bulk-fetch disable semantics intact.
- Preserve INSFAV's current notification actions and service lifecycle unless a tested replacement is required.

### Batch 4 — Performance, inventory, and reliability
Source: Plus PRs #1, #2, #9, #24, #35, and related tests.

- Review bounded I/O, incremental metadata/indexing, rescan batching, and startup behavior.
- Port only measurable improvements not already present in INSFAV.
- Keep thumbnail source bytes and timestamps unchanged.
- Keep inventory/orphan analysis read-only; never add implicit deletion.

### Batch 5 — Session, HD, and interaction compatibility
Source: Plus PRs #10, #21, #23, #25, #26, #30, #31, #34, #37–#40.

- Compare session persistence, cookie handling, HD fallback/reuse, and text-selection behavior.
- INSFAV already documents persistent WebView sessions, manual cookies, HD viewing without a local thumbnail, verified HD reuse, and app-specific update/recovery controls. These areas must be diff-audited before any changes; do not duplicate existing functionality or weaken security boundaries.

### Batch 6 — UI and settings refinements
Source: Plus PRs #3–#8 and #41–#43.

- Compare list/matrix, folder matrix, scroll controls, selector dialogs, focus restoration, and accessibility.
- INSFAV already has independent folder matrix settings and list/avatar matrix modes. Port only confirmed gaps and preserve the current INSFAV layout and language behavior.

## Explicit exclusions

- Plus application ID, app name, logo, launcher artwork, package-specific strings, signing certificate, signing secrets, and release publication scripts.
- Plus-only build numbers, workflow defaults, release records, and CI publication triggers.
- Unmerged Plus PRs and changes that only repair Plus release automation.
- Any broad source-file replacement that has not been proven behavior-preserving.

## Review checklist

- [ ] Every merged Plus PR in scope mapped to an INSFAV equivalent or an explicit exclusion.
- [ ] Each porting batch reviewed against the original Plus diff and current INSFAV source.
- [ ] No Plus package/signing/release identity copied.
- [ ] JSON backward compatibility and favorite round-trip verified.
- [ ] SAF archive writes verified byte-for-byte, including interruption/retry cases.
- [ ] Matrix tap, hold, touch cancellation, scroll, and heart layering tested.
- [ ] Thumbnail archive recovery and legacy journal compatibility tested.
- [ ] Fetcher pause/stop/disable/restart behavior tested.
- [ ] Full web, Android, lint, build, and emulator gates pass.
- [ ] Final diff reviewed before merge; no automatic merge or release.
