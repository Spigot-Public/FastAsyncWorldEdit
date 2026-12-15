package com.boydti.fawe.config;

import com.boydti.fawe.Fawe;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;

/** Build a detached configuration so an invalid value cannot partially apply a reload. */
final class SettingsLoader {
    private final Settings next = new Settings();
    // PROGRESS is static in the public API. Never write it through a staging instance.
    private final Settings.QUEUE.PROGRESS progress = new Settings.QUEUE.PROGRESS();

    SettingsLoader(Settings active, File file) {
        Path path = file.toPath().toAbsolutePath();
        try {
            if (Files.notExists(path)) {
                Files.createDirectories(path.getParent());
                Path temporary = Files.createTempFile(path.getParent(), ".fawe-config-", ".tmp");
                try {
                    active.save(temporary.toFile());
                    parse(temporary);
                    Files.move(temporary, path);
                } finally {
                    Files.deleteIfExists(temporary);
                }
            } else {
                parse(path);
            }
        } catch (IOException | YAMLException | ReflectiveOperationException | IllegalArgumentException e) {
            throw new IllegalStateException("Invalid FAWE " + file.getName() + " - " + e.getMessage(), e);
        }
    }

    private void parse(Path path) throws IOException, ReflectiveOperationException {
        Object document;
        try (Reader input = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            document = new Yaml(new UniqueKeys()).load(input);
        }
        if (!(document instanceof Map) || ((Map<?, ?>) document).isEmpty()) {
            throw new IllegalArgumentException("expected a non-empty settings map");
        }
        read(next, (Map<?, ?>) document, "");
    }

    private void read(Object section, Map<?, ?> map, String prefix) throws ReflectiveOperationException {
        Set<String> keys = new HashSet<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!(entry.getKey() instanceof String)) throw new IllegalArgumentException(prefix + "expected a text key");
            String key = (String) entry.getKey();
            String path = prefix + key;
            String name = key.toUpperCase(Locale.ROOT).replace('-', '_');
            if (!keys.add(name)) throw new IllegalArgumentException("duplicate setting " + path);
            Field field;
            try {
                field = section.getClass().getField(name);
            } catch (NoSuchFieldException e) {
                Fawe.debug("Ignoring unknown FAWE setting " + path);
                continue;
            }
            if (field.isAnnotationPresent(Config.Final.class) || field.isAnnotationPresent(Config.Ignore.class)) continue;
            Object value = entry.getValue();
            if (field.isAnnotationPresent(Config.Create.class)) {
                if (!(value instanceof Map)) throw new IllegalArgumentException(path + " expects a section");
                if (field.getType() == Config.ConfigBlock.class) {
                    for (Map.Entry<?, ?> child : ((Map<?, ?>) value).entrySet()) {
                        if (!(child.getKey() instanceof String) || !(child.getValue() instanceof Map)) {
                            throw new IllegalArgumentException(path + " expects named limit groups");
                        }
                        String group = (String) child.getKey();
                        Settings.LIMITS limits = new Settings.LIMITS();
                        read(limits, (Map<?, ?>) child.getValue(), path + "." + group + ".");
                        next.LIMITS.put(group, limits);
                    }
                } else {
                    Object nested = field.getType() == Settings.QUEUE.PROGRESS.class ? progress : field.get(section);
                    read(nested, (Map<?, ?>) value, path + ".");
                }
                continue;
            }
            if (value == null || value instanceof Map) throw new IllegalArgumentException(path + " expects a value");
            if (field.getType() == String.class) {
                if (!(value instanceof String || value instanceof Boolean || value instanceof Number)) {
                    throw new IllegalArgumentException(path + " expects text");
                }
                value = value.toString();
            } else if (field.getType() == List.class) {
                if (!(value instanceof List)) throw new IllegalArgumentException(path + " expects a list");
                for (Object item : (List<?>) value) {
                    if (!(item instanceof String)) throw new IllegalArgumentException(path + " expects a list of strings");
                }
                value = new ArrayList<>((List<?>) value);
            } else if (field.getType() == boolean.class && !(value instanceof Boolean)) {
                throw new IllegalArgumentException(path + " expects true or false");
            } else if (field.getType() == int.class) {
                if (!(value instanceof Integer)) throw new IllegalArgumentException(path + " expects an integer");
                int n = (Integer) value;
                if (section == next && name.equals("MAX_MEMORY_PERCENT")) range(path, n, -1, 100);
                if (section == next.HISTORY && name.equals("BUFFER_SIZE")) range(path, n, 64, 33554432);
                if (section == next.HISTORY && name.equals("COMPRESSION_LEVEL")) range(path, n, 0, 9);
                if (section == next.CLIPBOARD && name.equals("COMPRESSION_LEVEL")) range(path, n, 0, 17);
                if (section == next.LIGHTING && name.equals("MODE")) range(path, n, 0, 2);
                if (name.equals("INTERVAL") || name.equals("PARALLEL_THREADS")) range(path, n, 1, Integer.MAX_VALUE);
                if (name.equals("INVENTORY_MODE")) range(path, n, 0, 2);
            }
            field.set(section, value);
        }
    }

    private static void range(String path, int value, int min, int max) {
        if (value < min || value > max) throw new IllegalArgumentException(path + " must be between " + min + " and " + max);
    }

    void apply(Settings active) {
        try {
            for (Field field : Settings.class.getFields()) {
                if (!Modifier.isStatic(field.getModifiers()) && !field.isAnnotationPresent(Config.Final.class)) {
                    field.set(active, field.get(next));
                }
            }
            active.QUEUE.PROGRESS = progress;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Could not apply FAWE settings", e);
        }
    }

    String language() {
        return next.LANGUAGE;
    }

    static final class UniqueKeys extends SafeConstructor {
        @Override
        protected void constructMapping2ndStep(MappingNode node, Map<Object, Object> target) {
            Set<String> names = new HashSet<>();
            for (NodeTuple item : node.getValue()) {
                if (!(item.getKeyNode() instanceof ScalarNode)) throw new IllegalArgumentException("Expected a scalar key");
                String name = ((ScalarNode) item.getKeyNode()).getValue();
                if (!names.add(name)) throw new IllegalArgumentException("Duplicate key " + name);
            }
            super.constructMapping2ndStep(node, target);
        }
    }
}
