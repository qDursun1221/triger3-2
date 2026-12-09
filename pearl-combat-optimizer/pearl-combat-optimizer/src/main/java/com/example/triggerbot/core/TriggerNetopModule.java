package com.example.triggerbot.core;

import com.example.triggerbot.config.AimSettings;
import com.example.triggerbot.config.ProfileSettings;
import com.example.triggerbot.config.TriggerBotConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Hand;

import java.util.function.Supplier;

/**
 * TriggerNetop (Netherite OP kiti). TriggerSword'dan tamamen ayridir.
 *
 * Saldiri zamanlamasi artik YALNIZCA oyunun saldiri sarji (cooldown) ile belirlenir:
 *  - Sarj, vanilla'nin hasar hesabindaki gibi +0.5 tick ile olculur (eski surum +0.0 ile olcup
 *    kilicta her vurusta fazladan 1 tick = 50 ms bekliyordu).
 *  - Duvar saati zamanlayicisi (CPS) kaldirildi; zamanlama tick tabanli ve tutarli.
 *  - "Kritik bekleme" yok: sarj dolunca hemen vurulur. Oyuncu o anda dusuyorsa vuruş zaten kritik olur.
 *
 * W-Tap: yerdeyken, kosarken yapilan vurustan sonra ileri tusu tam 1 tick birakilip geri verilir ve kosu
 * yeniden baslatilir (sprint tusu basili tutulmasa bile).
 */
public final class TriggerNetopModule {
    private static final float ATTACK_BASE_TIME = 0.5f; // vanilla hasar hesabiyla ayni
    private static final int JOIN_GRACE_TICKS = 10;     // giris/yeniden dogus sonrasi 0.5 sn
    private static final int MIN_GAP_TICKS = 3;         // emniyet: iki saldiri arasi en az 3 tick

    private final Supplier<ProfileSettings> settings;
    private final SprintTapSequence tap = new SprintTapSequence();
    private int lastAttackAge = Integer.MIN_VALUE / 2;

    public TriggerNetopModule(Supplier<ProfileSettings> settings) {
        this.settings = settings;
    }

    /** Netop gorevli mi: acik + NETOP kiti algilandi + eldeki silah netherite kilic/balta. */
    public boolean owns(MinecraftClient mc) {
        ProfileSettings cfg = settings.get();
        return cfg.enabled && KitDetector.current() == Kit.NETOP
                && mc.player != null && cfg.weapon.matches(mc.player.getMainHandStack());
    }

    /** @return bu tick'te saldiri yapildiysa true */
    public boolean tick(MinecraftClient mc) {
        ProfileSettings cfg = settings.get();
        if (!cfg.enabled || KitDetector.current() != Kit.NETOP) return false;

        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null) return false;
        if (mc.currentScreen != null || mc.isPaused()) return false;
        if (!player.isAlive() || player.isSpectator() || player.age < JOIN_GRACE_TICKS) return false;
        if (!cfg.weapon.matches(player.getMainHandStack())) return false;
        if (cfg.pauseWhileUsingItem && player.isUsingItem()) return false;

        int gap = player.age - lastAttackAge;
        if (gap >= 0 && gap < MIN_GAP_TICKS) return false;
        if (player.getAttackCooldownProgress(ATTACK_BASE_TIME) < cfg.cooldownThreshold) return false;

        Entity target = NetopTargets.find(player, mc.world, cfg);
        if (target == null) return false;

        // Gereksiz saldiri: hedef hasar sonrasi dokunulmazlik penceresindeyse vurma (sarj bosa harcanir).
        if (target instanceof LivingEntity living && living.hurtTime > 0) return false;

        // Hedef takibi AimAssist'te: kilit aktifse yalnizca kilitli oyuncuya vurulur.
        if (cfg.followTargetLock) {
            AimSettings aim = TriggerBotConfig.get().aim;
            if (aim.enabled && aim.targetLock && TargetLock.isLocked()
                    && !TargetLock.id().equals(target.getUuid())) {
                return false;
            }
        }

        // Durum, saldiridan ONCE okunur (saldiri oyuncunun kosu durumunu degistirebilir).
        boolean wasSprinting = player.isSprinting();
        boolean grounded = player.isOnGround();
        boolean forwardHeld = mc.options.forwardKey.isPressed();

        mc.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
        lastAttackAge = player.age;

        if (cfg.wTap && !player.isSneaking()) {
            tap.request(wasSprinting, grounded, forwardHeld);
        }
        return true;
    }

    /** Her tick'in basinda cagrilir (oyuncu girdisi okunmadan once): W-Tap'in birakma/geri verme adimi. */
    public void startTick(MinecraftClient mc) {
        if (tap.isIdle()) return;
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.currentScreen != null) {
            cancel();
            return;
        }
        switch (tap.advance()) {
            case RELEASE_FORWARD -> mc.options.forwardKey.setPressed(false);
            case RESTORE_FORWARD -> {
                KeyBinding.updatePressedStates(); // tuslari fiziksel durumdan yeniden esitler
                if (mc.options.forwardKey.isPressed() && canResprint(player)) {
                    player.setSprinting(true);    // sprint tusu basili olmasa da kosu geri gelsin
                }
            }
            case NONE -> { }
        }
    }

    private static boolean canResprint(ClientPlayerEntity p) {
        return p.getHungerManager().getFoodLevel() > 6
                && !p.isSneaking() && !p.isUsingItem() && !p.hasVehicle()
                && !p.hasStatusEffect(StatusEffects.BLINDNESS);
    }

    /** Devre disi / baglanti kopmasi / hata durumunda tus durumunu guvenle geri verir. */
    public void cancel() {
        if (tap.needsRestore()) {
            KeyBinding.updatePressedStates();
        }
        tap.reset();
    }

    public void reset() {
        cancel();
        lastAttackAge = Integer.MIN_VALUE / 2;
    }
}
