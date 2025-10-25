package com.darkbladedev.commands.functions.pdc;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.MM;
import com.darkbladedev.utils.TargetResolver;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

/**
 * Command to save PDC data to JSON files
 * Usage: /pdc save <target> <filename> [key]
 */
public class Save implements SubcommandExecutor, TabCompletable {

    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private static final String SAVE_DIRECTORY = "plugins/Debuggy/pdc_saves";

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            // Complete target
            completions.add("@p");
            completions.add("@s");
            completions.add("@looking_at");
            completions.add("player:");
            completions.add("entity:");
            completions.add("block:");
        } else if (args.length == 2) {
            // Suggest filenames
            completions.add("backup_" + System.currentTimeMillis());
            completions.add("player_data");
            completions.add("entity_data");
            completions.add("block_data");
        } else if (args.length == 3) {
            // Complete available PDC keys from target
            try {
                TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
                if (targetResult.isSuccess()) {
                    PersistentDataContainer container = targetResult.getTarget().getPersistentDataContainer();
                    if (container != null) {
                        Set<NamespacedKey> keys = container.getKeys();
                        for (NamespacedKey key : keys) {
                            completions.add(key.toString());
                        }
                    }
                }
            } catch (Exception e) {
                // Ignore errors in tab completion
            }
        }
        
        return completions;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Check permissions
        if (!sender.hasPermission("heartless.pdc.save")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>You don't have permission to use this command."));
            return;
        }

        // Check minimum arguments
        if (args.length < 2) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Usage: /pdc save <target> <filename> [key]"));
            sender.sendMessage(MM.toComponent("<gray>Examples:"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc save @s player_data <dark_gray>- Save all PDC data"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc save @looking_at item_data my_plugin:data <dark_gray>- Save a specific key"));
            return;
        }

        String targetString = args[0];
        String filename = args[1];
        String specificKey = args.length > 2 ? args[2] : null;

        // Validate filename
        if (!isValidFilename(filename)) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Invalid filename. Only letters, numbers, hyphens and underscores are allowed."));
            return;
        }

        // Resolve target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, targetString);
        if (!targetResult.isSuccess()) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Target error: " + targetResult.getErrorMessage()));
            return;
        }

        // Get container
        PersistentDataContainer container = targetResult.getTarget().getPersistentDataContainer();
        if (container == null) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>The specified target cannot store PDC data."));
            return;
        }

        try {
            // Create directory if it doesn't exist
            File saveDir = new File(SAVE_DIRECTORY);
            if (!saveDir.exists()) {
                saveDir.mkdirs();
            }

            // Prepare data to save
            Map<String, Object> dataToSave = new HashMap<>();
            int savedKeys = 0;

            if (specificKey != null) {
                // Save specific key
                NamespacedKey key = NamespacedKey.fromString(specificKey);
                if (key == null) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Invalid key: " + specificKey));
                    return;
                }

                if (!container.has(key)) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>The key '" + specificKey + "' does not exist in " + targetResult.getDescription() + "."));
                    return;
                }

                Object value = getValue(container, key);
                if (value != null) {
                    dataToSave.put(key.toString(), value);
                    savedKeys = 1;
                } else {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error getting the value of key '" + specificKey + "'."));
                    return;
                }
            } else {
                // Save all keys
                Set<NamespacedKey> keys = container.getKeys();
                
                if (keys.isEmpty()) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>" + targetResult.getDescription() + " has no PDC data to save."));
                    return;
                }

                for (NamespacedKey key : keys) {
                    Object value = getValue(container, key);
                    if (value != null) {
                        dataToSave.put(key.toString(), value);
                        savedKeys++;
                    }
                }
            }

            // Create metadata
            JsonObject saveData = new JsonObject();
            JsonObject metadata = new JsonObject();
            metadata.addProperty("saved_by", sender.getName());
            metadata.addProperty("saved_at", System.currentTimeMillis());
            metadata.addProperty("target_type", targetResult.getTarget().getClass().getSimpleName());
            metadata.addProperty("target_description", targetResult.getDescription());
            metadata.addProperty("keys_count", savedKeys);
            
            saveData.add("metadata", metadata);
            saveData.add("data", gson.toJsonTree(dataToSave));

            // Save file
            File saveFile = new File(saveDir, filename + ".json");
            
            // Check if file already exists
            if (saveFile.exists()) {
                sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>⚠ The file '" + filename + ".json' already exists."));
                sender.sendMessage(MM.toComponent("<gray>Do you want to overwrite it? Use /pdc save " + targetString + " " + filename + "_" + System.currentTimeMillis() + " to create a new one."));
                return;
            }

            try (FileWriter writer = new FileWriter(saveFile)) {
                gson.toJson(saveData, writer);
            }

            // Confirm the operation
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <green>✓ PDC data saved successfully:"));
            sender.sendMessage(MM.toComponent("<gray>Target: <white>" + targetResult.getDescription()));
            sender.sendMessage(MM.toComponent("<gray>File: <white>" + saveFile.getName()));
            sender.sendMessage(MM.toComponent("<gray>Keys saved: <white>" + savedKeys));
            sender.sendMessage(MM.toComponent("<gray>Path: <white>" + saveFile.getAbsolutePath()));
            sender.sendMessage(MM.toComponent("<gray>Use /pdc load " + filename + " <target> to restore the data."));

        } catch (IOException e) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error saving the file: " + e.getMessage()));
            Main.getInstance().getLogger().severe("Error saving PDC: " + e.getMessage());
        } catch (Exception e) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error processing PDC data: " + e.getMessage()));
            Main.getInstance().getLogger().warning("Error in PDC Save: " + e.getMessage());
        }
    }

    /**
     * Gets a value from the container
     */
    private Object getValue(PersistentDataContainer container, NamespacedKey key) {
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
        if (container.has(key, PersistentDataType.BYTE)) {
            return container.get(key, PersistentDataType.BYTE);
        }
        if (container.has(key, PersistentDataType.SHORT)) {
            return container.get(key, PersistentDataType.SHORT);
        }
        if (container.has(key, PersistentDataType.BYTE_ARRAY)) {
            byte[] array = container.get(key, PersistentDataType.BYTE_ARRAY);
            // Convert to list for JSON
            List<Integer> list = new ArrayList<>();
            for (byte b : array) {
                list.add((int) b);
            }
            return list;
        }
        if (container.has(key, PersistentDataType.INTEGER_ARRAY)) {
            int[] array = container.get(key, PersistentDataType.INTEGER_ARRAY);
            // Convert to list for JSON
            List<Integer> list = new ArrayList<>();
            for (int i : array) {
                list.add(i);
            }
            return list;
        }
        if (container.has(key, PersistentDataType.LONG_ARRAY)) {
            long[] array = container.get(key, PersistentDataType.LONG_ARRAY);
            // Convert to list for JSON
            List<Long> list = new ArrayList<>();
            for (long l : array) {
                list.add(l);
            }
            return list;
        }
        return null;
    }

    /**
     * Validates if a filename is valid
     */
    private boolean isValidFilename(String filename) {
        if (filename == null || filename.trim().isEmpty()) {
            return false;
        }
        
        // Only allow letters, numbers, hyphens and underscores
        return filename.matches("^[a-zA-Z0-9_-]+$") && filename.length() <= 50;
    }

    /**
     * Gets the list of saved files
     */
    public static List<String> getSavedFiles() {
        List<String> files = new ArrayList<>();
        File saveDir = new File(SAVE_DIRECTORY);
        
        if (saveDir.exists() && saveDir.isDirectory()) {
            File[] fileList = saveDir.listFiles((dir, name) -> name.endsWith(".json"));
            if (fileList != null) {
                for (File file : fileList) {
                    String name = file.getName();
                    files.add(name.substring(0, name.length() - 5)); // Remove .json
                }
            }
        }
        
        return files;
    }
}