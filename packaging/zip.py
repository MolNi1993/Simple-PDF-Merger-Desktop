"""Packs a folder as a ZIP file: python3 packaging/zip.py <folder> <file.zip>

Every entry goes through writestr(), so names with umlauts carry the UTF-8 flag and Windows shows them correctly.
"""
import os
import sys
import zipfile

folder, target = os.path.abspath(sys.argv[1]), sys.argv[2]
parent = os.path.dirname(folder)
with zipfile.ZipFile(target, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
    for path, folders, files in os.walk(folder):
        folders.sort()
        info = zipfile.ZipInfo(os.path.relpath(path, parent).replace(os.sep, "/") + "/", (2026, 12, 23, 0, 0, 0))
        info.external_attr = (0o40755 << 16) | 0x10
        z.writestr(info, b"")
        for name in sorted(files):
            full = os.path.join(path, name)
            info = zipfile.ZipInfo(os.path.relpath(full, parent).replace(os.sep, "/"), (2026, 12, 23, 0, 0, 0))
            info.external_attr = (0o100755 if os.access(full, os.X_OK) else 0o100644) << 16
            info.compress_type = zipfile.ZIP_DEFLATED
            with open(full, "rb") as f:
                z.writestr(info, f.read())
with zipfile.ZipFile(target) as z:
    assert z.testzip() is None
    for info in z.infolist():
        assert info.filename.isascii() or info.flag_bits & 0x800, info.filename
