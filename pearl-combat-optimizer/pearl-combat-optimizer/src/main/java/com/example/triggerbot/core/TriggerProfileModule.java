package com.example.triggerbot.core;

import com.example.triggerbot.config.AimSettings;
import com.example.triggerbot.config.ProfileSettings;
import com.example.triggerbot.config.TriggerBotConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Hand;

import java.util.function.Supplier;

/**
 * Tek bir hazir profili (TriggerNetop veya TriggerSword) calistirir. Zamanlayici ve W-Tap durumu profile ozeldir.
 * Profil yalnizca kendi kiti algilandiginda devrededir (Netop -> NETOP kiti, Sword -> SWORD kiti).
 */
public final class TriggerProfileModule {
    private static final int JOIN_GRACE_TICKS = 20; // giris/yeniden dogus sonrasi ilk saniye saldirma

    private final Kit kit;
    private final Supplier<ProfileSettings> settings;
    private final ClickTimer timer = new ClickTimer();
    private final WTapController wTap = new WTapController();

    public TriggerProfileModule(Kit kit, Supplier<ProfileSettings> settings) {
        this.kit = kit;
        this.settings = settings;
    }

    /** Her tick'in basinda cagrilir: varsa W-Tap'in birakma/geri verme adimi. */
    public void startTick(MinecraftClient mc) {
        wTap.startTick(mc);
    }

    /** Devre disi / baglanti kopmasi / hata durumunda tus durumunu guvenle geri verir. */
    public void cancel() {
        wTap.cancel();
    }

    /**
     * Bu profil su an gorevli mi: acik + algilanan kit bu profilin kiti + eldeki silah uygun.
     * Kit algilamasi sayesinde Netop ve Sword ayni anda ayni silahi sahiplenmez.
     */
    public boolean owns(MinecraftClient mc) {
        ProfileSettings cfg = settings.get();
        return cfg.enabled && KitDetector.current() == kit
                && mc.player != null && cfg.weapon.matches(mc.player.getMainHandStack());
    }

    /** @return bu tick'te saldiri yapildiysa true */
    public boolean tick(MinecraftClient mc) {
        ProfileSettings cfg = settings.get();
        if (!cfg.enabled || KitDetector.current() != kit) return false;

        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null) return false;
        if (mc.currentScreen != null || mc.isPaused()) return false;
        if (!player.isAlive() || player.isSpectator() || player.age < JOIN_GRACE_TICKS) return false;
        if (!cfg.weapon.matches(player.getMainHandStack())) return false;
        if (cfg.pauseWhileUsingItem && player.isUsingItem()) return false;
        if (cfg.critOnly && !canCrit(player)) return false;
        if (!timer.isReady()) return false;
        if (cfg.respectCooldown && player.getAttackCooldownProgress(0.0F) < cfg.cooldownThreshold) return false;

        Entity target = TargetFinder.find(player, mc.world, cfg);
        if (target == null) return false;

        // Gereksiz saldiri: hedef hasar sonrasi dokunulmazlik penceresindeyse (hurtTime > 0) vurma.
        if (target instanceof LivingEntity living && living.hurtTime > 0) return false;

        // Hedef takibi AimAssist'te: kilit aktifse yalnizca kilitli oyuncuya vurulur.
        if (cfg.followTargetLock) {
            AimSettings aim = TriggerBotConfig.get().aim;
            if (aim.enabled && aim.targetLock && TargetLock.isLocked()
                    && !TargetLock.id().equals(target.getUuid())) {
                return false;
            }
        }

        mc.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
        timer.schedule(cfg.cps);
        if (cfg.wTap && player.isSprinting()) {
            wTap.request(mc);
        }
        return true;
    }

    /** Kritik vurus kosullarinin yaklasigi: havada ve dusuyor; tirmanma/su/binek/kosma/korluk yok. */
    public static boolean canCrit(ClientPlayerEntity p) {
        return !p.isOnGround() && p.getVelocity().y < 0.0
                && !p.isClimbing() && !p.isTouchingWater() && !p.hasVehicle()
                && !p.isSprinting() && !p.hasStatusEffect(StatusEffects.BLINDNESS);
    }

    public void reset() {
        timer.reset();
    }
}
