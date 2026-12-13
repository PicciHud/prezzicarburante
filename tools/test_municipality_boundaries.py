"""Small offline regression tests for MCB1. No SDK, input ZIP or network required."""

from collections import Counter
from contextlib import redirect_stdout
import io
import struct
import unittest
from zipfile import ZIP_DEFLATED, ZipFile
import zlib

import check_municipality_boundaries as check
import generate_municipality_boundaries as generate


class BoundaryTests(unittest.TestCase):
    def test_bad_header_and_checksum(self):
        data = bytearray((check.ASSETS / check.ASSET).read_bytes())
        with self.assertRaisesRegex(ValueError, "size"):
            check.verify(data[:-1])
        data[4] ^= 1
        with self.assertRaisesRegex(ValueError, "metadata"):
            check.verify(data)
        data[4] ^= 1
        data[-1] ^= 1
        with self.assertRaisesRegex(ValueError, "checksum"):
            check.verify(data)

    def test_invalid_index(self):
        for offsets in [(1, 2, 3), (0, 0, 3), (0, 4, 3), (0, 2, 4)]:
            with self.assertRaises(ValueError):
                check.offsets(struct.pack("<3I", *offsets), 0, 2, 3)

    def test_block_limits(self):
        block = zlib.compress(b"abc")
        self.assertEqual(check.inflate(block, 3), b"abc")
        for raw, size in [(block, 2), (block, 4), (block[:-1], 3), (block + block, 3)]:
            with self.assertRaises(ValueError):
                check.inflate(raw, size)

    def test_integer_limits(self):
        for data in [b"\x80", b"\x81\x00", b"\x80" * 5 + b"\x01"]:
            with self.assertRaises(ValueError):
                check.Reader(data).number()
        arc = [(500001.001, 5100000.001), (500000, 5100001.002)]
        encoded = bytearray()
        generate.encode_arc(encoded, arc)
        self.assertEqual(check.decode_arc(encoded), [(500001001, 5100000001), (500000000, 5100001002)])
        with self.assertRaises(ValueError):
            check.decode_arc(encoded + b"\0")

    def test_ring_direction_and_connectivity(self):
        a, b, c = (0, 0), (0, 1), (1, 0)
        arcs = [[a, b], [a, c, b]]
        # ZigZag references +1, -2.
        ring = check.decode_ring(check.Reader(bytes([2, 2, 3])), arcs, Counter())
        self.assertEqual(ring, [a, b, c, a])
        for record in ([1, 0], [1, 2], [2, 2, 4]):
            with self.assertRaises(ValueError):
                check.decode_ring(check.Reader(bytes(record)), arcs, Counter())

    def test_hole_and_island(self):
        def square(start, end):
            return [(start, start), (start, end), (end, end), (end, start), (start, start)]
        outer, hole, island = square(0, 10), square(1, 9)[::-1], square(2, 8)
        check.component_signature([outer, hole, island, square(11, 12)])
        with self.assertRaises(ValueError):
            check.component_signature([outer, hole[::-1]])

    def test_recompressed_apk_entry(self):
        stream = io.BytesIO()
        with ZipFile(stream, "w", compression=ZIP_DEFLATED) as apk:
            apk.writestr("assets/municipalities/" + check.ASSET, bytes(check.SIZE))
        with self.assertRaisesRegex(ValueError, "compressed"):
            check.check_apk(stream)

    def test_stored_apk_entries(self):
        stream = io.BytesIO()
        with ZipFile(stream, "w") as apk:
            for name in (check.ASSET, "catalogue.json", "NOTICE.txt"):
                apk.writestr("assets/municipalities/" + name, (check.ASSETS / name).read_bytes())
        with redirect_stdout(io.StringIO()):
            check.check_apk(stream)


if __name__ == "__main__":
    unittest.main()
