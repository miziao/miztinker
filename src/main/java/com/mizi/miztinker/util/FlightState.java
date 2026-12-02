package com.mizi.miztinker.util;

import net.minecraft.world.entity.player.Abilities;

/** Ownership of this mod's flight permission, independent of any individual equipment source. */
public final class FlightState {
    private boolean owned;
    private boolean originalMayfly;

    public FlightState(boolean owned, boolean originalMayfly) {
        this.owned = owned;
        this.originalMayfly = owned && originalMayfly;
    }

    public boolean isOwned() { return owned; }
    public boolean hasIndependentFlight() { return owned && originalMayfly; }

    public boolean update(Abilities abilities, boolean hasSource, boolean nativeFlight) {
        boolean beforeMayfly = abilities.mayfly;
        boolean beforeFlying = abilities.flying;
        if (nativeFlight) {
            abilities.mayfly = true;
            owned = false;
            originalMayfly = false;
        } else if (hasSource) {
            if (!owned) {
                originalMayfly = abilities.mayfly;
                owned = true;
            }
            abilities.mayfly = true;
        } else if (owned) {
            abilities.mayfly = originalMayfly;
            if (!originalMayfly) abilities.flying = false;
            owned = false;
            originalMayfly = false;
        }
        return beforeMayfly != abilities.mayfly || beforeFlying != abilities.flying;
    }
}
