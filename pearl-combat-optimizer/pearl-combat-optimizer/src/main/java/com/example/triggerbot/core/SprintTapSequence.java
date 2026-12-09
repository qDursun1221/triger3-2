package com.example.triggerbot.core;

/**
 * W-Tap'in tick sirasi (Minecraft'a bagimli degil, ayri test edilir).
 *
 * Zaman cizelgesi (N = saldirinin yapildigi tick'in sonu):
 *   N sonu     : request()           -> istek kabul edilir
 *   N+1 basi   : advance() = RELEASE -> ileri tusu birakilir  (oyun kosuyu durdurur, STOP paketi gider)
 *   N+2 basi   : advance() = RESTORE -> tus fiziksel durumuna doner, kosu yeniden baslar (START paketi gider)
 *   N+3 basi   : advance() = NONE
 * Birakma suresi tam 1 tick'tir; her seferinde ayni.
 */
public final class SprintTapSequence {
    public enum Action { NONE, RELEASE_FORWARD, RESTORE_FORWARD }

    private static final int IDLE = 0, WAIT_RELEASE = 1, WAIT_RESTORE = 2;
    private int phase = IDLE;

    /** @return istek kabul edildiyse true. Yalniz yerdeyken, kosarken ve ileri tusuna basiliyken, bosta ise. */
    public boolean request(boolean wasSprinting, boolean grounded, boolean forwardHeld) {
        if (phase != IDLE || !wasSprinting || !grounded || !forwardHeld) return false;
        phase = WAIT_RELEASE;
        return true;
    }

    /** Her tick'in basinda cagrilir. */
    public Action advance() {
        switch (phase) {
            case WAIT_RELEASE:
                phase = WAIT_RESTORE;
                return Action.RELEASE_FORWARD;
            case WAIT_RESTORE:
                phase = IDLE;
                return Action.RESTORE_FORWARD;
            default:
                return Action.NONE;
        }
    }

    /** Tus su an birakilmis durumdaysa true (iptalde geri verilmesi gerekir). */
    public boolean needsRestore() {
        return phase == WAIT_RESTORE;
    }

    public boolean isIdle() {
        return phase == IDLE;
    }

    public void reset() {
        phase = IDLE;
    }
}
