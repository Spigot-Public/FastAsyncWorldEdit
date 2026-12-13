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

package com.sk89q.worldedit.extent.clipboard.io;

import com.sk89q.worldedit.Vector;
import com.sk89q.worldedit.regions.CuboidRegion;

import java.io.BufferedOutputStream;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Common file and geometry handling for both MCEdit schematic APIs.
 */
public final class SchematicFile {

    private SchematicFile() {
    }

    public interface Writer {
        void write(OutputStream output) throws IOException;
    }

    /**
     * Complete and close a temporary file before replacing the destination.
     */
    public static void write(File file, Writer writer) throws IOException {
        Path destination = file.getCanonicalFile().toPath();
        if (Files.exists(destination) && (!Files.isRegularFile(destination) || !Files.isWritable(destination))) {
            throw new IOException("Destination is not a writable file");
        }

        Path parent = destination.getParent();
        Files.createDirectories(parent);
        final Path temporary = Files.createTempFile(parent, ".worldedit-", ".tmp");
        try (Closeable cleanup = new Closeable() {
            @Override
            public void close() throws IOException {
                Files.deleteIfExists(temporary);
            }
        }) {
            try (OutputStream output = new BufferedOutputStream(Files.newOutputStream(temporary))) {
                writer.write(output);
            }

            try {
                Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    /**
     * Check for the end of the single NBT document and validate the gzip trailer.
     */
    public static void requireEnd(InputStream stream) throws IOException {
        if (stream.read() != -1) {
            throw new IOException("Unexpected data after the schematic");
        }
    }

    /**
     * Check unsigned short dimensions and return a safe flat array size.
     */
    public static int volume(int width, int height, int length) {
        if (width <= 0 || height <= 0 || length <= 0
                || width > 0xFFFF || height > 0xFFFF || length > 0xFFFF) {
            throw new IllegalArgumentException("Schematic dimensions must be between 1 and 65535");
        }
        long volume = (long) width * height * length;
        if (volume > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Schematic volume is too large for an MCEdit block array");
        }
        return (int) volume;
    }

    /**
     * Create a clipboard cuboid independently of the live world's height.
     */
    public static CuboidRegion region(Vector min, Vector max) {
        CuboidRegion region = new CuboidRegion(Vector.ZERO, Vector.ZERO);
        // The legacy constructor clamps even worldless corners. Clipboard coordinates
        // are relative to the paste origin and can extend beyond the world's height.
        region.setPos1(min);
        region.setPos2(max);
        return region;
    }
}
