"""Verify App JNI is separate from rust-anything's generated host transport."""
from pathlib import Path
import argparse

SEAM = "pub mod port;\npub mod wire;\n"
MODULES = ["\nmod android_rows;\n", '\n#[cfg(target_os = "android")]\nmod android_rows;\n']

def patch(text):
    if text.count(SEAM) != 1:
        raise ValueError("Unexpected generated Rust module seam")
    for module in MODULES:
        if SEAM + module in text and text.count("mod android_rows;") == 1:
            text = text.replace(SEAM + module, SEAM, 1)
    if "mod android_rows;" in text:
        raise ValueError("Conflicting legacy module registration")
    return text

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    unit = Path(__file__).resolve().parent
    path = unit / "src/lib.rs"
    before = path.read_text()
    after = patch(before)
    app = unit.parents[1] / "app/src/lib.rs"
    if not app.is_file() or "Java_com_alensw_jni_RustEink_nativeScale" not in app.read_text():
        raise SystemExit("Missing production App JNI source")
    if args.check and after != before:
        raise SystemExit("Remove the legacy JNI registration")
    if not args.check and after != before:
        path.write_text(after)
    print("Production App JNI and host test transport are separate")

if __name__ == "__main__":
    main()
