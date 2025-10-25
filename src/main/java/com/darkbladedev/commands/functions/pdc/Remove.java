package com.darkbladedev.commands.functions.pdc;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.MM;
import com.darkbladedev.utils.TargetResolver;
import com.darkbladedev.utils.ValidationUtils;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Command to remove specific keys from a target's PersistentDataContainer.
 * Usage: /pdc remove <target> <key>
 */
public class Remove implements SubcommandExecutor, TabCompletable {

    private final JavaPlugin plugin;

    public Remove(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Check permissions
        if (!sender.hasPermission("heartless.pdc.remove")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>You don't have permission to use this command."));
            return;
        }

        // Check minimum arguments
        if (args.length < 2) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Usage: /pdc remove <target> <key>"));
            sender.sendMessage(MM.toComponent("<gray>Examples:"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc remove @s my_plugin:data <dark_gray>- Remove a specific key"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc remove @looking_at custom:level <dark_gray>- Remove data from block/entity"));
            return;
        }

        // Resolver el target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
        if (!targetResult.isSuccess()) {
            sender.sendMessage(MM.toComponent("<red>" + targetResult.getErrorMessage()));
            return;
        }

        PersistentDataContainer container = targetResult.getTarget().getPersistentDataContainer();
        if (container == null) {
            sender.sendMessage(MM.toComponent("<red>The specified target cannot store PDC data."));
            return;
        }

        // Validar y crear la clave
        String keyString = args[1];
        if (!ValidationUtils.isValidKey(keyString)) {
            sender.sendMessage(MM.toComponent("<red>Invalid key: " + keyString));
            return;
        }

        NamespacedKey key = NamespacedKey.fromString(keyString);
        if (key == null) {
            sender.sendMessage(MM.toComponent("<red>Invalid key format: " + keyString));
            return;
        }

        // Verificar si la clave existe
        if (!container.has(key)) {
            sender.sendMessage(MM.toComponent("<red>Key not found: <white>" + key));
            sender.sendMessage(MM.toComponent("<gray>Target: <white>" + targetResult.getDescription()));
            
            // Sugerir claves similares si existen
            Set<NamespacedKey> availableKeys = container.getKeys();
            if (!availableKeys.isEmpty()) {
                sender.sendMessage(MM.toComponent("<gray>Available keys:"));
                int count = 0;
                for (NamespacedKey availableKey : availableKeys) {
                    if (count >= 5) {
                        sender.sendMessage(MM.toComponent("<gray>  ... and " + (availableKeys.size() - count) + " more"));
                        break;
                    }
                    sender.sendMessage(MM.toComponent("<gray>  • <white>" + availableKey));
                    count++;
                }
            }
            return;
        }

        // Get value information before removing it (to show confirmation)
        Object oldValue = getValueFromContainer(container, key);
        String oldValueStr = oldValue != null ? oldValue.toString() : "unknown";
        String oldType = oldValue != null ? oldValue.getClass().getSimpleName() : "unknown";

        // Remove the key
        container.remove(key);

        // Confirm removal
        sender.sendMessage(MM.toComponent("<green>✓ Key removed successfully:"));
        sender.sendMessage(MM.toComponent("<gray>Target: <white>" + targetResult.getDescription()));
        sender.sendMessage(MM.toComponent("<gray>Key: <white>" + key));
        sender.sendMessage(MM.toComponent("<gray>Previous Type: <white>" + oldType));
        sender.sendMessage(MM.toComponent("<gray>Previous Value: <white>" + (oldValueStr.length() > 50 ? oldValueStr.substring(0, 47) + "..." : oldValueStr)));
    }

    /**
     * Tries to get a value from the container to show information before removing it.
     */
    private Object getValueFromContainer(PersistentDataContainer container, NamespacedKey key) {
        try {
            // Probar diferentes tipos de datos
            if (container.has(key, org.bukkit.persistence.PersistentDataType.STRING)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.STRING);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.INTEGER)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.INTEGER);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.LONG)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.LONG);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.DOUBLE)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.DOUBLE);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.FLOAT)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.FLOAT);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.BOOLEAN)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.BOOLEAN);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.BYTE)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.BYTE);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.SHORT)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.SHORT);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.BYTE_ARRAY)) {
                byte[] bytes = container.get(key, org.bukkit.persistence.PersistentDataType.BYTE_ARRAY);
                return bytes != null ? "byte[" + bytes.length + "]" : null;
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.INTEGER_ARRAY)) {
                int[] ints = container.get(key, org.bukkit.persistence.PersistentDataType.INTEGER_ARRAY);
                return ints != null ? "int[" + ints.length + "]" : null;
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.LONG_ARRAY)) {
                long[] longs = container.get(key, org.bukkit.persistence.PersistentDataType.LONG_ARRAY);
                return longs != null ? "long[" + longs.length + "]" : null;
            }
        } catch (Exception e) {
            // If there's an error getting the value, continue
        }
        
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            // Complete targets
            completions.add("player:");
            completions.add("entity:");
            completions.add("block:");
            completions.add("looking");
            
            // Add online player names
            if (sender instanceof Player) {
                plugin.getServer().getOnlinePlayers().forEach(p -> 
                    completions.add("player:" + p.getName()));
            }
        } else if (args.length == 2) {
            // Complete existing keys from target
            try {
                TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
                if (targetResult.isSuccess() && targetResult.getTarget().getPersistentDataContainer() != null) {
                    PersistentDataContainer container = targetResult.getTarget().getPersistentDataContainer();
                    container.getKeys().forEach(key -> completions.add(key.toString()));
                }
            } catch (Exception e) {
                // Ignore errors in tab completion
            }
        }
        
        return completions;
    }
}