package io.github.teamcreating.mtrmap.mapdata;

import java.util.function.Consumer;

/** Carriage silhouettes in world coordinates, projected by the host map. */
public final class TrainCarGeometry {
    public static final double MIN_HALF_WIDTH_BLOCKS = 4;

    private static final int OUTLINE = 0x172431;
    private static final int ROOF = 0xFFFFFF;
    private static final int SIDE = 0xA1A6AC;
    private static final double END_INSET_BLOCKS = .7;
    private static final double BORDER_BLOCKS = .65;

    private TrainCarGeometry() {}

    static PlanarMapScene.Quad draw(MapCar car, Consumer<PlanarMapScene.Quad> sink) {
        return draw(car, sink, PlanarMapCache.Style.DEFAULT, 1);
    }

    static PlanarMapScene.Quad draw(MapCar car, Consumer<PlanarMapScene.Quad> sink, PlanarMapCache.Style style, double scale) {
        final MapVertex front = car.frontRight().lerp(car.frontLeft(), .5);
        final MapVertex back = car.backRight().lerp(car.backLeft(), .5);
        final double dx = front.x() - back.x(), dz = front.z() - back.z();
        final double length = Math.hypot(dx, dz);
        if (length < 1.0E-6) return null;
        final double x = (front.x() + back.x()) / 2, z = (front.z() + back.z()) / 2;
        final double width = Math.hypot(car.frontRight().x() - car.frontLeft().x(),
                car.frontRight().z() - car.frontLeft().z());
        final double halfWidth = Math.max(MIN_HALF_WIDTH_BLOCKS, width / 2);
        final double halfLength = length / 2 - Math.min(END_INSET_BLOCKS, length / 4);
        final double endBorder = Math.min(BORDER_BLOCKS, halfLength / 2);
        final Symbol symbol = new Symbol(car, sink, x, z, dx / length, dz / length);
        if (style == PlanarMapCache.Style.ANTIQUE) {
            var body = symbol.rect(-halfWidth, -halfLength, halfWidth, halfLength, AtlasInk.INK);
            double rim = Math.min(halfWidth * .42, Math.max(BORDER_BLOCKS, .95 / scale));
            double w = halfWidth - rim, l = halfLength - Math.min(rim, halfLength / 2);
            symbol.rect(-w, -l, w, l, AtlasInk.GOLD);
            symbol.rect(-w, -l, w * .68, l, AtlasInk.PAPER);
            if (l * scale >= 3 && w * scale >= 1.1) {
                for (int i = -1; i <= 1; i++) {
                    double middle = i * l * .58;
                    symbol.rect(-w * .62, middle - .17 * l, w * .32, middle + .17 * l, AtlasInk.OAK);
                }
            }
            return body;
        }
        final var outline = symbol.rect(-halfWidth, -halfLength, halfWidth, halfLength, OUTLINE);
        symbol.rect(-halfWidth + BORDER_BLOCKS, -halfLength + endBorder,
                halfWidth - BORDER_BLOCKS, halfLength - endBorder, SIDE);
        symbol.rect(-halfWidth + BORDER_BLOCKS, -halfLength + endBorder,
                halfWidth * .4, halfLength - endBorder, ROOF);
        return outline;
    }

    private record Symbol(MapCar car, Consumer<PlanarMapScene.Quad> sink, double x, double z,
            double ux, double uz) {
        PlanarMapScene.Quad rect(double left, double back, double right, double front, int color) {
            final var rect = new PlanarMapScene.Quad(x + right * uz + front * ux, z - right * ux + front * uz,
                    x + right * uz + back * ux, z - right * ux + back * uz,
                    x + left * uz + back * ux, z - left * ux + back * uz,
                    x + left * uz + front * ux, z - left * ux + front * uz, color, 255, car);
            sink.accept(rect);
            return rect;
        }
    }
}
