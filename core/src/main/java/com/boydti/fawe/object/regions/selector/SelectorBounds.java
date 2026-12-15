package com.boydti.fawe.object.regions.selector;

import com.sk89q.worldedit.Vector;
import com.sk89q.worldedit.world.World;
import javax.annotation.Nullable;

/** Match the build-height limits applied by the position commands to direct selector input. */
public final class SelectorBounds {
    private SelectorBounds() {}

    public static Vector clamp(@Nullable World world, Vector position) {
        int ceiling = world == null ? 255 : world.getMaxY();
        double y = position.getY();
        return y >= 0 && y <= ceiling ? position : position.clampY(0, ceiling);
    }
}
