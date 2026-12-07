#!/opt/anaconda3/bin/python
"""Build QuickPic from source. No APK, DEX or shared library is a build input."""
import argparse
from contextlib import contextmanager
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess as sp
import sys
from xml.etree import ElementTree as ET
from zipfile import ZipFile, ZIP_STORED, ZIP_DEFLATED

APP = Path(__file__).resolve().parent
ROOT = APP.parent
SDK = Path('/opt/homebrew/share/android-commandlinetools')
CARGO_HOME = Path('/Users/jason/Rust/.cargo')
SHARED_ENV = Path('/Users/jason/Rust/env.sh')
CHECK = Path('/Volumes/ACASIS/codex/00_整理與交接/NTFS當機共通原因_2026-11-13/ntfs-operation-check.py')
PIN = '285f6c877b0bdd3986b4549a0157f9ffcb653cecdf107837c19c8af1ceff37da'
ABIS = {'arm64-v8a': ('aarch64-linux-android', 'aarch64-linux-android21-clang', 183, 2),
        'armeabi-v7a': ('armv7-linux-androideabi', 'armv7a-linux-androideabi21-clang', 40, 1)}
CERT = '6b9e851e7642ca5db7b3305be3a0a54fe30bf8b95e07f7a9ab35c18c0843af77'


