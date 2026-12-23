package io.github.saviugulosobut.freecam.radar;

public final class RadarMath {
    private RadarMath() {
    }

    public static float[] edgePoint(double x, double up, int width, int height, int margin) {
        double dx = x;
        double dy = -up;
        if (Math.abs(dx) < 1.0e-6 && Math.abs(dy) < 1.0e-6) {
            dy = 1;
        }
        double halfW = width / 2.0 - margin;
        double halfH = height / 2.0 - margin;
        double scale = Math.min(
                Math.abs(dx) < 1.0e-9 ? Double.MAX_VALUE : halfW / Math.abs(dx),
                Math.abs(dy) < 1.0e-9 ? Double.MAX_VALUE : halfH / Math.abs(dy));
        return new float[]{(float) (width / 2.0 + dx * scale), (float) (height / 2.0 + dy * scale)};
    }
}
