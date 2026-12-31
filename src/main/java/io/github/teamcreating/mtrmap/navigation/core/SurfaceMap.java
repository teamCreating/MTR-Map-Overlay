package io.github.teamcreating.mtrmap.navigation.core;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** MTN1, a sparse set of 512-block regions. Each byte samples a 4x4 block cell. */
public final class SurfaceMap {
    public static final SurfaceMap EMPTY = new SurfaceMap(Map.of());
    private static final int[] COLORS = {0, 0xFF0C213C, 0xFF172B24, 0xFF25241E, 0xFF283648,
            0xFF212A36, 0xFF292520, 0xFF632D1D, 0xFF252824};
    private final Map<Long, byte[]> tiles;

    private SurfaceMap(Map<Long, byte[]> tiles) { this.tiles = tiles; }

    private static long key(int x, int z) { return ((long) x << 32) | (z & 0xFFFFFFFFL); }

    public static SurfaceMap read(Path path) throws IOException {
        var tiles = new HashMap<Long, byte[]>();
        try (var in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(path))))) {
            if (in.readInt() != 0x4D544E31) throw new IOException("Invalid MTN1 header");
            int first;
            while ((first = in.read()) >= 0) {
                if (tiles.size() >= 4096) throw new IOException("Too many MTN1 tiles");
                int x = (first << 24) | (in.readUnsignedByte() << 16) | in.readUnsignedShort();
                int z = in.readInt();
                byte[] data = new byte[128 * 128];
                in.readFully(data);
                for (byte cell : data) {
                    if (cell != 0 && ((cell & 255) < 16 || (cell & 255) >= COLORS.length * 16))
                        throw new IOException("Invalid surface color");
                }
                if (tiles.put(key(x, z), data) != null) throw new IOException("Duplicate MTN1 tile");
            }
        }
        return new SurfaceMap(tiles);
    }

    public int sample(int x, int z) {
        if (tiles.isEmpty()) return 0;
        byte[] tile = tiles.get(key(x >> 9, z >> 9));
        return tile == null ? 0 : tile[((z & 511) >> 2) * 128 + ((x & 511) >> 2)] & 255;
    }

    public static int argb(int sample) {
        return sample == 0 ? 0 : COLORS[sample >> 4] + ((sample & 15) - 8) * 0x010101;
    }

    public static boolean water(int sample) { return (sample >> 4) == 1; }
}
