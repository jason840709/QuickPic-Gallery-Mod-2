import com.sun.source.tree.*;
import com.sun.source.util.*;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.lang.model.util.*;
import javax.tools.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.io.*;

/** Offline attributed-source index and rename engine. No compiler internals or regex edits. */
public final class SymbolNames {
    record Token(String value, int start, int end) {}
    record Site(Path file, int start, int end, String name, Element symbol) {}
    record Decl(Element symbol, TreePath path, Site site, long line) {}
    record Edit(int start, int end, String text) {}
    final Path root;
    final Trees trees;
    final Elements elements;
    final Types types;
    final Map<Path,String> texts = new LinkedHashMap<>();
    final List<Decl> declarations = new ArrayList<>();
    final List<Site> references = new ArrayList<>();
    final List<Map<String,Object>> reflection = new ArrayList<>();
    final Map<Element,String> selected = new LinkedHashMap<>();
    final Map<Element,Decl> byElement = new HashMap<>();
    List<List<ExecutableElement>> overrideEdgesCache;
    final List<CompilationUnitTree> units;

    SymbolNames(Path root, String cp) throws Exception {
        this.root=root.toRealPath();
        JavaCompiler compiler=ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics=new DiagnosticCollector<>();
        StandardJavaFileManager fm=compiler.getStandardFileManager(diagnostics,null,StandardCharsets.UTF_8);
        List<Path> files;
        try(var walk=Files.walk(root)) { files=walk.filter(p->p.toString().endsWith(".java")).sorted().toList(); }
        var opts=new ArrayList<>(List.of("--release","8","-proc:none","-Xlint:none"));
        if(!cp.isEmpty()) opts.addAll(List.of("-classpath",cp));
        JavacTask task=(JavacTask)compiler.getTask(null,fm,diagnostics,opts,null,fm.getJavaFileObjectsFromPaths(files));
        units=new ArrayList<>(); task.parse().forEach(units::add); task.analyze();
        long errors=diagnostics.getDiagnostics().stream().filter(d->d.getKind()==Diagnostic.Kind.ERROR).peek(System.err::println).count();
        if(errors!=0) throw new IllegalStateException("Attribution failed: "+errors+" errors; no edits written");
        trees=Trees.instance(task); elements=task.getElements(); types=task.getTypes();
        for(var unit:units) {
            Path file=Paths.get(unit.getSourceFile().toUri());
            texts.put(file,Files.readString(file));
            new TreePathScanner<Void,Void>() {
                void declare(Tree tree, String name) {
                    Element symbol=trees.getElement(getCurrentPath());
                    if(symbol==null || name.isEmpty()) return;
                    String tokenName=name;
                    if(symbol.getKind()==ElementKind.CONSTRUCTOR) tokenName=symbol.getEnclosingElement().getSimpleName().toString();
                    int start=(int)trees.getSourcePositions().getStartPosition(unit,tree);
                    int end=(int)trees.getSourcePositions().getEndPosition(unit,tree);
                    if(start<0||end<0) return; // javac's implicit constructor has no source token
                    var tokens=tokens(texts.get(file),start,end);
                    Token found=null;
                    if(tree instanceof ClassTree) {
                        for(int i=0;i+1<tokens.size();i++) if(Set.of("class","interface","enum").contains(tokens.get(i).value()) && tokens.get(i+1).value().equals(tokenName)) {found=tokens.get(i+1);break;}
                    } else if(tree instanceof MethodTree method) {
                        int limit=method.getBody()==null?end:(int)trees.getSourcePositions().getStartPosition(unit,method.getBody());
                        for(int i=0;i+1<tokens.size();i++) if(tokens.get(i).start()<limit && tokens.get(i).value().equals(tokenName) && tokens.get(i+1).value().equals("(")) {found=tokens.get(i);break;}
                    } else if(tree instanceof VariableTree variable) {
                        int limit=variable.getInitializer()==null?end:(int)trees.getSourcePositions().getStartPosition(unit,variable.getInitializer());
                        if(symbol.getKind()==ElementKind.ENUM_CONSTANT) limit=end;
                        for(var token:tokens) if(token.start()<limit && token.value().equals(tokenName)) found=token;
                    }
                    if(found==null) throw new IllegalStateException("Cannot locate declaration token: "+symbol+" "+file+":"+unit.getLineMap().getLineNumber(start));
                    Site site=new Site(file,found.start(),found.end(),tokenName,symbol);
                    Decl decl=new Decl(symbol,getCurrentPath(),site,unit.getLineMap().getLineNumber(found.start()));
                    declarations.add(decl); byElement.put(symbol,decl);
                }
                public Void visitClass(ClassTree n,Void v) {declare(n,n.getSimpleName().toString());return super.visitClass(n,v);}
                public Void visitMethod(MethodTree n,Void v) {declare(n,n.getName().toString());return super.visitMethod(n,v);}
                public Void visitVariable(VariableTree n,Void v) {declare(n,n.getName().toString());return super.visitVariable(n,v);}
                void reference(Tree n,String name) {
                    Element symbol=trees.getElement(getCurrentPath());
                    int end=(int)trees.getSourcePositions().getEndPosition(unit,n);
                    int start=end-name.length();
                    if(symbol!=null && start>=0 && end>=0 && texts.get(file).substring(start,end).equals(name)) references.add(new Site(file,start,end,name,symbol));
                }
                public Void visitIdentifier(IdentifierTree n,Void v) {reference(n,n.getName().toString());return super.visitIdentifier(n,v);}
                public Void visitMemberSelect(MemberSelectTree n,Void v) {reference(n,n.getIdentifier().toString());return super.visitMemberSelect(n,v);}
                public Void visitMemberReference(MemberReferenceTree n,Void v) {reference(n,n.getName().toString());return super.visitMemberReference(n,v);}
                public Void visitMethodInvocation(MethodInvocationTree n,Void v) {
                    Element symbol=trees.getElement(new TreePath(getCurrentPath(),n.getMethodSelect()));
                    if(symbol instanceof ExecutableElement method && Set.of("forName","getDeclaredField","getField","getDeclaredMethod","getMethod").contains(method.getSimpleName().toString())) {
                        int start=(int)trees.getSourcePositions().getStartPosition(unit,n);
                        reflection.add(Map.of("file",relative(file),"line",unit.getLineMap().getLineNumber(start),"call",n.toString(),"symbol",key(symbol)));
                    }
                    return super.visitMethodInvocation(n,v);
                }
            }.scan(unit,null);
        }
    }
    String relative(Path p) {return root.relativize(p).toString();}
    String key(Element e) {
        if(e==null)return "<none>";
        if(e instanceof PackageElement p)return "package:"+p.getQualifiedName();
        if(e instanceof ModuleElement m)return "module:"+m.getQualifiedName();
        if(e instanceof TypeElement t) return t.getQualifiedName().length()==0?elements.getBinaryName(t).toString():t.getQualifiedName().toString();
        if(e instanceof ExecutableElement m) return key(e.getEnclosingElement())+"#"+m.getSimpleName()+"("+String.join(",",m.getParameters().stream().map(p->types.erasure(p.asType()).toString()).toList())+")";
        if(e.getKind()==ElementKind.FIELD||e.getKind()==ElementKind.ENUM_CONSTANT) return key(e.getEnclosingElement())+"#"+e.getSimpleName();
        Decl d=byElement.get(e);
        return key(e.getEnclosingElement())+"@"+(d==null?"?":d.site().start())+":"+e.getSimpleName();
    }
    static List<Token> tokens(String s,int start,int end) {
        var result=new ArrayList<Token>();
        for(int i=start;i<end;) {
            char c=s.charAt(i);
            if(Character.isWhitespace(c)) {i++;continue;}
            if(c=='/' && i+1<end && s.charAt(i+1)=='/') {i+=2;while(i<end&&s.charAt(i)!='\n')i++;continue;}
            if(c=='/' && i+1<end && s.charAt(i+1)=='*') {i+=2;while(i+1<end&&!(s.charAt(i)=='*'&&s.charAt(i+1)=='/'))i++;i+=2;continue;}
            int begin=i++;
            if(c=='"'||c=='\'') {while(i<end) {char ch=s.charAt(i++);if(ch=='\\')i++;else if(ch==c)break;}continue;}
            if(Character.isJavaIdentifierStart(c)) while(i<end&&Character.isJavaIdentifierPart(s.charAt(i)))i++;
            result.add(new Token(s.substring(begin,i),begin,i));
        }
        return result;
    }
    void select(Element e,String name) {
        if(!SourceVersionSupport.valid(name)) throw new IllegalArgumentException("Invalid Java identifier: "+name);
        String prior=selected.putIfAbsent(e,name);
        if(prior!=null&&!prior.equals(name)) throw new IllegalArgumentException("Conflicting override names for "+key(e)+": "+prior+" / "+name);
    }
    void loadMapping(Path map) throws Exception {
        for(String line:Files.readAllLines(map)) {
            if(line.isBlank())continue;
            String[] row=line.split("\t",-1);
            var matches=declarations.stream().filter(d->relative(d.site.file).equals(row[0])&&d.line==Long.parseLong(row[1])&&d.site.name.equals(row[2])&&d.symbol.getKind()!=ElementKind.CONSTRUCTOR).toList();
            if(matches.size()!=1)throw new IllegalArgumentException("Mapping must resolve once: "+line+" matches="+matches.size());
            select(matches.getFirst().symbol,row[3]);
        }
        // Overrides form one dispatch contract, including siblings through their base declaration.
        boolean changed;
        do {
            changed=false;
            for(var edge:overrideEdges()) {
                var a=edge.get(0);var b=edge.get(1);
                if(!byElement.containsKey(b))continue;
                if(selected.containsKey(a)&&!selected.containsKey(b)) {select(b,selected.get(a));changed=true;}
                if(selected.containsKey(b)&&!selected.containsKey(a)) {select(a,selected.get(b));changed=true;}
                if(selected.containsKey(a)&&selected.containsKey(b)&&!selected.get(a).equals(selected.get(b))) throw new IllegalArgumentException("Conflicting override group "+key(a)+" / "+key(b));
            }
        } while(changed);
        for(var entry:new ArrayList<>(selected.entrySet())) if(entry.getKey() instanceof TypeElement t) {
            for(var d:declarations) if(d.symbol.getKind()==ElementKind.CONSTRUCTOR&&d.symbol.getEnclosingElement().equals(t))select(d.symbol,entry.getValue());
        }
        for(var e:selected.keySet()) {
            if(e instanceof ExecutableElement m && e.getKind()==ElementKind.METHOD) {
                var owner=(TypeElement)e.getEnclosingElement();
                for(var member:elements.getAllMembers(owner)) if(member instanceof ExecutableElement base && !byElement.containsKey(base)&&elements.overrides(m,base,owner)) throw new IllegalArgumentException("External override contract cannot rename: "+key(e)+" -> "+base);
            }
        }
    }
    Map<String,Object> audit() {
        var rows=new ArrayList<Map<String,Object>>();
        var counts=new TreeMap<String,Integer>();
        for(var d:declarations) {
            var s=d.symbol;
            String name=d.site.name;
            boolean shortName=name.length()<=2 && name.chars().allMatch(Character::isLetter);
            if(shortName&&Set.of("CLASS","INTERFACE","ENUM","METHOD","FIELD").contains(s.getKind().name()))counts.merge(s.getKind().name(),1,Integer::sum);
            var row=new LinkedHashMap<String,Object>();
            row.put("key",key(s));row.put("file",relative(d.site.file));row.put("line",d.line);row.put("old",name);row.put("kind",s.getKind().name());row.put("type",s.asType().toString());row.put("short",shortName);row.put("modifiers",s.getModifiers().toString());
            if(selected.containsKey(s))row.put("new",selected.get(s));
            rows.add(row);
        }
        return Map.of("javac_errors",0,"source_files",texts.size(),"short_counts",counts,"declarations",rows,"reflection",reflection,"override_edges",overrideEdges().stream().map(edge->edge.stream().map(this::key).toList()).toList());
    }
    void writeRenamed(Path destination) throws Exception {
        if(Files.exists(destination))throw new IllegalArgumentException("Destination must not exist: "+destination);
        Map<Path,TreeMap<Integer,Edit>> edits=new HashMap<>();
        for(var d:declarations) if(selected.containsKey(d.symbol)) add(edits,d.site,selected.get(d.symbol));
        for(var site:references) if(selected.containsKey(site.symbol) && site.symbol.getKind()!=ElementKind.CONSTRUCTOR) add(edits,site,selected.get(site.symbol));
        // Resolved Class.forName constants: update only a selected class's exact binary name.
        for(var unit:units) new TreePathScanner<Void,Void>() {
            public Void visitMethodInvocation(MethodInvocationTree call,Void unused) {
                Element target=trees.getElement(new TreePath(getCurrentPath(),call.getMethodSelect()));
                if(target instanceof ExecutableElement m && key(m).startsWith("java.lang.Class#forName(")&&!call.getArguments().isEmpty()&&call.getArguments().getFirst() instanceof LiteralTree literal && literal.getValue() instanceof String name) {
                    for(var declaration:declarations) if(declaration.symbol instanceof TypeElement t&&elements.getBinaryName(t).toString().equals(name)) {
                        int begin=(int)trees.getSourcePositions().getStartPosition(unit,literal),end=(int)trees.getSourcePositions().getEndPosition(unit,literal);
                        Path file=Paths.get(unit.getSourceFile().toUri());
                        String replacement=renamedBinaryName(t);
                        edits.computeIfAbsent(file,p->new TreeMap<>()).put(begin,new Edit(begin,end,quote(replacement)));
                    }
                }
                return super.visitMethodInvocation(call,unused);
            }
        }.scan(unit,null);
        for(var item:texts.entrySet()) {
            Path file=item.getKey();StringBuilder body=new StringBuilder(item.getValue());
            int previous=body.length();
            for(var edit:edits.getOrDefault(file,new TreeMap<>()).descendingMap().values()) {
                if(edit.end>previous) throw new IllegalArgumentException("Overlapping edits: "+file+":"+edit.start);
                body.replace(edit.start,edit.end,edit.text);previous=edit.start;
            }
            Path relative=root.relativize(file);
            for(var d:declarations) if(d.site.file.equals(file)&&d.symbol instanceof TypeElement t&&t.getNestingKind()==NestingKind.TOP_LEVEL&&selected.containsKey(t)&&file.getFileName().toString().equals(d.site.name+".java")) relative=relative.resolveSibling(selected.get(t)+".java");
            Path output=destination.resolve(relative);Files.createDirectories(output.getParent());
            Files.writeString(output,body.toString(),StandardOpenOption.CREATE_NEW);
        }
    }
    static void add(Map<Path,TreeMap<Integer,Edit>> edits,Site site,String replacement) {
        Edit edit=new Edit(site.start,site.end,replacement);
        Edit old=edits.computeIfAbsent(site.file,p->new TreeMap<>()).putIfAbsent(site.start,edit);
        if(old!=null&&!old.equals(edit))throw new IllegalStateException("Edit collision "+site);
    }
    String renamedBinaryName(TypeElement type) {
        String leaf=selected.getOrDefault(type,type.getSimpleName().toString());
        if(type.getEnclosingElement() instanceof TypeElement parent)return renamedBinaryName(parent)+"$"+leaf;
        String pkg=elements.getPackageOf(type).getQualifiedName().toString();
        return (pkg.isEmpty()?"":pkg+".")+leaf;
    }
    Map<String,String> canonicalFiles() {
        Map<String,String> result=new HashMap<>();
        for(var d:declarations)if(d.symbol instanceof TypeElement t&&t.getNestingKind()==NestingKind.TOP_LEVEL&&selected.containsKey(t)) {
            Path before=root.relativize(d.site.file);
            if(before.getFileName().toString().equals(d.site.name+".java"))result.put(before.resolveSibling(selected.get(t)+".java").toString(),before.toString());
        }
        return result;
    }
    Map<Element,String> symbolIds(Map<String,String> files) {
        Map<Element,String> ids=new HashMap<>();Map<String,Integer> ordinals=new HashMap<>();
        for(var d:declarations) {
            String file=relative(d.site.file);file=files.getOrDefault(file,file);
            ids.put(d.symbol,file+":"+ordinals.merge(file,1,Integer::sum));
        }
        return ids;
    }
    Map<String,List<String>> bindingTrace(Map<String,String> files) {
        var ids=symbolIds(files);
        var trace=new TreeMap<String,List<String>>();
        for(var site:references) {
            Element symbol=site.symbol;
            String id=ids.get(symbol),file=relative(site.file);file=files.getOrDefault(file,file);
            var list=trace.computeIfAbsent(file,f->new ArrayList<>());
            if(id!=null)list.add("decl:"+id);
            else if(ids.containsKey(symbol.getEnclosingElement()))list.add("implicit:"+ids.get(symbol.getEnclosingElement())+":"+symbol.getKind()+":"+(symbol.getKind()==ElementKind.CONSTRUCTOR?"<init>":symbol.getSimpleName()));
            else list.add("external:"+key(symbol));
        }
        return trace;
    }
    Set<String> overrideTrace(Map<String,String> files) {
        var ids=symbolIds(files);Set<String> result=new TreeSet<>();
        for(var edge:overrideEdges())result.add(ids.get(edge.get(0))+" -> "+ids.getOrDefault(edge.get(1),"external:"+key(edge.get(1))));
        return result;
    }
    List<List<ExecutableElement>> overrideEdges() {
        if(overrideEdgesCache!=null)return overrideEdgesCache;
        overrideEdgesCache=new ArrayList<>();
        Map<TypeElement,List<ExecutableElement>> inherited=new HashMap<>();
        for(var d:declarations)if(d.symbol instanceof ExecutableElement method&&method.getKind()==ElementKind.METHOD) {
            var owner=(TypeElement)method.getEnclosingElement();
            var ancestors=inherited.computeIfAbsent(owner,o->{
                List<ExecutableElement> methods=new ArrayList<>();Set<TypeElement> seen=new HashSet<>();
                List<TypeMirror> pending=new ArrayList<>(types.directSupertypes(o.asType()));
                for(int i=0;i<pending.size();i++)if(types.asElement(pending.get(i)) instanceof TypeElement t&&seen.add(t)) {
                    for(var e:t.getEnclosedElements())if(e.getKind()==ElementKind.METHOD)methods.add((ExecutableElement)e);
                    pending.addAll(types.directSupertypes(t.asType()));
                }
                return methods;
            });
            for(var base:ancestors)if(method.getSimpleName().equals(base.getSimpleName())&&method.getParameters().size()==base.getParameters().size()&&elements.overrides(method,base,owner))overrideEdgesCache.add(List.of(method,base));
        }
        return overrideEdgesCache;
    }
    /** Eliminate only same-owner static forwarding bridges with one-use, ordered parameters. */
    void removeBridges(Set<String> scope, Path destination, Path receipt) throws Exception {
        Map<ExecutableElement,TreePath> bridges=new LinkedHashMap<>();
        Map<ExecutableElement,Element> targets=new HashMap<>();
        for(var d:declarations) if(d.symbol instanceof ExecutableElement method && method.getKind()==ElementKind.METHOD &&
                scope.contains(key(method.getEnclosingElement())) && method.getSimpleName().length()<=2 &&
                method.getModifiers().contains(Modifier.STATIC) && !method.getModifiers().contains(Modifier.PUBLIC) && !method.getModifiers().contains(Modifier.SYNCHRONIZED)) {
            MethodTree tree=(MethodTree)d.path.getLeaf();
            if(tree.getBody()==null)continue;
            var statements=tree.getBody().getStatements();
            ExpressionTree expression=null;
            if(statements.size()==1) {
                if(statements.getFirst() instanceof ReturnTree r)expression=r.getExpression();
                if(statements.getFirst() instanceof ExpressionStatementTree s)expression=s.getExpression();
            } else if(statements.size()==2 && statements.getFirst() instanceof ExpressionStatementTree s && s.getExpression() instanceof AssignmentTree assignment && statements.get(1) instanceof ReturnTree r && r.getExpression() instanceof IdentifierTree returned && assignment.getExpression() instanceof IdentifierTree value && returned.getName().equals(value.getName())) expression=assignment;
            if(expression==null||method.isVarArgs())continue;
            TreePath path=TreePath.getPath(d.path.getCompilationUnit(),expression);
            if(method.getReturnType().getKind()!=TypeKind.VOID && !types.isSameType(method.getReturnType(),trees.getTypeMirror(path)))continue;
            Tree member=expression instanceof AssignmentTree a?a.getVariable():expression instanceof MethodInvocationTree m?m.getMethodSelect():expression;
            Element target=trees.getElement(TreePath.getPath(d.path.getCompilationUnit(),member));
            if(target==null||!target.getEnclosingElement().equals(method.getEnclosingElement())||target.equals(method)||!Set.of(ElementKind.FIELD,ElementKind.METHOD).contains(target.getKind()))continue;
            // Invoking the getter initializes its owner; an inlined constant read
            // could be folded by javac and silently skip that class initializer.
            if(target instanceof VariableElement field && field.getModifiers().contains(Modifier.STATIC) && field.getConstantValue()!=null)continue;
            // A single-use parameter count alone is insufficient: target(x+side(), y)
            // would move side() ahead of the caller's evaluation of y after expansion.
            java.util.function.Predicate<ExpressionTree> parameter=n->n instanceof IdentifierTree && method.getParameters().contains(trees.getElement(TreePath.getPath(d.path.getCompilationUnit(),n)));
            boolean directReceiver=member instanceof IdentifierTree && target.getModifiers().contains(Modifier.STATIC);
            if(member instanceof MemberSelectTree select) {
                Element receiver=trees.getElement(TreePath.getPath(d.path.getCompilationUnit(),select.getExpression()));
                directReceiver=target.getModifiers().contains(Modifier.STATIC)?receiver instanceof TypeElement:parameter.test(select.getExpression());
            }
            if(!directReceiver)continue;
            if(expression instanceof MethodInvocationTree call && !call.getArguments().stream().allMatch(parameter))continue;
            if(expression instanceof AssignmentTree assignment && !parameter.test(assignment.getExpression()))continue;
            List<Element> used=new ArrayList<>();
            new TreePathScanner<Void,Void>() {
                public Void visitIdentifier(IdentifierTree n,Void v) {Element e=trees.getElement(getCurrentPath());if(method.getParameters().contains(e))used.add(e);return super.visitIdentifier(n,v);}
            }.scan(path,null);
            if(!used.equals(method.getParameters()))continue;
            bridges.put(method,path);targets.put(method,target);
        }
        Map<Path,TreeMap<Integer,Edit>> edits=new HashMap<>();
        var records=new ArrayList<Map<String,Object>>();
        Set<Element> widened=new HashSet<>();
        for(var entry:bridges.entrySet()) {
            var method=entry.getKey();var d=byElement.get(method);var unit=d.path.getCompilationUnit();
            int begin=(int)trees.getSourcePositions().getStartPosition(unit,d.path.getLeaf()),end=(int)trees.getSourcePositions().getEndPosition(unit,d.path.getLeaf());
            edits.computeIfAbsent(d.site.file,p->new TreeMap<>()).put(begin,new Edit(begin,end,""));
            Element target=targets.get(method);
            if(target.getModifiers().contains(Modifier.PRIVATE)&&references.stream().anyMatch(r->r.symbol.equals(method))&&widened.add(target)) {
                var declaration=byElement.get(target);
                int start=(int)trees.getSourcePositions().getStartPosition(declaration.path.getCompilationUnit(),declaration.path.getLeaf());
                for(var token:tokens(texts.get(declaration.site.file),start,declaration.site.start)) if(token.value.equals("private")) edits.computeIfAbsent(declaration.site.file,p->new TreeMap<>()).put(token.start,new Edit(token.start,token.end,""));
            }
            records.add(Map.of("bridge",key(method),"target",key(target),"file",relative(d.site.file),"line",d.line));
        }
        for(var unit:units)new TreePathScanner<Void,Void>() {
            public Void visitMethod(MethodTree n,Void v) {return bridges.containsKey(trees.getElement(getCurrentPath()))?null:super.visitMethod(n,v);}
            public Void visitMethodInvocation(MethodInvocationTree call,Void v) {
                Element called=trees.getElement(new TreePath(getCurrentPath(),call.getMethodSelect()));
                if(bridges.containsKey(called)) {
                    String replacement=expandBridge(getCurrentPath(),bridges,targets,Map.of(),0);
                    int a=(int)trees.getSourcePositions().getStartPosition(unit,call),b=(int)trees.getSourcePositions().getEndPosition(unit,call);
                    Path file=Paths.get(unit.getSourceFile().toUri());
                    String rewritten=groupBridgeReplacement(getCurrentPath(),replacement,bridges,0);
                    edits.computeIfAbsent(file,p->new TreeMap<>()).put(a,new Edit(a,b,rewritten));
                    return null;
                }
                return super.visitMethodInvocation(call,v);
            }
        }.scan(unit,null);
        if(Files.exists(destination))throw new IllegalArgumentException("Destination exists "+destination);
        for(var item:texts.entrySet()) {
            var body=new StringBuilder(item.getValue());int previous=body.length();
            for(var edit:edits.getOrDefault(item.getKey(),new TreeMap<>()).descendingMap().values()) {
                if(edit.end>previous)throw new IllegalArgumentException("Overlapping bridge edits "+item.getKey());
                body.replace(edit.start,edit.end,edit.text);previous=edit.start;
            }
            Path output=destination.resolve(root.relativize(item.getKey()));Files.createDirectories(output.getParent());Files.writeString(output,body,StandardOpenOption.CREATE_NEW);
        }
        Files.writeString(receipt,json(Map.of("removed",records))+"\n");
    }
    String expandBridge(TreePath callPath,Map<ExecutableElement,TreePath> bridges,Map<ExecutableElement,Element> targets,Map<Element,String> outer,int depth) {
        if(depth>100)throw new IllegalArgumentException("Cyclic or excessively nested bridge forwarding");
        var call=(MethodInvocationTree)callPath.getLeaf();
        var method=(ExecutableElement)trees.getElement(new TreePath(callPath,call.getMethodSelect()));
        // Static invocation through a runtime expression would evaluate that expression.
        // Keep the transformation fail-closed instead of discarding its side effects.
        if(call.getMethodSelect() instanceof MemberSelectTree select) {
            Element receiver=trees.getElement(new TreePath(new TreePath(callPath,select),select.getExpression()));
            if(!(receiver instanceof TypeElement))throw new IllegalArgumentException("Static bridge called through expression: "+call);
        }
        Map<Element,String> bindings=new HashMap<>();
        for(int i=0;i<method.getParameters().size();i++) {
            var parameter=method.getParameters().get(i);
            TreePath argumentPath=new TreePath(callPath,call.getArguments().get(i));
            String arg=renderBridgeTree(argumentPath,bridges,targets,outer,null,depth+1,true);
            if(types.isSameType(trees.getTypeMirror(argumentPath),parameter.asType())) {
                // A same-type argument retains the bridge's static binding without a cast.
                // Group non-primary expressions so a substituted receiver stays valid Java.
                bindings.put(parameter,isPrimaryBridgeArgument(call.getArguments().get(i))?arg:"("+arg+")");
            } else {
                // Preserve formal typing for overload selection and hidden-field lookup.
                bindings.put(parameter,"(("+types.erasure(parameter.asType())+")("+arg+"))");
            }
        }
        return renderBridgeTree(bridges.get(method),bridges,targets,bindings,targets.get(method),depth+1,false);
    }
    static boolean isPrimaryBridgeArgument(ExpressionTree argument) {
        return switch(argument.getKind()) {
            case IDENTIFIER, MEMBER_SELECT, METHOD_INVOCATION, NEW_CLASS, NEW_ARRAY, ARRAY_ACCESS,
                 PARENTHESIZED, BOOLEAN_LITERAL, CHAR_LITERAL, INT_LITERAL, LONG_LITERAL,
                 FLOAT_LITERAL, DOUBLE_LITERAL, STRING_LITERAL, NULL_LITERAL -> true;
            default -> false;
        };
    }
    boolean bridgeExpandsToAssignment(TreePath callPath,Map<ExecutableElement,TreePath> bridges,int depth) {
        if(depth>100)throw new IllegalArgumentException("Cyclic or excessively nested bridge forwarding");
        var call=(MethodInvocationTree)callPath.getLeaf();
        Element method=trees.getElement(new TreePath(callPath,call.getMethodSelect()));
        TreePath expression=bridges.get(method);
        if(expression.getLeaf() instanceof AssignmentTree)return true;
        if(expression.getLeaf() instanceof MethodInvocationTree nested && bridges.containsKey(trees.getElement(new TreePath(expression,nested.getMethodSelect()))))return bridgeExpandsToAssignment(expression,bridges,depth+1);
        return false;
    }
    String groupBridgeReplacement(TreePath callPath,String replacement,Map<ExecutableElement,TreePath> bridges,int depth) {
        Tree parent=callPath.getParentPath().getLeaf();
        return bridgeExpandsToAssignment(callPath,bridges,depth) && !(parent instanceof ExpressionStatementTree) && !(parent instanceof ParenthesizedTree)
                ? "("+replacement+")" : replacement;
    }
    String renderBridgeTree(TreePath path,Map<ExecutableElement,TreePath> bridges,Map<ExecutableElement,Element> targets,Map<Element,String> bindings,Element staticTarget,int depth,boolean groupRootAssignment) {
        var unit=path.getCompilationUnit();Path file=Paths.get(unit.getSourceFile().toUri());
        int start=(int)trees.getSourcePositions().getStartPosition(unit,path.getLeaf()),end=(int)trees.getSourcePositions().getEndPosition(unit,path.getLeaf());
        StringBuilder text=new StringBuilder(texts.get(file).substring(start,end));
        TreeMap<Integer,Edit> edits=new TreeMap<>();
        new TreePathScanner<Void,Void>() {
            void replace(Tree tree,String value) {
                int a=(int)trees.getSourcePositions().getStartPosition(unit,tree)-start,b=(int)trees.getSourcePositions().getEndPosition(unit,tree)-start;
                edits.put(a,new Edit(a,b,value));
            }
            public Void visitMethodInvocation(MethodInvocationTree call,Void v) {
                Element called=trees.getElement(new TreePath(getCurrentPath(),call.getMethodSelect()));
                if(bridges.containsKey(called)) {
                    String replacement=expandBridge(getCurrentPath(),bridges,targets,bindings,depth+1);
                    // The caller groups a template's root assignment once. Nested calls
                    // and argument roots must already be safe at their original site.
                    if(call!=path.getLeaf()||groupRootAssignment)replacement=groupBridgeReplacement(getCurrentPath(),replacement,bridges,depth+1);
                    replace(call,replacement);return null;
                }
                return super.visitMethodInvocation(call,v);
            }
            public Void visitIdentifier(IdentifierTree n,Void v) {
                Element symbol=trees.getElement(getCurrentPath());
                if(bindings.containsKey(symbol))replace(n,bindings.get(symbol));
                else if(symbol!=null&&symbol.equals(staticTarget)&&symbol.getModifiers().contains(Modifier.STATIC))replace(n,key(symbol.getEnclosingElement())+"."+symbol.getSimpleName());
                return super.visitIdentifier(n,v);
            }
            public Void visitMemberSelect(MemberSelectTree n,Void v) {
                Element symbol=trees.getElement(getCurrentPath());
                if(symbol!=null&&symbol.equals(staticTarget)&&symbol.getModifiers().contains(Modifier.STATIC)) {replace(n,key(symbol.getEnclosingElement())+"."+symbol.getSimpleName());return null;}
                return super.visitMemberSelect(n,v);
            }
        }.scan(path,null);
        for(var edit:edits.descendingMap().values())text.replace(edit.start,edit.end,edit.text);
        return text.toString();
    }
    static String quote(String text) {return "\""+text.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";}
    static String json(Object value) {
        if(value==null)return "null";
        if(value instanceof String s)return quote(s);
        if(value instanceof Number||value instanceof Boolean)return value.toString();
        if(value instanceof Map<?,?> map)return "{"+String.join(",",map.entrySet().stream().map(e->quote(e.getKey().toString())+":"+json(e.getValue())).toList())+"}";
        if(value instanceof Collection<?> list)return "["+String.join(",",list.stream().map(SymbolNames::json).toList())+"]";
        throw new IllegalArgumentException(value.toString());
    }
    public static void main(String[] args) throws Exception {
        var names=new SymbolNames(Path.of(args[0]),args[1]);
        if(args.length>3&&args[3].equals("--bridges")) {
            names.removeBridges(new HashSet<>(Files.readAllLines(Path.of(args[4]))),Path.of(args[5]),Path.of(args[2]));
            var after=new SymbolNames(Path.of(args[5]),args[1]);
            var beforeOverrides=names.overrideEdges().stream().map(e->names.key(e.get(0))+" -> "+names.key(e.get(1))).collect(java.util.stream.Collectors.toSet());
            var afterOverrides=after.overrideEdges().stream().map(e->after.key(e.get(0))+" -> "+after.key(e.get(1))).collect(java.util.stream.Collectors.toSet());
            if(!beforeOverrides.equals(afterOverrides))throw new IllegalStateException("Accessor visibility changed override graph");return;
        }
        if(args.length>3)names.loadMapping(Path.of(args[3]));
        Files.writeString(Path.of(args[2]),json(names.audit())+"\n");
        if(args.length>4) {
            Path output=Path.of(args[4]);names.writeRenamed(output);
            var after=new SymbolNames(output,args[1]);
            // Traversal order is unchanged by name edits. Resolve every reference again, not just javac errors.
            var beforeTrace=names.bindingTrace(Map.of());var afterTrace=after.bindingTrace(names.canonicalFiles());
            if(!beforeTrace.equals(afterTrace)) {
                for(var file:beforeTrace.keySet())if(!Objects.equals(beforeTrace.get(file),afterTrace.get(file))) {
                    var a=beforeTrace.get(file);var b=afterTrace.get(file);
                    for(int i=0;i<Math.min(a.size(),b.size());i++)if(!a.get(i).equals(b.get(i)))throw new IllegalStateException("Reference rebinding "+file+" #"+i+": "+a.get(i)+" / "+b.get(i));
                    throw new IllegalStateException("Reference count changed: "+file+" "+a.size()+" / "+b.size());
                }
                throw new IllegalStateException("Reference files changed");
            }
            if(!names.overrideTrace(Map.of()).equals(after.overrideTrace(names.canonicalFiles())))throw new IllegalStateException("Override graph changed");
        }
    }
    static class SourceVersionSupport {
        static boolean valid(String name) {return javax.lang.model.SourceVersion.isIdentifier(name)&&!javax.lang.model.SourceVersion.isKeyword(name);}
    }
}
