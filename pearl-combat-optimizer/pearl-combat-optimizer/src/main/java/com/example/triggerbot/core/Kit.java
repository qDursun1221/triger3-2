package com.example.triggerbot.core;

/** Otomatik algilanan kit turu. Her turun hazir bir profili vardir (NETOP -> TriggerNetop, SWORD -> TriggerSword). */
public enum Kit {
    NONE("gui.triggerbot.kit.none"),
    NETOP("gui.triggerbot.kit.netop"),
    SWORD("gui.triggerbot.kit.sword");

    public final String langKey;

    Kit(String langKey) {
        this.langKey = langKey;
    }
}
