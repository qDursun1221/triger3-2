package com.example.triggerbot.core;

/** Aim Assist'in saf matematigi. Minecraft siniflarina bagimli degildir; ayri olarak test edilebilir. */
public final class AimMath {
    private AimMath() {}

    /** Aciyi (-180, 180] araligina getirir. */
    public static float wrap(float deg) {
        deg %= 360.0f;
        if (deg >= 180.0f) deg -= 360.0f;
        if (deg < -180.0f) deg += 360.0f;
        return deg;
    }

    /** Minecraft yaw konvansiyonu: 0 = +Z (guney), 90 = -X (bati). */
    public static float yawTo(double dx, double dz) {
        return (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
    }

    /** Yukari bakmak negatif pitch'tir. */
    public static float pitchTo(double dx, double dy, double dz) {
        return (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
    }

    /** Kalan acinin bir kismi kadar, ust sinirli adim. Olu bolgede 0. Asla hedefi asmaz (strength <= 1). */
    public static float step(float delta, float strength, float maxStep, float deadzone) {
        if (Math.abs(delta) < deadzone) return 0f;
        float s = delta * strength;
        return Math.max(-maxStep, Math.min(maxStep, s));
    }

    /** Iki yon vektoru arasindaki aci (derece). */
    public static double angleDeg(double ax, double ay, double az, double bx, double by, double bz) {
        double la = Math.sqrt(ax * ax + ay * ay + az * az);
        double lb = Math.sqrt(bx * bx + by * by + bz * bz);
        if (la < 1.0E-9 || lb < 1.0E-9) return 0.0;
        double cos = (ax * bx + ay * by + az * bz) / (la * lb);
        cos = Math.max(-1.0, Math.min(1.0, cos));
        return Math.toDegrees(Math.acos(cos));
    }

    /** Oyuncu bu eksende yardimin tersi yonde belirgin sekilde oynattiysa true (yardim o eksende susar). */
    public static boolean userOpposes(float userDelta, float assistStep, float threshold) {
        return assistStep != 0f && Math.abs(userDelta) > threshold
                && Math.signum(userDelta) != Math.signum(assistStep);
    }
}
