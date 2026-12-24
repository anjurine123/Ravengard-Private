package me.anjurine.ravengard.entity.model;

import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public final class ModelRegistry {
    private record Config(Double originHeight, Double yawOffset, List<PartConfig> parts) {}

    private record PartConfig(String name, String parent, List<Float> pivot) {}

    private static Map<String, ModelDefinition> models = Map.of();

    private ModelRegistry() {}

    public static void load(Path directory) {
        if (!Files.isDirectory(directory)) {
            throw new IllegalArgumentException(directory + ": missing models directory");
        }
        Map<String, ModelDefinition> loaded = new LinkedHashMap<>();
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList()) {
                String name = file.getFileName().toString();
                String id = name.substring(0, name.length() - ".json".length());
                if (id.isBlank()) throw new IllegalArgumentException(file + ": empty model id");
                loaded.put(id, read(id, file));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + directory, e);
        }
        // Publish only a fully validated registry.
        models = loaded;
    }

    public static ModelDefinition get(String id) {
        ModelDefinition model = models.get(id);
        if (model == null) throw new IllegalArgumentException("Unknown model: " + id);
        return model;
    }

    public static Set<String> ids() {
        return models.keySet();
    }

    private static ModelDefinition read(String id, Path file) {
        Config config;
        try (var reader = Files.newBufferedReader(file)) {
            config = new GsonBuilder().setStrictness(Strictness.STRICT).create().fromJson(reader, Config.class);
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Cannot read " + file, e);
        }
        if (config == null) throw new IllegalArgumentException(file + ": empty model");
        if (config.originHeight == null || !Double.isFinite(config.originHeight)) {
            throw new IllegalArgumentException(file + ": invalid originHeight");
        }
        double yawOffset = config.yawOffset == null ? 0 : config.yawOffset;
        if (!Double.isFinite(yawOffset)) {
            throw new IllegalArgumentException(file + ": invalid yawOffset");
        }
        if (config.parts == null || config.parts.isEmpty()) {
            throw new IllegalArgumentException(file + ": missing parts");
        }

        Map<String, PartConfig> raw = new LinkedHashMap<>();
        for (int i = 0; i < config.parts.size(); i++) {
            PartConfig part = config.parts.get(i);
            String label = file + " [parts[" + i + "]]";
            if (part == null) throw new IllegalArgumentException(label + ": missing part");
            if (part.name == null || part.name.isBlank()) {
                throw new IllegalArgumentException(label + ": empty part name");
            }
            if (raw.containsKey(part.name)) {
                throw new IllegalArgumentException(label + ": duplicate part " + part.name);
            }
            if (part.parent != null && part.parent.isBlank()) {
                throw new IllegalArgumentException(label + ": empty parent name");
            }
            if (part.parent != null && part.parent.equals(part.name)) {
                throw new IllegalArgumentException(label + ": part cannot be its own parent");
            }
            if (part.pivot == null || part.pivot.size() != 3) {
                throw new IllegalArgumentException(label + ": expected [x, y, z] pivot");
            }
            for (int axis = 0; axis < 3; axis++) {
                Float value = part.pivot.get(axis);
                if (value == null || !Float.isFinite(value)) {
                    throw new IllegalArgumentException(label + ": invalid pivot component " + axis);
                }
            }
            raw.put(part.name, part);
        }
        for (PartConfig part : raw.values()) {
            if (part.parent != null && !raw.containsKey(part.parent)) {
                throw new IllegalArgumentException(file + " [" + part.name + "]: unknown parent " + part.parent);
            }
        }

        // Order parents before children so model parts can be created in one pass.
        List<ModelDefinition.Part> ordered = new ArrayList<>();
        Set<String> added = new HashSet<>();
        while (ordered.size() < raw.size()) {
            boolean progress = false;
            for (PartConfig part : raw.values()) {
                if (added.contains(part.name)) continue;
                if (part.parent != null && !added.contains(part.parent)) continue;
                ordered.add(new ModelDefinition.Part(part.name, part.parent,
                        part.pivot.get(0), part.pivot.get(1), part.pivot.get(2)));
                added.add(part.name);
                progress = true;
            }
            if (!progress) {
                Set<String> cyclic = new HashSet<>(raw.keySet());
                cyclic.removeAll(added);
                throw new IllegalArgumentException(file + ": cyclic model hierarchy " + cyclic);
            }
        }
        return new ModelDefinition(id, config.originHeight, yawOffset, ordered);
    }
}
