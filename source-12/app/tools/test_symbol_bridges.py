"""Forwarder cleanup must preserve assignment results, side-effect order and dispatch."""
import json
import os
import shutil
import subprocess as sp
import unittest
from pathlib import Path

ROOT=Path(__file__).resolve().parents[2]
W=ROOT/'tmp/task417/bridge-tests'
JDK=Path('/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin')


class BridgeTest(unittest.TestCase):
 def setUp(self):
  if W.exists():
   shutil.rmtree(W)
  self.source=W/'input/p'
  self.source.mkdir(parents=True)
  self.env=dict(os.environ,TMPDIR=str(W)+'/',
    JAVA_TOOL_OPTIONS=f'-Xmx512m -XX:-UsePerfData -XX:+DisableAttachMechanism -Djava.io.tmpdir={W}')

 def rewrite(self,files):
  for name,source in files.items():
   (self.source/name).write_text(source)
  scope=W/'scope.txt'
  scope.write_text('p.Owner\n')
  cmd=['/opt/anaconda3/bin/python','-B',str(ROOT/'app/tools/name_audit.py'),
    '--source',str(self.source.parent),'--work',str(W/'tool'),'--out',str(W/'bridges.json'),
    '--bridge-scope',str(scope),'--destination',str(W/'result'),'--no-android']
  result=sp.run(cmd,capture_output=True,text=True,env=self.env)
  self.assertEqual(result.returncode,0,result.stdout+result.stderr)
  return json.loads((W/'bridges.json').read_text())['removed']

 def run_rewritten(self,source=None):
  classes=W/('classes-original' if source is not None else 'classes')
  classes.mkdir()
  source=source or W/'result'
  sp.run([str(JDK/'javac'),'--release','8','-d',str(classes),
    *map(str,sorted(source.rglob('*.java')))],check=True,env=self.env,capture_output=True,text=True)
  result=sp.run([str(JDK/'java'),'-cp',str(classes),'p.Use'],check=True,env=self.env,
    capture_output=True,text=True)
  return result.stdout.strip()

 def test_accessors_preserve_side_effects_and_assignment_values(self):
  removed=self.rewrite({'Owner.java':'''package p;
public class Owner {
 private int value = 3;
 private static final Object miss = new Object();
 private int add(int x) { return value + x; }
 static int a(Owner o) { return o.value; }
 static int b(Owner o, int x) { o.value=x; return x; }
 static int c(Owner o, int x) { return o.add(x); }
 static Object d() { return miss; }
 static int e(Owner o, int x) { return o.add(x)+o.value; }
 static int side() { return 2; }
 static int f(Owner o, int x) { return o.add(x+side()); }
 static synchronized int g(Owner o) { return o.value; }
}
''','Use.java':'''package p;
class Use {
 static int calls;
 static Owner owner=new Owner();
 static Owner get() {calls=calls*10+1;return owner;}
 static int next() {calls=calls*10+2;return 5;}
 public static void main(String[] args) {
  if(Owner.b(get(),next())!=5||calls!=12)throw new AssertionError();
  if(Owner.a(owner)!=5||Owner.c(owner,2)!=7)throw new AssertionError();
  if(Owner.d()!=Owner.d()||Owner.e(owner,2)!=12)throw new AssertionError();
  if(Owner.b(owner,Owner.a(owner))!=5)throw new AssertionError();
  Owner.b(owner,4);
  if(Owner.a(owner)!=4)throw new AssertionError();
 }
}
'''})
  self.assertEqual(len(removed),4)
  self.run_rewritten()
  rewritten=(W/'result/p/Use.java').read_text()
  self.assertIn('if(owner.value!=5||owner.add(2)!=7)',rewritten)
  self.assertIn('if((get().value=next())!=5||calls!=12)',rewritten)
  self.assertIn('owner.value=4;',rewritten)
  self.assertIn('p.Owner.miss!=p.Owner.miss',rewritten)
  self.assertNotIn('((p.Owner)',rewritten)
  self.assertNotIn('((int)',rewritten)

 def test_constant_getter_keeps_owner_class_initialization(self):
  removed=self.rewrite({'Owner.java':'''package p;
public class Owner {
 static { State.initialized++; }
 private static final int VALUE=7;
 static int a() { return VALUE; }
}
class State { static int initialized; }
''','Use.java':'''package p;
class Use {
 public static void main(String[] args) {
  int answer=Owner.a();
  System.out.println(answer+":"+State.initialized);
 }
}
'''})
  self.assertEqual(self.run_rewritten(self.source.parent),'7:1')
  self.assertEqual(self.run_rewritten(),'7:1')
  self.assertEqual(removed,[],'A compile-time constant getter must retain its class-initialization boundary')

 def test_formal_type_casts_preserve_overloads_and_hidden_fields(self):
  removed=self.rewrite({'Owner.java':'''package p;
public class Owner {
 private int value=1;
 private String choose(Object value) { return "object"; }
 private String choose(String value) { return "string"; }
 static int a(Owner owner) { return owner.value; }
 static String b(Owner owner,Object value) { return owner.choose(value); }
}
class Sub extends Owner { int value=2; }
''','Use.java':'''package p;
class Use {
 public static void main(String[] args) {
  Owner owner=new Owner();
  String text="value";
  Object objectValue=text;
  if(!Owner.b(owner,text).equals("object"))throw new AssertionError("String overload rebound");
  if(!Owner.b(owner,null).equals("object"))throw new AssertionError("null overload rebound");
  if(!Owner.b(owner,objectValue).equals("object"))throw new AssertionError();
  if(Owner.a(new Sub())!=1)throw new AssertionError("hidden Sub field selected");
  System.out.println("preserved");
 }
}
'''})
  self.assertEqual(len(removed),2)
  self.assertEqual(self.run_rewritten(),'preserved')
  rewritten=(W/'result/p/Use.java').read_text()
  self.assertIn('owner.choose(objectValue)',rewritten)
  self.assertRegex(rewritten,r'\(java\.lang\.Object\)')
  self.assertRegex(rewritten,r'\(p\.Owner\)')
  self.assertNotIn('((p.Owner)(owner))',rewritten)

 def test_conditional_and_expanded_assignment_receivers_keep_parentheses(self):
  removed=self.rewrite({'Owner.java':'''package p;
public class Owner {
 private int value;
 private Owner next;
 public Owner(int value) { this.value=value; }
 static int a(Owner owner) { return owner.value; }
 static Owner b(Owner owner,Owner next) { owner.next=next; return next; }
}
''','Use.java':'''package p;
class Use {
 public static void main(String[] args) {
  Owner first=new Owner(1);
  Owner second=new Owner(2);
  boolean chooseFirst=true;
  if(Owner.a(chooseFirst ? first : second)!=1)throw new AssertionError();
  if(Owner.a(Owner.b(first,second))!=2)throw new AssertionError();
  System.out.println("grouped");
 }
}
'''})
  self.assertEqual(len(removed),2)
  self.assertEqual(self.run_rewritten(),'grouped')
  rewritten=(W/'result/p/Use.java').read_text()
  self.assertIn('(chooseFirst ? first : second).value',rewritten)
  self.assertIn('(first.next=second).value',rewritten)
  self.assertNotIn('((p.Owner)',rewritten)


if __name__=='__main__':
 unittest.main()
