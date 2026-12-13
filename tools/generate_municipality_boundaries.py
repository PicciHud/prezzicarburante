"""Generate the MCB1 municipal boundaries offline from the pinned ISTAT archive."""

import argparse
from collections import defaultdict
import hashlib
import json
from pathlib import Path
import struct
from zipfile import ZipFile
import zlib


ARCHIVE_SHA256 = "a9075f8d839dcb2b409099703da7bdd37cc214f8967fa7372b32305875ad046f"
LAYER = "Com01012026/Com01012026_WGS84"
ASSETS = Path(__file__).resolve().parents[1] / "app/src/main/assets/municipalities"
CATALOGUE_SHA256 = "57cae9c036101bbd2febf9f2f649c51603237919ec4b94189cb25b9c378e1936"
ASSET_SHA256 = "ebede1f3ba54fa99307cdd8a6b6a3e901491cf0199de1f44f1564a16e4614bf7"
# January shape codes to February catalogue codes. Keep each former territory separate.
SUCCESSOR = {18082: 18094, 24027: 24129, 24071: 24129}
BLOCK = 32768


def catalogue_codes():
    data = (ASSETS / "catalogue.json").read_bytes()
    if hashlib.sha256(data).hexdigest() != CATALOGUE_SHA256:
        raise ValueError("Unreviewed municipality catalogue")
    return [int(row[0]) for row in json.loads(data)["places"]]


def read_shapes(path):
    """Read only the fixed Polygon and PRO_COM fields in this exact edition."""
    with path.open("rb") as source:
        if hashlib.file_digest(source, "sha256").hexdigest() != ARCHIVE_SHA256:
            raise ValueError("Unexpected ISTAT archive checksum")
        with ZipFile(source) as archive:
            if b"WGS_1984_UTM_Zone_32N" not in archive.read(LAYER + ".prj"):
                raise ValueError("Unexpected projection")
            dbf = archive.read(LAYER + ".dbf")
            records, header, width = struct.unpack_from("<IHH", dbf, 4)
            offset = 1  # deletion flag
            for pos in range(32, header - 1, 32):
                length = dbf[pos + 16]
                if dbf[pos:pos + 11].split(b"\0")[0] == b"PRO_COM":
                    break
                offset += length
            else:
                raise ValueError("Missing PRO_COM")
            with archive.open(LAYER + ".shp") as shp:
                shp.read(100)
                for i in range(records):
                    start = header + i * width
                    code = int(dbf[start + offset:start + offset + length])
                    number, words = struct.unpack(">II", shp.read(8))
                    record = shp.read(words * 2)
                    kind, parts, size = struct.unpack_from("<I32xII", record)
                    if number != i + 1 or kind != 5 or dbf[start] != 32:
                        raise ValueError("Unexpected shape record")
                    offsets = struct.unpack_from(f"<{parts}I", record, 44) + (size,)
                    points = list(struct.iter_unpack("<dd", record[44 + 4 * parts:]))
                    rings = [points[a:b] for a, b in zip(offsets, offsets[1:])]
                    if len(points) != size or any(len(r) < 4 or r[0] != r[-1] for r in rings):
                        raise ValueError("Invalid source ring")
                    yield code, rings


def junctions(shapes):
    # Test the original points before rounding. A reversed shared edge has the same neighbours.
    neighbours = {}
    cuts = set()
    for rings in shapes.values():
        for ring in rings:
            for i, point in enumerate(ring[:-1]):
                a = ring[i - 1] if i else ring[-2]
                b = ring[i + 1]
                pair = (a, b) if a < b else (b, a)
                if neighbours.setdefault(point, pair) != pair:
                    cuts.add(point)
    return cuts


def split_ring(ring, cuts):
    starts = [i for i, point in enumerate(ring[:-1]) if point in cuts]
    if not starts:
        starts = [ring.index(min(ring))]
    for a, b in zip(starts, starts[1:] + starts[:1]):
        yield tuple(ring[a:b + 1] if a < b else ring[a:-1] + ring[:b + 1])


def varint(out, number):
    while number >= 128:
        out.append((number & 127) | 128)
        number >>= 7
    out.append(number)


def signed(out, number):
    varint(out, 2 * number if number >= 0 else -2 * number - 1)


def encode_arc(out, arc):
    varint(out, len(arc))
    x = y = 0
    for east, north in arc:
        u, v = round(east * 1000), round(north * 1000)
        if (u, v) == (x, y):
            raise ValueError("Vertex collapsed on the millimetre grid")
        signed(out, u - x)
        signed(out, v - y)
        x, y = u, v


def encode_shapes(shapes):
    cuts = junctions(shapes)
    if len(shapes) != 7896 or len(cuts) != 16295:
        raise ValueError("Unexpected detailed layer topology")
    arc_ids = {}
    raw = bytearray()
    offsets = [0]
    towns = defaultdict(list)
    for code, rings in sorted(shapes.items()):
        component = bytearray()
        varint(component, len(rings))
        for ring in rings:
            refs = []
            for arc in split_ring(ring, cuts):
                ref = arc_ids.get(arc) or -arc_ids.get(arc[::-1], 0)
                if not ref:
                    ref = len(offsets)
                    arc_ids[arc] = ref
                    encode_arc(raw, arc)
                    offsets.append(len(raw))
                refs.append(ref)
            varint(component, len(refs))
            for ref in refs:
                signed(component, ref)
        towns[SUCCESSOR.get(code, code)].append(component)
    if sorted(towns) != catalogue_codes():
        raise ValueError("Geometry and catalogue codes differ")
    return towns, offsets, raw


def generate(path):
    towns, offsets, raw = encode_shapes(dict(read_shapes(path)))
    directory = bytearray()
    refs = bytearray()
    for code, components in sorted(towns.items()):
        directory.extend(struct.pack("<II", code, len(refs)))
        varint(refs, len(components))
        for component in components:
            refs.extend(component)

    compressed = bytearray()
    blocks = [0]
    for start in range(0, len(raw), BLOCK):
        compressed.extend(zlib.compress(raw[start:start + BLOCK], level=6))
        blocks.append(len(compressed))
    body = directory + refs
    for table in (offsets, blocks):
        body.extend(struct.pack(f"<{len(table)}I", *table))
    body.extend(compressed)
    header = struct.pack("<4s7I32s", b"MCB1", 32632, 1000, BLOCK, len(towns), len(refs),
                         len(offsets) - 1, len(raw), hashlib.sha256(body).digest())
    return header + body


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", type=Path)
    parser.add_argument("output", type=Path, nargs="?", help="new output file, otherwise verify the bundled copy")
    args = parser.parse_args()
    data = generate(args.archive)
    digest = hashlib.sha256(data).hexdigest()
    if digest != ASSET_SHA256:
        raise SystemExit(f"Unexpected MCB1 digest {digest}. Check the inputs and zlib {zlib.ZLIB_RUNTIME_VERSION}.")
    if args.output:
        with args.output.open("xb") as target:
            target.write(data)
    elif data != (ASSETS / "boundaries.mcb").read_bytes():
        raise SystemExit("Generated data differs from the bundled asset")
    print(f"MCB1: {len(data)} bytes, SHA-256 {digest}")


if __name__ == "__main__":
    main()
