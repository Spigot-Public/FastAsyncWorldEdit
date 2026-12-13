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

package com.sk89q.worldedit.session.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonIOException;
import com.google.gson.JsonParseException;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.util.gson.GsonUtil;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Stores sessions as JSON files in a directory.
 *
 */
public class JsonFileSessionStore implements SessionStore {

    private static final Logger log = Logger.getLogger(JsonFileSessionStore.class.getCanonicalName());
    private final Gson gson;
    private final File dir;

    /**
     * Create a new session store.
     *
     * @param dir the directory
     */
    public JsonFileSessionStore(File dir) {
        checkNotNull(dir);

        if (!dir.isDirectory()) {
            if (!dir.mkdirs()) {
                log.log(Level.WARNING, "Failed to create directory '" + dir.getPath() + "' for sessions");
            }
        }

        this.dir = dir;

        GsonBuilder builder = GsonUtil.createBuilder();
        gson = builder.create();
    }

    /**
     * Get the path for the given UUID.
     *
     * @param id the ID
     * @return the file
     */
    private File getPath(UUID id) {
        checkNotNull(id);
        return new File(dir, id + ".json");
    }

    @Override
    public LocalSession load(UUID id) throws IOException {
        Path file = getPath(id).toPath();
        try (BufferedReader reader = Files.newBufferedReader(file, Charset.defaultCharset())) {
            LocalSession loaded = gson.fromJson(reader, LocalSession.class);
            return loaded != null ? loaded : new LocalSession();
        } catch (JsonParseException e) {
            throw new IOException("Invalid session file " + file, e);
        } catch (NoSuchFileException e) {
            return new LocalSession();
        }
    }

    @Override
    public void save(UUID id, LocalSession session) throws IOException {
        Path target = getPath(id).toPath();
        Files.createDirectories(target.getParent());
        if (Files.isDirectory(target)) {
            throw new IOException("Cannot replace directory with a session file " + target);
        }

        Path staged = Files.createTempFile(target.getParent(), id + "-", ".tmp");
        boolean committed = false;
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(staged, Charset.defaultCharset())) {
                gson.toJson(session, writer);
            }

            try {
                Files.move(staged, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(staged, target, StandardCopyOption.REPLACE_EXISTING);
            }
            committed = true;
        } catch (JsonIOException e) {
            throw new IOException("Failed to write session file " + target, e);
        } finally {
            if (!committed) {
                try {
                    Files.deleteIfExists(staged);
                } catch (IOException cleanup) {
                    log.log(Level.WARNING, "Failed to remove staged session file " + staged, cleanup);
                }
            }
        }
    }

}
