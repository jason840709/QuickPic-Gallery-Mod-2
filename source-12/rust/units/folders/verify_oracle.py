#!/usr/bin/env python3
"""Verify native dependency group, immutable goldens and exact representation-only projection."""
from pathlib import Path
import hashlib,json
ROOT=Path('/Users/jason/Rust/QuickPic')
PINS={
 'rust/evidence/native-oracle-v1-source-receipt.json':'8304c42a29f77a0d90ee226c6c86647f97ea6c8eb50685827409c78e990aa36d',
 'rust/evidence/folders-native-v1-receipt.json':'cbf897b5e21f9bc53ba2f445520735d3d78fff85eb66b6039cb51de368dabd66',
 'rust/evidence/folders-native-v1-results.json':'a19655bab4414223ae5c866adfa241eecf4731f7e06317261ae98992d7f1c526',
 'rust/evidence/folders-projected-76.json':'946297762c5f0a8735e11bc56d6edcc78dfffa2e160acc7147be10473169c806',
 'rust/baseline/folders/com/alensw/jni/FolderCase.java':'19528aade2b66c69dfd014ccfb44c7c9578e51e8307ead4c7439ba014b7a06bd',
 'rust/baseline/folders/oracle-dependencies.sha256':'83dd5a4c67f09684c19e960e64455a8205c0cefba363f74366ababa35fc90367',
 'rust/units/folders/cases.jsonl':'5494cb0133e7371a2cc0cb13d34fef0d895d75f4826fcf7b510f6f60fa3656f3',
 'rust/units/filetype/cases.jsonl':'1d0b0a22e2098205e94e710747a41c2b74d7cffb26e45669b445c90899c1266a',
}
def digest(path):return hashlib.sha256(path.read_bytes()).hexdigest()
def check(path,sha):
    if not path.resolve().is_relative_to(ROOT) or digest(path)!=sha:
        raise ValueError('Pinned file changed: '+str(path))
def verify():
    for name,sha in PINS.items():check(ROOT/name,sha)
    base=json.loads((ROOT/'rust/evidence/native-oracle-v1-source-receipt.json').read_text())
    for item in base['baseline_dependency_files']+base['golden_sets']:
        check(Path(item['path']),item['sha256'])
    folder=json.loads((ROOT/'rust/evidence/folders-native-v1-receipt.json').read_text())
    for item in folder['files']:check(Path(item['path']),item['sha256'])
    dependencies=[]
    for line in (ROOT/'rust/baseline/folders/oracle-dependencies.sha256').read_text().split('\n'):
        if not line:continue
        sha,path=line.split('\t');check(Path(path),sha)
        dependencies.append(path)
    if len(dependencies)!=45 or len(set(dependencies))!=45:raise ValueError('Dependency group changed')
    raw=json.loads((ROOT/'rust/evidence/folders-native-v1-results.json').read_text())['records']
    projected=json.loads((ROOT/'rust/evidence/folders-projected-76.json').read_text())
    recorded=[json.loads(s) for s in (ROOT/'rust/units/folders/cases.jsonl').read_text().split('\n') if s]
    if len(raw)!=76 or len(projected['records'])!=76 or len(recorded)!=101:raise ValueError('Record count changed')
    if projected['raw_sha256']!=PINS['rust/evidence/folders-native-v1-results.json']:
        raise ValueError('Projection lineage changed')
    for native,expected,case in zip(raw,projected['records'],recorded):
        # Representation only: no classification, hidden predicate, stat decision or matcher.
        events=[]
        for original in native['events']:
            if original['event'] in ('native_begin','native_end'):continue
            event=original.copy()
            if event['event']=='opendir':event['result']=event['result']!=0
            events.append(event)
        packet=json.dumps(native['input'],ensure_ascii=True,separators=(',',':'))
        output=json.dumps({'scans':native['scans'],'events':events},ensure_ascii=True,separators=(',',':'))
        if expected!={'id':native['id'],'packet':packet,'expected':output}:
            raise ValueError('Projection changed: '+native['id'])
        if case.get('fn')!='folders_case' or case.get('args')!=[packet] or case.get('ok')!=output:
            raise ValueError('Recorded native output changed: '+native['id'])
    if sum('error' in c for c in recorded)!=25:raise ValueError('Transport errors changed')
    return {'status':'PASS','dependencies':45,'native_folder_cases':76,'native_folder_calls':77,
            'recorded_cases':101,'transport_errors':25,'old187_and_209_unchanged':True,
            'cases_sha256':PINS['rust/units/folders/cases.jsonl']}
if __name__=='__main__':print(json.dumps(verify()))
