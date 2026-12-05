"""Restore Unity's legacy input-axis settings from the Steam player's InputManager."""
import argparse
import json
from pathlib import Path
import struct

from compare_steam import object_table


def restore(source):
    [data] = [obj for cls, obj in object_table(source.read_bytes()).values() if cls == 13]
    offset = 0

    def take(fmt):
        nonlocal offset
        values = struct.unpack_from("<" + fmt, data, offset)
        offset += struct.calcsize("<" + fmt)
        return values

    def string():
        nonlocal offset
        length, = take("I")
        end = offset + length
        if end > len(data):
            raise ValueError("Truncated axis string")
        value = bytes(data[offset:end]).decode("utf-8")
        offset = (end + 3) & ~3
        return value

    count, = take("I")
    lines = ["%YAML 1.1", "%TAG !u! tag:unity3d.com,2011:", "--- !u!13 &1",
             "InputManager:", "  m_ObjectHideFlags: 0", "  serializedVersion: 2", "  m_Axes:"]
    for _ in range(count):
        lines.append("  - serializedVersion: 3")
        for name in ("m_Name", "descriptiveName", "descriptiveNegativeName", "negativeButton",
                     "positiveButton", "altNegativeButton", "altPositiveButton"):
            lines.append(f"    {name}: {json.dumps(string(), ensure_ascii=False)}")
        values = take("fffBB2xiii")
        for key, value in zip(("gravity", "dead", "sensitivity", "snap", "invert", "type",
                               "axis", "joyNum"), values):
            lines.append(f"    {key}: {value}")
    if offset != len(data):
        raise ValueError(f"Unparsed trailer at {offset} of {len(data)} bytes")
    return "\n".join(lines) + "\n", count


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("source", type=Path)
    parser.add_argument("destination", type=Path)
    args = parser.parse_args()
    yaml, count = restore(args.source)
    args.destination.write_text(yaml)
    print(f"Restored {count} axes")
