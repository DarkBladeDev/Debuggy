package com.darkbladedev.commands.functions.common;

import java.util.Collections;
import java.util.List;

import org.bukkit.command.CommandSender;

import com.darkbladedev.Main;

import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.MM;

public class Reload implements SubcommandExecutor, TabCompletable {

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        return Collections.emptyList();
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Check permissions
        if (!sender.hasPermission("heartless.reload")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>You don't have permission to reload the plugin."));
            return;
        }

        try {
            // Reload main configuration (if exists)
            plugin.reloadConfig();
            
            // Reinitialize main systems
            //reloadSystems(plugin, sender);
            
            // Success message
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <green>Plugin reloaded successfully."));
        } catch (Exception e) {
            // Error message
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error reloading plugin: " + e.getMessage()));
            e.printStackTrace();
        }
    }
    
    /*
    private void reloadSystems(Main plugin, CommandSender sender) {
        // Recargar EventManager (que incluye WeeklyEventManager)
        try {
            plugin.getEventManager().reload();
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Sistema de eventos <green>recargado</green>."));
        } catch (Exception e) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Sistema de eventos <red>no recargado: " + e.getMessage() + "</red>"));
        }
        
        // Recargar BanManager
        try {
            plugin.getBanManager().reloadBanData();
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Sistema de baneos <green>recargado</green>."));
        } catch (Exception e) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Sistema de baneos <red>no recargado: " + e.getMessage() + "</red>"));
        }
        
        // Recargar StorageManager
        try {
            plugin.getStorageManager().reloadEventData();
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Sistema de almacenamiento <green>recargado</green>."));
        } catch (Exception e) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Sistema de almacenamiento <red>no recargado: " + e.getMessage() + "</red>"));
        }
        
        // Recargar PlaceholderApiManager
        try {
            if (plugin.getPapiManager() != null) {
                // Asegurar que los placeholders estén registrados
                plugin.getPapiManager().register();
                sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Sistema de placeholders <green>recargado</green>."));
            }
        } catch (Exception e) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Sistema de placeholders <red>no recargado: " + e.getMessage() + "</red>"));
        }
    }
    
    */

}
