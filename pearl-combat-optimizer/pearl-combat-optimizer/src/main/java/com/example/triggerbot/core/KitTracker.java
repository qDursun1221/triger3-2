package com.example.triggerbot.core;

/**
 * Kit siniflandirmasi ve titremesiz gecis (histerezis). Minecraft'a bagimli degildir; ayri test edilebilir.
 *
 * Kurallar:
 *  - NETOP: en az 3 netherite zirh parcasi + hotbar'da netherite kilic veya balta.
 *  - SWORD: hotbar'da herhangi bir kilic (NETOP kosulu saglanmiyorsa).
 *  - NONE : digerleri.
 * Kit, yalnizca ayni okuma ust uste {@code confirmReads} kez gelirse degisir (anlik envanter degisimleri yok sayilir).
 */
public final class KitTracker {
    private final int confirmReads;
    private Kit current = Kit.NONE;
    private Kit candidate = Kit.NONE;
    private int reads = 0;

    public KitTracker(int confirmReads) {
        this.confirmReads = Math.max(1, confirmReads);
    }

    public static Kit classify(int netheriteArmorPieces, boolean hotbarNetheriteWeapon, boolean hotbarAnySword) {
        if (netheriteArmorPieces >= 3 && hotbarNetheriteWeapon) return Kit.NETOP;
        if (hotbarAnySword) return Kit.SWORD;
        return Kit.NONE;
    }

    public Kit current() {
        return current;
    }

    /** @return kit bu okumayla degistiyse true */
    public boolean update(Kit read) {
        if (read == current) {
            candidate = current;
            reads = 0;
            return false;
        }
        if (read == candidate) {
            reads++;
        } else {
            candidate = read;
            reads = 1;
        }
        if (reads >= confirmReads) {
            current = read;
            candidate = read;
            reads = 0;
            return true;
        }
        return false;
    }

    public void reset() {
        current = Kit.NONE;
        candidate = Kit.NONE;
        reads = 0;
    }
}
