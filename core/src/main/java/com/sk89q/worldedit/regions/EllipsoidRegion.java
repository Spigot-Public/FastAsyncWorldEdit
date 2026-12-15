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

package com.sk89q.worldedit.regions;

import com.sk89q.worldedit.BlockVector;
import com.sk89q.worldedit.BlockVector2D;
import com.sk89q.worldedit.LocalWorld;
import com.sk89q.worldedit.MutableBlockVector;
import com.sk89q.worldedit.Vector;
import com.sk89q.worldedit.Vector2D;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldedit.world.storage.ChunkStore;
import java.util.HashSet;
import java.util.Set;

/**
 * Represents an ellipsoid region.
 */
public class EllipsoidRegion extends AbstractRegion {

    /**
     * Stores the center.
     */
    private MutableBlockVector center;

    /**
     * Preserve the original radii, including zero-width axes and fractional values.
     */
    private Vector radius;
    private double radiusLengthSqr;
    private boolean sphere;

    /**
     * Construct a new instance of this ellipsoid region.
     *
     * @param pos1 the first position
     * @param pos2 the second position
     */
    public EllipsoidRegion(Vector pos1, Vector pos2) {
        this(null, pos1, pos2);
    }

    @Deprecated
    public EllipsoidRegion(LocalWorld world, Vector center, Vector radius) {
        this((World) world, center, radius);
    }

    /**
     * Construct a new instance of this ellipsoid region.
     *
     * @param world  the world
     * @param center the center
     * @param radius the radius
     */
    public EllipsoidRegion(World world, Vector center, Vector radius) {
        super(world);
        this.center = new MutableBlockVector(center);
        setRadius(radius);
    }

    public EllipsoidRegion(EllipsoidRegion ellipsoidRegion) {
        this(ellipsoidRegion.world, ellipsoidRegion.center, ellipsoidRegion.getRadius());
    }

    @Override
    public Vector getMinimumPoint() {
        return center.subtract(radius.floor()).clampY(0, world == null ? 255 : world.getMaxY());
    }

    @Override
    public Vector getMaximumPoint() {
        return center.add(radius.floor()).clampY(0, world == null ? 255 : world.getMaxY());
    }

    @Override
    public int getArea() {
        if (radius == null || getHeight() == 0) return 0;
        double x = radius.getX(), y = radius.getY(), z = radius.getZ();
        if (x == 0 || y == 0 || z == 0) {
            // A flat selection still spans a plane, a line or a single block.
            double plane = x * y + y * z + x * z;
            return plane > 0 ? Math.max(1, (int) (Math.PI * plane)) : (int) (2 * (x + y + z) + 1);
        }
        return Math.max(1, (int) ((4.0 / 3.0) * Math.PI * x * y * z));
    }

    @Override
    public int getWidth() {
        return (int) (2 * Math.floor(radius.getX()) + 1);
    }

    @Override
    public int getHeight() {
        double vertical = Math.floor(radius.getY());
        double min = Math.max(0, center.getY() - vertical);
        double max = Math.min(world == null ? 255 : world.getMaxY(), center.getY() + vertical);
        return (int) Math.max(0, max - min + 1);
    }

    @Override
    public int getLength() {
        return (int) (2 * Math.floor(radius.getZ()) + 1);
    }

    private Vector calculateDiff(Vector... changes) throws RegionOperationException {
        Vector diff = new Vector().add(changes);

        if ((diff.getBlockX() & 1) + (diff.getBlockY() & 1) + (diff.getBlockZ() & 1) != 0) {
            throw new RegionOperationException(
                    "Ellipsoid changes must be even for each dimensions.");
        }

        return diff.divide(2).floor();
    }

    private Vector calculateChanges(Vector... changes) {
        Vector total = new Vector();
        for (Vector change : changes) {
            total = total.add(change.positive());
        }

        return total.divide(2).floor();
    }

    @Override
    public void expand(Vector... changes) throws RegionOperationException {
        center = new MutableBlockVector(center.add(calculateDiff(changes)));
        setRadius(radius.add(calculateChanges(changes)));
    }

