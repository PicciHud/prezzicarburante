"""Verify the reviewed debug map assets on disk and optionally in a built APK."""

import argparse
from hashlib import sha256
from pathlib import Path
from zipfile import ZipFile


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app/src/debug/assets/map"
PREFIX = "assets/map/"

# Update only after reviewing the upstream changes and notices in docs/DATA_SOURCES.md.
SHA256 = {
    "liberty.json": "906a856a240ce1d4c5a6398e3870d7a2c3b56d66c7f108c0bbc2284f16915aa5",
    "dark.json": "b5f9316a0ac354903a0bdb927c56b3fbadd7f6f75f61bc77d4ac45f65a88eb4f",
    "NOTICE.txt": "2f3f2d07500f00b8a7dcae127c405aa1149f621af1e96a64f9b8740b8284c06b",
    "licenses/openfreemap-styles.txt": "d1754e5d291e4e8b9b0047ddba0a6ec75e1046ccd61a02c2cea3dac58f3fe355",
    "licenses/liberty.txt": "932694202d771c52089e87f13105e02f2b68341f584b0f3d8adc557c9d7cefa3",
    "licenses/dark.txt": "af3dc5ef93dcc803b22a2d016c82c4043114bd1f434affdb18104d09c1b17d4c",
}


def verify(label, names, read):
    if sorted(names) != sorted(SHA256):
        raise SystemExit(f"{label} has missing, unexpected or duplicate map assets")
    for name, digest in SHA256.items():
        if sha256(read(name)).hexdigest() != digest:
            raise SystemExit(f"{label} checksum mismatch for {name}")
    print(f"{label} matches all {len(SHA256)} reviewed map assets")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", type=Path, help="debug APK to check after assembly")
    args = parser.parse_args()
    files = [p.relative_to(ASSETS).as_posix() for p in ASSETS.rglob("*") if p.is_file()]
    verify("Source", files, lambda name: (ASSETS / name).read_bytes())
    if args.apk:
        with ZipFile(args.apk) as apk:
            names = [entry.filename[len(PREFIX):] for entry in apk.infolist()
                     if entry.filename.startswith(PREFIX) and not entry.is_dir()]
            verify("APK", names, lambda name: apk.read(PREFIX + name))


if __name__ == "__main__":
    main()
