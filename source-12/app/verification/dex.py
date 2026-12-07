"""Inventory types, member references, and native definitions in a standard single DEX."""
from functools import lru_cache
import struct
from zipfile import ZipFile


class Dex:
    def __init__(self, data):
        u4 = lambda p: struct.unpack_from('<I', data, p)[0]
        assert data[:4] == b'dex\n' and u4(32) == len(data)

        def uleb(p):
            value, shift = 0, 0
            while True:
                byte = data[p]
                p += 1
                value |= (byte & 127) << shift
                if byte < 128:
                    return value, p
                shift += 7

        def string(p):
            _, p = uleb(p)
            return data[p:data.index(0,p)].replace(b'\xc0\x80', b'\0').decode('utf8','surrogatepass')

        strings = [string(u4(u4(60)+4*i)) for i in range(u4(56))]
        types = [strings[u4(u4(68)+4*i)] for i in range(u4(64))]

        def type_list(p):
            if not p:
                return ()
            return tuple(types[i] for i in struct.unpack_from('<'+'H'*u4(p),data,p+4))

        signatures = []
        for i in range(u4(72)):
            _, ret, params = struct.unpack_from('<III', data, u4(76)+12*i)
            signatures.append('('+''.join(type_list(params))+')'+types[ret])
        fields, methods = [], []
        for table, size_pos, fmt in ((fields,80,':'),(methods,88,'')):
            for i in range(u4(size_pos)):
                cls, kind, name = struct.unpack_from('<HHI', data, u4(size_pos+4)+8*i)
                signature = fmt+(types[kind] if fmt else signatures[kind])
                table.append((types[cls],strings[name],signature))
        self.classes, self.sources, self.natives = {}, {}, set()
        self.class_access = {}
        self.references = set(fields+methods)
        self.types = {t.lstrip('[') for t in types if t.lstrip('[').startswith('L')}
        self.strings = strings
        for i in range(u4(96)):
            cls, access, parent, interfaces, source, _, classdata, _ = struct.unpack_from('<8I',data,u4(100)+32*i)
            owner = types[cls]
            self.class_access[owner] = access
            self.sources[owner] = strings[source] if source != 0xffffffff else None
            parents = (() if parent == 0xffffffff else (types[parent],))+type_list(interfaces)
            members = set()
            self.classes[owner] = (members, parents)
            if not classdata:
                continue
            sizes = []
            for _ in range(4):
                count,classdata = uleb(classdata)
                sizes.append(count)
            for k,n in enumerate(sizes):
                index=0
                for _ in range(n):
                    delta,classdata = uleb(classdata)
                    access,classdata = uleb(classdata)
                    index += delta
                    if k>=2:
                        _,classdata = uleb(classdata)
                    declared=(methods if k>=2 else fields)[index]
                    assert owner==declared[0]
                    members.add(declared[1:])
                    if k>=2 and access & 0x100:
                        self.natives.add(declared)


def classfile(data):
    def u2(pos):
        return struct.unpack_from('>H', data, pos)[0]
    def u4(pos):
        return struct.unpack_from('>I', data, pos)[0]
    pool, pos, slot = {}, 10, 1
    while slot < u2(8):
        tag = data[pos]
        pos += 1
        if tag == 1:
            size = u2(pos)
            pool[slot] = data[pos+2:pos+2+size].decode('utf8', errors='replace')
            pos += size+2
        elif tag == 7:
            pool[slot] = u2(pos)
            pos += 2
        else:
            pos += {3:4,4:4,5:8,6:8,8:2,9:4,10:4,11:4,12:4,15:3,16:2,17:4,18:4,19:2,20:2}[tag]
        slot += 2 if tag in (5,6) else 1
    parents = [u2(pos+4), *(u2(pos+8+2*i) for i in range(u2(pos+6)))]
    pos += 8+2*u2(pos+6)
    members = set()
    for prefix in (':',''):
        count = u2(pos)
        pos += 2
        for _ in range(count):
            _, name, kind, attributes = struct.unpack_from('>HHHH', data, pos)
            pos += 8
            members.add((pool[name],prefix+pool[kind]))
            for _ in range(attributes):
                pos += 6+u4(pos+2)
    return members, tuple(f'L{pool[pool[parent]]};' for parent in parents if parent)


def unresolved(dex, framework, shims, previous):
    """Check app definitions and SDK public ABI. Legacy private platform refs are listed separately."""
    with ZipFile(framework) as sdk, ZipFile(shims) as patches:
        patch_names, sdk_names = set(patches.namelist()),set(sdk.namelist())

        @lru_cache(None)
        def external(owner):
            name=owner[1:-1]+'.class'
            if name in patch_names:
                return classfile(patches.read(name))
            if name in sdk_names:
                return classfile(sdk.read(name))
            return None

        @lru_cache(None)
        def resolve(owner, name, desc):
            if owner.startswith('['):
                return name=='clone' or resolve('Ljava/lang/Object;',name,desc)
            info = dex.classes.get(owner)
            if info is None:
                info = external(owner)
            if info is None:
                return False
            members, parents = info
            if (name,desc) in members:
                return True
            if owner == 'Ljava/lang/invoke/MethodHandle;' and name in ('invoke','invokeExact'):
                return True
            return not name.startswith('<') and any(resolve(o,name,desc) for o in parents)

        # Encoded by D8 as DEX system annotations. ART interprets these metadata
        # descriptors directly; they are not loadable app or framework classes.
        dex_metadata = {'Ldalvik/annotation/'+n+';' for n in (
            'AnnotationDefault', 'EnclosingClass', 'EnclosingMethod', 'InnerClass',
            'MemberClasses', 'MethodParameters', 'Signature', 'Throws')}
        missing_types = sorted(t for t in dex.types if t not in dex.classes and not external(t)
                               and t not in dex_metadata)
        missing_app, inherited_legacy, missing_external = [], [], []
        for owner,name,desc in sorted(dex.references):
            if resolve(owner,name,desc):
                continue
            row=[owner,name,desc]
            if owner in dex.classes:
                missing_app.append(row)
            elif owner not in previous.classes and (owner,name,desc) in previous.references:
                inherited_legacy.append(row)
            else:
                missing_external.append(row)
        return dict(missing_types=missing_types, unresolved_app_members=missing_app,
                    previous_private_platform_members=inherited_legacy, unresolved_external_members=missing_external)
