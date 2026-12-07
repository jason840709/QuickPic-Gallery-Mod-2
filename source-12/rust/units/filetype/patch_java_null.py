"""Strictly restore original null contract after generated Java refresh."""
from pathlib import Path

def patch(text):
    seam="public static String filetype_case(String packet) {\n"
    guard='        if (packet == null) throw new IllegalArgumentException("Invalid oracle packet");\n'
    if text.count(seam)!=1 or "call_filetype_case(packet)" not in text:
        raise ValueError("Unexpected generated Java API; no write performed")
    if seam+guard in text:return text
    if "if (packet == null)" in text:raise ValueError("Conflicting null contract")
    return text.replace(seam,seam+guard,1)

if __name__=="__main__":
    p=Path(__file__).parent/"java/com/alensw/jni/FileTypeCase.java"
    before=p.read_text();after=patch(before)
    if after!=before:p.write_text(after)
    print("FileTypeCase null contract verified")
