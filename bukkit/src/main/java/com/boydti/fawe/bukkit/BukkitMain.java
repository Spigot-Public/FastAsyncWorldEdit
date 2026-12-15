package com.boydti.fawe.bukkit;

import com.boydti.fawe.Fawe;
import com.boydti.fawe.util.Jars;
import java.io.Closeable;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.plugin.InvalidDescriptionException;
import org.bukkit.plugin.InvalidPluginException;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public class BukkitMain extends JavaPlugin {

    static {
        {   // Disable AWE as otherwise both fail to load
            PluginManager manager = Bukkit.getPluginManager();
            try {
                Field pluginsField = manager.getClass().getDeclaredField("plugins");
                Field lookupNamesField = manager.getClass().getDeclaredField("lookupNames");
                pluginsField.setAccessible(true);
                lookupNamesField.setAccessible(true);
                List<Plugin> plugins = (List<Plugin>) pluginsField.get(manager);
                Map<String, Plugin> lookupNames = (Map<String, Plugin>) lookupNamesField.get(manager);
                pluginsField.set(manager, new ArrayList<Plugin>(plugins) {
                    @Override
                    public boolean add(Plugin plugin) {
                        if (plugin.getName().startsWith("AsyncWorldEdit")) {
                            Fawe.debug("Disabling `" + plugin.getName() + "` as it is incompatible");
                        } else if (plugin.getName().startsWith("BetterShutdown")) {
                            Fawe.debug("Disabling `" + plugin.getName() + "` as it is incompatible (Improperly shaded classes from com.sk89q.minecraft.util.commands)");
                        } else {
                            return super.add(plugin);
                        }
                        return false;
                    }
                });
                lookupNamesField.set(manager, new ConcurrentHashMap<String, Plugin>(lookupNames) {
                    @Override
                    public Plugin put(String key, Plugin plugin) {
                        if (plugin.getName().startsWith("AsyncWorldEdit") || plugin.getName().startsWith("BetterShutdown")) {
                            return null;
                        }
                        Plugin previous = super.put(key, plugin);
                        if (plugin instanceof BukkitMain && key.equalsIgnoreCase(plugin.getName())) {
                            // Both the FAWE plugin and its classloader are now registered. Prepare WorldEdit
                            // before Bukkit instantiates other plugins that resolve its classes during loading.
                            ((BukkitMain) plugin).prepareBundledWorldEdit(manager);
                        }
                        return previous;

                    }
                });
            } catch (Throwable ignore) {}
        }
    }

    private Plugin bundledWorldEdit;
    private Throwable worldEditLoadFailure;
    private boolean initialized;

    private void prepareBundledWorldEdit(PluginManager manager) {
        if (manager.getPlugin("WorldEdit") != null || worldEditLoadFailure != null) {
            return;
        }
        try {
            Path directory = getDataFolder().toPath().toAbsolutePath().getParent();
            if (hasInstalledWorldEdit(directory)) {
                return;
            }

            Path installed = installBundledWorldEdit(directory);
            Plugin companion = manager.loadPlugin(installed.toFile());
            if (companion == null) {
                throw new IOException("Bukkit did not load " + installed);
            }
            // Bukkit's startup scan did not include the file we just created.
            companion.onLoad();
            bundledWorldEdit = companion;
            getLogger().info("Installed bundled WorldEdit " + companion.getDescription().getVersion()
                    + " from the FAWE JAR.");
        } catch (IOException | InvalidPluginException | InvalidDescriptionException | RuntimeException | LinkageError e) {
            worldEditLoadFailure = e;
        }
    }

    private boolean hasInstalledWorldEdit(Path directory) throws IOException {
        // A user-installed WorldEdit may be scheduled later in Bukkit's discovery order.
        try (DirectoryStream<Path> jars = Files.newDirectoryStream(directory, "*.jar")) {
            for (Path jar : jars) {
                if (!Files.isRegularFile(jar)) {
                    continue;
                }
                try {
                    if ("WorldEdit".equals(getPluginLoader().getPluginDescription(jar.toFile()).getName())) {
                        return true;
                    }
                } catch (InvalidDescriptionException ignored) {
                    // Bukkit handles malformed descriptors during its own scan.
                }
            }
        }
        return false;
    }

    @Override
    public void onEnable() {
        PluginManager manager = getServer().getPluginManager();
        Plugin discoveredCompanion = bundledWorldEdit;
        prepareBundledWorldEdit(manager);
        if (worldEditLoadFailure != null || manager.getPlugin("WorldEdit") == null) {
            getLogger().log(Level.SEVERE, "Could not load WorldEdit. FAWE requires a working WorldEdit plugin.",
                    worldEditLoadFailure);
            manager.disablePlugin(this);
            return;
        }

        Fawe.setDisplayVersion(getDescription().getVersion());
        new FaweBukkit(this);
        initialized = true;
        if (discoveredCompanion == null && bundledWorldEdit != null) {
            // Fallback for servers whose discovery did not use the registration hook.
            manager.enablePlugin(bundledWorldEdit);
            if (!bundledWorldEdit.isEnabled()) {
                getLogger().severe("Bundled WorldEdit did not enable. Check its configuration and startup log.");
                manager.disablePlugin(this);
            }
        }
    }

    private Path installBundledWorldEdit(Path directory) throws IOException {
        Path worldEdit = directory.resolve("WorldEdit.jar");
        if (Files.exists(worldEdit, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException(worldEdit + " already exists but Bukkit did not recognize it as WorldEdit");
        }

        byte[] bundle = Jars.readBundledWorldEdit();
        Path temporary = Files.createTempFile(directory, ".fawe-worldedit-", ".tmp");
        try (Closeable cleanup = () -> Files.deleteIfExists(temporary)) {
            Files.write(temporary, bundle);
            Files.move(temporary, worldEdit);
        }
        return worldEdit;
    }

    @Override
    public void onDisable() {
        if (initialized) {
            Fawe.get().onDisable();
        }
    }
}
