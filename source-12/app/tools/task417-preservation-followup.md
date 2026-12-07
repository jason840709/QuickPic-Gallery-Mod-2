# task417 preservation follow-up

The original prepare failure was a source-map owner omission: an anonymous implementation of the file-operation task in `MainPreference` had the key `#a()`. The root corrected the symbol tool/map to use `MainPreference$1#a()`. No product Java or APK change was required for that metadata correction.

The current preservation audit now verifies every one of the 822 DEX classes, including anonymous and generated classes. It translates 707 source-map member declarations and removes exactly the 74 listed accessors. One additional D8-generated override is derived from the reviewed source interface:

- `MainPreference$$ExternalSyntheticLambda6.a(Ljava/lang/String;)V` → `onTextConfirmed(Ljava/lang/String;)V`, authorized only by the mapped declaration in `com.alensw.ui.a.s`.

Inference requires the `$$ExternalSyntheticLambda<number>` name and DEX synthetic flag, exact mapped parent tuple, a source interface with the DEX interface flag, an existing mapped interface declaration, a unique inherited target name, and an exact translated descriptor in both the current interface and generated implementation. The entire generated class still passes through the normal complete declaration comparison; extra or missing methods are rejected. `Dex.class_access` now preserves the class flags already present in the parsed DEX without changing the existing `classes` interface.

A later JNI-reference check correctly identified a type-name change in the Java helper `CallerPlatform.load`. Its old `ao` argument and `as` return type now use `PictureLoader` and `PictureRequest`. This is translated only through the reviewed CLASS map; JNI reference owner/member names remain unchanged. The 113 actual native declarations must still match their old descriptor set exactly. The changed helper descriptor is recorded explicitly in the audit JSON.

Ten offline adversarial tests passed, covering exact matching, unrelated interfaces, mismatched method descriptors, parent drift, ordinary/non-synthetic classes, non-interface parents, inherited interfaces, unexpected generated behavior, and exact helper descriptor type translation. The tests first failed for missing inference/translation implementation before the corresponding implementation was added.

Current-APK preservation run passed with SHA-256 `5514123e01b8bfb75842054e4c1443ce400fc025e6e312192d20f3dbb5b8adfc`. This is a declaration/JNI/reflection gate, not a claim that the full device or ABBA release validation has passed.

Evidence:

- `target/progressive/v12.2.3/evidence/task417-preservation.json`
- `target/progressive/v12.2.3/evidence/task417-preservation.log`
- `target/progressive/v12.2.3/evidence/task417-preservation-unit.log`

No full prepare rerun, build, emulator or product mutation was performed in this follow-up. The root map and symbol tool were not edited by this agent.
