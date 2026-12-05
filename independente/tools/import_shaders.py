"""Import the shipped Rain World shader sources into this Unity project."""
import argparse
import collections
from pathlib import Path, PurePosixPath
import posixpath
import re
import zipfile

ROOT = Path(__file__).resolve().parents[1]
INCLUDE = re.compile(rb'(?m)^([ \t]*#[ \t]*include[ \t]*")([^"\r\n]+)(")')
EXTENSIONS = {".cginc", ".shader", ".hlsl", ".compute"}


def import_sources(archive):
    with zipfile.ZipFile(archive) as package:
        names = [n for n in package.namelist() if n.startswith("shaders/")
                 and PurePosixPath(n).suffix in EXTENSIONS]
        if "shaders/WatcherMorphBody.shader" not in names:
            raise ValueError("Missing WatcherMorphBody.shader")
        indexed = {n.casefold(): n for n in names}
        if len(indexed) != len(names):
            raise ValueError("Ambiguous shader paths")
        imported = {}
        corrections = []
        for name in names:
            if ".." in PurePosixPath(name).parts or "\\" in name:
                raise ValueError(name)
            folder = posixpath.dirname(name)

            def resolve(match):
                original = match[2].decode("utf-8")
                if original == "UnityCG.cginc":
                    return match[0]
                path = posixpath.normpath(posixpath.join(folder, original))
                actual = indexed.get(path.casefold())
                if actual is None:
                    raise ValueError(f"{name}: missing {original}")
                if path == actual:
                    return match[0]
                corrections.append((name, original))
                return match[1] + posixpath.relpath(actual, folder).encode() + match[3]

            imported[name] = INCLUDE.sub(resolve, package.read(name))
    for name, data in imported.items():
        target = ROOT / "Assets" / "RainWorld" / name
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(data)
    print(collections.Counter(PurePosixPath(n).suffix for n in imported))
    print(f"Corrected {len(corrections)} include paths")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("archive", type=Path)
    import_sources(parser.parse_args().archive)
