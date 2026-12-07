# Independent SymbolNames review (viewer agent)

Reviewed `app/tools/SymbolNames.java` before product edits. This is a source review; the main agent owns behavioral tests and integration.

## Coverage of viewer proposal data

`tmp/task417/evidence/names-before.json` resolves all 290 `(file,line,old)` proposal keys exactly. The 13 files have no uncovered short declarations or decompiler locals/parameters under the short-name / `Var` / digit / `obj` sweep, except the 28 bridge declarations and their parameters, intentionally excluded because those entire methods are to be removed. This coverage check is not itself a rename or compile proof.

## Blocking safety concerns

1. **Constructor reference keywords.** `visitMemberReference` obtains the constructor Element for `Type::new`; `loadMapping` selects the constructor when selecting a type. Therefore reference replacement can replace the `new` token with the new class name. Likewise explicit constructor invocations `this(...)`/`super(...)` can expose constructor Elements through IdentifierTree. Restrict constructor renaming to declaration names; rename the normal type qualifier and leave invocation/reference keywords intact. Add a constructor chain + constructor method-reference fixture.

2. **Successful compilation does not prove reference preservation.** There is no collision or post-attribution target identity check. Renaming an unqualified field to an existing local's name can capture the local and still compile. Renaming a method to an inherited overload can change overload selection or accidentally create/hide an override while still compiling. A staged re-attribution must compare every original reference's target with its expected renamed declaration, including unchanged references; alternatively reject every potential collision conservatively. A test where a field rename captures a same-type local must be rejected, and a method rename creating a new override must be rejected.

3. **Nested reflective binary names.** Class.forName replacement changes only the selected leaf TypeElement's suffix. If `Outer` is renamed and `Inner` is unchanged, `"p.Outer$Inner"` is not updated; if both are selected, the resulting outer prefix can stay stale. Build the final binary name from all selected enclosing type elements. Add outer-only and outer-plus-inner reflective-name fixtures.

4. **Bridge cleanup not present in inspected file.** This snapshot indexes and renames but has no synthetic-bridge analysis/replacement/deletion. If a separate engine implements it, validate assignment-return value, receiver evaluation, argument evaluation order and throwing behavior. Getter/setter/method forwarding is insufficient justification for unsafe textual substitution.

## Additional generic robustness concerns

- Method declaration token discovery takes the first `name (` before the body, which can match an annotation named identically to the method. Restrict the lexical search to the declaration's return-type end / parameter-list span or reject ambiguous candidate positions.
- Unicode escape identifiers/comments are interpreted by javac before lexing but not by the custom `tokens` function. Unsupported source forms should fail explicitly rather than allowing an unindexed renamed reference.
- Static overloaded imports can represent several symbols at one source token, while the scanner stores one Element. This may fail staged javac rather than silently break, but deserves a fixture or explicit unsupported-case diagnostic.
- Staged files are written before final re-attribution; if re-attribution fails, the stage remains. Callers must never publish it on failure and should retain an explicit failed receipt or clean that owned stage.
- `getDeclaredField`/`getDeclaredMethod` string rewriting remains manual/metadata-based; javac cannot validate those contracts. The audit records the sites, but the release gate must explicitly account for each applicable string and test probe.

## Viewer-specific dynamic contract

`ViewerControls.apply`: dp branch `S`→`slideshowIntervalMillis`, `Y`→`slideshowFrameTask`, `X`→`slideStartedAtMillis`. The as branch remains `R`/`X`/`W`. Handler `b` is inherited and must use whatever name the common base receives. All three dp field lookups occur in a cold settings path, so updating them should not add hot-path dispatch.
