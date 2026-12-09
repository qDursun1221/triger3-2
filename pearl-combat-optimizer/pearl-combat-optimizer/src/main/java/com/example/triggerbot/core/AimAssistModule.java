package com.example.triggerbot.core;

import com.example.triggerbot.config.AimSettings;
import com.example.triggerbot.config.TriggerBotConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Hafif nisan yardimi (yalnizca oyuncu hedefleri).
 *
 * Calisma kosulu: modul acik + (saldiri tusu basili VEYA bir Trigger profili aktif) + uygun silah.
 *   -> Trigger kullanirken sol tikla basili tutman gerekmez; ikisi birlikte calisir.
 *
 * Iki bicim:
 *  - Kilit KAPALI: nisangaha en yakin oyuncu (histerezisle kararli).
 *  - Kilit ACIK:   yalnizca kullanicinin sectigi tek oyuncu; otomatik hedef degistirme yoktur.
 *                  Hedef olurse hemen, menzil/gorus disinda kalirsa sure asiminda, kilit birakilir.
 *
 * Kamera kontrolu oyuncudadir: oyuncu yardimin TERSI yonde fareyi oynatirsa o eksende yardim susar,
 * ani/buyuk bir hareket (flick) yaparsa yardim kisa sure beklemeye alinir.
 */
public final class AimAssistModule {
    private static final float DEADZONE_DEG = 0.4f;   // bundan kucuk sapmada kamera oynatilmaz
    private static final float FLICK_DEG = 20.0f;     // bir tick'te bundan buyuk oyuncu hareketi = flick
    private static final int YIELD_TICKS = 4;         // flick sonrasi bekleme
    private static final float USER_MOVE_DEG = 1.0f;  // bu kadar ters hareket yardimi o eksende susturur
    private static final float MOUSE_SCALE = 0.15f;   // Entity.changeLookDirection olcegi

    private final BooleanSupplier triggerEngaged;

    private int targetId = -1;
    private int yieldTicks = 0;
    private boolean hasLast = false;
    private float lastYaw, lastPitch;

    /** @param triggerEngaged bir Trigger profili su an aktif (acik ve eldeki silahi kapsiyor) mu */
    public AimAssistModule(BooleanSupplier triggerEngaged) {
        this.triggerEngaged = triggerEngaged;
    }

    /** Modul ici gecici durumu temizler. Hedef kilidini BIRAKMAZ (o kullanicinin kontrolundedir). */
    public void reset() {
        targetId = -1;
        yieldTicks = 0;
        hasLast = false;
    }

    public void tick(MinecraftClient mc) {
        AimSettings cfg = TriggerBotConfig.get().aim;
        ClientPlayerEntity player = mc.player;
        ClientWorld world = mc.world;

        if (!cfg.enabled || player == null || world == null
                || mc.currentScreen != null || mc.isPaused()
                || !player.isAlive() || player.isSpectator()) {
            reset();
            return;
        }

        // Son uygulamamizdan beri OYUNCUNUN kamerayi ne kadar oynattigi.
        float userYaw = hasLast ? AimMath.wrap(player.getYaw() - lastYaw) : 0f;
        float userPitch = hasLast ? player.getPitch() - lastPitch : 0f;
        hasLast = false;
        if (Math.abs(userYaw) > FLICK_DEG || Math.abs(userPitch) > FLICK_DEG) {
            yieldTicks = YIELD_TICKS;
        }

        // Kilit durumu her tick izlenir (kaybolan hedef zamaninda birakilsin).
        Entity target = null;
        if (cfg.targetLock) {
            target = resolveLocked(player, world, cfg);
        }

        if (yieldTicks > 0) {
            yieldTicks--;
            targetId = -1;
            return;
        }
        if (!engaged(mc, cfg)) {
            targetId = -1;
            return;
        }
        if (cfg.onlyMelee && !isMelee(player.getMainHandStack())) {
            targetId = -1;
            return;
        }
        if (player.isUsingItem()) return;

        if (!cfg.targetLock) {
            target = pickTarget(player, world, cfg, targetId);
        }
        if (target == null) {
            targetId = -1;
            return;
        }
        targetId = target.getId();

        Vec3d eye = player.getEyePos();
        Vec3d aim = aimPoint(target);
        double dx = aim.x - eye.x;
        double dy = aim.y - eye.y;
        double dz = aim.z - eye.z;

        float deltaYaw = AimMath.wrap(AimMath.yawTo(dx, dz) - player.getYaw());
        float deltaPitch = AimMath.pitchTo(dx, dy, dz) - player.getPitch();

        float stepYaw = AimMath.step(deltaYaw, cfg.strength, cfg.maxStep, DEADZONE_DEG);
        float stepPitch = cfg.adjustPitch
                ? AimMath.step(deltaPitch, cfg.strength * 0.5f, cfg.maxStep * 0.5f, DEADZONE_DEG) : 0f;

        // Oyuncu yardimin tersine gidiyorsa o eksende karismayiz.
        if (AimMath.userOpposes(userYaw, stepYaw, USER_MOVE_DEG)) stepYaw = 0f;
        if (AimMath.userOpposes(userPitch, stepPitch, USER_MOVE_DEG)) stepPitch = 0f;

        if (stepYaw != 0f || stepPitch != 0f) {
            // changeLookDirection onceki-yaw degerini de gunceller; fare girdisiyle ayni sekilde akici gorunur.
            player.changeLookDirection(stepYaw / MOUSE_SCALE, stepPitch / MOUSE_SCALE);
        }
        lastYaw = player.getYaw();
        lastPitch = player.getPitch();
        hasLast = true;
    }

