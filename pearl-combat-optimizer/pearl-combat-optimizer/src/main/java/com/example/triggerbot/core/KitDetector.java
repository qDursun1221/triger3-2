package com.example.triggerbot.core;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;

/**
 * Oyuncunun kitini otomatik algilar (zirh + hotbar). Yalnizca okur; hicbir seyi degistirmez.
 * Envanter her 10 tick'te bir (0.5 sn) okunur; kit degisimi iki ust uste okumayla (~1 sn) onaylanir.
 */
public final class KitDetector {
    private static final int READ_INTERVAL_TICKS = 10;
    private static final int CONFIRM_READS = 2;
    private static final KitTracker TRACKER = new KitTracker(CONFIRM_READS);
    private static int ticks = READ_INTERVAL_TICKS;

    private KitDetector() {}

    public static Kit current() {
        return TRACKER.current();
    }

    public static void reset() {
        TRACKER.reset();
        ticks = READ_INTERVAL_TICKS;
    }

    /** Her tick cagrilir. @return kit bu tick'te degistiyse true */
    public static boolean tick(ClientPlayerEntity player) {
        if (++ticks < READ_INTERVAL_TICKS) return false;
        ticks = 0;
        return TRACKER.update(read(player));
    }

    private static Kit read(ClientPlayerEntity p) {
        int armor = 0;
        if (p.getEquippedStack(EquipmentSlot.HEAD).isOf(Items.NETHERITE_HELMET)) armor++;
        if (p.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.NETHERITE_CHESTPLATE)) armor++;
        if (p.getEquippedStack(EquipmentSlot.LEGS).isOf(Items.NETHERITE_LEGGINGS)) armor++;
        if (p.getEquippedStack(EquipmentSlot.FEET).isOf(Items.NETHERITE_BOOTS)) armor++;

        boolean netheriteWeapon = false;
        boolean anySword = false;
        for (int i = 0; i < 9; i++) { // hotbar
            ItemStack s = p.getInventory().getStack(i);
            if (s.isEmpty()) continue;
            if (s.isOf(Items.NETHERITE_SWORD) || s.isOf(Items.NETHERITE_AXE)) netheriteWeapon = true;
            if (s.isIn(ItemTags.SWORDS)) anySword = true;
        }
        return KitTracker.classify(armor, netheriteWeapon, anySword);
    }
}
