"""Verify the offline MCB1 asset, optionally against ISTAT and a packaged APK."""

import argparse
from collections import Counter
from hashlib import sha256
from pathlib import Path
import struct
from zipfile import ZIP_STORED, ZipFile
import zlib

from generate_municipality_boundaries import ASSETS, ASSET_SHA256, catalogue_codes, read_shapes


ASSET = "boundaries.mcb"
SIZE = 17_847_948
BLOCK = 32_768
RAW_SIZE = 19_829_298
TOWNS = 7894
ARCS = 25_040
REF_SIZE = 154_841
BLOCKS = (RAW_SIZE + BLOCK - 1) // BLOCK
MERGERS = {18094: (18082, 18094), 24129: (24027, 24071)}


def require(condition, message):
    if not condition:
        raise ValueError(message)


class Reader:
    """One bounded record. Overlong encodings or trailing bytes indicate corruption."""

    def __init__(self, data):
        self.data = data
        self.pos = 0

    def number(self):
        value = 0
        for shift in range(0, 35, 7):
            require(self.pos < len(self.data), "Truncated integer")
            byte = self.data[self.pos]
            self.pos += 1
            value |= (byte & 127) << shift
            if byte < 128:
                require(not shift or byte, "Noncanonical integer")
                return value
        raise ValueError("Oversized integer")

    def signed(self):
        n = self.number()
        return (n >> 1) ^ -(n & 1)

    def done(self):
        require(self.pos == len(self.data), "Trailing data in record")


def offsets(data, pos, count, end):
    table = struct.unpack_from(f"<{count + 1}I", data, pos)
    require(table[0] == 0 and table[-1] == end, "Invalid offset range")
    require(all(a < b for a, b in zip(table, table[1:])), "Unordered offsets")
    return table


def inflate(data, size):
    decoder = zlib.decompressobj()
    raw = decoder.decompress(data, size + 1)
    require(len(raw) == size and decoder.eof and not decoder.unused_data, "Invalid block")
    return raw


def decode_arc(data):
    reader = Reader(data)
    count = reader.number()
    require(2 <= count <= 7405, "Invalid arc length")
    points = []
    x = y = 0
    for _ in range(count):
        x += reader.signed()
        y += reader.signed()
        require(0 < x < 1_500_000_000 and 3_000_000_000 < y < 6_000_000_000,
                "Invalid UTM millimetres")
        require(not points or (x, y) != points[-1], "Collapsed segment")
        points.append((x, y))
    reader.done()
    return points


def load_arcs(data, pos):
    starts = offsets(data, pos, ARCS, RAW_SIZE)
    pos += 4 * (ARCS + 1)
    payload = pos + 4 * (BLOCKS + 1)
    blocks = offsets(data, pos, BLOCKS, len(data) - payload)
    raw = bytearray()
    for a, b in zip(blocks, blocks[1:]):
        raw.extend(inflate(data[payload + a:payload + b], min(BLOCK, RAW_SIZE - len(raw))))
    arcs = [decode_arc(raw[a:b]) for a, b in zip(starts, starts[1:])]
    require(sum(map(len, arcs)) == 3_745_075, "Unexpected vertex count")
    return arcs


def decode_ring(reader, arcs, uses):
    count = reader.number()
    require(0 < count <= ARCS, "Invalid ring length")
    points = []
    for _ in range(count):
        ref = reader.signed()
        require(1 <= abs(ref) <= ARCS, "Invalid arc reference")
        uses[ref] += 1
        part = arcs[abs(ref) - 1]
        if ref < 0:
            part = part[::-1]
        require(not points or points[-1] == part[0], "Disconnected arcs")
        points.extend(part[1:] if points else part)
    require(len(points) >= 4 and points[0] == points[-1], "Open ring")
    return points


def inside(point, ring):
    """Even-odd containment for probes away from an edge."""
    x, y = point
    odd = False
    for (a, b), (c, d) in zip(ring, ring[1:]):
        if (b > y) != (d > y) and ((c - a) * (y - b) > (x - a) * (d - b)) == (d > b):
            odd = not odd
    return odd


def ring_signature(ring):
    # Compare every vertex in order, allowing a rotated start but never a reversal.
    points = ring[:-1]
    first = min(points)
    start = points.index(first)
    ordered = points[start:] + points[:start]
    if points.count(first) > 1:
        ordered = min(points[i:] + points[:i] for i, p in enumerate(points) if p == first)
    return sha256(b"".join(struct.pack("<qq", x, y) for x, y in ordered)).digest()


