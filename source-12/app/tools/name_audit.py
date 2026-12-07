#!/opt/anaconda3/bin/python
"""Offline javac AST/symbol audit and staged rename. Uses only installed JDK/SDK."""
import argparse
import json
import os
from pathlib import Path
import subprocess as sp
import xml.etree.ElementTree as ET

APP=Path(__file__).resolve().parents[1]
ROOT=APP.parent
SDK=Path('/opt/homebrew/share/android-commandlinetools')
JDK=Path('/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin')

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source',type=Path,default=APP/'src/main/java')
    parser.add_argument('--work',type=Path,required=True)
    parser.add_argument('--out',type=Path,required=True)
    parser.add_argument('--mapping',type=Path)
    parser.add_argument('--destination',type=Path)
    parser.add_argument('--no-android',action='store_true')
    parser.add_argument('--bridge-scope',type=Path,help='Explicit fully qualified owner class names, one per line')
    args=parser.parse_args()
    work=args.work.resolve(); work.mkdir(parents=True,exist_ok=True)
    temp=work/'temp'; temp.mkdir(exist_ok=True)
    env=dict(os.environ,TMPDIR=str(temp)+'/',JAVA_TOOL_OPTIONS=f'-Xmx768m -XX:-UsePerfData -XX:+DisableAttachMechanism -Djava.io.tmpdir={temp}')
    def run(argv):sp.run(list(map(str,argv)),check=True,env=env)
    classes=work/'tool-classes'; classes.mkdir(exist_ok=True)
    tool=APP/'tools/SymbolNames.java'
    if not (classes/'SymbolNames.class').exists() or (classes/'SymbolNames.class').stat().st_mtime<tool.stat().st_mtime:
        run([JDK/'javac','-d',classes,tool])
    cp=''
    if not args.no_android:
        platform=SDK/'platforms/android-36/android.jar'
        shim=work/'sdk-shims.jar'
        generated=work/'generated'
        if not shim.exists():run(['/opt/anaconda3/bin/python','-B',APP/'compile-shims/generate.py',platform,shim])
        if not generated.exists():
            run([SDK/'build-tools/36.0.0/aapt2','compile','--no-crunch','--dir',APP/'res','-o',work/'resources.zip'])
            run([SDK/'build-tools/36.0.0/aapt2','link','-I',platform,'--manifest',APP/'AndroidManifest.xml','--java',generated,'-o',work/'resource-base.zip',work/'resources.zip'])
            resource_classes=work/'resource-classes';resource_classes.mkdir()
            run([JDK/'javac','--release','8','-d',resource_classes,*generated.rglob('R.java')])
        cp=os.pathsep.join(map(str,[shim,platform,work/'resource-classes']))
    argv=[JDK/'java','-cp',classes,'SymbolNames',args.source.resolve(),cp,args.out.resolve()]
    if args.bridge_scope:
        if not args.destination:parser.error('--bridge-scope requires --destination')
        argv.extend(['--bridges',args.bridge_scope.resolve(),args.destination.resolve()])
    elif args.mapping:
        rows=json.loads(args.mapping.read_text())
        tsv=work/'mapping.tsv'
        tsv.write_text(''.join('\t'.join(str(r[k]) for k in ('file','line','old','new'))+'\n' for r in rows))
        argv.append(tsv)
        if args.destination:argv.append(args.destination.resolve())
    run(argv)
    data=json.loads(args.out.read_text())
    if args.bridge_scope:
        print('Removed bridges:',len(data['removed']))
        return
    # Non-Java contracts are reported with exact file and attribute references.
    contracts=[]
    if not args.no_android:
        for path in [APP/'AndroidManifest.xml',*sorted((APP/'res').rglob('*.xml'))]:
            for node in ET.parse(path).getroot().iter():
                for key,value in node.attrib.items():
                    if key.endswith(('name','class','onClick')) or '.' in node.tag:
                        contracts.append(dict(file=str(path.relative_to(ROOT)),tag=node.tag,attribute=key,value=value))
        data['xml_contracts']=contracts
        data['jni_bindings']=[dict(file=str(p.relative_to(ROOT)),line=n,text=line.strip())
            for area in (ROOT/'rust/app/src',ROOT/'rust/units') for p in area.rglob('*.rs')
            for n,line in enumerate(p.read_text().splitlines(),1)
            if any(token in line for token in ('com/alensw/','Lcom/alensw/',
                'get_field','get_static_field','get_method_id','get_static_method_id','call_method','call_static_method'))]
        roots=[APP/'verification',ROOT/'rust/progressive/tests']
        data['probe_references']=[dict(file=str(p.relative_to(ROOT)),line=n,text=line.strip())
            for root in roots for p in root.rglob('*') if p.is_file() and p.suffix in ('.py','.java','.sh')
            for n,line in enumerate(p.read_text(errors='replace').splitlines(),1)
            if any(token in line for token in ('getDeclaredField','getDeclaredMethod','getMethod(', 'Class.forName','com.alensw.ui.c.dp','com.alensw.ui.c.bf','com.alensw.ui.c.z','com.alensw.a.ao','com.alensw.a.at','com.alensw.a.bc'))]
    args.out.write_text(json.dumps(data,indent=2,ensure_ascii=False)+'\n')
    print(json.dumps(dict(javac_errors=data['javac_errors'],short_counts=data['short_counts'],declarations=len(data['declarations'])),ensure_ascii=False))

if __name__=='__main__':main()
