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

package com.sk89q.worldedit.util;

import com.sk89q.util.yaml.StrictYAML;
import com.sk89q.util.yaml.YAMLProcessor;
import com.sk89q.worldedit.LocalConfiguration;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.session.SessionManager;
import com.sk89q.worldedit.world.snapshot.SnapshotRepository;

import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * A less simple implementation of {@link LocalConfiguration}
 * using YAML configuration files.
 */
public class YAMLConfiguration extends LocalConfiguration {

    private static final Map<String, Class<?>> OPTION_TYPES = optionTypes();

    protected final YAMLProcessor config;
    protected final Logger logger;

    public YAMLConfiguration(YAMLProcessor config, Logger logger) {
        this.config = config;
        this.logger = logger;
    }

    @Override
    public void load() {
        try {
            StrictYAML.load(config, OPTION_TYPES);
        } catch (IOException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }

        profile = config.getBoolean("debug", profile);
        wandItem = config.getInt("wand-item", wandItem);

        defaultChangeLimit = Math.max(-1, config.getInt(
                "limits.max-blocks-changed.default", defaultChangeLimit));
        maxChangeLimit = Math.max(-1,
                config.getInt("limits.max-blocks-changed.maximum", maxChangeLimit));

        defaultMaxPolygonalPoints = Math.max(-1,
                config.getInt("limits.max-polygonal-points.default", defaultMaxPolygonalPoints));
        maxPolygonalPoints = Math.max(-1,
                config.getInt("limits.max-polygonal-points.maximum", maxPolygonalPoints));

        defaultMaxPolyhedronPoints = Math.max(-1, config.getInt("limits.max-polyhedron-points.default", defaultMaxPolyhedronPoints));
        maxPolyhedronPoints = Math.max(-1, config.getInt("limits.max-polyhedron-points.maximum", maxPolyhedronPoints));

        maxRadius = Math.max(-1, config.getInt("limits.max-radius", maxRadius));
        maxBrushRadius = config.getInt("limits.max-brush-radius", maxBrushRadius);
        maxSuperPickaxeSize = Math.max(1, config.getInt(
                "limits.max-super-pickaxe-size", maxSuperPickaxeSize));

        butcherDefaultRadius = Math.max(-1, config.getInt("limits.butcher-radius.default", butcherDefaultRadius));
        butcherMaxRadius = Math.max(-1, config.getInt("limits.butcher-radius.maximum", butcherMaxRadius));

        disallowedBlocks = new HashSet<Integer>(config.getIntList("limits.disallowed-blocks", null));
        allowedDataCycleBlocks = new HashSet<Integer>(config.getIntList("limits.allowed-data-cycle-blocks", null));

        registerHelp = config.getBoolean("register-help", true);
        logCommands = config.getBoolean("logging.log-commands", logCommands);
        logFile = config.getString("logging.file", logFile);

        superPickaxeDrop = config.getBoolean("super-pickaxe.drop-items",
                superPickaxeDrop);
        superPickaxeManyDrop = config.getBoolean(
                "super-pickaxe.many-drop-items", superPickaxeManyDrop);

        noDoubleSlash = config.getBoolean("no-double-slash", noDoubleSlash);

        useInventory = config.getBoolean("use-inventory.enable", useInventory);
        useInventoryOverride = config.getBoolean("use-inventory.allow-override",
                useInventoryOverride);
        useInventoryCreativeOverride = config.getBoolean("use-inventory.creative-mode-overrides",
                useInventoryCreativeOverride);

        navigationWand = config.getInt("navigation-wand.item", navigationWand);
        navigationWandMaxDistance = config.getInt("navigation-wand.max-distance", navigationWandMaxDistance);
        navigationUseGlass = config.getBoolean("navigation.use-glass", navigationUseGlass);

        scriptTimeout = config.getInt("scripting.timeout", scriptTimeout);
        scriptsDir = config.getString("scripting.dir", scriptsDir);

        saveDir = config.getString("saving.dir", saveDir);

        allowSymlinks = config.getBoolean("files.allow-symbolic-links", false);
        LocalSession.MAX_HISTORY_SIZE = Math.max(0, config.getInt("history.size", 15));
        SessionManager.EXPIRATION_GRACE = (int) Math.max(0, Math.min(Integer.MAX_VALUE,
                config.getInt("history.expiration", 10) * 60000L));

        showHelpInfo = config.getBoolean("show-help-on-first-use", true);

        String snapshotsDir = config.getString("snapshots.directory", "");
        snapshotRepo = snapshotsDir.isEmpty() ? null : new SnapshotRepository(snapshotsDir);

        String type = config.getString("shell-save-type", "").trim();
        shellSaveType = type.equals("") ? null : type;

    }

    private static Map<String, Class<?>> optionTypes() {
        Map<String, Class<?>> types = new LinkedHashMap<String, Class<?>>();
        expect(types, Number.class, "wand-item", "limits.max-blocks-changed.default",
                "limits.max-blocks-changed.maximum", "limits.max-polygonal-points.default",
                "limits.max-polygonal-points.maximum", "limits.max-polyhedron-points.default",
                "limits.max-polyhedron-points.maximum", "limits.max-radius", "limits.max-brush-radius",
                "limits.max-super-pickaxe-size", "limits.butcher-radius.default",
                "limits.butcher-radius.maximum", "navigation-wand.item", "navigation-wand.max-distance",
                "scripting.timeout", "history.size", "history.expiration");
        expect(types, Boolean.class, "debug", "register-help", "logging.log-commands",
                "super-pickaxe.drop-items", "super-pickaxe.many-drop-items", "no-double-slash",
                "use-inventory.enable", "use-inventory.allow-override", "use-inventory.creative-mode-overrides",
                "navigation.use-glass", "files.allow-symbolic-links", "show-help-on-first-use",
                "no-op-permissions");
        expect(types, List.class, "limits.disallowed-blocks", "limits.allowed-data-cycle-blocks");
        expect(types, Map.class, "logging", "scripting", "saving", "snapshots");
        return types;
    }

    private static void expect(Map<String, Class<?>> types, Class<?> type, String... paths) {
        for (String path : paths) {
            types.put(path, type);
        }
    }

    public void unload() {
    }

}
