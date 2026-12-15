package com.boydti.fawe.object.mask;

import com.sk89q.worldedit.Vector;
import com.sk89q.worldedit.function.mask.AbstractMask;
import com.sk89q.worldedit.function.mask.Mask2D;
import javax.annotation.Nullable;

/**
 * Restricts matches to the first block's Z coordinate until reset.
 */
public class ZAxisMask extends AbstractMask implements ResettableMask {

    private transient int layer;
    private transient boolean initialized;

    @Override
    public boolean test(Vector vector) {
        int coordinate = vector.getBlockZ();
        if (!initialized) {
            layer = coordinate;
            initialized = true;
        }
        return coordinate == layer;
    }

    @Override
    public void reset() {
        initialized = false;
    }

    @Nullable
    @Override
    public Mask2D toMask2D() {
        return null;
    }
}
