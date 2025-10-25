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
import java.util.Arrays;
import java.util.List;

/**
 * Command to set values in the PersistentDataContainer of a target.
 * Usage: /pdc set <target> <key> <type> <value>
 */
public class Set implements SubcommandExecutor, TabCompletable {

    private final JavaPlugin plugin;

    public Set(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Check permissions
        if (!sender.hasPermission("heartless.pdc.set")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>You don't have permission to use this command."));
            return;
        }

        // Check minimum arguments
        if (args.length < 3) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Usage: /pdc set <target> <key> <value> [type]"));
            sender.sendMessage(MM.toComponent("<gray>Examples:"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc set @s my_plugin:level 5 <dark_gray>- Set an integer value"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc set @looking_at custom:name \"My Item\" string <dark_gray>- Set text"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc set @p health 20.5 double <dark_gray>- Set decimal value"));
            return;
        }

        // Resolve target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
        if (!targetResult.isSuccess()) {
            sender.sendMessage("<red>" + targetResult.getErrorMessage());
            return;
        }

        PersistentDataContainer container = targetResult.getTarget().getPersistentDataContainer();
        if (container == null) {
            sender.sendMessage("<red>The specified target cannot store PDC data.");
            return;
        }

        // Validate and create key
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

        // Get type and value
        String type = args[2].toLowerCase();
        String valueString = String.join(" ", Arrays.copyOfRange(args, 3, args.length));

        // Parse and set the value
        if (setValueInContainer(container, key, type, valueString)) {
            sender.sendMessage("<green>✓ Value set successfully:");
            sender.sendMessage("<gray>Target: <white>" + targetResult.getDescription());
            sender.sendMessage("<gray>Key: <white>" + key);
            sender.sendMessage("<gray>Type: <white>" + type);
            sender.sendMessage("<gray>Value: <white>" + valueString);
        } else {
            sender.sendMessage("<red>Error setting value. Check the type and format of the value.");
            sender.sendMessage("<gray>Supported types: string, int, long, double, float, boolean, byte, short");
        }
    }

    /**
     * Sets a value in the container with the specified type.
     */
    private boolean setValueInContainer(PersistentDataContainer container, NamespacedKey key, String type, String valueString) {
        try {
            switch (type) {
                case "string":
                    container.set(key, PersistentDataType.STRING, valueString);
                    return true;
                    
                case "int":
                case "integer":
                    int intValue = Integer.parseInt(valueString);
                    container.set(key, PersistentDataType.INTEGER, intValue);
                    return true;
                    
                case "long":
                    long longValue = Long.parseLong(valueString);
                    container.set(key, PersistentDataType.LONG, longValue);
                    return true;
                    
                case "double":
                    double doubleValue = Double.parseDouble(valueString);
                    container.set(key, PersistentDataType.DOUBLE, doubleValue);
                    return true;
                    
                case "float":
                    float floatValue = Float.parseFloat(valueString);
                    container.set(key, PersistentDataType.FLOAT, floatValue);
                    return true;
                    
                case "boolean":
                case "bool":
                    boolean boolValue = Boolean.parseBoolean(valueString);
                    container.set(key, PersistentDataType.BOOLEAN, boolValue);
                    return true;
                    
                case "byte":
                    byte byteValue = Byte.parseByte(valueString);
                    container.set(key, PersistentDataType.BYTE, byteValue);
                    return true;
                    
                case "short":
                    short shortValue = Short.parseShort(valueString);
                    container.set(key, PersistentDataType.SHORT, shortValue);
                    return true;
                    
                case "byte_array":
                case "bytearray":
                    // Format: "1,2,3,4" or "1 2 3 4"
                    String[] byteStrings = valueString.replace(",", " ").split("\\s+");
                    byte[] byteArray = new byte[byteStrings.length];
                    for (int i = 0; i < byteStrings.length; i++) {
                        byteArray[i] = Byte.parseByte(byteStrings[i]);
                    }
                    container.set(key, PersistentDataType.BYTE_ARRAY, byteArray);
                    return true;
                    
                case "int_array":
                case "intarray":
                    // Format: "1,2,3,4" or "1 2 3 4"
                    String[] intStrings = valueString.replace(",", " ").split("\\s+");
                    int[] intArray = new int[intStrings.length];
                    for (int i = 0; i < intStrings.length; i++) {
                        intArray[i] = Integer.parseInt(intStrings[i]);
                    }
                    container.set(key, PersistentDataType.INTEGER_ARRAY, intArray);
                    return true;
                    
                case "long_array":
                case "longarray":
                    // Format: "1,2,3,4" or "1 2 3 4"
                    String[] longStrings = valueString.replace(",", " ").split("\\s+");
                    long[] longArray = new long[longStrings.length];
                    for (int i = 0; i < longStrings.length; i++) {
                        longArray[i] = Long.parseLong(longStrings[i]);
                    }
                    container.set(key, PersistentDataType.LONG_ARRAY, longArray);
                    return true;
                    
                default:
                    return false;
            }
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            return false;
        }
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
            
            // Suggest common new keys
            completions.add("custom_data");
            completions.add("player_stats");
            completions.add("metadata");
        } else if (args.length == 3) {
            // Complete data types
            completions.addAll(Arrays.asList(
                "string", "int", "long", "double", "float", 
                "boolean", "byte", "short", "byte_array", 
                "int_array", "long_array"
            ));
        } else if (args.length == 4) {
            // Suggest values based on type
            String type = args[2].toLowerCase();
            switch (type) {
                case "boolean":
                case "bool":
                    completions.addAll(Arrays.asList("true", "false"));
                    break;
                case "string":
                    completions.addAll(Arrays.asList("\"text_here\"", "value"));
                    break;
                case "int":
                case "integer":
                    completions.addAll(Arrays.asList("0", "1", "10", "100"));
                    break;
                case "double":
                case "float":
                    completions.addAll(Arrays.asList("0.0", "1.0", "3.14"));
                    break;
                case "byte_array":
                case "int_array":
                case "long_array":
                    completions.add("1,2,3,4");
                    break;
            }
        }
        
        return completions;
    }
}