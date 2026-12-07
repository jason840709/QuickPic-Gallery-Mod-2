# task-417 JNI and reflection compatibility review

This review reads production Java, `rust/app/src`, and the `rust/units/*/src` adapters against `tmp/task417/proposed.json` and the actual `tmp/task417/evidence/rename-resolved.json`. It does not equate source-name compilation with dynamic lookup compatibility. Table locations below refer to original source line numbers. Required Rust lookup edits were applied after checking their Java declaration keys and resolved names.

## Required production Rust synchronization

`rust/app/src/reader_native/caller.rs` is active production code: `rust/app/src/lib.rs` selects `reader_native/mod.rs` for the normal app; that module declares `mod caller` and invokes `caller::prepare`. Its cached lookup tables must follow the Java symbols:

| Original location | Original lookup | Proposed replacement |
|---|---|---|
| caller.rs:21 | `com/alensw/ui/c/dp` | `com/alensw/ui/c/PictureViewerController` |
| caller.rs:28 | `com/alensw/a/ao` | `com/alensw/a/PictureLoader` |
| caller.rs:47 | Dp field `m`, `Lcom/alensw/a/e;` | `album`, descriptor unchanged |
| caller.rs:48 | Dp field `o`, `Landroid/net/Uri;` | `currentUri`, descriptor unchanged |
| caller.rs:49 | Dp field `n`, `C` | `mediaKind`, descriptor unchanged |
| caller.rs:50 | Dp field `q`, `Lcom/alensw/b/h/j;` | `retainedNeighborPreview`, descriptor unchanged |
| caller.rs:93–94 | Loader `a`, `(Landroid/net/Uri;CILandroid/os/Handler;)Lcom/alensw/a/as;` | `requestPicture`, return type `Lcom/alensw/a/PictureRequest;` |
| caller.rs:137 | CallerPlatform.load `(Lcom/alensw/a/ao;Landroid/net/Uri;CILandroid/os/Handler;)Lcom/alensw/a/as;` | `(Lcom/alensw/a/PictureLoader;Landroid/net/Uri;CILandroid/os/Handler;)Lcom/alensw/a/PictureRequest;` |
| caller.rs:246 | QuickApp static `u`, `Lcom/alensw/a/ao;` | field name `u` unchanged; descriptor `Lcom/alensw/a/PictureLoader;` |

Only lookup-name/descriptor string edits are needed; no new JNI call, allocation, dispatch, export or table slot is needed. `C::Dp`/`C::Loader` are Rust-local enum variants, not Java class names; renaming them is unnecessary.

`image_cache.rs:208` invokes the memory-cache eviction hook by `"a"`, `(Lcom/alensw/b/a/c;)V`. Root elected to **retain this exact override group**, including `ap.a(com.alensw.b.a.c)` and its base declaration. Thus that Rust file and exported JNI contracts should remain unchanged. The type-specific ap overload `a(com.alensw.b.h.j)` can become `releasePicture` independently.

No renamed `at`, `u`, `v`, `w`, `bc`, `be`, `bf`, `bg` class descriptor occurs in the normal production Rust JNI lookup strings. Other active lookup tables target unchanged ReaderMode interfaces/state, `a.e`/`a.d` models, JNI platform bridges, framework classes or the retained cache hook.

## Java reflection synchronization

`com.alensw.jni.ViewerControls.apply` has a stock-controller branch with three dynamic field literals that must follow dp's symbols:

- `modern ? "R" : "S"` → legacy branch `slideshowIntervalMillis`.
- `modern ? "X" : "Y"` → legacy branch `slideshowFrameTask`.
- `modern ? "W" : "X"` → legacy branch `slideStartedAtMillis`.

The modern-controller test `com.alensw.ui.c.as` targets the separate external-URI controller, not `com.alensw.a.as`; it remains unchanged. Handler `"b"` is inherited from unchanged `ui.c.a` and remains unchanged unless a separate resolved mapping explicitly includes it. ViewerControls.action reflects Activity `a(MenuItem,int)` in `ui.activity.ao`, not a viewer method; that signature is absent from the selected proposals.

The remaining named JNI-side reflection contracts do not overlap selected declarations:

- StorageRootPicker: `ui.a.ae`, `ui.a.an`, browser static `a(Context,int,File,an)` and browser field `k`.
- MenuLayout: `b.g.b.e`, the legacy menu item list.
- AnimationPlayback: animated-image worker/controller fields `a`, `j`, `k` in `b.h`/its worker, not dp's identically spelled fields.
- RustNameSort: `a.x` comparator fields and `b.b.b`/`b.b.a` natural/ordinary collator state.
- RustDateSort: `CommonFile.f`.
- DateSort: model public fields `a,b,d,g`, model accessors `a,e,i,j`, and `b.b.b.a` natural comparator.
- Remaining production reflection: Android/JDK private API compatibility, XPhotoScreenSaverBridge EXIF and the protected Bigme SystemProperties getter. No change proposed to these.

These are semantic target checks, not same-spelling string substitutions. Root's full before/after inventory and probe checks must still verify that override expansion has not included any of these unrelated declarations.

## Optional historical loader adapter boundary

`rust/units/loader/src/android.rs` and `ids.rs` contain an additional old Java ABI: at/ao class names, roughly twenty task/loader field names, task/loader private method names, and the static synthetic getter `ao.e(ao)`. Examples: ids.rs:42–43, 186–218, 301–324; android.rs:52, 585, 677.

These files are **not** compiled by `quickpic_loader`'s own Cargo library (`src/lib.rs`). The app includes android.rs only under `prototype-reader-hooks`; the normal signed build does not enable that feature. The adapter was already described as an integration candidate rather than enabled production. Default build and cargo tests do not prove that optional adapter works with the renamed app.

Root authorized synchronization of this optional adapter. `android.rs` and `ids.rs` now follow the resolved PictureDecodeTask/PictureLoader class names, their task/loader member names and descriptors. Two calls to deleted `ao.e(ao)` now directly read `metadataCache`, retaining one JNI crossing each. The corresponding cached method slot was removed and a cached field slot added: 53 methods + 34 fields became 52 methods + 35 fields; total ID slots remain 87. No new allocation site, scheduling effect, branch, algorithm or export was added. The adapter remains optional; source synchronization does not claim its full Android runtime acceptance.

## Verification status

Production caller lookup strings and optional loader contracts have been synchronized. All 34 specifically required Java keys were checked against resolved names before edits. The optional member lookups were then checked again against the resolved cohort; method slots are a unique contiguous 0–51 and field slots 0–34. No task/loader short-name lookup or old at/ao/as descriptor remains in those adapters.

`tmp/task417/evidence/jni-contracts-before.json` stores original source and hashes. `jni-contract-source-diff.json` stores before/after hashes and full differences. `jni-contract-edit-audit.json` records these source checks: caller.rs differs only in string literals; android.rs differs only in string literals and exactly two synthetic-getter-to-field replacements; allocation sites and control flow are unchanged. `image_cache.rs` and historical required_exports were not changed.

No compilation or runtime/JVM validation is claimed by this worker. Root's main build validates production caller.rs. A separate Cargo check with `prototype-reader-hooks` is required to compile the optional Android adapter; ordinary workspace tests only compile quickpic_loader's scalar port.
