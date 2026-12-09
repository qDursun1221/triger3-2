package com.example.triggerbot.core;

import com.example.triggerbot.config.ProfileSettings;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * TriggerNetop'un hedef algilamasi (vanilla nisangah mantigiyla ayni).
 *
 * Eski surumden farklari:
 *  - Raycast TUM vurulabilir varliklari gorur; hedef = nisangahtaki ILK varlik. Arada baska bir varlik
 *    (yaratik vb.) varsa arkadaki oyuncuya vurulmaz ("varligin icinden vurma" hatali saldirisi onlenir).
 *  - Duvar kontrolu mesafe karsilastirir: hedef duvara yaslaniyorken hitbox yuzeyinin blok siniriyla
 *    cakismasi artik yanlis "duvar arkasi" sonucu vermez.
 *  - Yaratici moddaki (hasar almayan) oyuncular atlanir.
 *  - Menzil, profil menzili ile oyunun gercek varlik etkilesim menzilinin kucugudur.
 */
public final class NetopTargets {
    private static final double WALL_TOLERANCE_SQ = 0.0025; // 0.05 blok

    private NetopTargets() {}

    public static Entity find(ClientPlayerEntity player, ClientWorld world, ProfileSettings cfg) {
        double reach = Math.min(cfg.reach, player.getEntityInteractionRange());
        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0F);
        Vec3d end = eye.add(look.multiply(reach));
        Box searchBox = player.getBoundingBox().stretch(look.multiply(reach)).expand(1.0);

        EntityHitResult hit = ProjectileUtil.raycast(
                player, eye, end, searchBox,
                e -> !e.isSpectator() && e.canHit(),
                reach * reach);
        if (hit == null) return null;

        Entity target = hit.getEntity();
        if (!PlayerTargets.isValid(player, target, cfg.ignoreInvisible, cfg.ignoreTeammates)) return null;
        if (target instanceof PlayerEntity p && p.isCreative()) return null;

        if (cfg.blockCheck) {
            BlockHitResult block = world.raycast(new RaycastContext(
                    eye, hit.getPos(),
                    RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE,
                    player));
            if (block.getType() != HitResult.Type.MISS
                    && block.getPos().squaredDistanceTo(eye) < hit.getPos().squaredDistanceTo(eye) - WALL_TOLERANCE_SQ) {
                return null;
            }
        }
        return target;
    }
}
