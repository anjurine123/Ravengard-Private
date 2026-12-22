package me.anjurine.ravengard.entity.prop.door;

import org.bukkit.Location;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class DoorRooms {
    record Room(String world, int minX, int minZ, int maxX, int maxZ) {
        Room {
            if (world == null || world.isBlank() || minX > maxX || minZ > maxZ) {
                throw new IllegalArgumentException("Invalid room bounds in " + world);
            }
        }

        boolean contains(String name, int x, int z) {
            return world.equals(name) && minX <= x && x <= maxX && minZ <= z && z <= maxZ;
        }
    }

    record Placement(DoorModel model, String world, int x, int y, int z, float yaw) {}

    private final List<Room> rooms;
    private final Map<Room, Set<Placement>> nearby = new HashMap<>();
    private final Set<Placement> doors;

    DoorRooms(List<Room> rooms, List<Placement> placements) {
        this.rooms = List.copyOf(rooms);
        doors = new LinkedHashSet<>(placements);
        Map<Room, Set<Placement>> entrances = new HashMap<>();
        Map<Room, Set<Room>> neighbors = new HashMap<>();
        for (Room room : rooms) {
            entrances.put(room, new LinkedHashSet<>());
            neighbors.put(room, new HashSet<>());
        }

        // Sample one block on either side of the closed door, along its normal.
        for (Placement door : doors) {
            int dx = Math.floorMod(Math.round(door.yaw / 90f), 2);
            int dz = 1 - dx;
            Room a = roomAt(door.world, door.x - dx, door.z - dz);
            Room b = roomAt(door.world, door.x + dx, door.z + dz);
            if (a == null || b == null || a == b) {
                throw new IllegalArgumentException("Door must connect two rooms: " + door);
            }
            entrances.get(a).add(door);
            entrances.get(b).add(door);
            neighbors.get(a).add(b);
            neighbors.get(b).add(a);
        }

        final int unloadDistance = 2;
        for (Room room : rooms) {
            Set<Room> visible = new HashSet<>(Set.of(room));
            for (int distance = 1; distance < unloadDistance; distance++) {
                for (Room current : List.copyOf(visible)) visible.addAll(neighbors.get(current));
            }
            Set<Placement> active = new LinkedHashSet<>();
            for (Room current : visible) active.addAll(entrances.get(current));
            nearby.put(room, active);
        }
    }

    Set<Placement> doors() {
        return doors;
    }

    Set<Placement> nearby(Location location) {
        Room room = roomAt(location.getWorld().getName(), location.getBlockX(), location.getBlockZ());
        return nearby.getOrDefault(room, Set.of());
    }

    private Room roomAt(String world, int x, int z) {
        for (Room room : rooms) {
            if (room.contains(world, x, z)) return room;
        }
        return null;
    }
}
