"""Verify the signed candidate and compare with the preceding release outside the build sandbox."""
import hashlib
import json
from pathlib import Path
import re
import subprocess
import sys
from xml.etree import ElementTree as ET
from zipfile import ZipFile, ZIP_STORED

from dex import Dex, unresolved

APP = Path(__file__).resolve().parents[1]
ROOT = APP.parent
SDK = Path('/opt/homebrew/share/android-commandlinetools')
BT = SDK/'build-tools/36.0.0'
OLD_PIN = 'b6f3419c112d2528b0d9176e1376690f78f1a551623d7c9ba4bb3c77d3a1e61c'
ANDROID = '{http://schemas.android.com/apk/res/android}'


def jni_mangle(name):
    parts = {'/':'_', '_':'_1',';':'_2','[':'_3'}
    assert name.isascii()
    return ''.join(parts.get(c,c if c.isalnum() else f'_0{ord(c):04x}') for c in name)


def section(name):
    for part in ('res','lib','META-INF'):
        if name.startswith(part+'/'):
            return part
    return name


def read(path):
    parts = {k:0 for k in ('classes.dex','res','resources.arsc','AndroidManifest.xml','lib','META-INF')}
    with ZipFile(path) as z:
        for row in z.infolist():
            parts[section(row.filename)] += row.compress_size
        parts['ZIP and signature overhead'] = path.stat().st_size - sum(parts.values())
        return Dex(z.read('classes.dex')), parts


def manifest(path):
    text=subprocess.check_output([BT/'aapt', 'dump','xmltree',path,'AndroidManifest.xml'],text=True)
    filtered=[l.strip() for l in text.splitlines() if not any(k in l for k in (
        'versionCode','versionName','platformBuildVersion','compileSdkVersion'))]
    return [re.sub(' \\(line=\\d+\\)','',line) for line in filtered]


def sha_file(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream,'sha256').hexdigest()


def class_renames():
    """Read the reviewed symbol map; never infer a rename from similar spelling."""
    document=json.loads((APP/'rename-map.json').read_text())
    rows=[row for row in document['renames'] if row['kind']=='CLASS']
    names={row['old']:row['new'] for row in rows}
    assert len(names)==len(rows) and len(set(names.values()))==len(names), 'Duplicate class rename'
    assert all(re.fullmatch(r'[\w$]+(?:\.[\w$]+)+', name) for pair in names.items() for name in pair)
    assert all(old!=new for old,new in names.items()), 'Identity class rename'
    return rows,names


def renamed_descriptor(descriptor, names):
    """Translate exact class names, including compiler-generated nested classes."""
    internal={old.replace('.','/'):new.replace('.','/') for old,new in names.items()}
    def replace(match):
        name=match[1]
        if name in internal:
            return 'L'+internal[name]+';'
        parents=[old for old in internal if name.startswith(old+'$')]
        if parents:
            old=max(parents,key=len)
            name=internal[old]+name[len(old):]
        return 'L'+name+';'
    return re.sub(r'L([^;]+);',replace,descriptor)


def renamed_source_paths(paths):
    rows,_=class_renames()
    translations={}
    for row in rows:
        before,after=(row[key].removeprefix('src/main/java/') for key in ('file_before','file_after'))
        assert before.endswith('.java') and after.endswith('.java')
        assert not before.startswith('/') and '..' not in Path(before).parts
        assert not after.startswith('/') and '..' not in Path(after).parts
        assert before not in translations or translations[before]==after
        translations[before]=after
    assert translations.keys()<=paths, 'Rename map contains an unknown input source'
    expected={translations.get(path,path) for path in paths}
    assert len(expected)==len(paths), 'Source rename collides with another source path'
    return expected


