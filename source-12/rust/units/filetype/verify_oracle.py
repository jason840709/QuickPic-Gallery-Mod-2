#!/usr/bin/env python3
"""Verify the actual native baseline dependency group and immutable recorded outputs."""
from pathlib import Path
import hashlib,json
ROOT=Path('/Users/jason/Rust/QuickPic')
RECEIPT=ROOT/'rust/evidence/native-oracle-v1-source-receipt.json'
RECEIPT_SHA='8304c42a29f77a0d90ee226c6c86647f97ea6c8eb50685827409c78e990aa36d'
CASES_SHA='1d0b0a22e2098205e94e710747a41c2b74d7cffb26e45669b445c90899c1266a'
JAVA_SHA='ee7ec2538acdb9fb2ea9c5ff9609e6389bb1b989f009df39df5e288b6e43fab5'
def digest(path):return hashlib.sha256(path.read_bytes()).hexdigest()
def verify():
    if digest(RECEIPT)!=RECEIPT_SHA:raise ValueError('Original oracle receipt changed')
    receipt=json.loads(RECEIPT.read_text())
    deps=receipt['baseline_dependency_files']
    if len(deps)!=43:raise ValueError('Original dependency group changed')
    for entry in deps:
        path=Path(entry['path'])
        if not path.resolve().is_relative_to(ROOT) or digest(path)!=entry['sha256']:
            raise ValueError('Original baseline dependency changed: '+str(path))
    java=ROOT/'rust/baseline/filetype/com/alensw/jni/FileTypeCase.java'
    if digest(java)!=JAVA_SHA:raise ValueError('Original Java transport changed')
    cases=ROOT/'rust/units/filetype/cases.jsonl'
    if digest(cases)!=CASES_SHA:raise ValueError('Recorded cases changed')
    rows=[json.loads(line) for line in cases.read_text().split('\n') if line]
    count=0
    for batch in receipt['golden_sets']:
        path=Path(batch['path'])
        if digest(path)!=batch['sha256']:raise ValueError('Original native golden changed')
        for native in json.loads(path.read_text())['records']:
            packet=json.dumps(native['input'],ensure_ascii=True,separators=(',',':'))
            expected=json.dumps({'native_return':native['native_return'],'callbacks':native['callbacks']},
                                ensure_ascii=True,separators=(',',':'))
            row=rows[count]
            if row.get('fn')!='filetype_case' or row.get('args')!=[packet] or row.get('ok')!=expected:
                raise ValueError('Original native output changed: '+native['id'])
            count+=1
    if count!=187 or len(rows)!=209:raise ValueError('Case coverage changed')
    return {'status':'PASS','verified_dependencies':len(deps),'pinned_native_records':count,
            'all_recorded_cases':len(rows),'recorded_errors':sum('error' in row for row in rows),
            'receipt_sha256':RECEIPT_SHA,'cases_sha256':CASES_SHA,'java_source_sha256':JAVA_SHA}
if __name__=='__main__':print(json.dumps(verify()))
