/*
 * WorldEdit, a Minecraft world manipulation toolkit
 * Copyright (C) sk89q <http://www.sk89q.com>
 * Copyright (C) WorldEdit team and contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public License
 * for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */

package com.sk89q.worldedit.regions.selector;

import com.sk89q.worldedit.Vector;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ExtendingCuboidRegionSelectorTest {

    @Test
    public void constructorKeepsBothCornersInAnyOrder() throws Exception {
        Vector first = new Vector(4, 2, 8);
        Vector second = new Vector(1, 7, 5);
        ExtendingCuboidRegionSelector selector = new ExtendingCuboidRegionSelector(null, first, second);

        assertTrue(selector.isDefined());
        assertEquals(new Vector(1, 2, 5), selector.getPrimaryPosition());
        assertEquals(new Vector(1, 2, 5), selector.getRegion().getMinimumPoint());
        assertEquals(new Vector(4, 7, 8), selector.getRegion().getMaximumPoint());
    }
}
