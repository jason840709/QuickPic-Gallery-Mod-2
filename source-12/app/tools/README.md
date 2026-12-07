# Offline symbol naming tools

Use the installed JDK 25, Android SDK platform 36 and the app's compile shims. The tools do not download or install dependencies. Run from the QuickPic root with the shared Python interpreter.

```sh
/opt/anaconda3/bin/python -B app/tools/name_audit.py \
  --work tmp/name-review --out tmp/name-review/names.json
```

The JSON contains fully attributed declarations (including binary owner names for anonymous classes), short-name counts, override edges, Java reflection calls, XML attributes, test probe references and Rust JNI lookup sites. It distinguishes class, interface, enum, method, field and local declaration kinds. Counts cover declared 1–2-letter names, not references. Dynamic strings and external protocols require review of the reported sites.

To propose edits, supply a JSON array of explicit declaration locators:

```json
[{"file":"com/example/Old.java","line":12,"old":"a","new":"loadPicture"}]
```

```sh
/opt/anaconda3/bin/python -B app/tools/name_audit.py \
  --work tmp/name-review --out tmp/name-review/resolved.json \
  --mapping app/tools/reviewed-proposals.json --destination tmp/name-review/staged
```

The locator uses the declaration name token's line, excluding annotations. Every row must resolve once. The tool attributes the entire tree, groups source overrides, updates declarations/references/constructors/method references/imports and exact `Class.forName` binary-name constants. It then reattributes the staged tree and compares every reference binding and the override graph, using file identities stable across class file renames. External override contracts, ambiguous static imports, collisions and changes in capture/overload/dispatch are rejected. A nonzero exit must never be ignored. Failed staged output can remain for diagnosis and must never be published; only exit-zero output is eligible for review and publication. Original inputs are never edited by the tool.

The `--bridge-scope` option takes a text file with one fully qualified owner class per line. It removes only same-owner static getter/setter/forwarder methods with ordered, single-use parameters and exact expression return types. Nested bridge calls are recursively expanded with required formal argument types preserved; redundant casts are omitted only when static types match. Private targets receive package visibility only when needed. Reattribution and override-graph preservation are mandatory. Synchronized bridges, compile-time constant getters (which can suppress class initialization when inlined), cycles, runtime-expression static receivers and unsafe shapes are retained or rejected. This operation must run after the rename stage, against a new output destination.

```sh
/opt/anaconda3/bin/python -B app/tools/test_name_audit.py
/opt/anaconda3/bin/python -B app/tools/test_symbol_bridges.py
```

Tests use isolated synthetic inputs in `tmp/task417/`; Android-free tests use `--no-android`. They cover shadowing, overloads, override propagation, constructor references/chains, nested binary reflection names, file reorder, capture/rebinding rejection, new override rejection, duplicate declarations, static imports, bridge side effects, assignment values and nested calls. The app still requires release static checks, JVM contracts, device regression and ABBA performance validation; source attribution alone does not prove those properties.

The `task417-*-names.json` files are reviewed input data for Batch 1. The final complete mapping, expanded override families and pinned protocol exception are in [../rename-map.json](../rename-map.json). Proposal-generator scripts are provenance for the initial naming review; final reviewed JSON and the release receipts are authoritative.
