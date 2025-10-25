package com.darkbladedev.commands.functions.pdc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataHolder;
import org.bukkit.persistence.PersistentDataType;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.ClipboardManager;
import com.darkbladedev.utils.MM;
import com.darkbladedev.utils.TargetResolver;
import com.darkbladedev.utils.TargetResolver.TargetResult;

/**
 * Command to paste PDC data from clipboard to a target
 * Usage: /pdc paste <target> [key] [--overwrite]
 */
public class Paste implements SubcommandExecutor, TabCompletable {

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
            // Complete available keys in clipboard
            Map<NamespacedKey, Object> cachedData = Copy.getCachedData(sender.getName());
            if (cachedData != null && !cachedData.isEmpty()) {
                for (NamespacedKey key : cachedData.keySet()) {
                    completions.add(key.toString());
                }
            }
            completions.add("--overwrite");
        } else if (args.length == 3) {
            completions.add("--overwrite");
        }
        
        return completions;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Check permissions
        if (!sender.hasPermission("heartless.pdc.paste")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>You don't have permission to use this command."));
            return;
        }

        // Check minimum arguments
        if (args.length < 1) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Usage: /pdc paste <target> [key]"));
            sender.sendMessage(MM.toComponent("<gray>Examples:"));
        sender.sendMessage(MM.toComponent("<gray>  /pdc paste @s <dark_gray>- Paste all clipboard data to you"));
        sender.sendMessage(MM.toComponent("<gray>  /pdc paste @looking_at my_plugin:data <dark_gray>- Paste a specific key"));
            return;
        }

        String targetString = args[0];
        String specificKey = null;
        boolean overwrite = false;

        // Process additional arguments
        for (int i = 1; i < args.length; i++) {
            if (args[i].equals("--overwrite")) {
                overwrite = true;
            } else if (specificKey == null) {
                specificKey = args[i];
            }
        }

        // Check if there's data in clipboard
        if (!ClipboardManager.hasData(sender)) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>You have no data in your clipboard. Use /pdc copy first."));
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

        try {
            Map<NamespacedKey, Object> clipboardData = ClipboardManager.getData(sender);
            PersistentDataContainer container = targetHolder.getPersistentDataContainer();
            
            int pastedKeys = 0;
            int skippedKeys = 0;
            List<String> conflicts = new ArrayList<>();

            if (specificKey != null) {
                // Paste specific key
                NamespacedKey key = NamespacedKey.fromString(specificKey);
                if (key == null) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Invalid key: " + specificKey));
                    return;
                }

                if (!clipboardData.containsKey(key)) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>The key '" + specificKey + "' is not in your clipboard."));
                    sender.sendMessage(MM.toComponent("<gray>Available keys: " + String.join(", ", 
                        clipboardData.keySet().stream().map(NamespacedKey::toString).toArray(String[]::new))));
                    return;
                }

                if (container.has(key) && !overwrite) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>The key '" + specificKey + "' already exists in " + targetResult.getDescription() + "."));
                    sender.sendMessage(MM.toComponent("<gray>Use --overwrite to overwrite or /pdc remove to delete it first."));
                    return;
                }

                if (pasteValue(container, key, clipboardData.get(key))) {
                    pastedKeys = 1;
                } else {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error pasting the key '" + specificKey + "'."));
                    return;
                }
            } else {
                // Paste all keys
                for (Map.Entry<NamespacedKey, Object> entry : clipboardData.entrySet()) {
                    NamespacedKey key = entry.getKey();
                    Object value = entry.getValue();

                    if (container.has(key) && !overwrite) {
                        skippedKeys++;
                        conflicts.add(key.toString());
                        continue;
                    }

                    if (pasteValue(container, key, value)) {
                        pastedKeys++;
                    } else {
                        skippedKeys++;
                    }
                }
            }

            // Show results
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <green>✓ PDC data pasted successfully:"));
            sender.sendMessage(MM.toComponent("<gray>Target: <white>" + targetResult.getDescription()));
            sender.sendMessage(MM.toComponent("<gray>Keys pasted: <white>" + pastedKeys));
            
            if (skippedKeys > 0) {
                sender.sendMessage(MM.toComponent("<gray>Keys skipped: <white>" + skippedKeys));
                if (!conflicts.isEmpty()) {
                    sender.sendMessage(MM.toComponent("<gray>Conflicts (use --overwrite): <white>" + String.join(", ", conflicts)));
                }
            }

            if (pastedKeys > 0) {
                sender.sendMessage(MM.toComponent("<gray>Tip: Use /pdc list " + targetString + " to view the pasted data."));
            }

        } catch (Exception e) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error pasting PDC data: " + e.getMessage()));
            Main.getInstance().getLogger().warning("Error in PDC Paste: " + e.getMessage());
        }
    }

    /**
     * Pastes a specific value into the container
     */
    private boolean pasteValue(PersistentDataContainer container, NamespacedKey key, Object value) {
        try {
            if (value instanceof String) {
                container.set(key, PersistentDataType.STRING, (String) value);
                return true;
            }
            if (value instanceof Integer) {
                container.set(key, PersistentDataType.INTEGER, (Integer) value);
                return true;
            }
            if (value instanceof Long) {
                container.set(key, PersistentDataType.LONG, (Long) value);
                return true;
            }
            if (value instanceof Double) {
                container.set(key, PersistentDataType.DOUBLE, (Double) value);
                return true;
            }
            if (value instanceof Float) {
                container.set(key, PersistentDataType.FLOAT, (Float) value);
                return true;
            }
            if (value instanceof Byte) {
                container.set(key, PersistentDataType.BYTE, (Byte) value);
                return true;
            }
            if (value instanceof Short) {
                container.set(key, PersistentDataType.SHORT, (Short) value);
                return true;
            }
            if (value instanceof byte[]) {
                container.set(key, PersistentDataType.BYTE_ARRAY, (byte[]) value);
                return true;
            }
            if (value instanceof int[]) {
                container.set(key, PersistentDataType.INTEGER_ARRAY, (int[]) value);
                return true;
            }
            if (value instanceof long[]) {
                container.set(key, PersistentDataType.LONG_ARRAY, (long[]) value);
                return true;
            }
            
            return false;
        } catch (Exception e) {
            return false;
        }
    }
}