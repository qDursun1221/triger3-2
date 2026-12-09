import com.example.triggerbot.core.SprintTapSequence;
import com.example.triggerbot.core.SprintTapSequence.Action;

/**
 * TriggerNetop zamanlama ve W-Tap sirasi testi (Minecraft gerektirmez).
 * Saldiri sarji, vanilla'nin formulunu birebir kullanir:  progress = clamp((ticker + baseTime) / cooldownTicks, 0, 1)
 */
public class NetopTimingTest {
    static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    static float progress(int ticker, float baseTime, float cooldownTicks) {
        return Math.max(0f, Math.min(1f, (ticker + baseTime) / cooldownTicks));
    }

    /** Sarj esigine ilk ulasilan tick (saldiriyi izleyen ticker degeri). */
    static int earliestTicker(float baseTime, float cooldownTicks, float threshold) {
        for (int t = 0; t < 200; t++) if (progress(t, baseTime, cooldownTicks) >= threshold) return t;
        return -1;
    }

    public static void main(String[] args) {
        float swordTicks = 20f / 1.6f; // netherite kilic: 12.5 tick
        float axeTicks = 20f / 1.0f;   // netherite balta: 20 tick

        // 1) Eski kural (baseTime 0.0, esik 1.0) ile yeni kural (baseTime 0.5, esik 0.95) karsilastirmasi
        int oldSword = earliestTicker(0.0f, swordTicks, 1.0f);
        int newSword = earliestTicker(0.5f, swordTicks, 0.95f);
        int oldAxe = earliestTicker(0.0f, axeTicks, 1.0f);
        int newAxe = earliestTicker(0.5f, axeTicks, 0.95f);
        System.out.printf("Kilic: eski %d tick (%d ms) -> yeni %d tick (%d ms)%n", oldSword, oldSword * 50, newSword, newSword * 50);
        System.out.printf("Balta: eski %d tick (%d ms) -> yeni %d tick (%d ms)%n", oldAxe, oldAxe * 50, newAxe, newAxe * 50);
        check(newSword < oldSword, "kilicta bekleme azalmali");
        check(newAxe <= oldAxe, "baltada bekleme artmamali");

        // 2) Yeni kuralda vurus, vanilla'nin KRITIK esigini (>0.9) ve hasar carpanini korur
        float f = progress(newSword, 0.5f, swordTicks);
        check(f > 0.9f, "kritik esigi (>0.9) korunmali: " + f);
        float f2 = progress(newAxe, 0.5f, axeTicks);
        check(f2 > 0.9f, "balta kritik esigi: " + f2);
        float dmgFactor = 0.2f + f2 * f2 * 0.8f;
        System.out.printf("Balta hasar carpani yeni kuralda: %.3f (tam sarj = 1.000)%n", dmgFactor);
        check(dmgFactor > 0.95f, "hasar kaybi %5'i gecmemeli");

        // 3) Saldiri aralik tutarliligi: tick tabanli, her vurus ayni sayida tick sonra
        int ticker = 0, lastAttack = -1000; int[] gaps = new int[8]; int n = 0;
        for (int tick = 0; tick < 400 && n < gaps.length; tick++) {
            ticker++;
            if (progress(ticker, 0.5f, swordTicks) >= 0.95f && tick - lastAttack >= 3) {
                if (lastAttack >= 0) gaps[n++] = tick - lastAttack;
                lastAttack = tick; ticker = 0;
            }
        }
        for (int g : gaps) check(g == gaps[0], "aralik tutarsiz: " + g + " vs " + gaps[0]);
        System.out.println("Kilic vurus araligi (tick): " + gaps[0] + " (hepsi ayni)");

        // 4) W-Tap sirasi: kabul kosullari
        SprintTapSequence s = new SprintTapSequence();
        check(!s.request(false, true, true), "kosmuyorken W-Tap yok");
        check(!s.request(true, false, true), "havadayken W-Tap yok");
        check(!s.request(true, true, false), "ileri tusu basili degilken W-Tap yok");
        check(s.isIdle(), "reddedilen istek durum degistirmemeli");

        // 5) W-Tap cizelgesi: tam 1 tick birakma, ayni her seferinde
        for (int round = 0; round < 3; round++) {
            check(s.request(true, true, true), "kabul");
            check(!s.request(true, true, true), "calisirken ikinci istek reddedilmeli");
            check(s.advance() == Action.RELEASE_FORWARD, "N+1: birak");
            check(s.needsRestore(), "tus birakilmis durumda");
            check(s.advance() == Action.RESTORE_FORWARD, "N+2: geri ver");
            check(s.advance() == Action.NONE, "N+3: bos");
            check(s.isIdle(), "bosta");
        }

        // 6) Iptal: birakilmis tus geri verilmeli (needsRestore) ve sira sifirlanmali
        s.request(true, true, true);
        s.advance();
        check(s.needsRestore(), "iptalden once geri verme gerekli");
        s.reset();
        check(s.isIdle() && s.advance() == Action.NONE, "iptal sonrasi bos");

        System.out.println("NETOP TUM TESTLER GECTI");
    }
}
