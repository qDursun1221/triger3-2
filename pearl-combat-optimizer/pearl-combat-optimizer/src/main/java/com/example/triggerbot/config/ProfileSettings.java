package com.example.triggerbot.config;

/**
 * TriggerNetop / TriggerSword hazir profili.
 *
 * Kullaniciya yalnizca ac/kapa sunulur; baska hicbir ayar dosyaya yazilmaz, GUI'de gosterilmez ve
 * config'ten okunmaz (transient). Degerler asagidaki hazir profillerde sabittir.
 */
public final class ProfileSettings {
    /** Tek kalici alan: modul acik mi. */
    public boolean enabled = false;

    // ---- hazir profil (sabit) ----
    public transient boolean ignoreInvisible = false;
    public transient boolean ignoreTeammates = true;
    public transient boolean blockCheck = true;           // duvar arkasina vurma
    public transient boolean followTargetLock = true;     // AimAssist kilitliyse yalnizca o oyuncuya vur
    public transient boolean respectCooldown = true;
    public transient boolean pauseWhileUsingItem = true;
    public transient boolean critOnly = false;
    public transient boolean wTap = false;
    public transient float cps = 8f;
    public transient float reach = 2.9f;                  // vanilla siniri (3.0) altinda
    public transient float cooldownThreshold = 0.95f;
    public transient WeaponFilter weapon = WeaponFilter.ANY;

    /**
     * TriggerNetop: netherite kilic/balta. Sarj dolunca HEMEN vurur (normal vurus); oyuncu o anda dusuyorsa
     * vurus kritik olur, ama kritik icin beklenmez. Yerdeyken kosarak vurduktan sonra W-Tap yapar.
     * (cps bu profilde kullanilmaz: zamanlama yalnizca saldiri sarjina baglidir.)
     */
    public static ProfileSettings netopDefaults() {
        ProfileSettings p = new ProfileSettings();
        p.cps = 12f;
        p.cooldownThreshold = 0.95f;
        p.critOnly = false;
        p.wTap = true;
        p.weapon = WeaponFilter.NETHERITE_SWORD_OR_AXE;
        return p;
    }

    /** TriggerSword: kilic PvP, %95 sarj, W-Tap ile combo. */
    public static ProfileSettings swordDefaults() {
        ProfileSettings p = new ProfileSettings();
        p.cps = 8f;
        p.cooldownThreshold = 0.95f;
        p.wTap = true;
        p.weapon = WeaponFilter.SWORD;
        return p;
    }
}
