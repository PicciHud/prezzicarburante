"""Generate the PCB1 province asset from the pinned ISTAT archive, offline."""
import argparse
import hashlib
import io
import math
from pathlib import Path
import struct
import zipfile

import shapefile
from pyproj import CRS, Transformer

ARCHIVE_SHA256 = "a9075f8d839dcb2b409099703da7bdd37cc214f8967fa7372b32305875ad046f"
# MIMIT registry IDs in ISTAT COD_REG order (1 through 20), verified December 2026.
REGION_IDS = (13, 16, 19, 5, 17, 15, 18, 14, 12, 20, 1, 9, 2, 4, 8, 6, 3, 7, 11, 10)
LAYER = "ProvCM01012026/ProvCM01012026_WGS84"


def write_count(output, value):
    while value >= 128:
        output.append((value & 127) | 128)
        value >>= 7
    output.append(value)


def encode_feature(output, feature, transformer):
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
            write_count(rings, len(ring))
            last_x = last_y = 0
            for longitude, latitude in zip(lon, lat):
                x, y = round(longitude * 1e6), round(latitude * 1e6)
                for delta in (x - last_x, y - last_y):
                    write_count(rings, 2 * delta if delta >= 0 else -2 * delta - 1)
                last_x, last_y = x, y
    row = feature.record
    output.extend(struct.pack("<2sBH4i", row.SIGLA.encode("ascii"), REGION_IDS[row.COD_REG - 1],
                              row.COD_UTS, math.floor(west * 1e6), math.floor(south * 1e6),
                              math.ceil(east * 1e6), math.ceil(north * 1e6)))
    output.extend(rings)


def main():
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
            output = bytearray(b"PCB1" + struct.pack("<H", len(reader)))
            for feature in reader.iterShapeRecords():
                encode_feature(output, feature, transform)
    args.output.write_bytes(output)


if __name__ == "__main__":
    main()
