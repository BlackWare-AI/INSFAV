# INSFAV 6.0.0 migration baseline

## Goal

Bring the applicable, merged INSFAV Plus improvements into the original INSFAV application without changing INSFAV's package identity, signing identity, existing user data, or established behavior.

Target release: **6.0.0**  
Target version code: **24** (the current published source is 5.0.0 / 23).

This PR remains intentionally draft. Batches 1–6 have been implemented or audited; the remaining work is final behavioral review and clean CI verification. No merge or release is authorized.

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

- Current-account progress, percentage completion, and an inline completion-check indicator in notifications.
- Functional, persisted Keep Awake control, including an actionable completion notification that survives process recreation.
- Restore a partial wake lock only through the explicit Keep Awake preference/notification action.
- Restore a fresh process token only for a previously armed queue with no user pause or bulk-disable, and with background or Keep Awake explicitly enabled.
- Pause/Stop disables Keep Awake; bulk-disable remains authoritative.
- Report the active/last account and its result in the notification.
- Distinguish a real scheduled-window end from the normal two-minute WorkManager batch yield.
- Adapt Plus PR #48's compact notification presentation while preserving INSFAV's Pause/Stop actions and service lifecycle; the Plus-only removal of Pause is not copied.

### Batch 4 — Performance, inventory, and reliability
Source: Plus PRs #1, #2, #9, #24, #35, and related tests.

- Confirmed existing INSFAV equivalents: incremental metadata/index journal, coalesced status tasks, catalog bulk reads, cached search/resolution, bounded thumbnail reads, 256-row scanner batches, and 45-second profile deadlines.
- Plus #35's background HD conversion/recovery already exists in INSFAV's HdThumbnailJobs path.
- Plus #9's newest-first missing-account ordering and exclusion of verified local images were ported in Batch 2.
- Removed the remaining homepage authentication preflight from profile retrieval. Actual per-profile login/challenge/access-wall/rate-limit responses still follow existing security policies.
- Cancellation poisons the active provider so Resume uses a fresh provider instance.
- No duplicate copies of optimizations already present in INSFAV.

### Batch 5 — Session, HD, and interaction compatibility
Source: Plus PRs #10, #21, #23, #25, #26, #30, #31, #34, #37–#40.

- Audited persistent WebView sessions, manual/Netscape cookie handling, HD viewing without a local thumbnail, verified HD reuse, saved-cookie refresh, security-wall handling, and app-specific update/recovery controls.
- The corresponding implementations are already present in INSFAV; no broad replacement was needed.
- Preserve the existing cookie/security boundaries; do not weaken them to imitate Plus internals.

### Batch 6 — UI and settings refinements
Source: Plus PRs #3–#8 and #41–#43.

- Audited folder matrix modes, archive round-trip metadata, focus restoration, text-selection handling, list/avatar matrix modes, and current AMOLED layout.
- The relevant behavior is already present in INSFAV. The compact notification progress/account-completion treatment is adapted separately; the established INSFAV layout and navigation remain unchanged.

## Explicit exclusions

- Plus application ID, app name, logo, launcher artwork, package-specific strings, signing certificate, signing secrets, and release publication scripts.
- Plus-only build numbers, workflow defaults, release records, and CI publication triggers.
- Unmerged Plus PRs (#29 and #58) and changes that only repair Plus release automation.
- Any broad source-file replacement that has not been proven behavior-preserving.

## Review checklist

- [x] Merged Plus PRs in scope mapped to an INSFAV equivalent, completed port, or explicit exclusion.
- [x] Batches 1 and 2 implemented with byte-level archive, queue-order and journal recovery tests.
- [x] Batch 3 lifecycle, notification, Keep Awake, authorized restart and worker-yield changes implemented with regression tests.
- [x] Batch 4 performance/reliability audit completed; homepage preflight gap ported.
- [x] Batch 5 session/HD/security behavior audited; existing INSFAV implementations retained.
- [x] Batch 6 UI/settings behavior audited; current INSFAV design retained.
- [x] No Plus package/signing/release identity copied.
- [x] Current-head web, Android, lint, debug/release build, browser, and Android 14 emulator gates pass.
- [ ] Final diff reviewed before merge; no automatic merge or release.

### Current verification notes
- Current PR head `596025a884440f88bc558f96f09283e73989b51d`: Android verification run **51621276233** and Instagram session verification run **51621276248** both completed successfully.
- Android verification passed web bundle consistency, core JavaScript tests, native benchmarks, 15,000-file rescan comparison, debug/release builds, lint, unit tests, Android test APK assembly, and browser regressions.
- Browser results: 147 UI, 61 scroll/AMOLED, and 70 matrix/language checks passed. The bottom-navigation diagnostic confirms the information button remains the only `.nav-btn`; favorites filtering is a separate control.
- Android 14 (API 34) emulator pool gates passed for matrix, UI polish, scroll controls, rescan, foreground launch and crash checks. Emulator instrumentation summary: 375 tests, 0 failures, 0 errors, 0 skipped.
- Device rescan: 15,000 synthetic files, 72.0 s cold / 5.8 s warm, 15,000 warm entries reused, zero warm image opens, zero source writes, and source bytes/timestamps unchanged.
- Instagram session durability passed across process loss, app update and reboot.
- Physical-device interaction feel and a live Instagram account were not exercised by CI; retain these as final manual checks.
- Earlier transient Maven Central HTTP 429 and stale browser assertion failures are no longer present in the current-head successful runs.
