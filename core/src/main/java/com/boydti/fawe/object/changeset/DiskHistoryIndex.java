package com.boydti.fawe.object.changeset;

import com.boydti.fawe.util.MainUtil;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;

/** Indexes only complete, named history components for one player and world. */
public final class DiskHistoryIndex {
    private final NavigableMap<Integer, Long> sizes = new TreeMap<>();

    private DiskHistoryIndex() {}

    public static DiskHistoryIndex scan(File folder, int pendingIndex) {
        DiskHistoryIndex result = new DiskHistoryIndex();
        File[] files = folder.listFiles();
        if (files == null) return result;
        int cutoff = -1;
        for (File file : files) {
            String name = file.getName();
            int dot = name.lastIndexOf('.');
            String prefix = dot < 0 ? name : name.substring(0, dot);
            if (prefix.isEmpty() || !Character.isDigit(prefix.charAt(0))) continue;
            int id;
            try {
                id = Integer.parseInt(prefix);
            } catch (NumberFormatException e) {
                continue;
            }
            if (id == pendingIndex || id <= cutoff || !Integer.toString(id).equals(prefix)) continue;
            if (dot < 0) {
                if (file.isDirectory()) result.sizes.merge(id, MainUtil.getTotalSize(file.toPath()), Long::sum);
                continue;
            }
            if (!file.isFile()) continue;
            switch (name.substring(dot + 1)) {
                case "cleared":
                    cutoff = id;
                    result.sizes.headMap(id, true).clear();
                    break;
                case "bd": case "bio": case "nbtf": case "nbtt": case "entf": case "entt":
                    result.sizes.merge(id, file.length(), Long::sum);
                    break;
                default:
                    break;
            }
        }
        return result;
    }

    public Set<Integer> entries() {
        return sizes.navigableKeySet();
    }

    public long bytes() {
        long total = 0;
        for (long size : sizes.values()) total += size;
        return total;
    }

    public static void clear(File folder) throws IOException {
        if (Files.notExists(folder.toPath())) return;
        if (!folder.isDirectory() || !folder.canRead()) throw new IOException("Cannot read " + folder);
        DiskHistoryIndex index = scan(folder, -1);
        // The numeric prefix reserves the ID in MainUtil.getMaxFileId even after expiry.
        if (!index.sizes.isEmpty()) {
            Files.createFile(folder.toPath().resolve(index.sizes.lastKey() + ".cleared"));
        }
        Files.deleteIfExists(folder.toPath().resolve("index"));
    }
}
