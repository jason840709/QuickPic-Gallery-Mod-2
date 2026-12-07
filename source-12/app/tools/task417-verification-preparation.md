# task-417 verification preparation

Prepared release verification without building the APK or starting an emulator. Product Java was not edited by this task.

## New entry points

- `rust/progressive/tests/task417_prepare.sh`: 12.2.3 fixtures, safe UiAutomator dump, touch companion, TitleBar companion, existing JVM engine/geometry/screensaver contracts, forced-inset companion and current-release preservation audit.
- `task417_dual.sh 29 34`: fixed `emulator-5662`, sequential `task417-api29` then `task417-api34`, SHA check before each API, unchanged API29 benchmark and independent verifier (`120 ms` existing capture threshold), same functional cases as task416. Every case must report PASS, full crash read must succeed with empty stdout/stderr, and owned AVD/process/port cleanup checks remain mandatory. Wallpaper and API34 fixed-inset probe are explicit mandatory cases.
- `task417_{layout,history,locale_device,preferences}.py`: separate current-release checks. Startup/no-drawer/no-dimming and settings/included/excluded top-inset logic are preserved; history/locales now require 12.2.3 semantic-rename content. They do not overwrite task416 evidence.
- `task417-probe/build.sh`: builds the existing forced-overlay inset test against current production `PlatformCompat`. It reuses the existing test-only `insets416` companion package/source and writes only v12.2.3 output.
- `task417_preservation.py`: pinned 12.2.2 APK compared after the clean build. Translates complete class/member/parent declarations through the reviewed map, allowing only listed removed accessors; preserves all JNI references, native declarations and task408 AnimationPlayback private-field/crop seam contracts. It explicitly does not claim body equivalence from declarations.

## Shared support changes

Only version/task allowlists and mappings were extended in `ui.py`, `qa.py`, `avd.sh`, `prepare.sh`, `share/build.sh`, `titlebar-probe/build.sh`, `compare_screens.py`, and reusable dynamic cases (`task404_surfaces`, `task405_device`, `task406_device`, `task407_navigation/dialogs/wallpaper/titlebar_probe`, `task408_crop/player/animation`, `task409_engine`). Historical branches and their thresholds remain. The benchmark source and independent verifier were not changed.

`app/verification/compare_release.py` and `clean_build_receipt.py` now support 12.2.3, pinned to 12.2.2 SHA-256 `00dd0b94091feeaafa810e2c98f60bd7f68767633ce8b5acda9ca5c3f5295d5c`. Existing JNI/OEM/Manifest/provider/query/resource-ID/shim/D8/dangling checks remain. New gates require the exact mapped class/source sets and byte-identical binary-res entries. Native binaries may differ because `reader_native/caller.rs` must update JNI lookup class/member/descriptor literals; the audit emits each ABI's prior/current SHA-256 and size, changed-ABI list and this reason, while retaining exact exports/native-declaration, strip and 16 KiB checks. The task416 native-byte-equality gate remains unchanged. Audit output is `task417-clean-build-audit.json`. The old `original_unconverted=0` field now has an explicit definition limiting it to compilable-Java transcription.

## Map interface

`app/rename-map.json` must contain:

- `renames`: entries with `kind` (`CLASS`, `METHOD`, `FIELD`, locals ignored here). CLASS old/new are FQCN; CLASS `file_before`/`file_after` are Java source-relative paths. METHOD/FIELD `old` is the javac full symbol key (`owner#method(erased.types)` or `owner#field`); `new` is the new simple member name.
- `removed_accessors`: entries with `old` full method symbol key. Only these methods may disappear.

The preservation audit maps overload parameter descriptors, generic erasure, arrays, and canonical nested-class names to the pinned DEX definitions. It compares every declaration and parent tuple, not just the scoped source files.

## Remaining fixed-name boundaries

- `host/Task409EngineContract.java` refers directly to `com.alensw.a.be`, `com.alensw.a.bf`, `a()/b()` and operation `a/b/c` fields. The root must update this test with the symbol rename tool alongside the cache family.
- `titlebar-probe/TitleBarProbe.java` explicitly loads `com.alensw.ui.view.TitleBar` and `com.alensw.b.g.b`. It reflects TitleBar `c(boolean)`, `a(boolean)`, `a(Menu)`, `a()`, `b()`, `a(int)`, `a(MenuItem,int)` and custom Menu `a(View)`. These classes appear outside the Batch 1 main families; if override propagation changes them, the companion needs a package-specific current-name branch while preserving legacy target names.
- `host/Task411ScreensaverContract.java` reflects `XPhotoScreenSaverBridge.centeredCrop/decodeSample`, currently outside Batch 1.
- `share/SafProbe.java` and `host/Task405SafMock.java` reflect `RustFileOps.transferDocument/deleteDocument`, currently outside Batch 1.
- `task408_preservation.py` remains historical: it reads the task408 prior/final smali/source receipt and must not be misreported as validation of the renamed 12.2.3 tree. The new task417 preservation audit carries its relevant current contracts.
- Old historical audit scripts (for example `audit_task411.py`) still assert their historical descriptors; they were not rewritten.

## Checks actually run

`/opt/anaconda3/bin/python -B -m unittest discover -s app/verification -p test_rename_contract.py`: 2 tests passed. They cover exact class-name matching, generated nested classes, descriptor arrays, unmapped similar names, source-file translation, missing sources and destination collisions.

All changed Python scripts parsed with `ast.parse`; shell launchers passed `/bin/sh -n`. No package installations, Cargo/javac build, signing, device installation, emulator or ABBA execution was performed by this preparation task. Those release gates remain the root's execution work.
