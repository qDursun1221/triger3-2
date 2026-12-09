package com.example.triggerbot.config;

import com.example.triggerbot.TriggerBotMod;
import com.example.triggerbot.core.ServerGuard;
import com.example.triggerbot.core.TargetLock;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Kalici ayarlar: .minecraft/config/pearl-combat-optimizer.json
 * Modun diske yazdigi TEK dosya budur (bozuk dosya bulunursa ek olarak pearl-combat-optimizer.json.bak).
 * Dosya yalnizca icerik gercekten degistiyse yazilir.
 */
public final class TriggerBotConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("pearl-combat-optimizer.json");
    /** Eski surumlerin dosya adi: varsa ve yenisi yoksa ayarlar buradan otomatik tasinir. */
    private static final Path LEGACY_PATH = FabricLoader.getInstance().getConfigDir().resolve("triggerbot.json");
    private static TriggerBotConfig instance = new TriggerBotConfig();

    private static String lastSaved = null;
    private static boolean corruptOnLoad = false;

    public ProfileSettings netop = ProfileSettings.netopDefaults();
    public ProfileSettings sword = ProfileSettings.swordDefaults();
    public AimSettings aim = AimSettings.defaults();

    /** Otomasyonun cok oyunculu modda calismasina izin verilen sunucu adresleri. Varsayilan: bos. */
    public List<String> allowedServers = new ArrayList<>();

    /** GUI'de son secilen sekme: 0 = Netop, 1 = Sword, 2 = AimAssist, 3 = Hedefleme, 4 = Durum */
    public int selectedTab = 0;

    private transient Set<String> allowedNormalized = new HashSet<>();

    public static TriggerBotConfig get() {
        return instance;
    }

    public void resetSelected() {
        // Netop/Sword hazir profildir (sifirlanacak ayar yok); yalnizca Aim ve Hedef sekmeleri sifirlanir.
        if (selectedTab == 3) {
            aim.targetLock = false;
            aim.lockLossSeconds = AimSettings.LOSS_DEFAULT;
            TargetLock.release();
        } else if (selectedTab == 2) {
            aim = AimSettings.defaults();
        }
    }

    public boolean isServerAllowed(String address) {
        return address != null && allowedNormalized.contains(normalize(address));
    }

    /** Kullanici acikca istediginde sunucuyu izin listesine ekler ve kaydeder. */
    public void addAllowedServer(String address) {
        if (address == null || address.isBlank() || isServerAllowed(address)) return;
        allowedServers.add(address.trim());
        rebuildAllowed();
        ServerGuard.invalidate();
        save();
    }

    public void removeAllowedServer(String address) {
        if (address == null) return;
        String n = normalize(address);
        allowedServers.removeIf(s -> s != null && normalize(s).equals(n));
        rebuildAllowed();
        ServerGuard.invalidate();
        save();
    }

    private static String normalize(String address) {
        String s = address.trim().toLowerCase(Locale.ROOT);
        return s.endsWith(":25565") ? s.substring(0, s.length() - 6) : s;
    }

    private void rebuildAllowed() {
        allowedNormalized = new HashSet<>();
        if (allowedServers == null) allowedServers = new ArrayList<>();
        for (String s : allowedServers) {
            if (s != null && !s.isBlank()) allowedNormalized.add(normalize(s));
        }
    }

    public static void load() {
        String fileText = null;
        corruptOnLoad = false;

        Path readFrom = Files.exists(PATH) ? PATH : (Files.exists(LEGACY_PATH) ? LEGACY_PATH : null);
        if (readFrom != null) {
            try {
                fileText = Files.readString(readFrom);
                TriggerBotConfig loaded = GSON.fromJson(fileText, TriggerBotConfig.class);
                if (loaded != null) instance = loaded;
            } catch (IOException | RuntimeException e) {
                corruptOnLoad = readFrom == PATH;
                instance = new TriggerBotConfig();
                TriggerBotMod.LOGGER.error("Config okunamadi; hazir profiller kullaniliyor. "
                        + "Dosya ilk kayitta pearl-combat-optimizer.json.bak olarak yedeklenecek.", e);
            }
        }

        TriggerBotConfig c = instance;
        // Netop/Sword: dosyadan yalnizca 'enabled' okunur; tum ayarlar hazir profilden gelir.
        boolean netopOn = c.netop != null && c.netop.enabled;
        boolean swordOn = c.sword != null && c.sword.enabled;
        c.netop = ProfileSettings.netopDefaults();
        c.netop.enabled = netopOn;
        c.sword = ProfileSettings.swordDefaults();
        c.sword.enabled = swordOn;
        if (c.aim == null) c.aim = AimSettings.defaults();
        c.aim.sanitize();
        if (c.selectedTab < 0 || c.selectedTab > 4) c.selectedTab = 0;
        c.rebuildAllowed();
        ServerGuard.invalidate();

        lastSaved = (readFrom == PATH) ? fileText : null; // eski dosyadan tasindiysa yeni dosya yazilsin
        if (!corruptOnLoad) save(); // dosya yoksa veya sema degistiyse yazar; aksi halde atlar
    }

    public static void save() {
        String json = GSON.toJson(instance);
        if (json.equals(lastSaved)) return;
        try {
            Files.createDirectories(PATH.getParent());
            if (corruptOnLoad && Files.exists(PATH)) {
                Files.copy(PATH, PATH.resolveSibling("pearl-combat-optimizer.json.bak"), StandardCopyOption.REPLACE_EXISTING);
                corruptOnLoad = false;
            }
            Files.writeString(PATH, json);
            lastSaved = json;
        } catch (IOException e) {
            TriggerBotMod.LOGGER.error("Config kaydedilemedi.", e);
        }
    }
}