def component_signature(rings):
    boxes = []
    for ring in rings:
        xs, ys = zip(*ring)
        boxes.append((min(xs), min(ys), max(xs), max(ys)))
    signatures = []
    for i, ring in enumerate(rings):
        area = sum(a * d - b * c for (a, b), (c, d) in zip(ring, ring[1:]))
        require(area != 0, "Degenerate ring")
        # A hole must be nested inside an exterior. Use an edge midpoint as a probe.
        x, y = ((a + b) / 2 for a, b in zip(ring[0], ring[1]))
        depth = sum(inside((x, y), rings[j]) for j, (l, b, r, t) in enumerate(boxes)
                    if i != j and l <= x <= r and b <= y <= t)
        require((area > 0) == (depth % 2 == 1), "Orientation and nesting disagree")
        signatures.append(ring_signature(ring))
    return signatures


def verify(data):
    require(len(data) == SIZE, "Wrong asset size")
    header = struct.unpack_from("<4s7I32s", data)
    require(header[:-1] == (b"MCB1", 32632, 1000, BLOCK, TOWNS, REF_SIZE, ARCS, RAW_SIZE),
            "Wrong MCB1 metadata")
    require(sha256(data[64:]).digest() == header[-1], "Body checksum mismatch")
    pos = 64 + 8 * TOWNS
    directory = list(struct.iter_unpack("<II", data[64:pos]))
    require([code for code, _ in directory] == catalogue_codes(), "Catalogue mismatch")
    require(directory[0][1] == 0, "Invalid first offset")
    arcs = load_arcs(data, pos + REF_SIZE)
    uses = Counter()
    result = {}
    vertices = 0
    for (code, a), (_, b) in zip(directory, directory[1:] + [(0, REF_SIZE)]):
        require(a < b <= REF_SIZE, "Invalid town offset")
        reader = Reader(data[pos + a:pos + b])
        components = MERGERS.get(code, (code,))
        require(reader.number() == len(components), "Invalid component count")
        for source_code in components:
            count = reader.number()
            require(1 <= count <= 8872, "Invalid ring count")
            rings = [decode_ring(reader, arcs, uses) for _ in range(count)]
            vertices += sum(map(len, rings))
            result[source_code] = component_signature(rings)
        reader.done()
    require(len(result) == 7896 and sum(map(len, result.values())) == 8872 and vertices == 6_968_899,
            "Unexpected reconstructed layer counts")
    pairs = Counter((uses[i], uses[-i]) for i in range(1, ARCS + 1))
    require(pairs == {(1, 1): 23794, (1, 0): 1246}, "Missing or misdirected shared arcs")
    return result


def compare_source(path, result):
    for code, rings in read_shapes(path):
        rounded = [[(round(x * 1000), round(y * 1000)) for x, y in ring] for ring in rings]
        require([ring_signature(w) for w in rounded] == result.pop(code, None),
                "Reconstructed ring differs from ISTAT")
    require(not result, "Source omitted records")
    print("All 6,968,899 reconstructed vertices match ISTAT at millimetre precision.")


def check_apk(path):
    with ZipFile(path) as apk:
        for name in (ASSET, "catalogue.json", "NOTICE.txt"):
            key = "assets/municipalities/" + name
            entries = [item for item in apk.infolist() if item.filename == key]
            source = (ASSETS / name).read_bytes()
            require(len(entries) == 1 and entries[0].file_size == len(source), "Missing or invalid APK asset")
            if name == ASSET:
                require(entries[0].compress_type == ZIP_STORED, "APK compressed the MCB1 asset")
            require(apk.read(entries[0]) == source, "APK asset differs from source")
    print("APK matches the boundaries, catalogue and notice. MCB1 is stored without recompression.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--archive", type=Path, help="compare all rings with the pinned ISTAT ZIP")
    parser.add_argument("--apk", type=Path, help="check the assets in a built APK")
    args = parser.parse_args()
    path = ASSETS / ASSET
    require(path.stat().st_size == SIZE, "Unexpected boundary file length")
    data = path.read_bytes()
    require(sha256(data).hexdigest() == ASSET_SHA256, "Unreviewed boundary file")
    result = verify(data)
    print("MCB1 verified: 7,894 municipalities, 25,040 arcs, 8,872 closed rings and both unions.")
    if args.archive:
        compare_source(args.archive, result)
    if args.apk:
        check_apk(args.apk)


if __name__ == "__main__":
    main()
