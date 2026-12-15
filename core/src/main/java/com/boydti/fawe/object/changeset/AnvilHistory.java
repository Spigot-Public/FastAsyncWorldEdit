package com.boydti.fawe.object.changeset;

import com.boydti.fawe.Fawe;
import com.boydti.fawe.config.Settings;
import com.boydti.fawe.jnbt.anvil.history.IAnvilHistory;
import com.boydti.fawe.util.MainUtil;
import com.google.common.base.Function;
import com.google.common.collect.Iterators;
import com.sk89q.jnbt.CompoundTag;
import com.sk89q.worldedit.history.change.Change;
import com.sk89q.worldedit.world.biome.BaseBiome;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;

public class AnvilHistory extends FaweChangeSet implements IAnvilHistory {
    private final File folder;
    private int size;

    public AnvilHistory(String world, File folder) {
        super(world);
        this.folder = folder;
        size = -1;
    }

    public AnvilHistory(String world, UUID uuid) {
        super(world);
        File history = MainUtil.getFile(Fawe.imp().getDirectory(), Settings.IMP.PATHS.HISTORY + File.separator + world + File.separator + uuid);
        File destFolder = new File(history, Integer.toString(MainUtil.getMaxFileId(history)));
        if (!destFolder.exists()) {
            destFolder.mkdirs();
        }
        this.folder = destFolder;
        this.size = 0;
    }

    @Override
    public boolean addFileChange(File originalMCAFile) {
        try {
            // Never replace an existing backup or delete the original on a failed move.
            Files.move(originalMCAFile.toPath(), folder.toPath().resolve(originalMCAFile.getName()));
            if (size != -1) size++;
            return true;
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to save region history for " + originalMCAFile, e);
        }
    }

    /** Back up before an atomic replacement, keeping the original live if either step fails. */
    public void replaceFile(File original, File edited) {
        Path backup = folder.toPath().resolve(original.getName());
        try {
            Files.copy(original.toPath(), backup);
            try {
                Files.move(edited.toPath(), original.toPath(), StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException failure) {
                try {
                    Files.deleteIfExists(backup);
                } catch (IOException cleanup) {
                    failure.addSuppressed(cleanup);
                }
                throw failure;
            }
            if (size != -1) size++;
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to update region " + original, e);
        }
    }

    @Override
    public void add(int x, int y, int z, int combinedFrom, int combinedTo) {
        throw new UnsupportedOperationException("Only anvil operations are supported");
    }

    @Override
    public void addTileCreate(CompoundTag tag) {
        throw new UnsupportedOperationException("Only anvil operations are supported");
    }

    @Override
    public void addTileRemove(CompoundTag tag) {
        throw new UnsupportedOperationException("Only anvil operations are supported");
    }

    @Override
    public void addEntityRemove(CompoundTag tag) {
        throw new UnsupportedOperationException("Only anvil operations are supported");
    }

    @Override
    public void addEntityCreate(CompoundTag tag) {
        throw new UnsupportedOperationException("Only anvil operations are supported");
    }

    @Override
    public void addBiomeChange(int x, int z, BaseBiome from, BaseBiome to) {
        throw new UnsupportedOperationException("Only anvil operations are supported");
    }

    @Override
    public Iterator<Change> getIterator(boolean redo) {
        if (redo) throw new UnsupportedOperationException("Only undo operations are supported");
        File[] entries = folder.listFiles();
        if (entries == null) return java.util.Collections.emptyIterator();
        List<File> files = Arrays.asList(entries);
        final MutableAnvilChange change = new MutableAnvilChange();
        return Iterators.transform(files.iterator(), new Function<File, MutableAnvilChange>() {
            @Nullable
            @Override
            public MutableAnvilChange apply(@Nullable File input) {
                change.setSource(input.toPath());
                return change;
            }
        });
    }

    @Override
    public int size() {
        if (size != -1) return size;
        File[] entries = folder.listFiles();
        return entries == null ? 0 : entries.length;
    }
}