    /** Aim ne zaman devrede: tus basili, ya da bir Trigger profili aktifse (veya kosul kapaliysa her zaman). */
    private boolean engaged(MinecraftClient mc, AimSettings cfg) {
        return !cfg.requireAttackKey || mc.options.attackKey.isPressed() || triggerEngaged.getAsBoolean();
    }

    /** Kullanici kilit istediginde nisangahtaki en uygun oyuncuyu dondurur (yoksa null). */
    public PlayerEntity pickForLock(MinecraftClient mc) {
        AimSettings cfg = TriggerBotConfig.get().aim;
        if (mc.player == null || mc.world == null) return null;
        Entity e = pickTarget(mc.player, mc.world, cfg, -1);
        return e instanceof PlayerEntity p ? p : null;
    }

    // ---- kilit takibi ----

    /** Kilitli oyuncuyu dondurur; gecersizse null. Olu hedefte kilidi hemen, diger durumlarda sure asiminda birakir. */
    private Entity resolveLocked(ClientPlayerEntity player, ClientWorld world, AimSettings cfg) {
        if (!TargetLock.isLocked()) return null;

        PlayerEntity locked = world.getPlayerByUuid(TargetLock.id());
        if (locked != null && !locked.isAlive()) {
            endLock(player, "msg.triggerbot.lock_dead");
            return null;
        }

        boolean valid = locked != null
                && PlayerTargets.isValid(player, locked, cfg.ignoreInvisible, cfg.ignoreTeammates)
                && player.distanceTo(locked) <= cfg.range
                && (!cfg.visibilityCheck || isVisible(world, player, locked));

        if (!valid) {
            if (TargetLock.addLostTick() > Math.round(cfg.lockLossSeconds * 20f)) {
                endLock(player, "msg.triggerbot.lock_lost");
            }
            return null;
        }
        TargetLock.clearLost();
        return locked;
    }

    private static void endLock(ClientPlayerEntity player, String messageKey) {
        String name = TargetLock.name();
        TargetLock.release();
        player.sendMessage(Text.translatable(messageKey, name).formatted(Formatting.YELLOW), true);
    }

    // ---- hedef secimi ----

    private Entity pickTarget(ClientPlayerEntity player, ClientWorld world, AimSettings cfg, int preferredId) {
        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0F);
        Box box = player.getBoundingBox().expand(cfg.range);
        List<Entity> candidates = world.getOtherEntities(player, box,
                e -> PlayerTargets.isValid(player, e, cfg.ignoreInvisible, cfg.ignoreTeammates));

        Entity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : candidates) {
            Vec3d toTarget = aimPoint(e).subtract(eye);
            double dist = toTarget.length();
            if (dist < 1.0E-4 || dist > cfg.range) continue;

            double angle = AimMath.angleDeg(look.x, look.y, look.z, toTarget.x, toTarget.y, toTarget.z);
            boolean current = e.getId() == preferredId;
            double limit = current ? cfg.fov * 1.3 : cfg.fov; // histerezis: mevcut hedef biraz daha genis bolgede tutulur
            if (angle > limit) continue;

            if (cfg.visibilityCheck && !isVisible(world, player, e)) continue;

            double score = current ? angle - 5.0 : angle; // mevcut hedefe avantaj
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    // ---- yardimcilar (Diagnostics da kullanir) ----

    public static boolean isVisible(ClientWorld world, ClientPlayerEntity player, Entity e) {
        var hit = world.raycast(new RaycastContext(player.getEyePos(), aimPoint(e),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == HitResult.Type.MISS;
    }

    public static Vec3d aimPoint(Entity e) {
        return new Vec3d(e.getX(), e.getY() + e.getHeight() * 0.75, e.getZ());
    }

    public static boolean isMelee(ItemStack stack) {
        return stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES);
    }
}
