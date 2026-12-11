package me.rexsystems.rexNpcs.npc;

public final class LookMath {

    private LookMath() {
    }

    /** Yaw in Minecraft degrees (0 = south, 90 = west) to face from origin towards the delta. */
    public static float yaw(double dx, double dz) {
        if (dx == 0 && dz == 0) {
            return 0F;
        }
        return wrap((float) Math.toDegrees(Math.atan2(-dx, dz)));
    }

    /** Pitch in Minecraft degrees (negative = up). */
    public static float pitch(double dx, double dy, double dz) {
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        if (horizontal == 0 && dy == 0) {
            return 0F;
        }
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));
        return Math.max(-90F, Math.min(90F, pitch));
    }

    public static float wrap(float degrees) {
        float value = degrees % 360F;
        if (value >= 180F) {
            value -= 360F;
        }
        if (value < -180F) {
            value += 360F;
        }
        return value;
    }
}
