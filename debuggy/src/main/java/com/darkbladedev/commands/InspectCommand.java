package com.darkbladedev.commands;

import java.util.List;
import java.util.Set;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import com.darkbladedev.utils.MessageUtils;

public class InspectCommand implements CommandExecutor {

    @Override
    public boolean onCommand(
        @NotNull CommandSender sender,
        @NotNull Command command,
        @NotNull String label,
        @NotNull String[] args
    ) {
        if (args.length == 0) {
            sender.sendMessage(MessageUtils.Message("&cUsage: &7/debuggy inspect <hand | block | entity | player>"));
            return true;
        }

        if (args[0].equalsIgnoreCase("inspect")) {
            if (args.length < 2) {
                sender.sendMessage(MessageUtils.Message("&cInsufficient arguments. &7(&aUsage: &6/debuggy inspect &7<&5hand &7| &5block &7| &5entity &7| &5player&7>)"));
                return true;
            }

            String option = args[1].toLowerCase();
            switch (option) {
                case "hand":
                    return handleHandInspect(sender);
                
                case "block":
                    return handleBlockInspect(sender);
                
                case "entity":
                    return handleEntityInspect(sender);

                case "player":
                    return handlePlayerInspect(sender, args);

                default:
                    sender.sendMessage(MessageUtils.Message("&cInvalid option. &7(Options: hand, block, entity, player)"));
                    return true;
            }
        }
        return false;
    }

    private boolean handleHandInspect(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MessageUtils.Message("&cOnly players can use this command."));
            return true;
        }

        Player player = (Player) sender;
        ItemStack item = player.getInventory().getItemInMainHand();
        
        if (item.getType().isAir()) {
            player.sendMessage(MessageUtils.Message("&cYou are not holding any item."));
            return true;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            player.sendMessage(MessageUtils.Message("&eThe item has no metadata."));
            return true;
        }

        PersistentDataContainer container = meta.getPersistentDataContainer();
        sendPersistentData(sender, container, "the item in your hand");
        return true;
    }

    private boolean handleBlockInspect(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MessageUtils.Message("&cOnly players can use this command."));
            return true;
        }

        Player player = (Player) sender;
        Block targetBlock = player.getTargetBlockExact(10);

        if (targetBlock == null) {
            player.sendMessage(MessageUtils.Message("&cYou are not looking at any block."));
            return true;
        }

        if (!(targetBlock.getState() instanceof TileState)) {
            player.sendMessage(MessageUtils.Message("&eThis block has no persistent data."));
            return true;
        }

        TileState tileState = (TileState) targetBlock.getState();
        PersistentDataContainer container = tileState.getPersistentDataContainer();
        sendPersistentData(sender, container, "the targeted block");
        return true;
    }

    private Entity getTargetEntityManual(Player player, int maxDistance) {
    Location eyeLocation = player.getEyeLocation();
    Vector direction = eyeLocation.getDirection().normalize();
    List<Entity> nearbyEntities = player.getNearbyEntities(maxDistance, maxDistance, maxDistance);

    for (Entity entity : nearbyEntities) {
        BoundingBox box = entity.getBoundingBox();
        RayTraceResult result = box.rayTrace(eyeLocation.toVector(), direction, maxDistance);
        
        if (result != null) {
            return entity;
        }
    }
    return null;
}

    private boolean handleEntityInspect(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MessageUtils.Message("&cOnly players can use this command."));
            return true;
        }

        Player player = (Player) sender;
        Entity targetEntity = getTargetEntityManual(player, 10);

        if (targetEntity == null) {
            player.sendMessage(MessageUtils.Message("&cYou are not looking at any entity."));
            return true;
        }

        PersistentDataContainer container = targetEntity.getPersistentDataContainer();
        sendPersistentData(sender, container, "the targeted entity");
        return true;
    }

    private void sendPersistentData(CommandSender sender, PersistentDataContainer container, String source) {
        Set<NamespacedKey> keys = container.getKeys();

        if (keys.isEmpty()) {
            sender.sendMessage(MessageUtils.Message("&eNo persistent data found in " + source + "."));
            return;
        }

        sender.sendMessage(MessageUtils.Message("&6=== &bPersistent Data &6(&d" + source + "&6) ==="));
        
        for (NamespacedKey key : keys) {
            String type = "Unknown";
            String value = "Could not read";

            // Try to determine the data type
            if (container.has(key, PersistentDataType.STRING)) {
                type = "String";
                value = container.get(key, PersistentDataType.STRING);
            } else if (container.has(key, PersistentDataType.INTEGER)) {
                type = "Integer";
                value = String.valueOf(container.get(key, PersistentDataType.INTEGER));
            } else if (container.has(key, PersistentDataType.DOUBLE)) {
                type = "Double";
                value = String.valueOf(container.get(key, PersistentDataType.DOUBLE));
            } else if (container.has(key, PersistentDataType.LONG)) {
                type = "Long";
                value = String.valueOf(container.get(key, PersistentDataType.LONG));
            } else if (container.has(key, PersistentDataType.BOOLEAN)) {
                type = "Boolean";
                value = String.valueOf(container.get(key, PersistentDataType.BOOLEAN));
            } else if (container.has(key, PersistentDataType.BYTE_ARRAY)) {
                type = "Byte Array";
                value = "[...]";
            }

            sender.sendMessage(MessageUtils.Message(
                "&7- &e" + key.getNamespace() + ":" + key.getKey() +
                " &7(&fType: " + type + "&7) &b-> &a" + value
            ));
        }
    }

    private boolean handlePlayerInspect(CommandSender sender, String[] args) {
        try {
            if (args.length < 3) {
                sender.sendMessage(MessageUtils.Message("&cInsufficient arguments. &7(&aUsage: &6/debuggy inspect player &7<&5player name&7>)"));
                return false;
            } 
            String targetPlayerName = args[2];
            Player targetPlayer = Bukkit.getPlayer(targetPlayerName);
            if (targetPlayer == null) {
                sender.sendMessage(MessageUtils.Message("&cPlayer not found."));
                return false;
            }
            PersistentDataContainer container = targetPlayer.getPersistentDataContainer();
            sendPersistentData(sender, container, "player " + targetPlayerName);
            return true;
        } catch (Exception e) {
            sender.sendMessage(MessageUtils.Message("&cError inspecting player."));
            e.printStackTrace();
            return false; 
        }
    }
}