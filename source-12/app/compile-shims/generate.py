"""Extend three SDK signatures for javac only. Never supply as D8 program input."""
import struct
from zipfile import ZipFile, ZIP_DEFLATED

MEMBERS = {
    'android/graphics/Canvas.class': (0x0101, 'save', '(I)I'),
    'android/util/FloatMath.class': (0x0109, 'sqrt', '(F)F'),
    'android/nfc/NfcAdapter.class': (0x0101, 'setBeamPushUrisCallback',
        '(Landroid/nfc/NfcAdapter$CreateBeamUrisCallback;Landroid/app/Activity;)V'),
}

def with_legacy_member(data, member):
    def u2(offset):
        return struct.unpack_from('>H',data,offset)[0]

    count, pos, slot = u2(8), 10, 1
    while slot < count:
        tag = data[pos]
        pos += 1
        if tag == 1:
            pos += 2 + u2(pos)
        else:
            pos += {3:4,4:4,5:8,6:8,7:2,8:2,9:4,10:4,11:4,12:4,
                    15:3,16:2,17:4,18:4,19:2,20:2}[tag]
        slot += 2 if tag in (5,6) else 1
    pool_end = pos
    pos += 8 + 2*u2(pos+6)

    def after_members(start):
        cursor = start+2
        for _ in range(u2(start)):
            attributes = u2(cursor+6)
            cursor += 8
            for _ in range(attributes):
                cursor += 6 + struct.unpack_from('>I',data,cursor+2)[0]
        return cursor

    method_start = after_members(pos)
    method_end = after_members(method_start)
    access, name, descriptor = member
    extra = b''.join(b'\x01'+struct.pack('>H',len(x))+x.encode('ascii') for x in (name,descriptor))
    return (data[:8]+struct.pack('>H',count+2)+data[10:pool_end]+extra
            +data[pool_end:method_start]+struct.pack('>H',u2(method_start)+1)
            +data[method_start+2:method_end]+struct.pack('>HHHH',access,count,count+1,0)
            +data[method_end:])


def generate(platform, destination):
    with ZipFile(platform) as source, ZipFile(destination, 'w', ZIP_DEFLATED) as out:
        for name, member in MEMBERS.items():
            out.writestr(name, with_legacy_member(source.read(name), member))


if __name__ == '__main__':
    import sys
    generate(*sys.argv[1:])
