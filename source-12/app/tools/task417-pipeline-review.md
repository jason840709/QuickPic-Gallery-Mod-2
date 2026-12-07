# task-417 pipeline family name review

Source proposals only; no production Java was edited by this worker.

- `task417-pipeline-names.json`: 486 symbol-keyed proposals for 14 files. Keys, name-token line numbers and kinds were checked against root's attributed `tmp/task417/evidence/names-before.json` (zero missing declarations or kind mismatches). One identity proposal was removed.
- `task417-pipeline-bridges.json`: 39 pure static forwarding/getter/setter accessors, including assignment-result setters and the static `bc.e()` cache-miss sentinel getter. Their parameters intentionally have no proposals because the declarations should disappear.
- Classes: ao → PictureLoader; at → PictureDecodeTask; v → FolderScanRequest; u → FolderScanWorker; bc → ThumbnailDiskCache; ap → ReleasingPictureCache; aq → PreviewCacheTrimTask; ar → PreviewWriteTask; as → PictureRequest; au → PreviewWriteState; be → ThumbnailOperationQueue; bf → ThumbnailOperation; bg → ThumbnailDatabaseWriter; w → FolderScanTask.
- Scope: u constructs and executes v, owns its inclusion/exclusion state and exposes nine accessors to it. w is v's per-folder Callable. ap/aq/ar/as/au exclusively serve ao; be/bf/bg serve bc. t is s's MediaStore Callable and is not a v helper (v/u only carry a decompiler dummy constructor parameter of t's type); no t rename proposed. al is the shared native scanner wrapper and remains outside this tight helper boundary. There is no bd source.

Compatibility and dispatch checks required at integration:

1. `ap.a(com.alensw.b.a.c)` is an override of the memory-cache eviction callback. Proposed `releaseEntry` must rename its entire override group. **Rust directly invokes it by string** at `rust/app/src/image_cache.rs:208`: `env.call_method(owner, "a", "(Lcom/alensw/b/a/c;)V", ...)`. Update that method-name string without adding JNI calls or changing the descriptor/exported JNI symbols, or explicitly pin the override group and record the contract exception.
2. `at.a()/ar.a()` implement `com.alensw.b.k.k.a()`; both use `onTaskCancelled`. `at.b()/ar.b()` implement k.b(); both use `onTaskDone`. Update the interface and every implementation/reference as a group. Callable.call, equals, hashCode, toString and Runnable.run retain Java framework contracts.
3. `u`'s createRequest/initializeWorker/cancelRequest/processRequest override `com.alensw.b.k.g` hooks; the group rename must retain normal virtual dispatch. `ap.releaseEntry` is separate from its type-specific `releasePicture` overload.
4. Preserve all existing decoding, placeholders, bitmap recycling/refcounts, wait/notify, batches and cache formats. Variable names express current behavior, including the presently unreachable placeholder branch in bc.decodeThumbnail; they do not propose fixing it.
5. `v`/`u`/`au` dummy constructor parameters remain and get `unusedConstructorMarker`; deleting constructors is outside the static-accessor cleanup remit. No algorithm or control flow changes were proposed.

Coverage: among the 14 files, all remaining short class/method/field declarations and recognizable decompiler locals in the original AST inventory are covered by the rename proposals or the bridge-removal list. Existing semantic locals such as path, uri, bitmap, source and options are retained.
