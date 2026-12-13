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

import com.sk89q.worldedit.BlockVector2D;
import com.sk89q.worldedit.Vector2D;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Visits the inclusive integer spans of each polygon row using the even-odd rule.
 */
final class PolygonScanlines implements Iterable<Vector2D> {

    private final List<BlockVector2D> points;
    private final int firstZ;
    private final int lastZ;

    PolygonScanlines(List<BlockVector2D> points, int firstZ, int lastZ) {
        this.points = new ArrayList<BlockVector2D>(points);
        this.firstZ = firstZ;
        this.lastZ = lastZ;
    }

    long countColumns() {
        long count = 0;
        for (long z = firstZ; z <= lastZ; ++z) {
            for (Span span : spans((int) z)) {
                count += (long) span.last - span.first + 1;
                if (count >= Integer.MAX_VALUE) {
                    return Integer.MAX_VALUE;
                }
            }
        }
        return count;
    }

    private List<Span> spans(int z) {
        List<Span> spans = new ArrayList<Span>();
        if (points.size() < 3) {
            return spans;
        }

        int[] crossings = new int[points.size()];
        int crossingCount = 0;
        BlockVector2D previous = points.get(points.size() - 1);
        for (BlockVector2D current : points) {
            BlockVector2D low = previous;
            BlockVector2D high = current;
            previous = current;
            if (low.getBlockZ() > high.getBlockZ()) {
                BlockVector2D swap = low;
                low = high;
                high = swap;
            }
            int lowZ = low.getBlockZ();
            int highZ = high.getBlockZ();
            if (z < lowZ || z > highZ) {
                continue;
            }

            int lowX = low.getBlockX();
            int highX = high.getBlockX();
            if (lowZ == highZ) {
                spans.add(new Span(Math.min(lowX, highX), Math.max(lowX, highX)));
                continue;
            }

            // Interpolate without rounding the positions of integer boundary blocks.
            long denominator = (long) highZ - lowZ;
            long numerator = ((long) highZ - z) * lowX + ((long) z - lowZ) * highX;
            int x = (int) (numerator / denominator);
            long remainder = numerator % denominator;
            if (remainder == 0) {
                spans.add(new Span(x, x));
            }
            // Count crossings on one side of a vertex only. Boundary blocks are recorded above.
            if (z > lowZ) {
                crossings[crossingCount++] = remainder > 0 ? x + 1 : x;
            }
        }

        Arrays.sort(crossings, 0, crossingCount);
        for (int i = 0; i + 1 < crossingCount; i += 2) {
            int left = crossings[i];
            int right = crossings[i + 1];
            if (left < right) {
                spans.add(new Span(left, right - 1));
            }
        }

        Collections.sort(spans, new Comparator<Span>() {
            @Override
            public int compare(Span first, Span second) {
                return Integer.compare(first.first, second.first);
            }
        });
        List<Span> joined = new ArrayList<Span>();
        for (Span span : spans) {
            if (!joined.isEmpty()) {
                Span tail = joined.get(joined.size() - 1);
                if (span.first <= (long) tail.last + 1) {
                    tail.last = Math.max(tail.last, span.last);
                    continue;
                }
            }
            joined.add(span);
        }
        return joined;
    }

    @Override
    public Iterator<Vector2D> iterator() {
        return new Iterator<Vector2D>() {
            private long row = firstZ;
            private int currentZ;
            private Iterator<Span> currentSpans = Collections.<Span>emptyList().iterator();
            private long nextX;
            private long lastX = -1;

            @Override
            public boolean hasNext() {
                while (nextX > lastX) {
                    if (currentSpans.hasNext()) {
                        Span span = currentSpans.next();
                        nextX = span.first;
                        lastX = span.last;
                    } else if (row <= lastZ && points.size() >= 3) {
                        currentZ = (int) row++;
                        currentSpans = spans(currentZ).iterator();
                    } else {
                        return false;
                    }
                }
                return true;
            }

            @Override
            public Vector2D next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                return new Vector2D(nextX++, currentZ);
            }

            @Override
            public void remove() {
                throw new UnsupportedOperationException();
            }
        };
    }

    private static final class Span {

        private final int first;
        private int last;

        private Span(int first, int last) {
            this.first = first;
            this.last = last;
        }
    }
}