def main(out):
    evidence, work = out/'evidence', out/'build'
    previous = ROOT/'target/progressive/v12.2.0/快圖Eink-12.2.0.apk'
    receipt=json.loads((out/'build-verification.json').read_text())
    task416 = receipt['version']=='12.2.2'
    version_parts=tuple(map(int,receipt['version'].split('.')))
    restoration=version_parts[:2]==(12,2) and version_parts[2]>=5
    policy=json.loads((APP/'verification/restoration-policy.json').read_text()).get(receipt['version']) if restoration else None
    if restoration:assert policy is not None,'Missing reviewed restoration policy'
    task417 = receipt['version'] in ('12.2.3','12.2.4') or restoration
    task418 = receipt['version']=='12.2.4'
    assert receipt['version'] in ('12.2.1','12.2.2','12.2.3','12.2.4') or restoration, receipt['version']
    if task416:
        previous = ROOT/'target/progressive/v12.2.1/快圖Eink-12.2.1.apk'
    pin = 'f17865e25227b76f2ae56e42c61a51d10fc85f967b3bc984777dfa3584d504ec' if task416 else OLD_PIN
    if task417:
        previous = ROOT/'target/progressive/v12.2.2/快圖Eink-12.2.2.apk'
        pin = '00dd0b94091feeaafa810e2c98f60bd7f68767633ce8b5acda9ca5c3f5295d5c'
    if task418:
        previous = ROOT/'target/progressive/v12.2.3/快圖Eink-12.2.3.apk'
        pin = '5514123e01b8bfb75842054e4c1443ce400fc025e6e312192d20f3dbb5b8adfc'
    if restoration:
        prior_version=f'12.2.{version_parts[2]-1}'
        previous=ROOT/f'target/progressive/v{prior_version}/快圖Eink-{prior_version}.apk'
        prior_receipt=json.loads((previous.parent/'build-verification.json').read_text())
        assert prior_receipt['version']==prior_version
        pin=prior_receipt['sha256']
    assert sha_file(previous)==pin
    apk=out/receipt['apk']
    assert sha_file(apk)==receipt['sha256']
    prior, old = read(previous)
    current, new = read(apk)
    shims=work/'sdk-shims.jar'
    references=unresolved(current,SDK/'platforms/android-36/android.jar',shims,prior)
    with ZipFile(work/'javac-program.jar') as program:
        javac={'L'+p.removesuffix('.class')+';' for p in program.namelist()}
    with ZipFile(shims) as supplied_shims:
        leaked_shims=sorted(current.classes.keys() & {'L'+p.removesuffix('.class')+';' for p in supplied_shims.namelist()})
    made_by_d8 = sorted(current.classes.keys() - javac)
    n_exports = {'Java_'+jni_mangle(c[1:-1])+'_'+jni_mangle(m) for c,m,_ in current.natives}
    assert len(n_exports)==len(current.natives), 'Overloaded JNI method requires explicit long-name matching'
    native_diff = {abi:sorted(n_exports-set(row['jni_exports'])) for abi,row in receipt['native'].items()}
    signature_plan = {
        'preferencePlan': '(IIIZIII)J',
        'intervalSettings': '(J)[I',
        'cropPresets': '(IIJ)[I',
        'wallpaperDimensions': '(ZIIII)[I',
        'intersectOnSave': '(FFFFFFFF)[F',
    }
    if task416 or task417: signature_plan = {}
    added = {('Lcom/alensw/jni/RustMaintenanceRules;', name, sig)
             for name, sig in signature_plan.items()}
    if restoration:
        added |= {tuple(row) for row in policy.get('added_native_signatures',[])}
        signature_plan.update({row[0]+'#'+row[1]:row[2] for row in policy.get('added_native_signatures',[])})
    assert set(current.natives) == set(prior.natives) | added
    old_build = json.loads((previous.parent/'build-verification.json').read_text())
    for abi, row in receipt['native'].items():
        assert set(row['jni_exports']) == set(old_build['native'][abi]['jni_exports']) | {
            'Java_'+jni_mangle(owner[1:-1])+'_'+jni_mangle(name) for owner,name,_ in added
        }
    with ZipFile(apk) as z:
        lib_entries={row.filename:row for row in z.infolist() if row.filename.startswith('lib/')}
        assert set(lib_entries)=={f'lib/{abi}/librust_quickpic.so' for abi in receipt['native']}
        assert all(row.compress_type==ZIP_STORED for row in lib_entries.values())
        assert z.getinfo('resources.arsc').compress_type==ZIP_STORED
        assert hashlib.sha256(z.read('classes.dex')).hexdigest()==receipt['dex_sha256']
        for abi,row in receipt['native'].items():
            assert hashlib.sha256(z.read(f'lib/{abi}/librust_quickpic.so')).hexdigest()==row['sha256']
    segments={k:{'prior':old.get(k,0),'candidate':new.get(k,0),'delta':new.get(k,0)-old.get(k,0)}
              for k in old.keys()|new.keys()}
    prior_manifest,current_manifest=manifest(previous),manifest(apk)
    import difflib
    manifest_diff=list(difflib.unified_diff(prior_manifest,current_manifest,lineterm=''))
    (evidence/'manifest-semantic.diff').write_text('\n'.join(manifest_diff)+'\n')
    doc=ET.parse(APP/'AndroidManifest.xml').getroot()
    expected_code=str(version_parts[0]*1000000+version_parts[1]*10000+version_parts[2]*100)
    assert doc.get('package')=='io.quickpic.eink' and doc.get(ANDROID+'versionCode')==expected_code
    providers=[(p.get(ANDROID+'authorities'),p.get(ANDROID+'exported'),p.get(ANDROID+'grantUriPermissions'))
               for p in doc.findall('application/provider')]
    assert set(providers)=={('io.quickpic.eink.provider','false','true'),('io.quickpic.eink.FileProvider','false','true')}
    queries=doc.find('queries')
    packages=sorted(p.get(ANDROID+'name') for p in queries.findall('package'))
    query_providers=sorted(p.get(ANDROID+'authorities') for p in queries.findall('provider'))
    query_intents=[[n.find('action').get(ANDROID+'name'),
                    n.find('data').get(ANDROID+'mimeType') if n.find('data') is not None else None]
                   for n in queries.findall('intent')]
    pinned=json.loads((ROOT/'target/progressive/v12.1.10/evidence/task412-oem-queries.json').read_text())
    assert packages==pinned['packages'] and query_providers==pinned['providers']
    assert set(map(tuple,query_intents))==set(map(tuple,pinned['intents']))
    components={('L'+el.get(ANDROID+'name').replace('.','/')+';')
                for kind in ('activity','service','provider','receiver') for el in doc.findall('application/'+kind)}
    components.add('L'+doc.find('application').get(ANDROID+'name').replace('.','/')+';')
    assert components <= current.classes.keys()
    provenance=json.loads((APP/'migration-provenance.json').read_text())['java']
    oem={}
    for klass in pinned['byte_identical_security_sources']:
        rel=f'com/alensw/jni/{klass}.java'
        oem[klass]=sha_file(APP/'src/main/java'/rel)==provenance[rel]['sha256']
    ids={line.split(' = ')[0]:line.split(' = ')[1] for line in (evidence/'resource-ids.txt').read_text().splitlines()}
    baseline_ids={f"io.quickpic.eink:{row.get('type')}/{row.get('name')}":row.get('id')
                  for row in ET.parse(APP/'res/values/public.xml').getroot().findall('public')}
    wrong_ids={k:v for k,v in baseline_ids.items() if ids.get(k)!=v}
    result=dict(sha256=receipt['sha256'], prior_classes=len(prior.classes), dex_classes=len(current.classes),
                old_only=sorted(prior.classes.keys()-current.classes.keys()),
                current_only=sorted(current.classes.keys()-prior.classes.keys()),
                made_by_d8=made_by_d8, leaked_shims=leaked_shims,
                native_declarations=len(current.natives), missing_jni=native_diff, new_native_signatures=signature_plan,
                references=references, sections=segments, oem_sources_unchanged=oem, queries=packages,
                provider_contract=providers, public_ids=len(baseline_ids), wrong_ids=wrong_ids)
    if task417:
        rename_rows,rename_names=class_renames()
        expected_classes={renamed_descriptor(name,rename_names) for name in prior.classes}
        if restoration:
            expected_classes=(expected_classes-set(policy['removed_classes']))|set(policy['added_classes'])
            result['reviewed_restoration_class_changes']=policy
        assert set(current.classes)==expected_classes, {
            'missing':sorted(expected_classes-current.classes.keys()),
            'unexpected':sorted(current.classes.keys()-expected_classes)}
        result['reviewed_class_renames']=rename_rows
        result['class_set_matches_reviewed_rename_map']=True
        with ZipFile(apk) as z, ZipFile(previous) as p:
            preserved=[name for name in z.namelist() if name.startswith('res/')]
            assert all(z.read(name)==p.read(name) for name in preserved)
            native_comparison={}
            for abi,row in receipt['native'].items():
                entry=f'lib/{abi}/librust_quickpic.so'
                before,after=p.read(entry),z.read(entry)
                prior_sha=hashlib.sha256(before).hexdigest()
                assert prior_sha==old_build['native'][abi]['sha256']
                native_comparison[abi]=dict(identical=before==after,prior_sha256=prior_sha,
                    candidate_sha256=row['sha256'],prior_bytes=len(before),candidate_bytes=len(after),
                    existing_exported_jni_abi_preserved=True,exported_jni_abi_unchanged=not added)
        result['binary_resource_entries_identical']=True
        result['native_elf_comparison']=native_comparison
        result['native_elf_changes']=[abi for abi,row in native_comparison.items() if not row['identical']]
        result['native_elf_change_reason']='reader_native/caller.rs JNI lookup class, member and descriptor literals follow the reviewed Java symbol renames; exported JNI ABI remains unchanged. Method-body scope is audited separately.'
    if restoration:
        result['native_elf_change_reason']='Original-operation Rust ports; prior JNI exports are preserved and explicit additional transport signatures are listed in the restoration policy.'
    if task418:
        assert not result['native_elf_changes']
        result['native_elf_change_reason']='Java bug fixes only; both native ELF files unchanged.'
    (evidence/'release-static-comparison.json').write_text(json.dumps(result,indent=2,ensure_ascii=False)+'\n')
    if task416:
        assert result['old_only'] == ['Lio/github/jason840709/quickpic/ae;'], result['old_only']
        with ZipFile(apk) as z, ZipFile(previous) as p:
            assert all(z.read(name)==p.read(name) for name in z.namelist()
                       if name.startswith(('lib/','res/')))
    assert not leaked_shims and not any(native_diff.values()) and all(oem.values()) and not wrong_ids
    assert not any(references[k] for k in references if k!='previous_private_platform_members'), references
    assert all('$$ExternalSynthetic' in n or n.startswith('Lj$/') for n in made_by_d8), made_by_d8
    print(f'{len(current.classes)} DEX classes, {len(current.natives)} JNI declarations, {len(baseline_ids)} stable resource IDs')
    print(json.dumps(segments,indent=2,sort_keys=True))


if __name__=='__main__':
    main(Path(sys.argv[1]).resolve(strict=True))
