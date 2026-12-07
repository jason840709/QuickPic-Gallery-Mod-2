from pathlib import Path
import urllib.request,ssl,certifi,hashlib,os,json,time
root=Path(__file__).resolve().parent
name="android-ndk-r30-darwin.dmg"
url="https://dl.google.com/android/repository/"+name
size=1072970961
expected="48591224b6657f46eebbc9d95d4af09bbed8d107"
final=root/name;part=root/(name+".partial")
if not final.exists():
    offset=part.stat().st_size if part.exists() else 0
    headers={"User-Agent":"QuickPic-EInk-Build"}
    if offset:headers["Range"]=f"bytes={offset}-"
    req=urllib.request.Request(url,headers=headers)
    with urllib.request.urlopen(req,context=ssl.create_default_context(cafile=certifi.where()),timeout=50) as response:
        if offset and response.status!=206:raise RuntimeError("Server did not honor resume; partial retained")
        with part.open("ab") as out:
            while True:
                chunk=response.read(1024*1024)
                if not chunk:break
                out.write(chunk)
                if out.tell()>size:raise RuntimeError("Download exceeds expected size")
    if part.stat().st_size!=size:raise RuntimeError("Partial download retained")
    with part.open("rb") as stream:digest=hashlib.file_digest(stream,"sha1").hexdigest()
    if digest!=expected:raise RuntimeError("NDK checksum mismatch; not mounted")
    os.replace(part,final)
with final.open("rb") as stream:digest=hashlib.file_digest(stream,"sha1").hexdigest()
assert final.stat().st_size==size and digest==expected
with final.open("rb") as stream:sha256=hashlib.file_digest(stream,"sha256").hexdigest()
(root.parent/"rust/evidence/ndk-download.json").write_text(json.dumps({"source":url,"version":"30.0.16248370","bytes":size,"official_sha1":expected,"sha256":sha256,"handling":"Readonly mount intended; do not expand or duplicate SDK","local":str(final)},indent=2)+"\n")
print("NDK r30 image verified",size,"bytes",flush=True)
