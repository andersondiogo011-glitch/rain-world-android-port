"""Compare Unity object payloads from the Steam player with the recovered Watcher data."""
import argparse
import hashlib
import json
from pathlib import Path
import struct


def object_table(data):
    version = struct.unpack_from(">I", data, 8)[0]
    if version != 22 or data[16] != 0:
        raise ValueError("Expected a little-endian Unity version 22 serialized file")
    size, base = struct.unpack_from(">QQ", data, 24)
    if size != len(data):
        raise ValueError("Invalid serialized file length")
    offset = data.index(0, 48) + 1
    offset += 4  # build target
    if data[offset]:
        raise ValueError("Embedded type trees are unsupported")
    offset += 1

    def read(fmt):
        nonlocal offset
        value = struct.unpack_from("<" + fmt, data, offset)
        offset += struct.calcsize("<" + fmt)
        return value

    types = []
    for _ in range(read("I")[0]):
        cls, _, _ = read("iBh")
        offset += 32 if cls == 114 else 16
        types.append(cls)
    objects = {}
    for _ in range(read("I")[0]):
        offset = (offset + 3) & ~3
        path_id, start, length, index = read("qQIi")
        if not 0 <= index < len(types) or base + start + length > size or path_id in objects:
            raise ValueError("Invalid object record")
        objects[path_id] = (types[index], memoryview(data)[base + start:base + start + length])
    return objects


def compare(player, recovered):
    result = {}
    for path in sorted(recovered.glob("*.bin")):
        filename, ident = path.stem.rsplit("-", 1)
        result.setdefault(filename, []).append((int(ident), path))
    report = {}
    for filename, entries in result.items():
        table = object_table((player / filename).read_bytes())
        rows = []
        for ident, path in sorted(entries):
            digest = hashlib.sha256(path.read_bytes()).hexdigest()
            item = table.get(ident)
            steam_hash = hashlib.sha256(item[1]).hexdigest() if item else None
            rows.append(dict(path_id=ident, watcher_sha256=digest, steam_sha256=steam_hash,
                             same_bytes=digest == steam_hash))
        report[filename] = rows
    return report


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("player", type=Path)
    parser.add_argument("recovered", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    report = compare(args.player, args.recovered)
    args.output.write_text(json.dumps(report, indent=2) + "\n")
    for name, rows in report.items():
        print(name, sum(row["same_bytes"] for row in rows), "/", len(rows))
