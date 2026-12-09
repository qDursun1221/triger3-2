package com.example.triggerbot.gui;

import com.example.triggerbot.config.AimSettings;
import com.example.triggerbot.config.ProfileSettings;
import com.example.triggerbot.config.TriggerBotConfig;
import com.example.triggerbot.core.Diagnostics;
import com.example.triggerbot.core.Kit;
import com.example.triggerbot.core.KitDetector;
import com.example.triggerbot.core.PlayerTargets;
import com.example.triggerbot.core.ServerGuard;
import com.example.triggerbot.core.TargetLock;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Bes sekmeli menu: Netop / Sword (yalnizca ac-kapa, hazir profil), Aim (ayarlanabilir), Hedef, Durum.
 */
public final class ConfigScreen extends Screen {
    private static final int COL_W = 150;
    private static final int GAP = 8;
    private static final int PAD = 12;
    private static final int ROW_H = 20;
    private static final int ROW_STEP = 22;
    private static final int FULL_W = COL_W * 2 + GAP;
    private static final int TAB_COUNT = 5;
    private static final int TAB_W = (FULL_W - GAP * (TAB_COUNT - 1)) / TAB_COUNT;
    private static final int PANEL_W = PAD * 2 + FULL_W;
    private static final double LIST_RANGE = 48.0;

    private final Screen parent;
    private int panelX, panelY, panelH;
    private int statusY = -1;
    private int diagY = -1;
    private int infoY = -1;
    private String[] infoKeys = null;

