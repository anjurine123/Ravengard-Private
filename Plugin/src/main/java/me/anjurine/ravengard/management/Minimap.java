package me.anjurine.ravengard.management;

import org.bukkit.entity.Player;

import java.nio.file.Path;

public final class Minimap {
    public record Snapshot(String map, int positionTint, int markerTint) {}

    private Minimap() {}

    public static Snapshot capture(Player player) {
        // Shader text colors pack map data: 12-bit encoded X/Z for segments,
        // 9-bit X/Z plus 6-bit rotation for icons.
        final int mapHalf = 512;
        final double positionScale = 4;
        int x = coordinate(player.getX(), mapHalf, positionScale);
        int z = coordinate(player.getZ(), mapHalf, positionScale);

        final int rotations = 64;
        int rotation = Math.floorMod(Math.round(player.getYaw() * rotations / 360f), rotations);
        final int markerCenter = 256;
        int markerTint = (markerCenter << 15) | (markerCenter << 6) | rotation;

        String map = mapName(player.getWorld().getWorldPath(), player.getWorld().getName());
        return new Snapshot(map, (x << 12) | z, markerTint);
    }

    private static int coordinate(double coordinate, int mapHalf, double scale) {
        int encoded = (int) Math.round((coordinate + mapHalf) * scale);
        return Math.clamp(encoded, 0, 0xFFF);
    }

    private static String mapName(Path worldPath, String worldName) {
        // New Paper layouts put the overworld at <map>/dimensions/minecraft/overworld.
        for (Path part = worldPath; part != null; part = part.getParent()) {
            Path name = part.getFileName();
            if (name == null || !name.toString().equals("dimensions")) {
                continue;
            }
            Path mapPath = part.getParent();
            if (mapPath != null && mapPath.getFileName() != null) {
                return mapPath.getFileName().toString();
            }
        }

        String normalized = worldName.replace('\\', '/');
        int slash = normalized.lastIndexOf('/');
        return slash < 0 ? normalized : normalized.substring(slash + 1);
    }
}
