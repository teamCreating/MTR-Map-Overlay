package io.github.teamcreating.mtrmap.mapdata;

import java.util.function.Consumer;

/** Screen-size markers and world-aligned carriage silhouettes for the train layer. */
final class TrainCarGeometry {
    private static final int OUTLINE = 0x172431;
    private static final int CAB = 0xFFF0CE;
    private static final int WINDSCREEN = 0x344D61;
    private static final int ROOF = 0xFFFFFF;
    private static final int SIDE = 0xA1A6AC;

    static PlanarMapScene.Quad draw(MapCar car, double scale, Consumer<PlanarMapScene.Quad> sink) {
        final boolean marker = TrainDisplayScale.marker(scale);
        if (marker && !car.leading()) return null;
        final MapVertex front = car.frontRight().lerp(car.frontLeft(), .5);
        final MapVertex back = car.backRight().lerp(car.backLeft(), .5);
        final double dx = front.x() - back.x(), dz = front.z() - back.z();
        final double length = Math.hypot(dx, dz);
        if (length < 1.0E-6) return null;
        final double x = (front.x() + back.x()) / 2, z = (front.z() + back.z()) / 2;
        if (marker) {
            return drawMarker(new Symbol(car, sink, x, z, 0, 1 / scale));
        }

        final double width = Math.hypot(car.frontRight().x() - car.frontLeft().x(),
                car.frontRight().z() - car.frontLeft().z());
        final double halfWidth = Math.max(4, width * scale / 2);
        final double projectedHalfLength = length * scale / 2;
        final double halfLength = projectedHalfLength - Math.min(.7, projectedHalfLength / 2);
        final double endBorder = Math.min(.65, halfLength / 2);
        final Symbol symbol = new Symbol(car, sink, x, z, dx / length / scale, dz / length / scale);
        final var outline = symbol.rect(-halfWidth, -halfLength, halfWidth, halfLength, OUTLINE);
        symbol.rect(-halfWidth + .65, -halfLength + endBorder,
                halfWidth - .65, halfLength - endBorder, SIDE);
        symbol.rect(-halfWidth + .65, -halfLength + endBorder,
                halfWidth * .4, halfLength - endBorder, ROOF);
        return outline;
    }

    private static PlanarMapScene.Quad drawMarker(Symbol symbol) {
        symbol.rect(-5.5, -4, 5.5, 5, OUTLINE);
        symbol.rect(-4.5, -6, 4.5, -4, OUTLINE);
        symbol.rect(-4.5, -4, 4.5, 4, CAB);
        symbol.rect(-3.5, -5, 3.5, -4, CAB);
        symbol.rect(-3.5, -3.5, 3.5, .5, WINDSCREEN);
        symbol.rect(-.5, -3.5, .5, .5, CAB);
        symbol.rect(-4.5, 1.5, 4.5, 3.5, symbol.car().color());
        symbol.rect(-3.5, 2, -2, 3, ROOF);
        symbol.rect(2, 2, 3.5, 3, ROOF);
        symbol.rect(-4, 5, -2, 6, OUTLINE);
        symbol.rect(2, 5, 4, 6, OUTLINE);
        return symbol.rectangle(-5.5, -6, 5.5, 6, OUTLINE);
    }

    private record Symbol(MapCar car, Consumer<PlanarMapScene.Quad> sink, double x, double z,
            double ux, double uz) {
        PlanarMapScene.Quad rect(double left, double back, double right, double front, int color) {
            final var rect = rectangle(left, back, right, front, color);
            sink.accept(rect);
            return rect;
        }

        PlanarMapScene.Quad rectangle(double left, double back, double right, double front, int color) {
            return new PlanarMapScene.Quad(x + right * uz + front * ux, z - right * ux + front * uz,
                    x + right * uz + back * ux, z - right * ux + back * uz,
                    x + left * uz + back * ux, z - left * ux + back * uz,
                    x + left * uz + front * ux, z - left * ux + front * uz, color, 255, car);
        }
    }
}