    @Override
    public void contract(Vector... changes) throws RegionOperationException {
        Vector newCenter = center.subtract(calculateDiff(changes));
        Vector newRadius = radius.subtract(calculateChanges(changes));
        if (!(newRadius.getX() >= Math.min(1, radius.getX())
                && newRadius.getY() >= Math.min(1, radius.getY())
                && newRadius.getZ() >= Math.min(1, radius.getZ()))) {
            throw new RegionOperationException("Cannot contract past the minimum ellipsoid radius.");
        }
        if (!radius.equals(newRadius)) {
            center = new MutableBlockVector(newCenter);
            setRadius(newRadius);
        }
    }

    @Override
    public void shift(Vector change) throws RegionOperationException {
        center = new MutableBlockVector(center.add(change));
    }

    /**
     * Get the center.
     *
     * @return center
     */
    @Override
    public Vector getCenter() {
        return center;
    }

    /**
     * Set the center.
     *
     * @param center the center
     */
    public void setCenter(Vector center) {
        this.center = new MutableBlockVector(center);
    }

    /**
     * Get the radii.
     *
     * @return radii
     */
    public Vector getRadius() {
        return radius;
    }

    /**
     * Set the radii.
     *
     * @param radius the radius
     */
    public void setRadius(Vector radius) {
        this.radius = new Vector(radius);
        radiusLengthSqr = radius.getX() * radius.getX();
        sphere = radius.getY() == radius.getX() && radius.getZ() == radius.getX();
    }

    @Override
    public Set<Vector2D> getChunks() {
        final Set<Vector2D> chunks = new HashSet<Vector2D>();

        final Vector min = getMinimumPoint();
        final Vector max = getMaximumPoint();
        if (getHeight() == 0) return chunks;
        final int centerY = Math.max(min.getBlockY(), Math.min(max.getBlockY(), getCenter().getBlockY()));

        for (int x = min.getBlockX(); x <= max.getBlockX(); ++x) {
            for (int z = min.getBlockZ(); z <= max.getBlockZ(); ++z) {
                if (!contains(new BlockVector(x, centerY, z))) {
                    continue;
                }

                chunks.add(new BlockVector2D(
                        x >> ChunkStore.CHUNK_SHIFTS,
                        z >> ChunkStore.CHUNK_SHIFTS
                ));
            }
        }

        return chunks;
    }

    @Override
    public boolean contains(Vector position) {
        // A standalone geometric shape has no world boundary. In a world, match the
        // clipped bounding box used for iteration, including spheres near the ceiling.
        int blockY = position.getBlockY();
        if (world != null && (blockY < 0 || blockY > world.getMaxY())) {
            return false;
        }
        double x = (double) position.getBlockX() - center.getBlockX();
        double y = (double) blockY - center.getBlockY();
        double z = (double) position.getBlockZ() - center.getBlockZ();
        if (sphere) {
            return x * x + y * y + z * z <= radiusLengthSqr;
        }
        // A zero axis represents a single plane through the center.
        if (Math.abs(x) > radius.getX() || Math.abs(y) > radius.getY() || Math.abs(z) > radius.getZ()) {
            return false;
        }
        if (x != 0) x /= radius.getX();
        if (y != 0) y /= radius.getY();
        if (z != 0) z /= radius.getZ();
        return x * x + y * y + z * z <= 1.0 + 4 * Math.ulp(1.0);
    }

    /**
     * Returns string representation in the format
     * "(centerX, centerY, centerZ) - (radiusX, radiusY, radiusZ)".
     *
     * @return string
     */
    @Override
    public String toString() {
        return center + " - " + getRadius();
    }

    public void extendRadius(Vector minRadius) {
        setRadius(Vector.getMaximum(minRadius, getRadius()));
    }

    @Override
    public EllipsoidRegion clone() {
        return (EllipsoidRegion) super.clone();
    }

    public static Class<EllipsoidRegion> inject() {
        return EllipsoidRegion.class;
    }
}
