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

package com.sk89q.util.yaml;

import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.reader.UnicodeReader;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Loads a fresh configuration without discarding the active data on failure. */
public final class StrictYAML {

    private StrictYAML() {
    }

    /**
     * Load a complete key-value document before replacing the current data.
     *
     * @param processor the configuration to replace
     * @param optionTypes expected kinds of known configuration values
     * @throws IOException if the file cannot be read or does not contain a mapping
     */
    public static void load(YAMLProcessor processor, Map<String, Class<?>> optionTypes) throws IOException {
        Map<String, Object> replacement = new LinkedHashMap<String, Object>();
        try (InputStream stream = processor.getInputStream()) {
            if (stream == null) {
                throw new IOException("Could not open " + processor.file);
            }

            Object input = processor.yaml.load(new UnicodeReader(stream));
            if (!(input instanceof Map<?, ?>)) {
                throw new IOException("Expected a key-value mapping in " + processor.file);
            }

            for (Map.Entry<?, ?> entry : ((Map<?, ?>) input).entrySet()) {
                if (!(entry.getKey() instanceof String)) {
                    throw new IOException("Expected text keys in " + processor.file);
                }
                replacement.put((String) entry.getKey(), entry.getValue());
            }
        } catch (YAMLException e) {
            throw new IOException("Invalid YAML in " + processor.file + ": " + e.getMessage(), e);
        }
        for (Map.Entry<String, Class<?>> option : optionTypes.entrySet()) {
            String path = option.getKey();
            Object value = find(replacement, path);
            Class<?> type = option.getValue();
            if (value != null && !type.isInstance(value)) {
                throw new IOException("Invalid value for WorldEdit setting " + path);
            }
            if (value instanceof Number) {
                requireInteger((Number) value, path);
            }
            if (value instanceof List<?>) {
                for (Object entry : (List<?>) value) {
                    if (!(entry instanceof Number)) {
                        throw new IOException("Expected a list of integers for WorldEdit setting " + path);
                    }
                    requireInteger((Number) entry, path);
                }
            }
        }
        processor.root = replacement;
    }

    private static Object find(Map<String, Object> root, String path) throws IOException {
        Object value = root;
        for (String part : path.split("\\.")) {
            if (value == null) {
                return null;
            }
            if (!(value instanceof Map<?, ?>)) {
                throw new IOException("Expected a key-value section for WorldEdit setting " + path);
            }
            value = ((Map<?, ?>) value).get(part);
        }
        return value;
    }

    private static void requireInteger(Number value, String path) throws IOException {
        if (value.doubleValue() != value.intValue()) {
            throw new IOException("Expected a whole number within the integer range for WorldEdit setting " + path);
        }
    }
}