    public ConfigScreen(Screen parent) {
        super(Text.translatable("gui.triggerbot.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        TriggerBotConfig root = TriggerBotConfig.get();
        statusY = -1;
        diagY = -1;
        infoY = -1;
        infoKeys = null;

        // satir sayisi: sekme satiri + icerik + alt satir
        int rows = switch (root.selectedTab) {
            case 2 -> 10;
            case 3 -> 6;
            case 4 -> 6;
            default -> 5; // Netop / Sword: sekme + ac-kapa + bilgi(3 satir) + alt satir
        };
        panelH = 34 + ROW_STEP * rows + 6;
        panelX = (width - PANEL_W) / 2;
        panelY = Math.max(4, (height - panelH) / 2);

        int left = panelX + PAD;
        int y = panelY + 34;

        addServerPermissionButton(root);

        for (int i = 0; i < TAB_COUNT; i++) {
            addTab(left + (TAB_W + GAP) * i, y, i, root);
        }
        y += ROW_STEP;

        y = switch (root.selectedTab) {
            case 2 -> buildAim(root.aim, left, y);
            case 3 -> buildTarget(root.aim, left, y);
            case 4 -> buildDiag(left, y);
            default -> buildPreset(root.selectedTab == 1 ? root.sword : root.netop, root.selectedTab == 1, left, y);
        };

        int right = left + COL_W + GAP;
        if (root.selectedTab != 2 && root.selectedTab != 3) { // Netop / Sword / Durum: sifirlanacak ayar yok
            addDrawableChild(ButtonWidget.builder(Text.translatable("gui.triggerbot.done"), b -> close())
                    .dimensions(left, y, FULL_W, ROW_H).build());
            return;
        }
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.triggerbot.reset"), b -> {
            TriggerBotConfig.get().resetSelected();
            TriggerBotConfig.save();
            clearAndInit();
        }).dimensions(left, y, COL_W, ROW_H).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.triggerbot.done"), b -> close())
                .dimensions(right, y, COL_W, ROW_H).build());
    }

    /** Cok oyunculuda, bagli oldugun sunucu icin izin ver / izni kaldir. Yalnizca senin tiklamanla degisir. */
    private void addServerPermissionButton(TriggerBotConfig root) {
        if (client == null || client.isInSingleplayer()) return;
        ServerInfo info = client.getCurrentServerEntry();
        if (info == null || info.address == null) return;

        String address = info.address;
        boolean allowed = root.isServerAllowed(address);
        addDrawableChild(ButtonWidget.builder(
                        Text.translatable(allowed ? "gui.triggerbot.server.revoke" : "gui.triggerbot.server.allow"),
                        b -> {
                            if (allowed) root.removeAllowedServer(address);
                            else root.addAllowedServer(address);
                            clearAndInit();
                        })
                .dimensions(panelX + PANEL_W - PAD - 70, panelY + 5, 70, 14)
                .tooltip(Tooltip.of(Text.translatable("gui.triggerbot.server.tooltip", address)))
                .build());
    }

    // ---- sekme icerikleri ----

    /** Netop / Sword: yalnizca ac-kapa. Ayarlar hazir profilde sabittir, kullaniciya sunulmaz. */
    private int buildPreset(ProfileSettings cfg, boolean sword, int left, int y) {
        addToggle(left, y, FULL_W, "gui.triggerbot.enabled", () -> cfg.enabled, v -> cfg.enabled = v);
        y += ROW_STEP;
        infoKeys = sword
                ? new String[]{"gui.triggerbot.preset.sword.1", "gui.triggerbot.preset.sword.2"}
                : new String[]{"gui.triggerbot.preset.netop.1", "gui.triggerbot.preset.netop.2"};
        infoY = y + 2;
        return y + ROW_STEP * 2;
    }

    private int buildAim(AimSettings cfg, int left, int y) {
        int right = left + COL_W + GAP;

        addToggle(left, y, "gui.triggerbot.enabled", () -> cfg.enabled, v -> cfg.enabled = v);
        addToggle(right, y, "gui.triggerbot.ignore_invisible", () -> cfg.ignoreInvisible, v -> cfg.ignoreInvisible = v);
        y += ROW_STEP;
        addToggle(left, y, "gui.triggerbot.ignore_teammates", () -> cfg.ignoreTeammates, v -> cfg.ignoreTeammates = v);
        addToggle(right, y, "gui.triggerbot.aim.visibility", () -> cfg.visibilityCheck, v -> cfg.visibilityCheck = v);
        y += ROW_STEP;
        addToggle(left, y, "gui.triggerbot.aim.require_attack", () -> cfg.requireAttackKey, v -> cfg.requireAttackKey = v);
        addToggle(right, y, "gui.triggerbot.aim.only_melee", () -> cfg.onlyMelee, v -> cfg.onlyMelee = v);
        y += ROW_STEP;
        addToggle(left, y, "gui.triggerbot.aim.vertical", () -> cfg.adjustPitch, v -> cfg.adjustPitch = v);
        y += ROW_STEP;

        addSlider(left, y, "gui.triggerbot.aim.range", AimSettings.RANGE_MIN, AimSettings.RANGE_MAX, 0.1, cfg.range,
                v -> String.format(Locale.ROOT, "%.1f", v), v -> cfg.range = (float) v);
        y += ROW_STEP;
        addSlider(left, y, "gui.triggerbot.aim.fov", AimSettings.FOV_MIN, AimSettings.FOV_MAX, 5, cfg.fov,
                v -> String.format(Locale.ROOT, "%d°", Math.round(v)), v -> cfg.fov = (float) v);
        y += ROW_STEP;
        addSlider(left, y, "gui.triggerbot.aim.strength", AimSettings.STRENGTH_MIN, AimSettings.STRENGTH_MAX, 0.01,
                cfg.strength, v -> String.format(Locale.ROOT, "%d%%", Math.round(v * 100)), v -> cfg.strength = (float) v);
        y += ROW_STEP;
        addSlider(left, y, "gui.triggerbot.aim.max_step", AimSettings.MAXSTEP_MIN, AimSettings.MAXSTEP_MAX, 0.1,
                cfg.maxStep, v -> String.format(Locale.ROOT, "%.1f°", v), v -> cfg.maxStep = (float) v);
        y += ROW_STEP;
        return y;
    }

    /** Durum sekmesi: canli teshis satirlari render()'da cizilir (4 satirlik alan ayirir). */
    private int buildDiag(int left, int y) {
        diagY = y + 2;
        return y + ROW_STEP * 4;
    }

    /** Hedefleme: yalnizca oyuncular; kilidi ac/kapat, listeden oyuncu sec, kilidi birak. */
    private int buildTarget(AimSettings cfg, int left, int y) {
        int right = left + COL_W + GAP;

        addToggle(left, y, "gui.triggerbot.target.lock", () -> cfg.targetLock, v -> {
            cfg.targetLock = v;
            if (!v) TargetLock.release();
            clearAndInit();
        });
        ButtonWidget release = ButtonWidget.builder(Text.translatable("gui.triggerbot.target.release"), b -> {
            TargetLock.release();
            clearAndInit();
        }).dimensions(right, y, COL_W, ROW_H).build();
        release.active = TargetLock.isLocked();
        addDrawableChild(release);
        y += ROW_STEP;

        Text pickLabel = Text.translatable("gui.triggerbot.target.selected")
                .append(Text.literal(": "))
                .append(TargetLock.isLocked() ? Text.literal(TargetLock.name()) : Text.translatable("gui.triggerbot.target.none"));
        ButtonWidget pick = ButtonWidget.builder(pickLabel, b -> {
            cycleTarget(cfg);
            clearAndInit();
        }).dimensions(left, y, FULL_W, ROW_H).build();
        pick.active = cfg.targetLock;
        addDrawableChild(pick);
        y += ROW_STEP;

        addSlider(left, y, "gui.triggerbot.target.loss", AimSettings.LOSS_MIN, AimSettings.LOSS_MAX, 0.5,
                cfg.lockLossSeconds, v -> String.format(Locale.ROOT, "%.1f s", v), v -> cfg.lockLossSeconds = (float) v);
        y += ROW_STEP;

        statusY = y + 6; // durum satiri render()'da cizilir
        y += ROW_STEP;
        return y;
    }

    /** Yakindaki gecerli oyuncular arasinda siradaki oyuncuyu secer (yalnizca kullanici tiklayinca). */
    private void cycleTarget(AimSettings cfg) {
        if (client == null || client.world == null || client.player == null) return;
        var self = client.player;
        List<AbstractClientPlayerEntity> list = client.world.getPlayers().stream()
                .filter(p -> PlayerTargets.isValid(self, p, cfg.ignoreInvisible, cfg.ignoreTeammates))
                .filter(p -> self.distanceTo(p) <= LIST_RANGE)
                .sorted(Comparator.comparingDouble(p -> self.distanceTo(p)))
                .toList();
        if (list.isEmpty()) {
            TargetLock.release();
            return;
        }
        int next = 0;
        if (TargetLock.isLocked()) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).getUuid().equals(TargetLock.id())) {
                    next = (i + 1) % list.size();
                    break;
                }
            }
        }
        TargetLock.lock(list.get(next));
    }

    // ---- ortak parcalar ----

    private void addSlider(int x, int y, String key, double min, double max, double step, double initial,
                           java.util.function.DoubleFunction<String> fmt, java.util.function.DoubleConsumer onChange) {
        addDrawableChild(new ValueSlider(x, y, FULL_W, ROW_H, key, min, max, step, initial, fmt, onChange));
    }

    private void addTab(int x, int y, int index, TriggerBotConfig root) {
        String key = switch (index) {
            case 0 -> "gui.triggerbot.tab.netop";
            case 1 -> "gui.triggerbot.tab.sword";
            case 2 -> "gui.triggerbot.tab.aim";
            case 3 -> "gui.triggerbot.tab.target";
            default -> "gui.triggerbot.tab.diag";
        };
        boolean selected = root.selectedTab == index;
        MutableText label = Text.translatable(key);
        label.formatted(selected ? Formatting.AQUA : Formatting.GRAY);
        if (selected) label.formatted(Formatting.BOLD);
        addDrawableChild(ButtonWidget.builder(label, b -> {
            root.selectedTab = index;
            clearAndInit();
        }).dimensions(x, y, TAB_W, ROW_H).build());
    }

    private void addToggle(int x, int y, String key, BooleanSupplier getter, Consumer<Boolean> setter) {
        addToggle(x, y, COL_W, key, getter, setter);
    }

    private void addToggle(int x, int y, int w, String key, BooleanSupplier getter, Consumer<Boolean> setter) {
        addDrawableChild(ButtonWidget.builder(label(key, getter.getAsBoolean()), button -> {
            boolean now = !getter.getAsBoolean();
            setter.accept(now);
            TriggerBotConfig.save(); // ayarlar otomatik kaydedilir
            button.setMessage(label(key, now));
        }).dimensions(x, y, w, ROW_H).build());
    }

    private static Text label(String key, boolean on) {
        MutableText state = on
                ? Text.translatable("gui.triggerbot.on").formatted(Formatting.GREEN)
                : Text.translatable("gui.triggerbot.off").formatted(Formatting.RED);
        return Text.translatable(key).append(Text.literal(": ")).append(state);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x90000000);
        context.fill(panelX, panelY, panelX + PANEL_W, panelY + panelH, 0xE0141418);
        context.fill(panelX, panelY, panelX + PANEL_W, panelY + 2, 0xFF4C8DFF);

        super.render(context, mouseX, mouseY, delta);

        int titleX = width / 2 - textRenderer.getWidth(title) / 2;
        context.drawText(textRenderer, title, titleX, panelY + 7, 0xFFFFFFFF, true);

        TriggerBotConfig cfg = TriggerBotConfig.get();
        boolean allowed = ServerGuard.isAllowed(client, cfg);
        MutableText status = Text.translatable(allowed ? "gui.triggerbot.status.ok" : "gui.triggerbot.status.blocked")
                .formatted(allowed ? Formatting.GREEN : Formatting.YELLOW);
        context.drawText(textRenderer, status, width / 2 - textRenderer.getWidth(status) / 2, panelY + 19, 0xFFFFFFFF, false);

        if (infoKeys != null) {
            int ly = infoY;
            for (String k : infoKeys) {
                Text t = Text.translatable(k).formatted(Formatting.GRAY);
                context.drawText(textRenderer, t, panelX + PAD, ly, 0xFFFFFFFF, false);
                ly += 11;
            }
            Kit kit = KitDetector.current();
            Text kitLine = Text.translatable("gui.triggerbot.kit.detected").append(Text.literal(": "))
                    .append(Text.translatable(kit.langKey).formatted(kit == Kit.NONE ? Formatting.GRAY : Formatting.AQUA));
            context.drawText(textRenderer, kitLine, panelX + PAD, ly, 0xFFFFFFFF, false);
        }

        if (diagY >= 0) {
            int ly = diagY;
            for (Text l : Diagnostics.build(client)) {
                context.drawText(textRenderer, l, panelX + PAD, ly, 0xFFFFFFFF, false);
                ly += 11;
            }
        }

        if (statusY >= 0) {
            Text line;
            if (!cfg.aim.targetLock) {
                line = Text.translatable("gui.triggerbot.target.status_off").formatted(Formatting.GRAY);
            } else if (TargetLock.isLocked()) {
                line = Text.translatable("gui.triggerbot.target.status_locked", TargetLock.name()).formatted(Formatting.GREEN);
            } else {
                line = Text.translatable("gui.triggerbot.target.status_none").formatted(Formatting.YELLOW);
            }
            context.drawText(textRenderer, line, width / 2 - textRenderer.getWidth(line) / 2, statusY, 0xFFFFFFFF, false);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        TriggerBotConfig.save();
        if (client != null) {
            client.setScreen(parent);
        }
    }
}
