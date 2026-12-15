package com.boydti.fawe.object.mask;

import com.sk89q.worldedit.MutableBlockVector;
import com.sk89q.worldedit.Vector;
import com.sk89q.worldedit.extent.Extent;
import com.sk89q.worldedit.function.mask.Mask2D;
import com.sk89q.worldedit.function.mask.SolidBlockMask;
import javax.annotation.Nullable;

/**
 * Restrict solid blocks to the plane inferred from the first block and its neighbors.
 */
public class SolidPlaneMask extends SolidBlockMask implements ResettableMask {

    private static final long serialVersionUID = -6535403702836370387L;
    private transient PlaneMask plane;

    public SolidPlaneMask(Extent extent) {
        super(extent);
    }

    @Override
    public boolean test(Vector vector) {
        if (!super.test(vector)) {
            return false;
        }
        if (plane != null) {
            return plane.test(vector);
        }
        MutableBlockVector neighbor = new MutableBlockVector();
        int x = vector.getBlockX(), y = vector.getBlockY(), z = vector.getBlockZ();
        int axes = 0;
        if (super.test(neighbor.setComponents(x - 1, y, z)) && super.test(neighbor.setComponents(x + 1, y, z))) {
            axes |= 1;
        }
        if (super.test(neighbor.setComponents(x, y - 1, z)) && super.test(neighbor.setComponents(x, y + 1, z))) {
            axes |= 2;
        }
        if (super.test(neighbor.setComponents(x, y, z - 1)) && super.test(neighbor.setComponents(x, y, z + 1))) {
            axes |= 4;
        }
        PlaneMask candidate = new PlaneMask();
        if (!candidate.start(vector, axes)) {
            return false;
        }
        plane = candidate;
        return true;
    }

    @Override
    public void reset() {
        plane = null;
    }

    @Nullable
    @Override
    public Mask2D toMask2D() {
        return null;
    }
}