def digest(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()


def java_environment(work):
    env = dict(os.environ)
    for k in ('JAVA_TOOL_OPTIONS', '_JAVA_OPTIONS', 'JDK_JAVA_OPTIONS', 'JDK_JAVAC_OPTIONS',
              'CLASSPATH', 'RUSTFLAGS', 'CARGO_ENCODED_RUSTFLAGS', 'RUSTC_WRAPPER',
              'RUSTC_WORKSPACE_WRAPPER', 'RUSTUP_TOOLCHAIN'):
        env.pop(k, None)
    temp = work / 'temp'
    for p in (temp, work / 'java-home', work / 'android-user'):
        p.mkdir()
    env.update(TMPDIR=str(temp)+'/', ANDROID_USER_HOME=str(work/'android-user'),
               JAVA_TOOL_OPTIONS=f'-Xmx768m -XX:-UsePerfData -XX:+DisableAttachMechanism '
                                 f'-Djava.io.tmpdir={temp} -Duser.home={work/"java-home"}')
    return env


@contextmanager
def ndk_tools(options, run, work):
    if options.ndk_bin:
        yield options.ndk_bin.resolve(strict=True)
        return
    image = options.ndk_image.resolve(strict=True)
    if image == ROOT/'tools/android-ndk-r30-darwin.dmg' and digest(image) != PIN:
        raise RuntimeError('Local r30 NDK image checksum mismatch')
    mount = work/'ndk-mount'
    mount.mkdir()
    run('ndk-attach', ['/usr/bin/hdiutil', 'attach', '-readonly', '-nobrowse',
                       '-noautoopen', '-mountpoint', mount, image])
    try:
        candidates = list(mount.glob('AndroidNDK*.app/Contents/NDK/toolchains/llvm/prebuilt/*/bin'))
        if len(candidates) != 1:
            raise RuntimeError('Expected one NDK LLVM bin directory')
        yield candidates[0]
    finally:
        run('ndk-detach', ['/usr/bin/hdiutil', 'detach', mount])
        mount.rmdir()


def pack(resources, dex, libraries, destination):
    with ZipFile(resources) as original, ZipFile(destination, 'w', compression=ZIP_DEFLATED, compresslevel=9) as out:
        for row in original.infolist():
            compression = ZIP_STORED if row.filename == 'resources.arsc' or row.filename.endswith('.png') else ZIP_DEFLATED
            out.writestr(row.filename, original.read(row), compress_type=compression)
        out.writestr('classes.dex', dex.read_bytes())
        for abi, library in libraries.items():
            out.writestr(f'lib/{abi}/librust_quickpic.so', library.read_bytes(), compress_type=ZIP_STORED)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--out-dir', type=Path, required=True, help='New or empty output directory')
    parser.add_argument('--sdk', type=Path, default=SDK)
    parser.add_argument('--cargo-target-dir', type=Path, help='Project-local shared Cargo cache; no historical APK/DEX inputs')
    ndk = parser.add_mutually_exclusive_group()
    ndk.add_argument('--ndk-bin', type=Path, help='Existing NDK LLVM bin directory')
    ndk.add_argument('--ndk-image', type=Path, default=ROOT/'tools/android-ndk-r30-darwin.dmg')
    parser.add_argument('--keystore', type=Path)
    parser.add_argument('--pass-file', type=Path)
    args = parser.parse_args()
    if bool(args.keystore) != bool(args.pass_file):
        parser.error('--keystore and --pass-file must be supplied together')
    out = args.out_dir.absolute()
    if out != out.resolve() or not out.is_relative_to(ROOT) or out == ROOT or out.is_relative_to(APP):
        parser.error('Select a real project output path outside app/')
    if out.exists() and any(out.iterdir()):
        parser.error('--out-dir must be empty')
    cargo_target = args.cargo_target_dir.absolute() if args.cargo_target_dir else out/'build/cargo'
    if args.cargo_target_dir and (cargo_target != cargo_target.resolve() or not cargo_target.is_relative_to(ROOT/'target') or cargo_target == ROOT/'target'):
        parser.error('--cargo-target-dir must be a real project target subdirectory')
    protected = (ROOT/'target/clean-android-app', ROOT/'target/device-comparison-pair-9eda9cce', ROOT/'target/phase4-baseline-comparison')
    if any(cargo_target.is_relative_to(path) for path in protected):
        parser.error('Protected historical products are not Cargo cache locations')
    cargo_cache_reused = cargo_target.is_dir() and any(cargo_target.iterdir())
    out.mkdir(parents=True, exist_ok=True)
    work, evidence = out/'build', out/'evidence'
    work.mkdir()
    evidence.mkdir()
    env = java_environment(work)
    sequence = []

    def source_inputs():
        paths = {ROOT/'Cargo.toml', ROOT/'Cargo.lock', APP/'AndroidManifest.xml', APP/'build.py'}
        for directory in (APP/'src', APP/'res', APP/'compile-shims', ROOT/'rust/app', ROOT/'rust/units'):
            for path in directory.rglob('*'):
                if path.is_file() and 'target' not in path.relative_to(ROOT).parts:
                    paths.add(path)
        return {str(path.relative_to(ROOT)):digest(path) for path in sorted(paths)}

    source_before = source_inputs()
    (evidence/'source-inputs.json').write_text(json.dumps(source_before,indent=2)+'\n')

    def run(label, arguments, environment=env, *, redact=False):
        argv = list(map(str, arguments))
        log = evidence/(label+'.log')
        print(label, flush=True)
        with log.open('wb') as trace:
            rc = sp.run(argv, cwd=ROOT, env=environment, stdout=trace, stderr=sp.STDOUT).returncode
        sequence.append({'step': label, 'exit': rc,
                         'argv': [argv[0], '[signing arguments omitted]'] if redact else argv})
        if rc:
            raise RuntimeError(f'{label} exited {rc}; see {log}')
        return log.read_text(errors='replace')

    try:
        for intent in ('hardlink-lock', 'hardlink-unlink'):
            writable = (work, work/'temp', cargo_target, cargo_target/'.rustc_info.json',
                        cargo_target/'aarch64-linux-android/release/.cargo-lock',
                        cargo_target/'armv7-linux-androideabi/release/.cargo-lock',
                        CARGO_HOME/'.package-cache', CARGO_HOME/'.package-cache-mutate',
                        CARGO_HOME/'.global-cache', work/'ndk-mount')
            if CHECK.is_file():
                run('preflight-'+intent, [sys.executable, '-B', CHECK, '--intent', intent,
                                        *[item for p in writable for item in ('--path', p)]])
            elif str(ROOT).startswith('/Users/jason/'):
                raise RuntimeError('Shared NTFS preflight checker unavailable')
        manifest = ET.parse(APP / "AndroidManifest.xml").getroot()
        version = manifest.attrib["{http://schemas.android.com/apk/res/android}versionName"]
        sdk = args.sdk.resolve(strict=True)
        bt = sdk/'build-tools/36.0.0'
        platform = sdk/'platforms/android-36/android.jar'
        res, generated = work/'resource-base.zip', work/'generated'
        compiled_res = work/'compiled-res.zip'
        run('aapt2-compile', [bt/'aapt2', 'compile', '--no-crunch', '--dir', APP/'res', '-o', compiled_res])
        run('aapt2-link', [bt/'aapt2', 'link', '-I', platform, '--manifest', APP/'AndroidManifest.xml',
                         '--java', generated, '--emit-ids', evidence/'resource-ids.txt', '-0', 'png',
                         '-o', res, compiled_res])
        cargo_env = dict(env)
        if SHARED_ENV.is_file():
            values = sp.check_output(['/bin/sh','-c','. "$1"; env -0','build-env',SHARED_ENV],env=env)
            cargo_env.update(x.split('=', 1) for x in values.decode().split('\0') if '=' in x)
        cargo_env.update(TMPDIR=env['TMPDIR'], CARGO_INCREMENTAL='0', CARGO_BUILD_JOBS='4',
                         CARGO_TARGET_DIR=str(cargo_target), RUSTUP_AUTO_INSTALL='0')
        cargo = Path(cargo_env.get('CARGO_HOME', str(Path.home()/'.cargo')))/'bin/cargo'
        libraries, native = {}, {}
        with ndk_tools(args, run, work) as llvm:
            for target, clang, _, _ in ABIS.values():
                prefix = 'CARGO_TARGET_'+target.upper().replace('-', '_')
                cargo_env[prefix+'_LINKER'] = str(llvm/clang)
                cargo_env[prefix+'_RUSTFLAGS'] = (
                    '-C link-arg=-Wl,-z,max-page-size=16384 -C link-arg=-Wl,-z,common-page-size=16384 '
                    f'--remap-path-prefix={ROOT}=quickpic --remap-path-prefix={cargo.parent.parent}=rust-registry '
                    f'--remap-path-prefix={cargo_env.get("RUSTUP_HOME", str(Path.home()/".rustup"))}=rust-toolchain')
            run('cargo-double-arm', [cargo, 'build', '--release', '--offline', '--locked', '-p',
                                    'quickpic_android', '--manifest-path', ROOT/'Cargo.toml',
                                    *[x for target,*_ in ABIS.values() for x in ('--target', target)]], cargo_env)
            exports_by_abi = {}
            for abi, (target, _, machine, elf_class) in ABIS.items():
                src = cargo_target/target/'release/libquickpic_android.so'
                library = work/(abi+'.so')
                run('strip-'+abi, [llvm/'llvm-strip', '--strip-all', '-o', library, src])
                elf = run('elf-'+abi, [llvm/'llvm-readelf', '-l', '-S', '--dyn-syms', '--wide', library])
                data = library.read_bytes()
                loads = [line.split() for line in elf.splitlines() if line.lstrip().startswith('LOAD ')]
                if (data[:6] != bytes((127,69,76,70,elf_class,1)) or int.from_bytes(data[18:20], 'little') != machine
                    or not loads or any(int(row[-1],0)!=16384 or (int(row[1],0)-int(row[2],0))%16384 for row in loads)
                    or re.search(r'\.(?:symtab|strtab)\b', elf)):
                    raise RuntimeError(f'{abi}: incorrect ELF architecture, strip or alignment')
                exports = {fields[-1] for line in elf.splitlines() if (fields:=line.split())
                           and len(fields)>=8 and fields[-1].startswith('Java_') and fields[-2]!='UND'
                           and fields[3:6]==['FUNC','GLOBAL','DEFAULT']}
                expected_exports=121 if tuple(map(int,version.split("."))) >= (12,2,6) else 118
                if len(exports) != expected_exports:
                    raise RuntimeError(f'{abi}: expected {expected_exports} defined JNI exports, found {len(exports)}')
                libraries[abi] = library
                exports_by_abi[abi] = exports
                native[abi] = {'sha256': digest(library), 'bytes': len(data), 'jni_exports': sorted(exports),
                               'load_alignments': [int(row[-1],0) for row in loads]}
            if len({frozenset(x) for x in exports_by_abi.values()})!=1:
                raise RuntimeError('JNI exports differ between ABIs')
        sources = sorted((APP/'src/main/java').rglob('*.java'))
        shims, classes, dexdir = work/'sdk-shims.jar', work/'classes', work/'dex'
        classes.mkdir()
        dexdir.mkdir()
        for p in (*sources, *APP.joinpath('res').rglob('*')):
            if p.is_symlink():
                raise RuntimeError(f'Symbolic link is not an app input: {p}')
        run('compile-sdk-shims', [sys.executable, '-B', APP/'compile-shims/generate.py', platform, shims])
        java_inputs = work/'javac.args'
        java_inputs.write_text(''.join(f'"{p}"\n' for p in (*sources, *sorted(generated.rglob('R.java')))))
        run('javac-all', ['javac', '--release', '8', '-encoding', 'UTF-8', '-proc:none', '-Xlint:-options',
                         '-cp', f'{shims}{os.pathsep}{platform}', '-d', classes, '@'+str(java_inputs)])
        built = sorted(classes.rglob('*.class'))
        # R constants are inlined by javac. Use complete compiled program classes with no SDK definitions.
        program = work/'javac-program.jar'
        with ZipFile(program, 'w', ZIP_DEFLATED) as jar:
            for path in built:
                jar.write(path, path.relative_to(classes).as_posix())
        run('d8-all', ['java', '-cp', bt/'lib/d8.jar', 'com.android.tools.r8.D8', '--release', '--min-api',
                       '21', '--lib', platform, '--output', dexdir, program])
        dex = dexdir/'classes.dex'
        if list(dexdir.iterdir()) != [dex]:
            raise RuntimeError('Expected exactly one classes.dex')
        unsigned, aligned, signed = (work/f'{p}.zip' for p in ('unsigned','aligned','signed'))
        pack(res, dex, libraries, unsigned)
        run('zipalign', [bt/'zipalign', '-P', '16', '4', unsigned, aligned])
        candidate = aligned
        if args.keystore:
            run('sign', ['java','-jar',bt/'lib/apksigner.jar','sign','--ks',args.keystore,
                         '--ks-pass','file:'+str(args.pass_file),'--v4-signing-enabled','false',
                         '--out',signed,aligned], redact=True)
            verify = run('signature', ['java','-jar',bt/'lib/apksigner.jar','verify','--verbose','--print-certs',signed])
            if 'certificate SHA-256 digest: '+CERT not in verify or 'v2 scheme (APK Signature Scheme v2): true' not in verify:
                raise RuntimeError('Incorrect release certificate or missing APK v2 signature')
            candidate = signed
        run('verify-alignment', [bt/'zipalign', '-c', '-P', '16', '-v', '4', candidate])
        name = '快圖Eink-'+version+('' if args.keystore else '-unsigned')+'.apk'
        if source_inputs() != source_before:
            raise RuntimeError('Source inputs changed during build')
        report = {'version':version, 'apk':name, 'sha256':digest(candidate), 'bytes':candidate.stat().st_size,
                  'signed':bool(args.keystore), 'source_files':len(sources), 'javac_class_files':len(built),
                  'dex_sha256':digest(dex), 'native':native,
                  'cargo_target_dir':str(cargo_target), 'cargo_dependency_cache_reused':cargo_cache_reused,
                  'source_inputs_sha256':digest(evidence/'source-inputs.json')}
        candidate.replace(out/name)
        (out/'build-verification.json').write_text(json.dumps(report, indent=2, ensure_ascii=False)+'\n')
        print(f'{name}: {report["bytes"]} B  {report["sha256"]}', flush=True)
    finally:
        (evidence/'pipeline.json').write_text(json.dumps(sequence, indent=2, ensure_ascii=False)+'\n')


if __name__ == '__main__':
    main()
