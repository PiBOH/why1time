#!/usr/bin/env python3
"""Zip a directory with its files at the archive root."""
import pathlib
import sys
import zipfile


def main(argv: list[str]) -> int:
    if len(argv) != 3:
        print("usage: zip_dir.py SRC OUT.zip", file=sys.stderr)
        return 2
    src = pathlib.Path(argv[1]).resolve()
    out = pathlib.Path(argv[2]).resolve()
    if not src.is_dir():
        print(f"not a directory: {src}", file=sys.stderr)
        return 2
    files = sorted(path for path in src.rglob("*") if path.is_file())
    if not files:
        print(f"no files in {src}", file=sys.stderr)
        return 2
    out.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as archive:
        for path in files:
            arcname = path.relative_to(src).as_posix()
            info = zipfile.ZipInfo(arcname)
            executable = arcname.endswith(".sh")
            info.external_attr = (0o755 if executable else 0o644) << 16
            info.compress_type = zipfile.ZIP_DEFLATED
            archive.writestr(info, path.read_bytes())
    print(f"ZIP {out} files={len(files)} bytes={out.stat().st_size}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv))
