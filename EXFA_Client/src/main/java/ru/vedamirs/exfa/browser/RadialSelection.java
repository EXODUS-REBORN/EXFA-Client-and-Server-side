package ru.vedamirs.exfa.browser;

public final class RadialSelection {
    private RadialSelection() {
    }

    public static int index(
            double mouseX,
            double mouseY,
            double centerX,
            double centerY,
            int count,
            double deadZone
    ) {
        if (count <= 0) {
            return -1;
        }
        double dx = mouseX - centerX;
        double dy = mouseY - centerY;
        if (dx * dx + dy * dy < deadZone * deadZone) {
            return -1;
        }
        if (count == 1) {
            return 0;
        }

        double mouseAngle = Math.atan2(dy, dx);
        double limit = Math.PI / count;
        int best = -1;
        double bestDelta = Double.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            double itemAngle = itemAngle(i, count);
            double delta = Math.abs(wrap(mouseAngle - itemAngle));
            if (delta <= limit + 1.0E-9 && delta < bestDelta) {
                best = i;
                bestDelta = delta;
            }
        }
        return best;
    }

    public static double itemAngle(int index, int count) {
        return -Math.PI / 2.0 + index * (Math.PI * 2.0 / count);
    }

    private static double wrap(double delta) {
        double fullTurn = Math.PI * 2.0;
        double wrapped = delta % fullTurn;
        if (wrapped > Math.PI) {
            wrapped -= fullTurn;
        } else if (wrapped < -Math.PI) {
            wrapped += fullTurn;
        }
        return wrapped;
    }
}
