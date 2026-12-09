import com.example.triggerbot.core.AimMath;

/**
 * Aim Assist matematigi ve Aim + Trigger tick sirasi icin MANTIK testi (Minecraft gerektirmez).
 * Calistirma:  javac -d /tmp/t src/main/java/com/example/triggerbot/core/AimMath.java dev-tests/AimMathTest.java && java -cp /tmp/t AimMathTest
 */
public class AimMathTest {
    static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    public static void main(String[] args) {
        // 1) Yon konvansiyonu (Minecraft: yaw 0=+Z, 90=-X; yukari bakmak negatif pitch)
        check(Math.abs(AimMath.yawTo(0, 1)) < 1e-4, "+Z -> yaw 0");
        check(Math.abs(AimMath.yawTo(-1, 0) - 90f) < 1e-4, "-X -> yaw 90");
        check(Math.abs(AimMath.yawTo(1, 0) + 90f) < 1e-4, "+X -> yaw -90");
        check(AimMath.pitchTo(0, 1, 1) < 0, "yukaridaki hedef -> negatif pitch");
        check(AimMath.pitchTo(0, -1, 1) > 0, "asagidaki hedef -> pozitif pitch");

        // 2) En kisa yol (-179 -> 179 arasi 2 derece, 358 degil)
        check(Math.abs(AimMath.wrap(179f - (-179f)) - (-2f)) < 1e-4, "wrap en kisa yol");

        // 3) Yumusak yakinsama: monoton, asma yok, maxStep'e uyar
        for (float start : new float[]{25f, -25f, 60f, 170f, -170f}) {
            float yaw = 0f, target = start;
            float prev = Math.abs(AimMath.wrap(target - yaw));
            int ticksTo2deg = -1;
            for (int t = 0; t < 400; t++) {
                float d = AimMath.wrap(target - yaw);
                float s = AimMath.step(d, 0.12f, 1.5f, 0.4f);
                check(Math.abs(s) <= 1.5f + 1e-6f, "maxStep asildi");
                yaw += s;
                float nd = Math.abs(AimMath.wrap(target - yaw));
                check(nd <= prev + 1e-5f, "monoton degil (titreme)");
                check(s == 0f || Math.signum(s) == Math.signum(d), "hedefi asti");
                prev = nd;
                if (ticksTo2deg < 0 && nd < 2f) ticksTo2deg = t + 1;
                if (s == 0f) break;
            }
            check(prev < 0.4f + 1e-4f, "olu bolgeye inmedi: " + prev);
            System.out.printf("%.0f derece sapma: 2 derece altina %d tick (%.1f sn), kalan sapma %.2f%n",
                    start, ticksTo2deg, ticksTo2deg / 20.0, prev);
        }

        // 4) Kamera kontrolu: oyuncu yardimin tersine oynatirsa susar, ayni yonde ise susmaz
        check(AimMath.userOpposes(-3f, +1f, 1f), "ters yon susmali");
        check(!AimMath.userOpposes(+3f, +1f, 1f), "ayni yon susmamali");
        check(!AimMath.userOpposes(-0.5f, +1f, 1f), "kucuk titreme susturmamali");
        check(!AimMath.userOpposes(-3f, 0f, 1f), "adim yoksa karisilmaz");

        // 5) Aim (tick basi) + Trigger (tick sonu) birlikte: 20 derece sapmali hedef, kilic bekleme 12 tick
        float yaw = 0f, target = 20f, progress = 1f;
        float hitCone = 4f;            // hedef hitbox'i nisangaha bu kadar yakinsa crosshair uzerinde
        int firstAttack = -1, lastAttack = -100, attacks = 0, alignedAt = -1;
        for (int t = 0; t < 200; t++) {
            // START: AimAssist
            float d = AimMath.wrap(target - yaw);
            yaw += AimMath.step(d, 0.12f, 1.5f, 0.4f);
            boolean onCrosshair = Math.abs(AimMath.wrap(target - yaw)) < hitCone;
            if (onCrosshair && alignedAt < 0) alignedAt = t;
            // END: Trigger (kendi bekleme/zamanlayicisiyla)
            progress = Math.min(1f, progress + 1f / 12f);
            if (onCrosshair && progress >= 1f && t - lastAttack >= 4) {
                if (firstAttack < 0) firstAttack = t;
                check(t - lastAttack >= 12, "bekleme dolmadan vurdu");
                lastAttack = t; progress = 0f; attacks++;
            }
        }
        check(firstAttack >= alignedAt && alignedAt > 0, "Trigger, Aim hizalamadan once vurdu");
        check(attacks >= 10 && attacks <= 17, "vurus sayisi beklenmedik: " + attacks);
        System.out.printf("Aim+Trigger: hizalanma tick %d, ilk vurus tick %d, 200 tick'te %d vurus%n", alignedAt, firstAttack, attacks);

        System.out.println("TUM TESTLER GECTI");
    }
}
