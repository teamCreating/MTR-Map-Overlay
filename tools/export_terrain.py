"""Export completed Java Edition Anvil chunks to an MTR Navigation surface map."""
import argparse
import gzip
import os
import re
import struct
import sys
import tempfile
import zlib
from functools import lru_cache
from pathlib import Path
from urllib.parse import quote_plus

MAX_REGIONS = 4096
MAX_CHUNK = 16 << 20
# Eight terrain types, each with 16 brightness steps. Zero means no sample.
REGION = re.compile(r"r\.(-?\d+)\.(-?\d+)\.mca")


class Nbt:
    """Read only the NBT fields needed for surface samples. Skip bulk arrays in place."""
    keys = {b"Status", b"sections", b"Y", b"block_states", b"palette", b"Name",
            b"data", b"Heightmaps", b"WORLD_SURFACE", b"yPos"}
    sizes = (0, 1, 2, 4, 8, 4, 8)

    def __init__(self, data):
        self.data = data
        self.i = 0

    def take(self, n):
        start = self.i
        self.i += n
        if n < 0 or self.i > len(self.data):
            raise ValueError("Invalid NBT length")
        return self.data[start:self.i]

    def number(self, size):
        return int.from_bytes(self.take(size), "big", signed=True)

    def string(self):
        return self.take(int.from_bytes(self.take(2), "big"))

    def read(self):
        if self.number(1) != 10:
            raise ValueError("Expected compound")
        self.string()
        return self.tag(10, True, 0)

    def tag(self, kind, keep, depth):
        if depth > 64 or not 1 <= kind <= 12:
            raise ValueError("Invalid NBT")
        if kind <= 6:
            return self.number(self.sizes[kind])
        if kind == 8:
            return self.string()
        if kind == 10:
            result = {}
            while (child := self.number(1)):
                name = self.string()
                wanted = keep and name in self.keys
                value = self.tag(child, wanted, depth + 1)
                if wanted:
                    result[name] = value
            return result
        if kind == 9:
            child, count = self.number(1), self.number(4)
            if not 0 <= count <= MAX_CHUNK:
                raise ValueError("Invalid list")
            if 1 <= child <= 6:
                self.take(count * self.sizes[child])
                return
            if count > 65536:
                raise ValueError("Large list")
            items = []
            for _ in range(count):
                item = self.tag(child, keep, depth + 1)
                if keep:
                    items.append(item)
            return items
        count = self.number(4)
        data = self.take(count * {7: 1, 11: 4, 12: 8}[kind])
        if keep and kind == 12:
            return struct.unpack(f">{count}Q", data)


