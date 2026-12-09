package com.example.triggerbot.core;

import com.example.triggerbot.config.AimSettings;
import com.example.triggerbot.config.ProfileSettings;
import com.example.triggerbot.config.TriggerBotConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** GUI "Durum" sekmesi: modullerin neden aktif olmadigini canli gosterir. Yalnizca okur, hicbir seyi degistirmez. */
public final class Diagnostics {
    private Diagnostics() {}

    public static List<Text> build(MinecraftClient mc) {
        List<Text> out = new ArrayList<>();
        TriggerBotConfig cfg = TriggerBotConfig.get();
        ClientPlayerEntity p = mc != null ? mc.player : null;
        ClientWorld w = mc != null ? mc.world : null;
        if (p == null || w == null) {
            out.add(Text.translatable("gui.triggerbot.diag.no_world").formatted(Formatting.GRAY));
            return out;
        }
        AimSettings a = cfg.aim;

        out.add(row("gui.triggerbot.diag.server", ServerGuard.isAllowed(mc, cfg)));
        out.add(row("gui.triggerbot.diag.aim_on", a.enabled));
        out.add(row("gui.triggerbot.diag.aim_item", !a.onlyMelee || AimAssistModule.isMelee(p.getMainHandStack())));
        out.add(Text.translatable(a.requireAttackKey ? "gui.triggerbot.diag.cond_attack" : "gui.triggerbot.diag.cond_always")
                .formatted(Formatting.GRAY));

        int near = 0, listed = 0, inView = 0, visible = 0;
        Vec3d eye = p.getEyePos();
        Vec3d look = p.getRotationVec(1.0F);
        for (AbstractClientPlayerEntity o : w.getPlayers()) {
            if (o == p || !o.isAlive() || o.isSpectator()) continue;
            Vec3d d = AimAssistModule.aimPoint(o).subtract(eye);
            if (d.length() > a.range) continue;
            near++;
            if (!PlayerTargets.isListed(o)) continue;
            listed++;
            if (AimMath.angleDeg(look.x, look.y, look.z, d.x, d.y, d.z) > a.fov) continue;
            inView++;
            if (!a.visibilityCheck || AimAssistModule.isVisible(w, p, o)) visible++;
        }
        out.add(Text.translatable("gui.triggerbot.diag.players", near, listed, inView, visible).formatted(Formatting.WHITE));

        if (!a.targetLock) {
            out.add(Text.translatable("gui.triggerbot.diag.lock_off").formatted(Formatting.GRAY));
        } else if (TargetLock.isLocked()) {
            out.add(Text.translatable("gui.triggerbot.diag.lock_on", TargetLock.name()).formatted(Formatting.GREEN));
        } else {
            out.add(Text.translatable("gui.triggerbot.diag.lock_none").formatted(Formatting.YELLOW));
        }

        out.add(triggerRow("gui.triggerbot.tab.netop", cfg.netop, Kit.NETOP, p, w));
        out.add(triggerRow("gui.triggerbot.tab.sword", cfg.sword, Kit.SWORD, p, w));
        return out;
    }

    private static Text triggerRow(String nameKey, ProfileSettings c, Kit kit, ClientPlayerEntity p, ClientWorld w) {
        MutableText t = Text.translatable(nameKey).append(Text.literal(": "));
        t.append(Text.translatable(c.enabled ? "gui.triggerbot.on" : "gui.triggerbot.off")
                .formatted(c.enabled ? Formatting.GREEN : Formatting.RED));
        t.append(seg("gui.triggerbot.diag.kit", KitDetector.current() == kit));
        t.append(seg("gui.triggerbot.diag.weapon", c.weapon.matches(p.getMainHandStack())));
        if (c.critOnly) t.append(seg("gui.triggerbot.diag.crit", TriggerProfileModule.canCrit(p)));
        boolean netop = kit == Kit.NETOP;
        if (c.respectCooldown) {
            float base = netop ? 0.5F : 0.0F; // Netop, vanilla hasar hesabiyla ayni olcer
            t.append(seg("gui.triggerbot.diag.cooldown", p.getAttackCooldownProgress(base) >= c.cooldownThreshold));
        }
        boolean hasTarget = (netop ? NetopTargets.find(p, w, c) : TargetFinder.find(p, w, c)) != null;
        t.append(seg("gui.triggerbot.diag.target", hasTarget));
        return t;
    }

    private static Text row(String key, boolean ok) {
        return Text.translatable(key).append(mark(ok));
    }

    private static Text seg(String key, boolean ok) {
        return Text.literal(" ").append(Text.translatable(key)).append(mark(ok));
    }

    private static MutableText mark(boolean ok) {
        return Text.literal(ok ? " OK" : " X").formatted(ok ? Formatting.GREEN : Formatting.RED);
    }
}
