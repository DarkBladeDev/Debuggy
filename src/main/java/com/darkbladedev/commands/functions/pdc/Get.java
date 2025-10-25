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
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Command to get values from the PersistentDataContainer of a target.
 * Usage: /pdc get <target> [key]
 */
public class Get implements SubcommandExecutor, TabCompletable {

    private final JavaPlugin plugin;

    public Get(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Check permissions
        if (!sender.hasPermission("heartless.pdc.get")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>You don't have permission to use this command."));
            return;
        }

        // Check minimum arguments
        if (args.length < 2) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Usage: /pdc get <target> <key>"));
            sender.sendMessage(MM.toComponent("<gray>Examples:"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc get @s my_plugin:data <dark_gray>- Gets the value of a key"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc get @looking_at custom:level <dark_gray>- Gets data from block/entity"));
            return;
        }

        // Resolve the target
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

        // If a key is specified, show only that value
        if (args.length >= 2) {
            String keyString = args[1];
            if (!ValidationUtils.isValidKey(keyString)) {
                sender.sendMessage("<red>Invalid key. Use only letters, numbers, hyphens and dots.");
                return;
            }

            NamespacedKey key = NamespacedKey.fromString(keyString, plugin);
            if (key == null) {
                sender.sendMessage("<red>Invalid key format. Use 'namespace:key' or just 'key'.");
                return;
            }

            displaySingleValue(sender, container, key, targetResult.getDescription());
        } else {
            // Show all keys and values
            displayAllValues(sender, container, targetResult.getDescription());
        }
    }

    /**
     * Displays a specific value from the PDC.
     */
    private void displaySingleValue(CommandSender sender, PersistentDataContainer container, NamespacedKey key, String targetDesc) {
        if (!container.has(key)) {
            sender.sendMessage("<red>The key '" + key + "' does not exist in " + targetDesc + ".");
            return;
        }

        // Try to get the value with different types
        Object value = getValueFromContainer(container, key);
        if (value != null) {
            sender.sendMessage("<green>=== PDC Value ====");
            sender.sendMessage("<gray>Target: <white>" + targetDesc);
            sender.sendMessage("<gray>Key: <white>" + key);
            sender.sendMessage("<gray>Type: <white>" + value.getClass().getSimpleName());
            sender.sendMessage("<gray>Value: <white>" + value);
        } else {
            sender.sendMessage("<red>Could not get the value for the key '" + key + "'.");
        }
    }

    /**
     * Displays all values from the PDC.
     */
    private void displayAllValues(CommandSender sender, PersistentDataContainer container, String targetDesc) {
        Set<NamespacedKey> keys = container.getKeys();
        
        if (keys.isEmpty()) {
            sender.sendMessage("<gray>" + targetDesc + " has no PDC data stored.");
            return;
        }

        sender.sendMessage("<green>=== PDC Data ====");
        sender.sendMessage("<gray>Target: <white>" + targetDesc);
        sender.sendMessage("<gray>Total keys: <white>" + keys.size());
        sender.sendMessage("");

        for (NamespacedKey key : keys) {
            Object value = getValueFromContainer(container, key);
            if (value != null) {
                String type = value.getClass().getSimpleName();
                String displayValue = value.toString();
                
                // Truncate very long values
                if (displayValue.length() > 50) {
                    displayValue = displayValue.substring(0, 47) + "...";
                }
                
                sender.sendMessage("<gray>• <white>" + key + " <gray>(" + type + "): <white>" + displayValue);
            }
        }
    }

    /**
     * Tries to get a value from the container by testing different data types.
     */
    private Object getValueFromContainer(PersistentDataContainer container, NamespacedKey key) {
        // Try different data types in order of probability
        try {
            if (container.has(key, PersistentDataType.STRING)) {
                return container.get(key, PersistentDataType.STRING);
            }
            if (container.has(key, PersistentDataType.INTEGER)) {
                return container.get(key, PersistentDataType.INTEGER);
            }
            if (container.has(key, PersistentDataType.LONG)) {
                return container.get(key, PersistentDataType.LONG);
            }
            if (container.has(key, PersistentDataType.DOUBLE)) {
                return container.get(key, PersistentDataType.DOUBLE);
            }
            if (container.has(key, PersistentDataType.FLOAT)) {
                return container.get(key, PersistentDataType.FLOAT);
            }
            if (container.has(key, PersistentDataType.BOOLEAN)) {
                return container.get(key, PersistentDataType.BOOLEAN);
            }
            if (container.has(key, PersistentDataType.BYTE)) {
                return container.get(key, PersistentDataType.BYTE);
            }
            if (container.has(key, PersistentDataType.SHORT)) {
                return container.get(key, PersistentDataType.SHORT);
            }
            if (container.has(key, PersistentDataType.BYTE_ARRAY)) {
                byte[] bytes = container.get(key, PersistentDataType.BYTE_ARRAY);
                return bytes != null ? "byte[" + bytes.length + "]" : null;
            }
            if (container.has(key, PersistentDataType.INTEGER_ARRAY)) {
                int[] ints = container.get(key, PersistentDataType.INTEGER_ARRAY);
                return ints != null ? "int[" + ints.length + "]" : null;
            }
            if (container.has(key, PersistentDataType.LONG_ARRAY)) {
                long[] longs = container.get(key, PersistentDataType.LONG_ARRAY);
                return longs != null ? "long[" + longs.length + "]" : null;
            }
        } catch (Exception e) {
            // If there's an error getting the value, continue with the next type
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
            // Complete existing keys if possible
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