def packed(words, bits, index):
    word, position = divmod(index, 64 // bits)
    return (words[word] >> (position * bits)) & ((1 << bits) - 1)


@lru_cache(maxsize=4096)
def material(name):
    block = name.split(b":")[-1]
    if block in (b"air", b"cave_air", b"void_air"):
        return 0
    for i, tokens in enumerate(((b"water", b"kelp", b"seagrass", b"bubble_column"),
                                (b"grass", b"leaves", b"moss", b"fern", b"vine"),
                                (b"sand", b"terracotta"), (b"snow", b"ice"),
                                (b"stone", b"slate", b"concrete", b"brick"),
                                (b"log", b"wood", b"planks"), (b"lava",),
                                (b"dirt", b"mud", b"podzol", b"gravel")), 1):
        if any(token in block for token in tokens):
            return i
    return 5


def surface(chunk):
    if chunk[b"Status"] not in (b"minecraft:full", b"full"):
        return
    sections = {s[b"Y"]: s[b"block_states"] for s in chunk[b"sections"] if b"block_states" in s}
    heights = chunk[b"Heightmaps"][b"WORLD_SURFACE"]
    bits = next((b for b in range(1, 17) if (255 // (64 // b)) + 1 == len(heights)), None)
    if bits is None:
        raise ValueError("Invalid surface heightmap")
    bottom = chunk[b"yPos"] * 16
    for z in range(2, 16, 4):
        for x in range(2, 16, 4):
            pos = z * 16 + x
            y = bottom + packed(heights, bits, pos) - 1
            if y < bottom:
                continue
            state = sections[y // 16]
            palette = state[b"palette"]
            index = 0 if len(palette) == 1 else packed(
                state[b"data"], max(4, (len(palette) - 1).bit_length()), (y % 16) * 256 + pos)
            color = material(palette[index][b"Name"])
            if color:
                yield x // 4, z // 4, y, color


def region(path):
    rx, rz = map(int, REGION.fullmatch(path.name).groups())
    terrain, elevations = bytearray(128 * 128), [None] * (128 * 128)
    failures = 0
    with path.open("rb") as f:
        locations = f.read(4096)
        if len(locations) != 4096:
            if locations:
                raise ValueError(f"Truncated region header: {path}")
            return terrain, 0
        for slot, (entry,) in enumerate(struct.iter_unpack(">I", locations)):
            if not entry:
                continue
            try:
                f.seek((entry >> 8) * 4096)
                length, codec = struct.unpack(">IB", f.read(5))
                if codec & 128:
                    codec &= 127
                    external = path.with_name(f"c.{rx * 32 + slot % 32}.{rz * 32 + slot // 32}.mcc")
                    with external.open("rb") as stream:
                        data = stream.read(MAX_CHUNK + 1)
                    if len(data) > MAX_CHUNK:
                        raise ValueError("External chunk is too large")
                else:
                    if not 1 < length <= (entry & 255) * 4096 - 4:
                        raise ValueError("Bad chunk length")
                    data = f.read(length - 1)
                if codec in (1, 2):
                    stream = zlib.decompressobj(47)
                    data = stream.decompress(data, MAX_CHUNK)
                    if not stream.eof:
                        raise ValueError("Bad compressed data")
                elif codec != 3:
                    raise ValueError(f"Unsupported chunk compression {codec}")
                samples = list(surface(Nbt(data).read()))
                for x, z, y, color in samples:
                    i = (slot // 32 * 4 + z) * 128 + slot % 32 * 4 + x
                    terrain[i], elevations[i] = color, y
            except (KeyError, IndexError, ValueError, TypeError, OSError, struct.error, zlib.error) as error:
                if not failures:
                    print(f"{path.name} slot {slot}: {error}", file=sys.stderr)
                failures += 1
    for i, color in enumerate(terrain):
        if color:
            nw = elevations[i - 129] if i >= 128 and i % 128 else None
            slope = elevations[i] - nw if nw is not None and color != 1 else 0
            terrain[i] = color * 16 + max(0, min(15, 8 + slope))
    return terrain, failures


def export(source, output):
    paths = sorted(p for p in source.glob("r.*.*.mca") if REGION.fullmatch(p.name))
    output.parent.mkdir(parents=True, exist_ok=True)
    count = skipped = 0
    with tempfile.NamedTemporaryFile(dir=output.parent, delete=False) as temp:
        tmp = Path(temp.name)
    try:
        with gzip.open(tmp, "wb", compresslevel=3) as dest:
            dest.write(b"MTN1")
            for path in paths:
                _, x, z, _ = path.name.split(".")
                data, failures = region(path)
                skipped += failures
                if not any(data):
                    continue
                count += 1
                if count > MAX_REGIONS:
                    raise ValueError("Map exceeds 4096 regions")
                dest.write(struct.pack(">ii", int(x), int(z)))
                dest.write(data)
                print(f"{count}  {path.name}", flush=True)
        if not count:
            raise ValueError(f"No readable full chunks in {source}")
        os.replace(tmp, output)
    finally:
        tmp.unlink(missing_ok=True)
    print(f"{count} regions, {skipped} skipped chunks -> {output}")
    return skipped


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("world", type=Path, help="Stopped world or snapshot containing region/")
    parser.add_argument("--dimension", default="minecraft:overworld")
    parser.add_argument("--server", help="Server address as entered in the multiplayer list")
    parser.add_argument("--game", type=Path, default=Path("."), help="Client instance or distribution staging folder")
    args = parser.parse_args()
    if not re.fullmatch(r"[a-z0-9_.-]+:[a-z0-9_./-]+", args.dimension):
        parser.error("Expected namespace:path")
    ns, name = args.dimension.split(":")
    if any(s in ("", ".", "..") for s in [ns, *name.split("/")]):
        parser.error("Invalid dimension")
    source = args.world / {"minecraft:overworld": "", "minecraft:the_nether": "DIM-1",
                           "minecraft:the_end": "DIM1"}.get(args.dimension, f"dimensions/{ns}/{name}") / "region"
    if not source.is_dir():
        parser.error(f"Missing {source}")
    base = args.world / "mtrnav"
    if args.server is not None:
        address = quote_plus(args.server.strip().lower()).replace("~", "%7E").replace("%2A", "*")
        if not address or address in (".", "..") or "*" in address:
            parser.error("Invalid server address")
        base = args.game / "config/mtrnav/maps" / ("server-" + address)
    skipped = export(source, base / ns / (name + ".mtn"))
    return 2 if skipped else 0


if __name__ == "__main__":
    sys.exit(main())
