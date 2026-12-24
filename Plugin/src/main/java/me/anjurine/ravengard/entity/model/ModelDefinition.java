package me.anjurine.ravengard.entity.model;

import java.util.List;

public final class ModelDefinition {
    public record Part(String name, String parent, float x, float y, float z) {}

    private final String id;
    private final double originHeight;
    private final double yawOffset;
    private final List<Part> parts;

    ModelDefinition(String id, double originHeight, double yawOffset, List<Part> parts) {
        this.id = id;
        this.originHeight = originHeight;
        this.yawOffset = yawOffset;
        this.parts = List.copyOf(parts);
    }

    public String id() {
        return id;
    }

    public double originHeight() {
        return originHeight;
    }

    public double yawOffset() {
        return yawOffset;
    }

    public List<Part> parts() {
        return parts;
    }
}
