"""Verify that post-build Javadoc corrections leave the compiled product unchanged."""
import json
from pathlib import Path
import subprocess as sp
import sys

from compare_release import APP, ROOT, SDK, sha_file


def main(out):
    build, evidence = out/'build', out/'evidence'
    changed = json.loads((evidence/'javadoc-post-build-source-delta.json').read_text())
    audited = json.loads((evidence/'task415-clean-build-audit.json').read_text())['app_tree_inputs']
    assert all(sha_file(APP/p)==(changed[p]['source_sha256'] if p in changed else expected)
               for p,expected in audited.items())
    assert all(v['built_sha256']==audited[k] for k,v in changed.items())
    classes = build/'javadoc-validation'
    classes.mkdir()
    sdk = SDK/'platforms/android-36/android.jar'
    sp.run(['javac','--release','8','-encoding','UTF-8','-proc:none','-Xlint:-options',
            '-cp',f"{build/'sdk-shims.jar'}:{sdk}",'-d',classes,'@'+str(build/'javac.args')],
            cwd=ROOT, check=True)
    binaries = [{p.relative_to(folder).as_posix():sha_file(p) for p in folder.rglob('*.class')}
                for folder in (build/'classes',classes)]
    assert binaries[0]==binaries[1], sorted(k for k in binaries[0].keys()|binaries[1].keys()
                                              if binaries[0].get(k)!=binaries[1].get(k))[:30]
    (evidence/'source-javadoc-validation.json').write_text(json.dumps({
        'class_bytes_identical':True, 'classes':len(binaries[0]), 'source_changes':changed,
    }, indent=2)+'\n')


if __name__=='__main__':
    main(Path(sys.argv[1]).resolve(strict=True))
