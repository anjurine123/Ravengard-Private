package me.anjurine.ravengard.entity.animation;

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

public final class AnimationRegistry {
    private record Config(Integer durationTicks, List<String> parts, List<List<List<Float>>> frames) {}

    private static Map<String, AnimationClip> clips = Map.of();

    private AnimationRegistry() {}

    public static void load(Path directory) {
        if (!Files.isDirectory(directory)) {
            throw new IllegalArgumentException(directory + ": missing animations directory");
        }
        Map<String, AnimationClip> loaded = new LinkedHashMap<>();
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList()) {
                String name = file.getFileName().toString();
                String id = name.substring(0, name.length() - ".json".length());
                if (id.isBlank()) throw new IllegalArgumentException(file + ": empty animation id");
                loaded.put(id, read(id, file));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + directory, e);
        }
        // Publish only a fully validated registry.
        clips = loaded;
    }

    public static AnimationClip get(String id) {
        AnimationClip clip = clips.get(id);
        if (clip == null) throw new IllegalArgumentException("Unknown animation: " + id);
        return clip;
    }

    public static Set<String> ids() {
        return clips.keySet();
    }

    private static AnimationClip read(String id, Path file) {
        Config config;
        try (var reader = Files.newBufferedReader(file)) {
            config = new GsonBuilder().setStrictness(Strictness.STRICT).create().fromJson(reader, Config.class);
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Cannot read " + file, e);
        }
        if (config == null) throw new IllegalArgumentException(file + ": empty animation");
        if (config.durationTicks == null || config.durationTicks <= 0) {
            throw new IllegalArgumentException(file + ": durationTicks must be positive");
        }
        if (config.parts == null || config.parts.isEmpty()) {
            throw new IllegalArgumentException(file + ": missing parts");
        }

        List<String> parts = new ArrayList<>();
        Set<String> unique = new HashSet<>();
        for (int i = 0; i < config.parts.size(); i++) {
            String part = config.parts.get(i);
            if (part == null || part.isBlank()) {
                throw new IllegalArgumentException(file + " [parts[" + i + "]]: empty part name");
            }
            if (!unique.add(part)) {
                throw new IllegalArgumentException(file + " [parts[" + i + "]]: duplicate part " + part);
            }
            parts.add(part);
        }
        if (config.frames == null) throw new IllegalArgumentException(file + ": missing frames");
        if (config.frames.size() != config.durationTicks) {
            throw new IllegalArgumentException(file + ": expected " + config.durationTicks
                    + " frames, got " + config.frames.size());
        }

        AnimationClip.Joint[][] frames = new AnimationClip.Joint[config.durationTicks][parts.size()];
        for (int frame = 0; frame < config.frames.size(); frame++) {
            List<List<Float>> rotations = config.frames.get(frame);
            String label = file + " [frames[" + frame + "]]";
            if (rotations == null) throw new IllegalArgumentException(label + ": missing frame");
            if (rotations.size() != parts.size()) {
                throw new IllegalArgumentException(label + ": expected " + parts.size()
                        + " part rotations, got " + rotations.size());
            }
            for (int part = 0; part < rotations.size(); part++) {
                List<Float> rotation = rotations.get(part);
                String jointLabel = label + " [" + parts.get(part) + "]";
                if (rotation == null || rotation.size() != 3) {
                    throw new IllegalArgumentException(jointLabel + ": expected [pitch, yaw, roll]");
                }
                frames[frame][part] = new AnimationClip.Joint(
                        component(rotation.get(0), jointLabel, "pitch"),
                        component(rotation.get(1), jointLabel, "yaw"),
                        component(rotation.get(2), jointLabel, "roll"));
            }
        }
        return new AnimationClip(id, config.durationTicks, parts, frames);
    }

    private static float component(Float value, String label, String axis) {
        if (value == null || !Float.isFinite(value)) {
            throw new IllegalArgumentException(label + ": invalid " + axis);
        }
        return value;
    }
}
