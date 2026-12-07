# task-417 independent source review

Reviewed 2026-12-04, against `task-417-brief.md`, `00_共通規則.md`, the route correction, current app documentation, and task-416 closure. This review used file reads and in-memory comparisons. It did not run Git, another AI, package installation, a product build, an emulator, or protected-tree writes. The only reviewer-created artifact is this report.

## Verdict

**No Critical or Important defect found in the current renamed product code.** The reviewed Java changes are semantic names, the three required slideshow reflection strings, and the documented 74 accessor removals with direct member references and visibility adjustments. The three Rust source deltas match their receipts and stay within JNI lookup synchronization, including two optional-loader accessor-to-field replacements.

**The one Important reusable-tool finding is resolved after focused re-review**, described below. There is no remaining Critical/Important finding in this source review. Device regression and ABBA acceptance remain separate gates; this review does not establish their completion.

## Resolved Important finding: bridge discovery could reorder effects

Original location: bridge candidate discovery in `app/tools/SymbolNames.java`. Current remediation: `275`, `290–305`.

The earlier predicate checked that the outer expression targeted a same-owner field/method and that every formal parameter occurred exactly once in traversal order. It did not require each forwarded argument to be a bare parameter, so it accepted this form:

```java
static int a(int x, int y) { return target(x + side(), y); }
// call site:
a(0, argument());
```

With same-owner `target` and `side`, an `int` return, and a non-public static `a`, the earlier checks passed. Before transformation, Java evaluates `argument()` before entering `a`, then runs `side()`. Substitution produces the equivalent of `target(((int) 0) + side(), ((int) argument()))`, which runs `side()` first. If those functions update shared state or throw, behavior changes while javac and the override-graph check still succeed.

**Focused re-review result: resolved.** The current candidate predicate rejects synchronized bridge methods (`275`), requires an instance receiver to be a bare formal parameter or a static receiver to resolve to a type (`292–298`), requires every forwarding argument to be a bare formal parameter (`299`), and limits assignment RHS to a bare formal parameter (`300`). The existing exact one-use/formal-order check remains (`301–305`). Therefore `x + side()` fails candidate discovery, and a synchronized getter remains a method rather than losing its monitor. Unsupported expressions are retained; this fix introduces neither temporary allocations nor a replacement locking mechanism.

I read the updated `test_symbol_bridges.py`, `tmp/task417/evidence/bridges-purity-red.log` and `bridges-final-green.log`. The added side-effect wrapper `f(Owner,int)` and synchronized getter `g(Owner)` made the earlier implementation fail with **6 removed versus 4 expected**. The hardened implementation passes the same test, including compilation/execution of the retained direct-forwarder behavior fixture. I also inspected the resulting receipt and source: exactly `a`, `b`, `c`, `d` were removed; both `f` and synchronized `g` remain verbatim. I did not rerun the test or compile anything myself.

**Current-product impact: none found.** The original review inspected all 74 product accessor declarations: they are simple member getters, setters returning the assigned formal, or direct forwarding calls with bare formal arguments. None contains the nested effect in this trigger, and none is synchronized. The root is separately rerunning full-tree bridge generation and checking its output against the already signed candidate's unchanged product source; completion of that check is not inferred from the small fixture.

## Product and scope checks

### Actual Java delta

- All **587** current production Java files byte-match the corresponding `tmp/task417/bridges-validated` files; there is no extra product edit after that stage in the reviewed snapshot.
- I compared the original Java snapshot to `renamed-validated`, translating source paths with the class map and tokenizing in memory. After ignoring comments, whitespace and identifier spelling, the only differing file is `ViewerControls.java`, containing the expected three reflection-string substitutions. This checks unchanged literals, operators and control-flow tokens; it is not used as a substitute for symbol-binding checks.
- The actual bridge-stage delta removes the recorded **74** simple forwarders and changes their callers to direct fields/methods with explicit casts. The casts add no allocation or JNI operation. Private target widening is limited to the accessed declarations, and the engine rechecks the override graph after this stage (`SymbolNames.java:410–414`). The synchronized target methods, such as `PictureLoader.openPreviewDiskCache` and `ThumbnailDiskCache.ensureDatabaseOpen`, retain their synchronization.
- No extra `new` site, algorithm, branch, scheduling hop or JNI entry was found in the reviewed product delta. Removing an accessor does not by itself establish a measured speed improvement.
- `BigmeScreensaver.java`, `BooxScreensaver.java`, `ScreensaverFlow.java`, and `ScreensaverImportCopy.java` are byte-identical to the original snapshot.

### Rename coverage and map accuracy

The current map has **1,510** entries: 64 classes, 437 methods, 270 fields, 64 constructors, 374 locals, 294 parameters and 7 exception parameters. The mapped non-class rows match the resolved rename receipt's `(kind, old key, new name, file, original line)` multiset. All mapped class/method/field `new_signature` values exist in the current after-audit. There are no duplicate old method/field keys or empty-owner method/field keys in the current map.

The focused follow-up also confirmed that local/parameter/exception rows no longer expose a misleading `new_signature`; class/method/field/constructor rows retain it. Metadata class-name translation now uses type-token boundaries in `make_map.py`, rather than raw prefix replacement. These metadata corrections do not edit product Java.

