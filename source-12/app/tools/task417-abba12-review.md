# task-417 twelve-full-block ABBA protocol

Added `rust/progressive/tests/task417_bench.py`, `task417_verify_abba.py` and `test_task417_bench.py`. Original `bench.py` and `verify_abba.py` are retained.

The old ORDER contains three ABBA blocks: six adjacent subpairs / twelve measured runs. This wrapper requires twelve complete ABBA blocks: twenty-four adjacent subpairs / forty-eight measured runs. Two separate warmup runs are excluded. Each accepted/rejected half still writes the original launch/grid/reader/scroll captures and round receipt; stall replacement still retains both halves.

The wrapper runs the existing `guard()` and `bench()` with the existing timed-round algorithm. Only ORDER and additional summary metadata change. Capture gate remains 120 ms, ratio 1.6, retries 4. The 5000 ms grid deadline, metric extraction, pair deltas and median/MAD/10% speed decisions are unchanged. Runtime changes to those three stall constants are rejected.

The independent verifier copies the original raw verification helpers and five-metric decision recalculation byte for byte; its completion check requires all 48 formal runs and 24 accepted subpairs in exact ABBA order. It rejects partial runs instead of returning an incomplete result. Warmup rows, pair/block/order indices, metadata and fixed stall thresholds are checked. CLI exits nonzero for a verified speed regression.

Commands (under the main runner's existing isolated replay environment):

```
/opt/anaconda3/bin/python -B rust/progressive/tests/task417_bench.py 29
/opt/anaconda3/bin/python -B rust/progressive/tests/task417_verify_abba.py <replay-evidence>/timing --max-capture-ms 120
```

The verifier writes `<timing>/independent-abba12.json`, keeping the original result fields and adding `pass`, `accepted_subpairs:24`, `abba_blocks:12`, `measured_runs:48`, `stall_gate` and `stall_retries`. `summary.json` keeps its existing schema with additional `abba_blocks`/`measured_runs`; `protocol-metadata.json` records the fixed protocol.

If an original timed round fails, the wrapper captures a screenshot and fresh hierarchy only after the measurement has failed, writes package/pair/attempt/error diagnostics in the replay evidence, and rethrows the original failure. Diagnostic errors do not convert a failed measurement into a passing one or replace the original exception. No automatic checkpoint retry or deadline extension was added.

Offline verification: 19 tests pass (6 original benchmark tests and 13 task-417 tests). Fixtures write actual observer-format raw records and run the real independent verifier. Coverage includes complete 48+2 samples, missing run, wrong order, each loosened threshold, raw file loss, retained rejected halves, fifth-stall termination, warmup exclusion/flags, decision inconsistency, failure-only diagnostics and the consumer CLI receipt.

Receipts: `tmp/task417/evidence/abba12-tests-red.log`, `abba12-tests-green.log` and `abba12-protocol-source-audit.json`. Test fixtures were project-local TemporaryDirectories and removed on completion. This worker made no adb/device call, APK change or Cargo invocation; actual device speed acceptance remains the main runner's work.
