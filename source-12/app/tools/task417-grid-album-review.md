# Grid and album semantic-name review (task-417)

This is a proposal and read-only source review, not proof of an applied rename or regression validation. No production Java was edited by this agent.

`task417-grid-album-names.json` contains 516 individually reviewed declaration names, matched against the attributed inventory `tmp/task417/evidence/names-before.json`. All proposal locators resolved exactly by file/name-token line/old identifier. Source generation helper `task417-grid-album-proposals.py` only writes this proposal JSON, and never edits Java.

## Scope

- Main classes: `bf` → `ThumbnailGridController`, `z` → `AlbumListController`.
- `bf` helpers: `bg`–`by` → display-menu, date-repair, rename/scroll callbacks, file-operation tasks, share/thumbnail/grid adapters and confirmation/input callbacks.
- `z` helpers: `aa`–`an`, `aq`, `ar` → album counterparts, message dismissal, document-folder creation, content observer, load/refresh callbacks and move/rotate tasks.
- Total: 37 files/classes. The helpers hold a `bf`/`z` reference and are created by their controller (a few legacy share callbacks no longer have construction sites). `z` itself also supports subclasses such as `dc`, so override families must be changed throughout the attributed source set.
- All short class/field/method declarations in these 37 files have proposals except the seven synthetic bridges below, which should be removed rather than renamed. Existing framework callbacks (for example `onClick`, `onChange`, `run`) remain unchanged. Constructors follow their class rename automatically.
- Existing meaningful names such as `width`, `count`, `image`, `uri`, `menu`, `path`, and Android callback arguments remain. All decompiler-style `zVar`, `strG`, `i2`, `commonFileA`, `cArr`, and similar retained-body variables in scope have explicit proposals. Bridge parameters disappear with their declarations.

## Synthetic bridges

| Old signature / source line | Direct target | Required visibility |
|---|---|---|
| `bf.a(bf,d)` / 57 | `grid.requestThumbnail(image)` (old private `a(d)`) | package access for `ThumbnailGridAdapter` |
| `z.a(z)` / 51 | `controller.thumbnailCache` (old `O`) | package access for `AlbumGridAdapter`, `AlbumRotateTask` |
| `z.a(z,com.alensw.b.k.d)` / 55 | assignment `controller.folderLoadFuture = future` (old `M`); original returns `future` | package access for `AlbumLoadCallback`; sole current call is an expression statement setting null |
| `z.a(z,String)` / 60 | `controller.createChildFolder(name)` (old private `f(String)`) | package access for `AlbumNewFolderInput` |
| `z.b(z)` / 64 | `controller.invalidateFolderThumbnail()` (old private `y()`) | package access for `AlbumRefreshRunnable` |
| `z.c(z)` / 68 | `controller.refreshRunnable` (old `T`) | package access for observer/load callback |
| `z.d(z)` / 72 | old rootDocumentId `B` getter; no current references found | delete unused bridge; do not widen field needlessly |

The tool must resolve these exact methods and their callers. Do not replace unrelated `a/b/c/d` tokens or overloaded methods. Inlining must preserve receiver/argument evaluation order and return value when used as an expression.

## Cross-family contracts and naming choices

- All controller lifecycle, menu, transition, result and selection hooks override `a`/`cu`. The proposed common names match behavior: `onResume`, `onPause`, `onCreate`, `onSaveInstanceState`, `onCreateOptionsMenu`, `onPrepareOptionsMenu`, `onCreateSelectionMenu`, `onPrepareSelectionMenu`, `onViewerResult`, `animateTransition`, `onContentInsetsChanged`, `getTransitionBounds`, `clearTransitionHighlight`, `getSelectionUris`, `onSelectionModeFinished`. The integrator must select one name per complete override family.
- The grid adapters implement `com.alensw.ui.view.aj`; rename `getCount`, `getSectionLabel`, `onViewportChanged`, `setRangeSelected`, `drawTileOverlay`, `bindTile`, `onItemClick`, and `onItemLongClick` in that complete interface family.
- File-operation tasks override `com.alensw.ui.a.ao.a()/b()`; use `runInBackground` / `onTaskCompleted` consistently across the complete family. Existing Android `ProgressDialog` methods stay unchanged.
- `onDatesEdited` is the actual behavior of `GpsCoordinatesCallback.a(long,long)` despite its pre-existing interface name; arguments are modified/taken timestamps in milliseconds.
- Album flags named by observed usage: `useWideThumbnails` selects the wide cache dimensions and grid mode, `supportsSorting` is derived from the folder capability bit controlling sort menu and reload; `showDateTiles` selects the two centered date paints. These names do not imply new behavior.
- Existing empty `z.p()/q()` are invoked by download/move actions and become `downloadSelection` / `moveRemoteSelection`; no implementation is added.

## Reflection, XML and test references

Read-only searches found no direct FQCN reflection strings for these 37 classes in Manifest, resources or `com.alensw.jni`. None of these classes declares native methods, Parcelable or Serializable. The complete override families and all dynamic reflective member-name loops still need the root tool's whole-program audit.

`rust/progressive/tests/audit_task411.py:37,46` contains old `aj` and `z` smali assertions. These inspect historical task-411 inputs and should preserve their historical contract; do not blindly replace their old descriptors. Current-source/DEX probes require their own updated expectation. The primary host lifecycle reflection boundaries are outside this local review.

No JVM/build/emulator tests were run here; root owns application, compiler validation and the requested release gates.
