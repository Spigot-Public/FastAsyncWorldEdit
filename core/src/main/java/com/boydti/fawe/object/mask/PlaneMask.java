package com.boydti.fawe.object.mask;

import com.sk89q.worldedit.MutableBlockVector;
import com.sk89q.worldedit.Vector;
import com.sk89q.worldedit.function.mask.AbstractMask;
import com.sk89q.worldedit.function.mask.Mask2D;
import javax.annotation.Nullable;

/**
 * Allow movement on at most two axes relative to the first block.
 */
public class PlaneMask extends AbstractMask implements ResettableMask {

    private static final long serialVersionUID = 7539210250636729125L;
    private transient Vector origin;
    private transient int axes;

    @Override
    public boolean test(Vector vector) {
        if (origin == null) {
            origin = new MutableBlockVector(vector);
            return true;
        }
        int updated = axes;
        if (origin.getBlockX() != vector.getBlockX()) {
            updated |= 1;
        }
        if (origin.getBlockY() != vector.getBlockY()) {
            updated |= 2;
        }
        if (origin.getBlockZ() != vector.getBlockZ()) {
            updated |= 4;
        }
        if (updated == 7) {
            return false;
        }
        axes = updated;
        return true;
    }

    boolean start(Vector vector, int initialAxes) {
        if (initialAxes == 7) {
            return false;
        }
        axes = initialAxes;
        origin = new MutableBlockVector(vector);
        return true;
    }

    @Override
    public void reset() {
        origin = null;
        axes = 0;
    }

    @Nullable
    @Override
    public Mask2D toMask2D() {
        return null;
    }
}
