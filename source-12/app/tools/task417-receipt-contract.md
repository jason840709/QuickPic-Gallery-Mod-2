# task417 receipt collector contract

`/opt/anaconda3/bin/python -B rust/progressive/tests/task417_receipt.py` reads retained local evidence and writes only:

- `target/progressive/v12.2.3/evidence/task417-verification.json`
- `target/progressive/v12.2.3/evidence/task417-gate-report.md`

Run it after both APIs and replays have ended. It does not execute adb, start processes, hash external files, clean directories, archive files, or call the benchmark. The only APK metadata input is the existing build receipt, independently cross-checked with the clean-build/static/preservation and installed-device SHA receipts. Missing/invalid evidence stays false/missing.

Exit 0 means all pre-archive release gates pass (`ready_for_archive` or `accepted_and_archived`). Add `--require-archived` to require the latter. Overall JSON `pass` remains false until archive and post-archive protection gates pass; `release_gates_pass` is the separate pre-archive result. No closure text is written by this tool.

## Supplemental evidence snapshots

Before collection, preserve these files under current `evidence/`:

- `rename-map-snapshot.json`: exact bytes of the final app map, matching `task417-clean-build-audit.json.rename_map_sha256`.
- `prior-screenshot-comparison.json`: the 12.2.2 screenshot comparison. Existing surfaces are all required again, with only the test-label prefix `416-` translated to `417-`.
- `prior-abba-summary.json`: the accepted 12.2.2 API29 timing summary, used to show cross-version medians and MAD alongside the unchanged 11.0.29 criterion.
- `speed-v12.2.2-review.json`: `{ "pass": true, "apk_sha256": "<current>", "reason": "<actual assessment of the recorded differences and noise>" }`. This does not change or replace the original speed thresholds.

The collector also requires the existing current `post-device-signature.log`, `post-device-zipalign.log`, `cleanup.json`, `protected-final.json` and copied baseline manifests. It verifies the 10,602 local baseline and exact recorded release/staged/external metadata counts.

## Device and replay acceptance

Every run label in `task417_dual.sh` is mandatory on its declared API. Previous coverage extras are also required: `viewer-chrome`, `moments-pair`, and API29 `reference-startup`.

A window under `api29`, `api34`, or `api<API>-replay-*` is eligible only with matching `expected-apk-sha256.txt` and `io.quickpic.eink-guest-sha.txt`, `crash-buffer-read-ok`, existing 0-byte `app-crash-buffer.txt` and `app-crash-buffer.stderr`, no mount-change marker, valid case-status records and corresponding raw case logs. A missing crash file is not an empty crash file.

All statuses for each case are retained. `FAIL` then `PASS` in one file stays failed. A separate eligible replay may repair a case, while original failures remain listed with their source directory. An unhealthy primary crash window requires a complete healthy rerun, not a few individual replays.

The original API29 run's grid checkpoint failure remains an incomplete short observation with no speed summary, not a speed-regression verdict. Root explicitly authorized replacement by the stricter full-sample run, but only after:

- `api29-replay-abba12/timing` contains 48 formal rows, 24 accepted subpairs, 12 complete ABBA blocks, original capture/ratio/retry gates, and five passing speed decisions.
- `timing/independent-abba12.json` is a complete passing strict-verifier receipt with exact 48/24/12 counts, two warmups and unchanged stall gate.
- The replay window passes same-SHA and complete zero-crash checks and records `bench12 PASS` plus `independent-abba12 PASS` with raw logs.
- `benchmark-replay-acceptance.json` contains `{ "pass": true, "apk_sha256": "<current>", "original": "api29", "replacement": "api29-replay-abba12", "reason": "<actual reason>" }`.

Only then may the logical `bench` / `independent-abba` cases name the extended replay as their accepted source. The original FAIL and raw files are never overwritten. The short benchmark is separately labeled as 12 measurements / 3 ABBA blocks and never counts as the requested 12 complete blocks.

## Screenshot review

`visual-review.json` needs an `api29` and `api34` object with:

- `pass: true`, `apk_sha256` matching the installed candidate;
- `pixel_checks`: every reviewed comparison surface;
- `differences`: a mapping from each nonidentical surface to its concrete explanation.

The collector requires every previous surface plus the theme/path/viewer/moments sentinels, verifies pair/legacy/new artifact presence, and lists missing pairs, unreviewed pairs and unexplained differences. It never interprets missing manual review as a visual pass.

## Three-copy archive receipt

`task417-archive-receipt.json` must have `verified: true`, the exact `local` path and versioned `install`/`history` paths, plus:

```json
{
  "identities": {
    "local": {"sha256": "<current>", "bytes": 0},
    "install": {"sha256": "<current>", "bytes": 0},
    "history": {"sha256": "<current>", "bytes": 0}
  },
  "documents_verified": ["00_本版說明.md", "SHA256SUMS.txt", "verification.json"]
}
```

Replace the example size with the actual byte count. The collector also requires current `archive-project-inspect.json` and a passing `protected-after-archive.json`. It consumes the archive evidence; it never accesses ACASIS itself.

## Checks run while the device benchmark was active

Only 11 pure, millisecond-scale offline tests were run (`test_task417_receipt.py`): missing evidence, failure retention, absent raw logs, ineligible replay, complete-window requirements, API-specific mandatory cases, 48/24/12 shape, rejection of 12 rows masquerading as 12 blocks, unchanged speed gates, and refusal to use an explicit acceptance receipt to bypass raw extended evidence. No real collector or report was generated while the device benchmark was running; no adb or fixture operations were performed.
