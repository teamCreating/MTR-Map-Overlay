package io.github.teamcreating.mtrmap.navigation;

import io.github.teamcreating.mtrmap.navigation.core.SurfaceMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPOutputStream;
import static org.junit.jupiter.api.Assertions.*;

class SurfaceMapTest {
    @TempDir Path dir;

    private Path write(int copies, int length, int sample) throws IOException {
        Path file = dir.resolve("test.mtn");
        try (var out = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(file)))) {
            out.writeBytes("MTN1");
            for (int i = 0; i < copies; i++) {
                out.writeInt(-1);
                out.writeInt(1);
                byte[] tile = new byte[length];
                tile[127] = (byte) sample;
                out.write(tile);
            }
        }
        return file;
    }

    @Test void negativeCoordinatesAndUnknownCells() throws IOException {
        var map = SurfaceMap.read(write(1, 16384, 0x18));
        assertTrue(SurfaceMap.water(map.sample(-1, 512)));
        assertEquals(0xFF0C213C, SurfaceMap.argb(map.sample(-4, 515)));
        assertEquals(0, map.sample(-5, 515));
        assertEquals(0, map.sample(-1, 516));
        assertEquals(0, map.sample(0, 512));
        assertEquals(0, SurfaceMap.argb(0));
        assertEquals(0xFF252824, SurfaceMap.argb(SurfaceMap.read(write(1, 16384, 0x88)).sample(-1, 512)));
    }

    @Test void invalidMapsNeverPublishPartialResults() throws IOException {
        assertThrows(IOException.class, () -> SurfaceMap.read(write(2, 16384, 0x18)));
        assertThrows(IOException.class, () -> SurfaceMap.read(write(1, 200, 0x18)));
        assertThrows(IOException.class, () -> SurfaceMap.read(write(1, 16384, 0x90)));
        assertThrows(IOException.class, () -> SurfaceMap.read(Files.writeString(dir.resolve("plain"), "bad")));
    }
}
