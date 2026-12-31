"""Synthetic Anvil chunks exercised without a Minecraft install."""
import gzip
import struct
import tempfile
import unittest
import zlib
from pathlib import Path

from tools.export_terrain import export, region


def string(value):
    return struct.pack(">H", len(value)) + value


def tag(kind, name, payload):
    return bytes([kind]) + string(name) + payload


def chunk(status=b"minecraft:full"):
    # A surface at y=-1, indexed relative to the -64 build limit.
    height = sum(64 << (n * 9) for n in range(7))
    heights = tag(12, b"WORLD_SURFACE", struct.pack(">I", 37) + struct.pack(">Q", height) * 37)
    palette = b"".join(tag(8, b"Name", string(name)) + b"\0" for name in (b"minecraft:stone", b"minecraft:water"))
    states = tag(9, b"palette", struct.pack(">BI", 10, 2) + palette)
    # 4 bits per state, high layer water on the east half of each row.
    words = [0] * 240 + [0x1111111100000000] * 16
    states += tag(12, b"data", struct.pack(">I256Q", len(words), *words))
    section = tag(1, b"Y", b"\xff") + tag(10, b"block_states", states + b"\0") + b"\0"
    return tag(10, b"", tag(8, b"Status", string(status)) + tag(3, b"yPos", struct.pack(">i", -4))
               + tag(10, b"Heightmaps", heights + b"\0")
               + tag(9, b"sections", struct.pack(">BI", 10, 1) + section) + b"\0")


def write_region(path, chunks):
    header = bytearray(8192)
    sectors = []
    for i, (slot, codec, data) in enumerate(chunks):
        struct.pack_into(">I", header, slot * 4, ((2 + i) << 8) | 1)
        sectors.append((struct.pack(">IB", len(data) + 1, codec) + data).ljust(4096, b"\0"))
    path.write_bytes(header + b"".join(sectors))


class TerrainTest(unittest.TestCase):
    def test_codecs_and_offsets(self):
        with tempfile.TemporaryDirectory() as tmp:
            directory = Path(tmp)
            path = directory / "r.-1.1.mca"
            output = directory / "map.mtn"
            raw = chunk()
            write_region(path, [(31, 2, zlib.compress(raw)), (32, 1, gzip.compress(raw)),
                                (33, 3, raw), (34, 3, chunk(b"minecraft:noise")),
                                (35, 130, b"")])
            (directory / "c.-29.33.mcc").write_bytes(zlib.compress(raw))
            original = path.read_bytes()
            self.assertEqual(export(directory, output), 0)
            self.assertEqual(path.read_bytes(), original)
            data = gzip.decompress(output.read_bytes())
            self.assertEqual(data[:12], b"MTN1" + struct.pack(">ii", -1, 1))
            tile = data[12:]
            self.assertEqual(len(tile), 16384)
            for offset in (124, 512, 516, 524):
                self.assertEqual(tile[offset:offset + 4], b"\x58\x58\x18\x18")
            self.assertEqual(sum(bool(cell) for cell in tile), 64)

    def test_invalid_chunk_does_not_destroy_previous_export(self):
        with tempfile.TemporaryDirectory() as tmp:
            directory = Path(tmp)
            path = directory / "r.0.0.mca"
            output = directory / "map.mtn"
            output.write_bytes(b"previous")
            write_region(path, [(0, 2, b"broken")])
            self.assertEqual(region(path)[1], 1)
            with self.assertRaises(ValueError):
                export(directory, output)
            self.assertEqual(output.read_bytes(), b"previous")


if __name__ == "__main__":
    unittest.main()
