#!/usr/bin/env python3
"""same_content_check.py <unsigned.apk> <signed.apk>: fails unless both hold exactly the same files."""
import hashlib, re, sys, zipfile
SIGNATURE = re.compile(r"META-INF/([^/]+\.(SF|RSA|DSA|EC)|MANIFEST\.MF)")


def files(path):
    with zipfile.ZipFile(path) as z:
        entries = [i for i in z.infolist() if not SIGNATURE.fullmatch(i.filename)]
        if len(entries) != len({i.filename for i in entries}):
            raise SystemExit(f"{path}: the same name twice")
        return {i.filename: hashlib.sha256(z.read(i)).hexdigest() for i in entries}


def different(one, two):
    a, b = files(one), files(two)
    return sorted(k for k in a.keys() | b.keys() if a.get(k) != b.get(k))


if __name__ == "__main__":
    wrong = different(sys.argv[1], sys.argv[2])
    if wrong:
        raise SystemExit("the signed file is not the one that was checked: " + ", ".join(wrong[:10]))
    print("same content")