An anonymous-owner key defect was identified by the root's declaration-preservation check during this review. The current `key(TypeElement)` at `SymbolNames.java:102` falls back to `Elements.getBinaryName` for empty qualified names, and the regenerated map no longer has the defective `#a(...)` owners. This was a metadata/tool-key defect; the product Java/APK did not need a corresponding change. The final preservation receipt must still be retained after regeneration.

Whole-tree short-name counts are classes **439 → 375**, methods **2,070 → 1,560**, fields **1,451 → 1,182**; interfaces remain 22 and enums 1. The scoped 64-class audit reports the sole retained short method as `ReleasingPictureCache.a(com.alensw.b.a.c)`, with an explicit native eviction-hook exception. This is rename progress, not a count of classes manually rewritten from the original 1,671.

### Binding, overrides and imports

`SymbolNames` stages into a destination that must not exist, reattributes the complete stage, and compares the binding trace of **every indexed reference**, including unchanged references (`232–243`, `419–431`). Declaration identities use canonical source paths and declaration order, so class-file renaming does not require matching changed name strings. External override contracts are rejected (`150–154`); source override groups propagate together (`135–146`), and a changed override graph is rejected after rename.

The ten recorded name-tool behavior tests cover ordinary overload/override propagation, constructor references and `this`/`super`, outer/nested binary reflection names, field and parameter capture, changed overload selection, new overrides, same-owner collisions and overloaded static imports. The static-import test explicitly accepts either preserved behavior or a nonzero attribution rejection. I read the tests and their successful second-run log; I did not rerun them. Constructor invocation/reference keywords are excluded from rename edits (`176`).

The tool's stated scope should still be treated as the reviewed Java source forms, not an unrestricted Java-language refactoring guarantee. For example, custom lexical token discovery is not a full Unicode-escape-aware Java lexer, and field/method reflection literals require the separate contract inventory. No instance of such an unsupported form was identified as a current-product regression.

### JNI, reflection and probes

- All three current Rust files hash-match the `after_sha256` values in `tmp/task417/evidence/jni-contract-source-diff.json`.
- `rust/app/src/reader_native/caller.rs` changes only the class/member/descriptor strings needed for `PictureViewerController`, `PictureLoader` and `PictureRequest`. No lookup table count, call site, allocation or native export is added.
- The optional `rust/units/loader/src/{android,ids}.rs` follow the task/loader member names. The two removed `ao.e(ao)` invocations become direct `metadataCache` reads. Each still performs one Java-member JNI operation. The cached-ID cohort changes from 53 methods + 34 fields to 52 methods + 35 fields; total slots remain 87. This is an optional adapter, not evidence of normal-build execution of that adapter. Its feature check log records success.
- `ViewerControls.java:214–221` retains the separate `ui.c.as` controller branch, updates only the stock viewer's three renamed fields, and retains inherited handler `b`. The native cache eviction method `a(com.alensw.b.a.c)` remains unchanged, matching its exception.
- Other JNI-side reflection sites were checked against the selected families. `AnimationPlayback`'s `b.h` fields, `MenuLayout`'s menu field, storage-picker types/members, date/name-sort model members and the Activity `a(MenuItem,int)` action dispatcher do not overlap the selected renames. The four protected OEM files are unchanged. Historical verification-only `dp`/`ao` snapshots are not mistaken for current product bindings.
- The Task409 engine contract was included in the attributed rename stage. The current task417 preparation script builds the TitleBar companion and runs current declaration/JNI/reflection preservation; historical task408 tests alone are not presented as proof of the renamed source tree.

## Evidence interpretation and remaining gates

The reviewed clean-build/static receipts refer to candidate SHA-256 `5514123e01b8bfb75842054e4c1443ce400fc025e6e312192d20f3dbb5b8adfc`. They record a signed clean source build, zero historical APK/Java inputs, zero apktool invocations, zero dangling DEX references, the reviewed class-set translation, unchanged binary resource entries and preserved JNI export/declaration sets. The Rust/prototype-check and JVM results were supplied by the root and their available logs were read. No successful build was repeated for this review.

`compare_release.py` checks class translation and JNI/ELF/resource contracts; it does not prove arbitrary Java method-body equivalence. `task417_preservation.py:70–96` strengthens this with full translated member/parent declarations and only the listed accessor removals. Its header correctly separates declaration preservation from body equivalence. `clean_build_receipt.py:117–124` records the rename-map hash and native differences. After regenerating a map or receipt, retain a matching final preservation/static/clean audit set rather than the earlier metadata snapshot.

At the initial review, `task417-preservation.json` was still awaiting the root's rerun after the anonymous-key correction. The focused follow-up only reviewed bridge-predicate hardening and its RED/GREEN evidence; it did not reassess release-gate status. API 29/API 34 functional and screenshot comparisons, full zero-byte crash buffers, the 12-round ABBA gates, final protected-baseline checks, cleanup and ACASIS archive verification were not completed by this reviewer. Outstanding acceptance evidence is not a demonstrated product defect. **This source-review verdict must not be described as full task-417 release acceptance.**
