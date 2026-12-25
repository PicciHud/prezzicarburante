"""Verify the reviewed map assets on disk and optionally in a built APK."""

import argparse
from hashlib import sha256
from pathlib import Path
from zipfile import ZipFile


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app/src/main/assets/map"
PREFIX = "assets/map/"

# Update only after reviewing the upstream changes and notices in docs/DATA_SOURCES.md.
SHA256 = {
    "liberty.json": "906a856a240ce1d4c5a6398e3870d7a2c3b56d66c7f108c0bbc2284f16915aa5",
    "dark.json": "b5f9316a0ac354903a0bdb927c56b3fbadd7f6f75f61bc77d4ac45f65a88eb4f",
    "NOTICE.txt": "2f3f2d07500f00b8a7dcae127c405aa1149f621af1e96a64f9b8740b8284c06b",
    "licenses/openfreemap-styles.txt": "d1754e5d291e4e8b9b0047ddba0a6ec75e1046ccd61a02c2cea3dac58f3fe355",
    "licenses/liberty.txt": "932694202d771c52089e87f13105e02f2b68341f584b0f3d8adc557c9d7cefa3",
    "licenses/dark.txt": "af3dc5ef93dcc803b22a2d016c82c4043114bd1f434affdb18104d09c1b17d4c",
    "licenses/maplibre-android.txt": "db3cc41e2c79f394a1dddd890c55c263426175029a898d5167820498ddebf152",
    "licenses/freetype-credit.txt": "ab8e52039a0170a0ffcb935c6908414a06dd988facf75446ba1474201c60c8a6",
    "licenses/harfbuzz.txt": "ba8f810f2455c2f08e2d56bb49b72f37fcf68f1f4fade38977cfd7372050ad64",
    "licenses/native-additional.txt": "ca13d9e161781d0070d0bea6723f5e9be12f5470816322383a94e31f8872d947",
    "licenses/gestures.txt": "e82169bcba4d61ddb2d838aa154d153517e227efb07a60668efbcc472b18773f",
    "licenses/maplibre-java.txt": "dadad2362fe4add0a1cad6d134dd76e9a1b393ca26b5ab7d2404fc9ee8bd6ce1",
    "licenses/android-components.txt": "470bdb94adf1185370666bbe25b6a9153112cad8d3fee982a9d617258c011b73",
    "licenses/apache-2.0.txt": "cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30",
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
    parser.add_argument("--apk", type=Path, help="debug or release APK to check after assembly")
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
