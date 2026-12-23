package me.anjurine.ravengard.command;

import me.anjurine.ravengard.entity.EntityManager;
import me.anjurine.ravengard.entity.RavengardEntity;
import me.anjurine.ravengard.entity.animation.AnimationRegistry;
import me.anjurine.ravengard.entity.model.ModelRegistry;
import me.anjurine.ravengard.management.item.Trinkets;
import me.anjurine.ravengard.entity.prop.door.Door;
import me.anjurine.ravengard.entity.prop.door.DoorConfig;
import me.anjurine.ravengard.entity.prop.door.DoorModel;
import me.anjurine.ravengard.entity.prop.dummy.Dummy;
import me.anjurine.ravengard.entity.npc.CommanderNpc;
import me.anjurine.ravengard.entity.monster.ZombieKnight;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class RavengardCommand implements TabExecutor {
    private final EntityManager entities;
    private final DoorConfig doors;
    private final Trinkets trinkets;
    private final Path animations;
    private final Path models;

    public RavengardCommand(EntityManager entities, DoorConfig doors, Trinkets trinkets, Path animations, Path models) {
        this.entities = entities;
        this.doors = doors;
        this.trinkets = trinkets;
        this.animations = animations;
        this.models = models;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(Component.text("/" + label + " door <model> [yaw] | dummy [yaw] | commander [yaw] | zombie [yaw] | clear | list | reload", NamedTextColor.YELLOW));
            return true;
        }
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "door" -> placeDoor(sender, args);
            case "dummy" -> placeDummy(sender, args);
            case "commander" -> placeCommander(sender, args);
            case "zombie" -> placeZombie(sender, args);
            case "clear" -> clear(sender);
            case "list" -> list(sender);
            case "reload" -> reload(sender);
            default -> {
                sender.sendMessage(Component.text("Unknown subcommand: " + args[0], NamedTextColor.RED));
                yield true;
            }
        };
    }

    private boolean placeDoor(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can place doors.", NamedTextColor.RED));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /ravengard door <model> [yaw]", NamedTextColor.YELLOW));
            return true;
        }
        DoorModel model;
        try {
            model = DoorModel.byId(args[1]);
        } catch (IllegalArgumentException e) {
            sender.sendMessage(Component.text(e.getMessage(), NamedTextColor.RED));
            return true;
        }
        float yaw = player.getYaw();
        if (args.length >= 3) {
            try {
                yaw = Float.parseFloat(args[2]);
            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("Invalid yaw: " + args[2], NamedTextColor.RED));
                return true;
            }
        }

        Door door = Door.place(entities, model, placementBlock(player).getLocation(), yaw);
        Location anchor = door.anchor();
        sender.sendMessage(Component.text("Placed door " + model.id() + " at "
                + anchor.getBlockX() + ", " + anchor.getBlockY() + ", " + anchor.getBlockZ(), NamedTextColor.GREEN));
        return true;
    }

    private boolean placeDummy(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can place a dummy.", NamedTextColor.RED));
            return true;
        }
        if (args.length > 2) {
            sender.sendMessage(Component.text("/ravengard dummy [yaw]", NamedTextColor.YELLOW));
            return true;
        }
        float yaw = player.getYaw() + 180f;
        if (args.length == 2) {
            try {
                yaw = Float.parseFloat(args[1]);
                if (!Float.isFinite(yaw)) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("Invalid yaw: " + args[1], NamedTextColor.RED));
                return true;
            }
        }
        Location feet = placementBlock(player).getLocation().add(0.5, 0, 0.5);
        feet.setYaw(Location.normalizeYaw(yaw));
        entities.register(new Dummy(entities, feet));
        sender.sendMessage(Component.text("Placed dummy at " + feet.getX() + ", " + feet.getY() + ", " + feet.getZ()
                + " (yaw " + feet.getYaw() + ")", NamedTextColor.GREEN));
        return true;
    }

    private boolean placeCommander(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can place a commander.", NamedTextColor.RED));
            return true;
        }
        if (args.length > 2) {
            sender.sendMessage(Component.text("/ravengard commander [yaw]", NamedTextColor.YELLOW));
            return true;
        }
        float yaw = player.getYaw() + 180f;
        if (args.length == 2) {
            try {
                yaw = Float.parseFloat(args[1]);
                if (!Float.isFinite(yaw)) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("Invalid yaw: " + args[1], NamedTextColor.RED));
                return true;
            }
        }
        Location feet = placementBlock(player).getLocation().add(0.5, 0, 0.5);
        feet.setYaw(Location.normalizeYaw(yaw));
        entities.register(new CommanderNpc(entities, feet));
        sender.sendMessage(Component.text("Placed commander (Hector) at " + feet.getX() + ", " + feet.getY() + ", " + feet.getZ()
                + " (yaw " + feet.getYaw() + ")", NamedTextColor.GREEN));
        return true;
    }

    private boolean placeZombie(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can place a zombie.", NamedTextColor.RED));
            return true;
        }
        if (args.length > 2) {
            sender.sendMessage(Component.text("/ravengard zombie [yaw]", NamedTextColor.YELLOW));
            return true;
        }
        float yaw = player.getYaw() + 180f;
        if (args.length == 2) {
            try {
                yaw = Float.parseFloat(args[1]);
                if (!Float.isFinite(yaw)) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("Invalid yaw: " + args[1], NamedTextColor.RED));
                return true;
            }
        }
        Location feet = placementBlock(player).getLocation().add(0.5, 0, 0.5);
        feet.setYaw(Location.normalizeYaw(yaw));
        entities.register(new ZombieKnight(entities, feet));
        sender.sendMessage(Component.text("Placed zombie knight at " + feet.getX() + ", " + feet.getY() + ", " + feet.getZ()
                + " (yaw " + feet.getYaw() + ")", NamedTextColor.GREEN));
        return true;
    }

    private static Block placementBlock(Player player) {
        final int range = 8;
        Block target = player.getTargetBlockExact(range);
        if (target == null) return player.getLocation().getBlock();
        BlockFace face = player.getTargetBlockFace(range);
        return face == null ? target : target.getRelative(face);
    }

    private boolean clear(CommandSender sender) {
        int count = entities.entities().size();
        doors.clear();
        trinkets.clear();
        entities.clear();
        sender.sendMessage(Component.text("Removed " + count + " entities.", NamedTextColor.GREEN));
        return true;
    }

    private boolean list(CommandSender sender) {
        List<RavengardEntity> all = entities.entities();
        sender.sendMessage(Component.text("Managed entities: " + all.size(), NamedTextColor.YELLOW));
        for (RavengardEntity entity : all) {
            Location anchor = entity.anchor();
            sender.sendMessage(Component.text(entity.getClass().getSimpleName() + " @ "
                    + anchor.getBlockX() + ", " + anchor.getBlockY() + ", " + anchor.getBlockZ(), NamedTextColor.GRAY));
        }
        return true;
    }

    private boolean reload(CommandSender sender) {
        try {
            int count = doors.load();
            ModelRegistry.load(models);
            AnimationRegistry.load(animations);
            trinkets.load();
            sender.sendMessage(Component.text("Reloaded " + count + " doors, models, animations and trinkets.", NamedTextColor.GREEN));
        } catch (RuntimeException e) {
            sender.sendMessage(Component.text("Cannot reload props: " + e.getMessage(), NamedTextColor.RED));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filter(List.of("door", "dummy", "commander", "zombie", "clear", "list", "reload"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("door")) {
            return filter(Arrays.stream(DoorModel.values()).map(DoorModel::id).toList(), args[1]);
        }
        return List.of();
    }

    private static List<String> filter(List<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.startsWith(lower)).toList();
    }
}
