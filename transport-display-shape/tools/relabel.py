import sys, zipfile
src, dst = sys.argv[1:3]
with zipfile.ZipFile(src) as zi, zipfile.ZipFile(dst, "w", zipfile.ZIP_DEFLATED) as zo:
    for it in zi.infolist():
        b = zi.read(it.filename)
        if it.filename.endswith(".class") and len(b) > 8 and b[:4] == b"\xca\xfe\xba\xbe" and b[7] > 65:
            b = b[:6] + b"\x00\x41" + b[8:]
        zo.writestr(it.filename, b)
