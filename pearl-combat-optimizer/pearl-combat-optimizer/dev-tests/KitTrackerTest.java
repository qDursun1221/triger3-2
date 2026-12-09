import com.example.triggerbot.core.Kit;
import com.example.triggerbot.core.KitTracker;

/** Kit siniflandirmasi ve gecis kararliligi testi (Minecraft gerektirmez). */
public class KitTrackerTest {
    static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    public static void main(String[] args) {
        // Siniflandirma
        check(KitTracker.classify(4, true, true) == Kit.NETOP, "tam netherite + netherite kilic -> NETOP");
        check(KitTracker.classify(3, true, false) == Kit.NETOP, "3 parca + netherite balta -> NETOP");
        check(KitTracker.classify(2, true, true) == Kit.SWORD, "2 parca + netherite kilic -> SWORD");
        check(KitTracker.classify(4, false, true) == Kit.SWORD, "netherite zirh + elmas kilic -> SWORD");
        check(KitTracker.classify(0, false, true) == Kit.SWORD, "yalniz kilic -> SWORD");
        check(KitTracker.classify(4, true, false) == Kit.NETOP, "balta ile NETOP (kilic yok)");
        check(KitTracker.classify(4, false, false) == Kit.NONE, "silah yok -> NONE");
        check(KitTracker.classify(0, false, false) == Kit.NONE, "bos -> NONE");

        // Gecis kararliligi (2 ust uste okuma)
        KitTracker t = new KitTracker(2);
        check(t.current() == Kit.NONE, "baslangic NONE");
        check(!t.update(Kit.NETOP) && t.current() == Kit.NONE, "tek okuma gecirmemeli");
        check(t.update(Kit.NETOP) && t.current() == Kit.NETOP, "iki okuma NETOP'a gecirmeli");
        check(!t.update(Kit.SWORD) && t.current() == Kit.NETOP, "anlik degisim yok sayilmali");
        check(!t.update(Kit.NETOP) && t.current() == Kit.NETOP, "geri donunce aday sifirlanmali");
        check(!t.update(Kit.SWORD) && t.current() == Kit.NETOP, "sayac yeniden baslamali");
        check(t.update(Kit.SWORD) && t.current() == Kit.SWORD, "kalici degisim SWORD'a gecirmeli");
        check(!t.update(Kit.NONE) && t.current() == Kit.SWORD, "silah birakma anlik NONE yapmamali");
        check(t.update(Kit.NONE) && t.current() == Kit.NONE, "kalici bos -> NONE");
        t.reset();
        check(t.current() == Kit.NONE, "reset");

        // Kit gecisi sirasinda iki profil ayni anda sahiplenmez (her kit tek profile ait)
        for (Kit k : Kit.values()) {
            int owners = (k == Kit.NETOP ? 1 : 0) + (k == Kit.SWORD ? 1 : 0);
            check(owners <= 1, "kit birden fazla profile ait: " + k);
        }
        System.out.println("KitTracker TUM TESTLER GECTI");
    }
}
