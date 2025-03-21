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
            sender.sendMessage(MessageUtils.Message("&cUsa: /debuggy inspect <hand|block|entity>"));
            return true;
        }

        if (args[0].equalsIgnoreCase("inspect")) {
            if (args.length < 2) {
                sender.sendMessage(MessageUtils.Message("&cArgumentos insuficientes. &7(&aUso: &6/debuggy inspect &7<&5hand &7| &5block &7| &5entity&7>)"));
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
                    sender.sendMessage(MessageUtils.Message("&cOpción no válida. &7(Opciones: hand, block, entity)"));
                    return true;
            }
        }
        return false;
    }

    private boolean handleHandInspect(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MessageUtils.Message("&cSolo jugadores pueden usar este comando."));
            return true;
        }

        Player player = (Player) sender;
        ItemStack item = player.getInventory().getItemInMainHand();
        
        if (item.getType().isAir()) {
            player.sendMessage(MessageUtils.Message("&cNo estás sosteniendo ningún ítem."));
            return true;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            player.sendMessage(MessageUtils.Message("&eEl ítem no tiene metadatos."));
            return true;
        }

        PersistentDataContainer container = meta.getPersistentDataContainer();
        sendPersistentData(sender, container, "el ítem en tu mano");
        return true;
    }

    private boolean handleBlockInspect(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MessageUtils.Message("&cSolo jugadores pueden usar este comando."));
            return true;
        }

        Player player = (Player) sender;
        Block targetBlock = player.getTargetBlockExact(10);

        if (targetBlock == null) {
            player.sendMessage(MessageUtils.Message("&cNo estás mirando ningún bloque."));
            return true;
        }

        if (!(targetBlock.getState() instanceof TileState)) {
            player.sendMessage(MessageUtils.Message("&eEste bloque no tiene datos persistentes."));
            return true;
        }

        TileState tileState = (TileState) targetBlock.getState();
        PersistentDataContainer container = tileState.getPersistentDataContainer();
        sendPersistentData(sender, container, "el bloque mirado");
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
            sender.sendMessage(MessageUtils.Message("&cSolo jugadores pueden usar este comando."));
            return true;
        }

        Player player = (Player) sender;
        Entity targetEntity = getTargetEntityManual(player, 10);

        if (targetEntity == null) {
            player.sendMessage(MessageUtils.Message("&cNo estás mirando ninguna entidad."));
            return true;
        }

        PersistentDataContainer container = targetEntity.getPersistentDataContainer();
        sendPersistentData(sender, container, "la entidad mirada");
        return true;
    }

    private void sendPersistentData(CommandSender sender, PersistentDataContainer container, String source) {
        Set<NamespacedKey> keys = container.getKeys();

        if (keys.isEmpty()) {
            sender.sendMessage(MessageUtils.Message("&eNo se encontraron datos persistentes en " + source + "."));
            return;
        }

        sender.sendMessage(MessageUtils.Message("&6=== &bDatos Persistentes &6(&d" + source + "&6) ==="));
        
        for (NamespacedKey key : keys) {
            String type = "Desconocido";
            String value = "No se pudo leer";

            // Intentar determinar el tipo de dato
            if (container.has(key, PersistentDataType.STRING)) {
                type = "String";
                value = container.get(key, PersistentDataType.STRING);
            } else if (container.has(key, PersistentDataType.INTEGER)) {
                type = "Entero";
                value = String.valueOf(container.get(key, PersistentDataType.INTEGER));
            } else if (container.has(key, PersistentDataType.DOUBLE)) {
                type = "Decimal";
                value = String.valueOf(container.get(key, PersistentDataType.DOUBLE));
            } else if (container.has(key, PersistentDataType.LONG)) {
                type = "Long";
                value = String.valueOf(container.get(key, PersistentDataType.LONG));
            } else if (container.has(key, PersistentDataType.BYTE_ARRAY)) {
                type = "Byte Array";
                value = "[...]";
            }

            sender.sendMessage(MessageUtils.Message(
                "&7- &e" + key.getNamespace() + ":" + key.getKey() +
                " &7(&fTipo: " + type + "&7) &b-> &a" + value
            ));
        }
    }

    private boolean handlePlayerInspect(CommandSender sender, String[] args) {
        try {
            if (args.length < 3) {
                sender.sendMessage(MessageUtils.Message("&cArgumentos insuficientes. &7(&aUso: &6/debuggy inspect player &7<&5nombre del jugador&7>)"));
                return false;
            } 
            String targetPlayerName = args[2];
            Player targetPlayer = Bukkit.getPlayer(targetPlayerName);
            PersistentDataContainer container = targetPlayer.getPersistentDataContainer();
            sendPersistentData(sender, container, "el jugador");
            return true;
        } catch (Exception e) {
            sender.sendMessage(MessageUtils.Message("&cError al inspeccionar el jugador."));
            e.printStackTrace();
            return false; 
        }
    }
}