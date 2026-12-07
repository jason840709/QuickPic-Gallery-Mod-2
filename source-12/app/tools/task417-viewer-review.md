# Viewer family naming review

Scope: `com.alensw.ui.c.dp`, `dq`–`dz`, `ea`, `eb` (13 classes). Proposals are data only; no Java source was changed. `task417-viewer-proposals.py` reproduces 290 explicit reviewed declarations in `task417-viewer-names.json`.

The controller becomes `PictureViewerController`; the callbacks become named focus, slideshow, ready, exit, GPS, delete, move/copy, rename and gesture classes. Private request slots become `displayRequest`, `qualityUpgradeRequest`, `neighborPreviewRequest`. The short lifecycle/menu methods correspond to the inherited `cu`/`a` dispatch contracts; root must propagate their rename to all declarations/overrides/calls (including controllers outside the family).

## Reflection contracts to update

`com.alensw.jni.ViewerControls.apply` selects fields by whether the controller is `com.alensw.ui.c.as`. The `dp` branch reads `S`, `Y`, `X`; these become `slideshowIntervalMillis`, `slideshowFrameTask`, `slideStartedAtMillis`. The `as` branch's `R`, `X`, `W` remains unchanged. Handler `b` comes from the common base; only rename its string if the base field is also renamed.

## Synthetic bridges

All 28 `dp` static methods whose first argument is `dp dpVar` are decompiler access bridges. Getters, setters and direct calls can be eliminated through AST rewriting. Package access is sufficient for the referenced private members because all viewer callbacks remain in `com.alensw.ui.c`. Preserve assignment-expression return values and receiver/argument evaluation order; this review does not authorize blanket inlining.

| Declaration line | Operation |
|---:|---|
| 201 | assign `n` and return assigned char |
| 206 | assign `o` and return assigned URI |
| 211 | assign `N` and return assigned request |
| 216 | read `m` |
| 245 | call instance `a(Uri,char,boolean)` |
| 249 | assign `q` and return assigned picture |
| 254 | call `d(boolean)` |
| 270 | read `o` |
| 343 | assign `s` and return assigned boolean |
| 348 | call `L()` |
| 352 | assign `v` and return assigned boolean |
| 357 | call `y()` |
| 361 | call `a(boolean)` |
| 392 | read `f` |
| 396 | call `b(boolean)` |
| 400 | call `r()` |
| 404 | call `q()` |
| 408 | read `g` |
| 412 | read `p` |
| 416 | read `s` |
| 420 | read `q` |
| 424 | read `t` |
| 428 | read `v` |
| 432 | read `N` |
| 436 | read `n` |
| 440 | read `x` |
| 496 | read `V` |
| 525 | call `I()` |

## Naming notes

`L` is called `previousDisplayedUri` based on the comparison in display, but the current source never assigns it after initialization. This batch preserves that behavior; do not introduce an assignment.

`q()` removes the current in-memory record after delete/move and navigates; `o()` performs deletion. `v` is `upgradeOnZoomPending`, set when a frame first displays and consumed by the scale callback. `u` is the delay-load preference. `dw` coordinate values are divided by 1000 into record fields, so the names deliberately avoid assuming the final stored unit.

Existing descriptive local names are left intact. Accessor method parameters are omitted because the bridge declarations themselves are to be deleted. All other decompiler locals and short parameters in the 13 files have explicit proposals.
