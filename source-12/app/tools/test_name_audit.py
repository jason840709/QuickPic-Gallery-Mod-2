"""Behavior tests for symbol edits; fixtures never use Android or historical Java."""
import json
import os
from pathlib import Path
import subprocess as sp
import shutil
import unittest

ROOT = Path(__file__).resolve().parents[2]
WORK = ROOT/'tmp/task417/tool-tests'
DRIVER = ROOT/'app/tools/name_audit.py'
JDK = Path('/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin')
PYTHON = '/opt/anaconda3/bin/python'


class SymbolRenameTest(unittest.TestCase):
    def setUp(self):
        if WORK.exists():
            shutil.rmtree(WORK)
        self.source = WORK/'input'
        self.source.mkdir(parents=True)
        self.temp = WORK/'temp'
        self.temp.mkdir()
        self.environment = dict(os.environ, TMPDIR=str(self.temp)+'/',
            JAVA_TOOL_OPTIONS=f'-Xmx512m -XX:-UsePerfData -XX:+DisableAttachMechanism '
                              f'-Djava.io.tmpdir={self.temp} -Duser.home={WORK / "jvm-home"}')

    def fixture(self, files):
        for relative, text in files.items():
            path = self.source/relative
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(text)
        self.original = {p.relative_to(self.source):p.read_bytes() for p in self.source.rglob('*.java')}

    def row(self, file, old, new, declaration):
        matches = [n for n,line in enumerate((self.source/file).read_text().splitlines(),1)
                   if declaration in line]
        self.assertEqual(len(matches),1,(file,declaration,matches))
        return dict(file=file, line=matches[0], old=old, new=new)

    def rename(self, mapping):
        plan = WORK/'map.json'
        plan.write_text(json.dumps(mapping))
        result = sp.run([PYTHON,'-B',str(DRIVER),'--source',str(self.source),
                         '--work',str(WORK/'tool'),'--out',str(WORK/'audit.json'),
                         '--mapping',str(plan),'--destination',str(WORK/'renamed'),
                         '--no-android'], env=self.environment, capture_output=True,text=True)
        self.assertEqual(self.original,
            {p.relative_to(self.source):p.read_bytes() for p in self.source.rglob('*.java')},
            'A failed or staged rename must never modify its input tree')
        return result

    def assertAccepted(self, result):
        self.assertEqual(result.returncode,0,result.stdout+result.stderr)

    def assertRejected(self, result, diagnostic):
        self.assertNotEqual(result.returncode,0,'Unsafe rename was accepted:\n'+result.stdout+result.stderr)
        self.assertRegex(result.stderr,diagnostic,'Rejection must identify the actual unsafe rename')
        self.assertNotIn('NullPointerException',result.stderr)

    def runJava(self, main, source=None):
        source = source or WORK/'renamed'
        classes = WORK/('classes-original' if source==self.source else 'classes-renamed')
        classes.mkdir(exist_ok=True)
        result = sp.run([str(JDK/'javac'),'--release','8','-d',str(classes),
                         *map(str,sorted(source.rglob('*.java')))], env=self.environment,
                         capture_output=True,text=True)
        self.assertEqual(result.returncode,0,result.stdout+result.stderr)
        result = sp.run([str(JDK/'java'),'-cp',str(classes),main],env=self.environment,
                        capture_output=True,text=True)
        self.assertEqual(result.returncode,0,result.stdout+result.stderr)
        return result.stdout.strip()

    def test_resolves_shadowing_overrides_overloads_and_constructors(self):
        self.fixture({'p/a.java':'''package p;
public class a {
 public int x = 7;
 public a() {}
 public int f(int x) { return x + this.x; }
 public int f(String x) { return x.length(); }
}
''', 'p/Child.java':'''package p;
class Child extends a {
 @Override public int f(int y) { return super.f(y); }
 public static void main(String[] args) throws Exception {
  a value = new Child();
  if(value.f(2)!=9 || value.f("abc")!=3) throw new AssertionError();
  java.util.function.IntUnaryOperator call = value::f;
  if(call.applyAsInt(2)!=9) throw new AssertionError();
  System.out.println(Class.forName("p.a").getName());
 }
}
'''})
        mapping = [self.row('p/a.java','a','Counter','public class a'),
                   self.row('p/a.java','x','baseValue','public int x'),
                   self.row('p/a.java','f','addBase','public int f(int x)'),
                   self.row('p/a.java','x','increment','public int f(int x)')]
        self.assertAccepted(self.rename(mapping))
        renamed=(WORK/'renamed/p/Counter.java').read_text()
        self.assertIn('addBase(int increment)',renamed)
        self.assertIn('increment + this.baseValue',renamed)
        self.assertIn('int f(String x)',renamed)
        self.assertIn('addBase(int y)',(WORK/'renamed/p/Child.java').read_text())
        self.assertEqual(self.runJava('p.Child'),'p.Counter')

    def test_constructor_method_references_and_this_super_chains_keep_behavior(self):
        # Renaming the file also moves it in javac's sorted compilation-unit order.
        self.fixture({'p/a.java':'''package p;
public class a {
 final int value;
 public a() { this(7); }
 public a(int value) { this.value=value; }
}
''', 'p/Child.java':'''package p;
class Child extends a {
 Child() { super(); }
}
''', 'p/Main.java':'''package p;
class Main {
 public static void main(String[] args) {
  java.util.function.Supplier<a> empty = a::new;
  java.util.function.IntFunction<a> sized = a::new;
  System.out.println(empty.get().value+":"+sized.apply(9).value+":"+new Child().value);
 }
}
'''})
        self.assertEqual(self.runJava('p.Main',self.source),'7:9:7')
        self.assertAccepted(self.rename([self.row('p/a.java','a','Counter','public class a')]))
        self.assertEqual(self.runJava('p.Main'),'7:9:7')

    def nestedReflectionFixture(self):
        self.fixture({'p/Outer.java':'''package p;
public class Outer {
 public static class Inner {}
}
''', 'p/Main.java':'''package p;
class Main {
 public static void main(String[] args) throws Exception {
  System.out.println(Class.forName("p.Outer$Inner").getName());
 }
}
'''})

    def test_class_for_name_updates_nested_binary_name_when_only_outer_is_renamed(self):
        self.nestedReflectionFixture()
        self.assertAccepted(self.rename([self.row('p/Outer.java','Outer','Container','public class Outer')]))
        self.assertEqual(self.runJava('p.Main'),'p.Container$Inner')

    def test_class_for_name_updates_all_renamed_enclosing_types(self):
        self.nestedReflectionFixture()
        self.assertAccepted(self.rename([
            self.row('p/Outer.java','Outer','Container','public class Outer'),
            self.row('p/Outer.java','Inner','Node','public static class Inner')]))
        self.assertEqual(self.runJava('p.Main'),'p.Container$Node')

    def test_rejects_field_rename_capturing_an_unqualified_reference(self):
        self.fixture({'p/Main.java':'''package p;
class Main {
 int x=7;
 int value() { int baseValue=11; return x+baseValue; }
 public static void main(String[] args) { System.out.println(new Main().value()); }
}
'''})
        self.assertEqual(self.runJava('p.Main',self.source),'18')
        self.assertRejected(self.rename([self.row('p/Main.java','x','baseValue','int x=7;')]), 'Reference rebinding')

    def test_rejects_parameter_rename_capturing_an_unqualified_field(self):
        self.fixture({'p/Main.java':'''package p;
class Main {
 int baseValue=7;
 int value(int increment) { return baseValue+increment; }
 public static void main(String[] args) { System.out.println(new Main().value(11)); }
}
'''})
        self.assertEqual(self.runJava('p.Main',self.source),'18')
        self.assertRejected(self.rename([
            self.row('p/Main.java','increment','baseValue','int value(int increment)')]), 'Reference rebinding')

    def test_rejects_rename_that_rebinds_an_unchanged_overload_call(self):
        self.fixture({'p/Main.java':'''package p;
class Main {
 String old(String value) { return "specific"; }
 String route(Object value) { return "original"; }
 String choose() { return route("value"); }
 public static void main(String[] args) { System.out.println(new Main().choose()); }
}
'''})
        self.assertEqual(self.runJava('p.Main',self.source),'original')
        self.assertRejected(self.rename([self.row('p/Main.java','old','route','String old(String value)')]), 'Reference rebinding')

    def test_rejects_a_new_override_even_when_static_reference_targets_do_not_change(self):
        self.fixture({'p/Main.java':'''package p;
class Base { String value() { return "base"; } }
class Child extends Base { String old() { return "child"; } }
class Main {
 public static void main(String[] args) { Base value=new Child(); System.out.println(value.value()); }
}
'''})
        self.assertEqual(self.runJava('p.Main',self.source),'base')
        self.assertRejected(self.rename([self.row('p/Main.java','old','value','String old()')]), '[Oo]verride')

    def test_rejects_same_owner_field_collision(self):
        self.fixture({'p/Main.java':'''package p;
class Main {
 int first=3;
 int second=4;
}
'''})
        self.assertRejected(self.rename([self.row('p/Main.java','first','second','int first=3;')]), '[Cc]ollision|Attribution failed')

    def test_overloaded_static_import_preserves_both_calls_or_fails_closed(self):
        self.fixture({'p/Holder.java':'''package p;
public class Holder {
 public static int f(int value) { return value+1; }
 public static int f(String value) { return value.length(); }
}
''', 'p/Main.java':'''package p;
import static p.Holder.f;
class Main {
 public static void main(String[] args) { System.out.println(f(2)+":"+f("abc")); }
}
'''})
        self.assertEqual(self.runJava('p.Main',self.source),'3:3')
        result=self.rename([self.row('p/Holder.java','f','increment','public static int f(int value)')])
        if result.returncode==0:
            self.assertEqual(self.runJava('p.Main'),'3:3')
        else:
            # A rejected stage must never be treated as a successful plan. In
            # particular, an import referring to both overloads cannot silently
            # redirect the unchanged string call to a different overload.
            self.assertIn('Attribution failed',result.stderr)


if __name__=='__main__':
    unittest.main()
