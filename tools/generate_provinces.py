"""Generate the PCB2 province asset from the pinned ISTAT archive, offline."""
import argparse
import hashlib
import io
import math
from pathlib import Path
import struct
import zipfile

ARCHIVE_SHA256 = "a9075f8d839dcb2b409099703da7bdd37cc214f8967fa7372b32305875ad046f"
ASSET_SHA256 = "b2b0f5e88ec419e725a26ffab0aa2c9d093f6f945aacf4362c00977645af3e3d"
# MIMIT registry IDs in ISTAT COD_REG order (1 through 20), verified December 2026.
REGION_IDS = (13, 16, 19, 5, 17, 15, 18, 14, 12, 20, 1, 9, 2, 4, 8, 6, 3, 7, 11, 10)
LAYER = "ProvCM01012026/ProvCM01012026_WGS84"


def write_count(output, value):
    while value >= 128:
        output.append((value & 127) | 128)
        value >>= 7
    output.append(value)


def write_literals(output, points, start, end):
    if start == end:
        return
    write_count(output, (end - start) << 1)
    last_x, last_y = points[start - 1] if start else (0, 0)
    for i in range(start, end):
        x, y = points[i]
        for delta in (x - last_x, y - last_y):
            write_count(output, 2 * delta if delta >= 0 else -2 * delta - 1)
        last_x, last_y = x, y


class RingEncoder:
    def __init__(self):
        self.rings = []
        self.latest = {}

    def write(self, output, points):
        write_count(output, len(points))
        start = i = 0
        while i < len(points):
            # Only reference exact reverse runs in previously completed rings.
            match = self.latest.get(points[i])
            length = 0
            if match is not None:
                ring, offset = match
                source = self.rings[ring]
                limit = min(offset + 1, len(points) - i)
                while length < limit and points[i + length] == source[offset - length]:
                    length += 1
            if length < 5:
                i += 1
                continue
            write_literals(output, points, start, i)
            write_count(output, (length << 1) | 1)
            write_count(output, ring)
            write_count(output, offset)
            i += length
            start = i
        write_literals(output, points, start, len(points))
        for offset, point in enumerate(points):
            self.latest[point] = (len(self.rings), offset)
        self.rings.append(points)


def encode_feature(output, feature, transformer, encoder):
    geometry = feature.shape.__geo_interface__
    polygons = geometry["coordinates"]
    if geometry["type"] == "Polygon":
        polygons = [polygons]
    rings = bytearray()
    write_count(rings, len(polygons))
    west = south = math.inf
    east = north = -math.inf
    for polygon in polygons:
        write_count(rings, len(polygon))
        for ring in polygon:
            lon, lat = transformer.transform(*zip(*ring))
            west, south = min(west, min(lon)), min(south, min(lat))
            east, north = max(east, max(lon)), max(north, max(lat))
            encoder.write(rings, [(round(x * 1e6), round(y * 1e6)) for x, y in zip(lon, lat)])
    row = feature.record
    output.extend(struct.pack("<2sBH4i", row.SIGLA.encode("ascii"), REGION_IDS[row.COD_REG - 1],
                              row.COD_UTS, math.floor(west * 1e6), math.floor(south * 1e6),
                              math.ceil(east * 1e6), math.ceil(north * 1e6)))
    output.extend(rings)


def main():
    import shapefile
    from pyproj import CRS, Transformer

    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    with args.archive.open("rb") as source:
        if hashlib.file_digest(source, "sha256").hexdigest() != ARCHIVE_SHA256:
            raise ValueError("Unexpected ISTAT archive checksum")
    with zipfile.ZipFile(args.archive) as archive:
        crs = CRS.from_wkt(archive.read(LAYER + ".prj").decode())
        transform = Transformer.from_crs(crs, 4326, always_xy=True)
        with shapefile.Reader(shp=io.BytesIO(archive.read(LAYER + ".shp")),
                              dbf=io.BytesIO(archive.read(LAYER + ".dbf"))) as reader:
            output = bytearray(b"PCB2" + struct.pack("<H", len(reader)))
            encoder = RingEncoder()
            for feature in reader.iterShapeRecords():
                encode_feature(output, feature, transform, encoder)
    if hashlib.sha256(output).hexdigest() != ASSET_SHA256:
        raise ValueError("Unexpected PCB2 asset checksum")
    args.output.write_bytes(output)


if __name__ == "__main__":
    main()
