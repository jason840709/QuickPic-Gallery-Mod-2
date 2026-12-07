# MediaDates controlled Rust unit

This unit ports the original MediaDates state transitions and journal codec over explicit host effects. It is **NOT_INTEGRATED** with Android, scanner callbacks, the App or its filesystem. It makes no speed claim.

The first 39 original-core scenarios plus one bridge scope rejection passed the Java/Rust diff and gate. That historical source, corpus and receipt are frozen under `verification/checkpoint-040/`; follow its `snapshot-index.json` rather than mutable original source paths.

The current source adds original-style JDK25 host streaming input/output ordering. The original40 lines remain byte identical, and22 independent original-Java IO failure/buffer-boundary cases also match: live record62, diff62/62, gate PASS and3 unit tests PASS. Android10/14 writeInt uses four single-byte writes versus the host one four-byte write, so Android IO protocol remains a production blocker. The seven original scanner caller-slice cases remain separate, with no Rust scanner substitute.

`src/port.rs` contains date transactions, UTF16/MUTF/big-endian codec, stream buffering and three meaningful tests. `verification/fixture.rs` and `verification/io_fixture.rs` are normal compiled modules containing controlled clock/metadata/IO and scenario observations. Shared input JSON contains actions and fault scripts, never expected outputs. All sizes, including generated transport, are separately disclosed in `verification/CODE_LAYOUT.md`. No fixture output is used as the implementation.

Use only the existing shared environment and project target. Routine validation is `cargo check --offline --locked --package quickpic_dates`, then the installed rust-anything `build`, `diff` and `gate` for this unit. Re-recording must run the actual pinned Java implementation in a fresh owned oracle namespace, with all mutable locations preflighted; do not replace a golden with frozen-output playback.
