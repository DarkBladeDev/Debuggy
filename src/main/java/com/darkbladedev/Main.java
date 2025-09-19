package com.darkbladedev;

import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.command.CommandSender;
import org.bukkit.command.defaults.BukkitCommand;

import com.darkbladedev.commands.CommandHandler;

import java.util.Arrays;
import java.util.List;

public class Main extends JavaPlugin {
    private static Main instance;

    public static Main getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        
        // Registrar comando usando Paper API con BukkitCommand
        CommandHandler commandHandler = new CommandHandler();
        BukkitCommand debuggyCommand = new BukkitCommand("debuggy") {
            @Override
            public boolean execute(CommandSender sender, String commandLabel, String[] args) {
                return commandHandler.onCommand(sender, this, commandLabel, args);
            }
            
            @Override
            public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
                return commandHandler.onTabComplete(sender, this, alias, args);
            }
        };
        
        debuggyCommand.setDescription("Main commands.");
        debuggyCommand.setAliases(Arrays.asList("ds"));
        debuggyCommand.setPermission("debuggy.use.main");
        debuggyCommand.setPermissionMessage("You do not have permission to use this command.");
        
        // Registrar el comando en el servidor
        getServer().getCommandMap().register("debuggy", debuggyCommand);
        
        getLogger().info("Debuggy has been enabled!");
    }

    @Override
    public void onDisable() {
        // Los comandos registrados con CommandMap se limpian automáticamente
        // No es necesario hacer cleanup manual
        getLogger().info("Debuggy has been disabled!");
    }

    public String getPrefix() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'getPrefix'");
    }


}
