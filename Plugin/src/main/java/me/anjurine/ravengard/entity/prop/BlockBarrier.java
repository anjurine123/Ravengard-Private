package me.anjurine.ravengard.entity.prop;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.util.BlockVector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class BlockBarrier {
    private static final BlockData BARRIER = Material.BARRIER.createBlockData();

    private final World world;
    private final List<BlockVector> cells;
    private final Map<BlockVector, BlockData> replaced = new HashMap<>();
    private boolean active;

    public BlockBarrier(World world, List<BlockVector> cells) {
        this.world = world;
        this.cells = List.copyOf(cells);
    }

    public boolean isActive() {
        return active;
    }

    public void setEnabled(boolean enabled) {
        if (enabled == active) return;
        active = enabled;
        if (!enabled) {
            restore();
            return;
        }
        for (BlockVector cell : cells) {
            Block block = world.getBlockAt(cell.getBlockX(), cell.getBlockY(), cell.getBlockZ());
            replaced.put(cell, block.getBlockData());
            block.setBlockData(BARRIER, false);
        }
    }

    public void restore() {
        active = false;
        if (replaced.isEmpty()) return;
        replaced.forEach((cell, data) ->
                world.getBlockAt(cell.getBlockX(), cell.getBlockY(), cell.getBlockZ()).setBlockData(data, false));
        replaced.clear();
    }
}
