# Renames a class inside its own class file (constant-pool UTF8 entries only).
import struct, sys
path, old, new = sys.argv[1:4]
b = open(path, "rb").read()
n = struct.unpack(">H", b[8:10])[0]
out = bytearray(b[:10]); i = 10; k = 1
sizes = {3:4,4:4,5:8,6:8,7:2,8:2,9:4,10:4,11:4,12:4,15:3,16:2,17:4,18:4,19:2,20:2}
changed = 0
while k < n:
    t = b[i]
    if t == 1:
        ln = struct.unpack(">H", b[i+1:i+3])[0]
        s = b[i+3:i+3+ln].decode("utf-8", "surrogatepass")
        s2 = new if s == old else s.replace("L" + old + ";", "L" + new + ";")
        if s2 != s: changed += 1
        e = s2.encode("utf-8", "surrogatepass")
        out += bytes([1]) + struct.pack(">H", len(e)) + e
        i += 3 + ln
    else:
        sz = sizes[t]; out += b[i:i+1+sz]; i += 1 + sz
        if t in (5, 6): k += 1
    k += 1
out += b[i:]
open(path, "wb").write(out)
print("renamed entries:", changed)
