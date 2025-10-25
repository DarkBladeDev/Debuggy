package com.darkbladedev.commands.functions.pdc;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.MM;
import com.darkbladedev.utils.TargetResolver;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Command to clear all keys from a target's PersistentDataContainer.
 * Usage: /pdc clear <target> [confirm]
 */
public class Clear implements SubcommandExecutor, TabCompletable {

    private final JavaPlugin plugin;

    public Clear(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Check permissions
        if (!sender.hasPermission("heartless.pdc.clear")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>You don't have permission to use this command."));
            return;
        }

        // Check minimum arguments
        if (args.length < 1) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Usage: /pdc clear <target> [--confirm]"));
            sender.sendMessage(MM.toComponent("<gray>Examples:"));
        sender.sendMessage(MM.toComponent("<gray>  /pdc clear @s --confirm <dark_gray>- Clear all PDC data from player"));
        sender.sendMessage(MM.toComponent("<gray>  /pdc clear @looking_at --confirm <dark_gray>- Clear data from block/entity"));
            return;
        }

        // Resolve the target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
        if (!targetResult.isSuccess()) {
            sender.sendMessage("<red>" + targetResult.getErrorMessage());
            return;
        }

        PersistentDataContainer targetPDC = targetResult.getTarget().getPersistentDataContainer();
        if (targetPDC == null) {
            sender.sendMessage("<red>The specified target cannot store PDC data.");
            return;
        }
        Set<NamespacedKey> keys = targetPDC.getKeys();

        if (keys.isEmpty()) {
            sender.sendMessage("<gray>" + targetResult.getDescription() + " has no PDC data to clear.");
            return;
        }

        // Check if operation should be confirmed
        boolean confirm = args.length > 1 && (args[1].equalsIgnoreCase("--confirm") || args[1].equalsIgnoreCase("confirm"));

        if (!confirm) {
            // Show warning and preview
            sender.sendMessage("<red>⚠ WARNING: This operation will delete ALL PDC keys from the target.");
            sender.sendMessage("<gray>Target: <white>" + targetResult.getDescription());
            sender.sendMessage("<gray>Keys to delete: <white>" + keys.size());
            sender.sendMessage("");

            // Show some keys as preview
            int count = 0;
            for (NamespacedKey key : keys) {
                if (count >= 5) {
                    sender.sendMessage("<gray>  ... and " + (keys.size() - count) + " more");
                    break;
                }
                sender.sendMessage("<gray>  • <white>" + key);
                count++;
            }

            sender.sendMessage("");
            sender.sendMessage("<yellow>To confirm, run: <white>/pdc clear " + args[0] + " confirm");
            return;
        }

        // Proceed with clearing
        List<NamespacedKey> removedKeys = new ArrayList<>();
        
        for (NamespacedKey key : keys) {
            targetPDC.remove(key);
            removedKeys.add(key);
        }

        // Confirm the operation
        sender.sendMessage("<green>✓ PDC cleared successfully:");
        sender.sendMessage("<gray>Target: <white>" + targetResult.getDescription());
        sender.sendMessage("<gray>Keys deleted: <white>" + removedKeys.size());

        // Show some deleted keys as confirmation
        if (!removedKeys.isEmpty()) {
            sender.sendMessage("");
            sender.sendMessage("<gray>Deleted keys:");
            int count = 0;
            for (NamespacedKey key : removedKeys) {
                if (count >= 5) {
                    sender.sendMessage("<gray>  ... and " + (removedKeys.size() - count) + " more");
                    break;
                }
                sender.sendMessage("<gray>  • <white>" + key);
                count++;
            }
        }

        // Check if any keys remain (shouldn't happen, but for safety)
        Set<NamespacedKey> remainingKeys = targetPDC.getKeys();
        if (!remainingKeys.isEmpty()) {
            sender.sendMessage("<gold>⚠ Warning: Some keys could not be deleted (" + remainingKeys.size() + " remaining)");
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
            // Complete confirmation
            completions.add("confirm");
            completions.add("--confirm");
        }
        
        return completions;
    }
}