package com.darkbladedev.commands.functions.pdc;

import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataHolder;
import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.FileManager;
import com.darkbladedev.utils.MM;
import com.darkbladedev.utils.PDCUtils;
import com.darkbladedev.utils.TargetResolver;
import com.darkbladedev.utils.TargetResolver.TargetResult;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Comando para cargar datos PDC desde archivos JSON
 * Usage: /pdc load <filename> <target> [key] [--overwrite]
 */
public class Load implements SubcommandExecutor, TabCompletable {

    @SuppressWarnings("unused")
    private static final Gson gson = new Gson();
    private static final String SAVE_DIRECTORY = "plugins/Debuggy/pdc_saves";

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            // Completar archivos guardados
            completions.addAll(Save.getSavedFiles());
        } else if (args.length == 2) {
            // Completar target
            completions.add("@p");
            completions.add("@s");
            completions.add("@looking_at");
            completions.add("player:");
            completions.add("entity:");
            completions.add("block:");
        } else if (args.length == 3) {
            // Complete available keys in the file
            try {
                String filename = args[0];
                File saveFile = new File(SAVE_DIRECTORY, filename + ".json");
                if (saveFile.exists()) {
                    try (FileReader reader = new FileReader(saveFile)) {
                        JsonObject saveData = JsonParser.parseReader(reader).getAsJsonObject();
                        if (saveData.has("data")) {
                            JsonObject data = saveData.getAsJsonObject("data");
                            for (String key : data.keySet()) {
                                completions.add(key);
                            }
                        }
                    }
                }
            } catch (Exception e) {
                // Ignore errors in tab completion
            }
        } else if (args.length == 4) {
            // Completar flags
            completions.add("--overwrite");
        }
        
        return completions;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Check permissions
        if (!sender.hasPermission("heartless.pdc.load")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>You don't have permission to use this command."));
            return;
        }

        // Check minimum arguments
        if (args.length < 2) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Usage: /pdc load <filename> <target> [key]"));
            sender.sendMessage(MM.toComponent("<gray>Examples:"));
        sender.sendMessage(MM.toComponent("<gray>  /pdc load player_data @s <dark_gray>- Load all saved data"));
        sender.sendMessage(MM.toComponent("<gray>  /pdc load item_data @looking_at my_plugin:data <dark_gray>- Load a specific key"));
            return;
        }

        String filename = args[0];
        String targetString = args[1];
        String specificKey = null;
        boolean overwrite = false;

        // Process additional arguments
        for (int i = 2; i < args.length; i++) {
            if (args[i].equals("--overwrite")) {
                overwrite = true;
            } else if (specificKey == null) {
                specificKey = args[i];
            }
        }

        // Check if file exists
        Map<NamespacedKey, Object> savedData = FileManager.loadData(filename);
        if (savedData == null) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>The file '" + filename + ".json' does not exist or could not be loaded."));
            return;
        }

        if (savedData.isEmpty()) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>The file '" + filename + ".json' is empty."));
            return;
        }

        // Resolve target
        TargetResult targetResult = TargetResolver.resolveTarget(sender, targetString);
        if (!targetResult.isSuccess()) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Target error: " + targetResult.getErrorMessage()));
            return;
        }

        // Check that target can store PDC
        PersistentDataHolder targetHolder = targetResult.getTarget();
        if (targetHolder == null) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>The target cannot store PDC data."));
            return;
        }

        PersistentDataContainer container = targetHolder.getPersistentDataContainer();

        try {
            int loadedKeys = 0;
            int skippedKeys = 0;

            if (specificKey != null) {
                // Load specific key
                NamespacedKey key = NamespacedKey.fromString(specificKey);
                if (key == null) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Invalid key: " + specificKey));
                    return;
                }

                if (!savedData.containsKey(key)) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>The key '" + specificKey + "' does not exist in the file."));
                    sender.sendMessage(MM.toComponent("<gray>Available keys:"));
                    for (NamespacedKey availableKey : savedData.keySet()) {
                        sender.sendMessage(MM.toComponent("<gray>  - " + availableKey.toString()));
                    }
                    return;
                }

                // Check if it already exists and overwrite is not allowed
                if (container.has(key) && !overwrite) {
                    sender.sendMessage(MM.toComponent("<red>⚠ The key '" + specificKey + "' already exists in " + targetResult.getDescription() + "."));
                    sender.sendMessage(MM.toComponent("<gray>Use --overwrite to overwrite or specify another key."));
                    return;
                }

                Object value = savedData.get(key);
                if (PDCUtils.setValue(container, key, value)) {
                    loadedKeys = 1;
                } else {
                    sender.sendMessage(MM.toComponent("<red>Error loading the key '" + specificKey + "'."));
                    return;
                }
            } else {
                // Load all keys
                for (Map.Entry<NamespacedKey, Object> entry : savedData.entrySet()) {
                    NamespacedKey key = entry.getKey();
                    Object value = entry.getValue();
                    
                    // Check if already exists and overwrite is not allowed
                    if (container.has(key) && !overwrite) {
                        sender.sendMessage(MM.toComponent("<gray>⚠ Skipping existing key: " + key.toString() + " (use --overwrite to overwrite)"));
                        skippedKeys++;
                        continue;
                    }

                    if (PDCUtils.setValue(container, key, value)) {
                        loadedKeys++;
                    } else {
                        sender.sendMessage(MM.toComponent("<gray>⚠ Error loading key: " + key.toString()));
                        skippedKeys++;
                    }
                }
            }

            // Show results
            sender.sendMessage(MM.toComponent("<green>✓ PDC data loaded successfully:"));
            sender.sendMessage(MM.toComponent("<gray>File: <white>" + filename + ".json"));
            sender.sendMessage(MM.toComponent("<gray>Target: <white>" + targetResult.getDescription()));
            sender.sendMessage(MM.toComponent("<gray>Keys loaded: <white>" + loadedKeys));
            if (skippedKeys > 0) {
                sender.sendMessage(MM.toComponent("<gray>Keys skipped: <white>" + skippedKeys));
            }

        } catch (Exception e) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error loading PDC data: " + e.getMessage()));
            Main.getInstance().getLogger().warning("Error in PDC Load: " + e.getMessage());
        }
    }
}