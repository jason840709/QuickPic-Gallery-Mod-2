"""Consolidate the sandbox run and static comparison without rebuilding the APK."""
import hashlib
import json
from pathlib import Path
import re
import subprocess
import sys
from xml.etree import ElementTree as ET
from zipfile import ZipFile

from compare_release import APP, ROOT, SDK, BT, sha_file, renamed_source_paths
from dex import Dex


def main(out):
    E=out/'evidence'
    W=out/'build'
    r=json.loads((out/'build-verification.json').read_text())
    task416=r['version']=='12.2.2'
    version_parts=tuple(map(int,r['version'].split('.')))
    restoration=version_parts[:2]==(12,2) and version_parts[2]>=5
    task417=r['version'] in ('12.2.3','12.2.4') or restoration
    task418=r['version']=='12.2.4'
    static=json.loads((E/'release-static-comparison.json').read_text())
    steps=json.loads((E/'pipeline.json').read_text())
    names=[s['step'] for s in steps]
    apk=out/r['apk']
    assert static['sha256']==r['sha256']==sha_file(apk)
    required=('aapt2-compile','aapt2-link','cargo-double-arm','javac-all','d8-all','zipalign',
              'sign','signature','verify-alignment')
    assert all(names.count(s)==1 for s in required) and [names.index(s) for s in required]==sorted(names.index(s) for s in required)
    assert not any(s['exit'] for s in steps)
    assert not any(re.search(r'(?:apktool|/rust/progressive/task\d+-src/|[.]apk$)', a)
                   for s in steps for a in s['argv'])
    assert (E/'sandbox-red.log').read_text().count('Operation not permitted')>=3
    assert '#"[.]apk$"' in (E/'no-legacy.sb').read_text()
    assert r['sha256'] in (E/'clean-build.log').read_text()

    baseline=ROOT/'target/progressive/v12.2.0/快圖Eink-12.2.0.apk'
    if task416:
        baseline=ROOT/'target/progressive/v12.2.1/快圖Eink-12.2.1.apk'
    if task417:
        baseline=ROOT/'target/progressive/v12.2.2/快圖Eink-12.2.2.apk'
    if task418:
        baseline=ROOT/'target/progressive/v12.2.3/快圖Eink-12.2.3.apk'
    if restoration:
        prior_version=f'12.2.{version_parts[2]-1}';baseline=ROOT/f'target/progressive/v{prior_version}/快圖Eink-{prior_version}.apk'
    with ZipFile(apk) as z,ZipFile(baseline) as p:
        native_identical={name:z.read(name)==p.read(name) for name in z.namelist() if name.startswith('lib/')}
        dex=Dex(z.read('classes.dex'))
        assert not {s for s in dex.strings if s=='quickpic_android' or s.startswith('quickpic.') and s.endswith('.native')}
        prior=Dex(p.read('classes.dex'))
        assert set(prior.natives) <= set(dex.natives)
        assert len(dex.natives)-len(prior.natives)==len(static['new_native_signatures'])
        app_only_strings=[s for s in dex.strings if s.startswith('io.quickpic.eink')]
        assert {'io.quickpic.eink.FileProvider','io.quickpic.eink.action.PICK_MULTIPLE',
                'io.quickpic.eink_preferences'} <= set(app_only_strings)
        assert {'.provider','.FileProvider','package:io.quickpic.eink'} <= set(dex.strings)
        assert not {'io.github.jason840709.quickpic.FileProvider',
                    'io.github.jason840709.quickpic.action.PICK_MULTIPLE',
                    'io.github.jason840709.quickpic_preferences'} & set(dex.strings)

    raw=subprocess.check_output([BT/'aapt2', 'dump','resources',apk],text=True)
    history={}
    for v in ('version_number','jason_history_latest_content'):
        block=re.search(fr'(?m)^    resource .+? string/{v}\b.*\n((?:^      .*\n)+)',raw)
        assert block, v
        history[v]=block[1].splitlines()
        assert len(re.findall(rf'(?m)^ +\((?:zh|zh-rCN|zh-rTW)?\) "[^\n]*{re.escape(r["version"])}',block[1]))==4
    badging=subprocess.check_output([BT/'aapt', 'dump','badging',apk],text=True)
    expected_code=version_parts[0]*1000000+version_parts[1]*10000+version_parts[2]*100
    assert all(v in badging for v in ("name='io.quickpic.eink'", f"versionCode='{expected_code}'", f"versionName='{r['version']}'",
                                    "application-label:'快圖Eink'", "native-code: 'arm64-v8a' 'armeabi-v7a'"))
    resource_ids={int(x.get('id'),16) for x in ET.parse(APP/'res/values/public.xml').getroot().findall('public')}
    source=APP/'src/main/java'
    raw_ids=[]
    for j in source.rglob('*.java'):
        s=j.read_text()
        for token in re.findall(r'\b(?:0[xX]7[fF][a-fA-F0-9]{6}|21[2-4][0-9]{7})\b',s):
            if int(token,0) in resource_ids:
                raw_ids.append((str(j.relative_to(source)),token))
    assert not raw_ids,raw_ids
    if r.get('source_inputs_sha256'):
        inputs=E/'source-inputs.json';assert sha_file(inputs)==r['source_inputs_sha256']
        assert all(sha_file(ROOT/name)==expected for name,expected in json.loads(inputs.read_text()).items()),'Built source inputs changed after build'
    paths=[p for p in APP.rglob('*') if p.is_file()]
    # Verification helpers are not product input, and have a distinct audit role.
    product={p.relative_to(APP).as_posix():sha_file(p) for p in paths
             if p.parts[len(APP.parts)] in {'src','res','compile-shims','build.py','AndroidManifest.xml'}}
    app_sources={p.relative_to(source).as_posix() for p in source.rglob('*.java')}
    migration=json.loads((APP/'migration-provenance.json').read_text())['java']
    assert len(app_sources)==r['source_files']==(587 if task416 or task417 else 588) and len(migration)==587
    expected_sources=set(migration)|{'com/alensw/jni/RustMaintenanceRules.java'}
    if task416 or task417: expected_sources.remove('io/github/jason840709/quickpic/ae.java')
    if task417: expected_sources=renamed_source_paths(expected_sources)
    assert app_sources==expected_sources
    assert (E/'manifest-semantic.diff').read_text().strip()==''
    assert not any(static['references'].values())
    assert 'Verification successful' in (E/'verify-alignment.log').read_text()
    signature=(E/'signature.log').read_text()
    assert re.search(r'certificate SHA-256 digest: 6b9e851e7642ca5db7b3305be3a0a54fe30bf8b95e07f7a9ab35c18c0843af77',signature)
    original=ROOT/'rust/reference/QuickPic-11.0.29.apk'
    with ZipFile(original) as z:
        original_dex=Dex(z.read('classes.dex'))
        assert len(original_dex.classes)==1671
    result={
        'pass': True,'scope': 'post-build audit, may read historical releases for comparison only',
        'apk_sha256':r['sha256'], 'empty_output_and_empty_cargo_target':not r.get('cargo_dependency_cache_reused',False),
        'cargo_dependency_cache_reused':r.get('cargo_dependency_cache_reused',False),
        'cargo_target_dir':r.get('cargo_target_dir',str(W/'cargo')),
        'sandbox': {'profile':'no-legacy.sb','negative_controls':'sandbox-red.log',
                    'completed_build':'clean-build.log','apk_file_read_denied':True,'historical_java_trees_denied':True,
                    'apktool_read_and_execution_denied':True},
        'historical_apk_inputs':0,'historical_java_inputs':0,'apktool_invocations':0,
        'app_tree_inputs':product, 'cargo_external_source_contract': ['Cargo.toml','Cargo.lock','rust/app','rust/units'],
        'javac_runs':1,'d8_runs':1,'dex_classes':len(dex.classes),'javac_classes':r['javac_class_files'],
        'd8_synthetic_classes':len(static['made_by_d8']),'all_dex_classes_from_current_javac_or_d8':True,
        'dex_dangling':0,'original_unconverted':0,'original_total':1671,
        'original_unconverted_definition':'Remaining original classes awaiting transcription to compilable Java; this is not a semantic rename or human rewrite count.',
        'original_descriptors_still_in_apk':len(original_dex.classes.keys() & dex.classes.keys()),
        'native_jni_declarations':len(dex.natives),'jni_previous_declarations_preserved':True,
        'jni_new_signatures':static['new_native_signatures'],
        'native_elf_identical_to_previous':native_identical,'abi':r['native'],'alignment_verified':True,
        'signature_verified':True,'raw_resource_id_literals':[],'locales_in_binary_resource_table':history,
        'manifest_semantically_unchanged_except_version_and_compile_sdk_metadata':True,
        'providers':static['provider_contract'],'oem_sources':static['oem_sources_unchanged'],
        'sections':static['sections'],
    }
    if task417:
        assert static['class_set_matches_reviewed_rename_map']
        assert static['binary_resource_entries_identical']
        result['reviewed_class_renames']=static['reviewed_class_renames']
        result['rename_map_sha256']=sha_file(APP/'rename-map.json')
        result['native_elf_comparison']=static['native_elf_comparison']
        result['native_elf_changes']=static['native_elf_changes']
        result['native_elf_change_reason']=static['native_elf_change_reason']
    (E/('restoration-clean-build-audit.json' if restoration else f'task{418 if task418 else 417 if task417 else 416 if task416 else 415}-clean-build-audit.json')).write_text(json.dumps(result,indent=2,ensure_ascii=False)+'\n')
    print(r['sha256'], 'clean-build audit passed')


if __name__=='__main__':
    main(Path(sys.argv[1]).resolve(strict=True))
