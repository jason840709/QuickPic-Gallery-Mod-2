"""Restore original null exception at the Java API boundary after rust-anything refresh.
Does not change the original implementation, cases or Rust computation.
"""
from pathlib import Path

def patch(text):
    seam = "public static String resample_case(String packet) {\n"
    guard = '        if (packet == null) throw new IllegalArgumentException("Invalid case input");\n'
    if text.count(seam) != 1 or "call_resample_case(packet)" not in text:
        raise ValueError("Unexpected generated Java API; no write performed")
    if seam + guard in text:
        return text
    if "if (packet == null)" in text:
        raise ValueError("Conflicting null contract; no write performed")
    return text.replace(seam, seam + guard, 1)

if __name__ == "__main__":
    path = Path(__file__).parent / "java/com/alensw/jni/ResampleCase.java"
    before = path.read_text()
    after = patch(before)
    if after != before:
        path.write_text(after)
    print("Typed Java API null contract verified")
