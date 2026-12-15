package com.boydti.fawe.object.mask;

import com.sk89q.worldedit.MutableBlockVector;
import com.sk89q.worldedit.Vector;
import com.sk89q.worldedit.function.mask.AbstractMask;
import com.sk89q.worldedit.function.mask.Mask2D;
import javax.annotation.Nullable;

public class RadiusMask extends AbstractMask implements ResettableMask {

    private static final long serialVersionUID = -3206588427447155882L;
    private transient Vector pos;

    // Retain the original fields so existing serialized brushes still load.
    private final int minSqr, maxSqr;
    private final long minimumSquared, maximumSquared, maximumRadius;

    public RadiusMask(int min, int max) {
        minimumSquared = (long) min * min;
        maximumSquared = (long) max * max;
        maximumRadius = Math.abs((long) max);
        minSqr = (int) minimumSquared;
        maxSqr = (int) maximumSquared;
    }

    private Object readResolve() {
        if (minimumSquared == 0 && maximumSquared == 0 && (minSqr != 0 || maxSqr != 0)) {
            return new RadiusMask((int) Math.sqrt(Integer.toUnsignedLong(minSqr)),
                    (int) Math.sqrt(Integer.toUnsignedLong(maxSqr)));
        }
        return this;
    }

    @Override
    public void reset() {
        pos = null;
    }

    @Override
    public boolean test(Vector to) {
        if (pos == null) {
            pos = new MutableBlockVector(to);
        }
        // Reject each outlying component before squaring. Subtract from the
        // remaining budget so adding the squares can never overflow a long.
        long dx = (long) pos.getBlockX() - to.getBlockX();
        if (Math.abs(dx) > maximumRadius) {
            return false;
        }
        long remaining = maximumSquared - dx * dx;
        long dz = (long) pos.getBlockZ() - to.getBlockZ();
        if (Math.abs(dz) > maximumRadius || (remaining -= dz * dz) < 0) {
            return false;
        }
        long dy = (long) pos.getBlockY() - to.getBlockY();
        if (Math.abs(dy) > maximumRadius || (remaining -= dy * dy) < 0) {
            return false;
        }
        return maximumSquared - remaining >= minimumSquared;
    }

    @Nullable
    @Override
    public Mask2D toMask2D() {
        return null;
    }
}
