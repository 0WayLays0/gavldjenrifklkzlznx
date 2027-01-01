#!/usr/bin/env python3
"""What a jar calls that is not in the version of another mod it is run with: link_check.py <prefix> <jar or folder to check> <that mod's jar>.
For the bridges to other mods (compat/, and the merged addon's), when those mods move on. Reads the classes, runs nothing."""
import os
import struct
import sys
import zipfile


def classes(path):
    if os.path.isdir(path):
        for d, _, files in os.walk(path):
            for f in files:
                if f.endswith(".class"):
                    yield open(os.path.join(d, f), "rb").read()
    else:
        with zipfile.ZipFile(path) as z:
            for n in z.namelist():
                if n.endswith(".class") and not n.startswith("META-INF/"):
                    yield z.read(n)


def parse(b):
    """(name, super, interfaces, members it has, what it refers to)"""
    n, at, pool = struct.unpack(">H", b[8:10])[0], 10, [None]
    while len(pool) < n:
        t = b[at]
        if t == 1:
            size = struct.unpack(">H", b[at + 1:at + 3])[0]
            pool.append(b[at + 3:at + 3 + size].decode("utf-8", "replace"))
            at += 3 + size
        elif t in (5, 6):
            pool += [None, None]
            at += 9
        else:
            size = {3: 4, 4: 4, 7: 2, 8: 2, 9: 4, 10: 4, 11: 4, 12: 4, 15: 3, 16: 2, 17: 4, 18: 4, 19: 2, 20: 2}[t]
            pool.append((t, b[at + 1:at + 1 + size]))
            at += 1 + size
    u2 = lambda p: struct.unpack(">H", b[p:p + 2])[0]
    two = lambda e: struct.unpack(">HH", e[1])
    name = lambda i: pool[struct.unpack(">H", pool[i][1])[0]] if i else None
    me, sup = name(u2(at + 2)), name(u2(at + 4))
    k = u2(at + 6)
    faces = [name(u2(at + 8 + 2 * i)) for i in range(k)]
    at += 8 + 2 * k
    members = set()
    for _ in range(2):
        for _ in range((at := at + 2) and u2(at - 2)):
            members.add((pool[u2(at + 2)], pool[u2(at + 4)]))
            attrs = u2(at + 6)
            at += 8
            for _ in range(attrs):
                at += 6 + struct.unpack(">I", b[at + 2:at + 6])[0]
    refs = set()
    for e in pool:
        if isinstance(e, tuple) and e[0] in (9, 10, 11):
            c, nt = two(e)
            a, d = two(pool[nt])
            refs.add((name(c), pool[a], pool[d]))
        elif isinstance(e, tuple) and e[0] == 7:
            refs.add((pool[struct.unpack(">H", e[1])[0]], None, None))
    return me, sup, faces, members, refs


def main():
    prefix, mine, lib = sys.argv[1:4]
    there = {p[0]: p for p in map(parse, classes(lib))}

    def has(c, what):
        """Whether {c} or what it comes from has it; None if that goes out of the jar."""
        if c not in there:
            return None
        _, sup, faces, members, _ = there[c]
        if what in members:
            return True
        up = [has(x, what) for x in [sup, *faces] if x and x != "java/lang/Object"]
        return True if True in up else None if None in up else False
    lost = {}
    for me, _, _, _, refs in map(parse, classes(mine)):
        for c, n, d in refs:
            if c.startswith(prefix) and (c not in there or n and has(c, (n, d)) is False):
                lost.setdefault((c, n, d) if c in there else (c, None, None), set()).add(me)
    for (c, n, d), by in sorted(lost.items(), key=str):
        print("LOST", c, n or "", d or "", "<-", ", ".join(sorted(by))[:200])
        if n:
            print("     now:", [m for m in sorted(there[c][3]) if m[0] == n])
    print(len(lost), "lost")


if __name__ == "__main__":
    main()
