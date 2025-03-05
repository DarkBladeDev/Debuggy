package com.darkbladedev;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import com.darkbladedev.commands.InspectCommand;
import com.darkbladedev.commands.tabcompleters.CommandsTabcompleter;
import com.darkbladedev.utils.MessageUtils;

public class DebuggyMain extends JavaPlugin {
    
    @Override
    public void onEnable() {

        registerCommands();
        
        Bukkit.getLogger().info(MessageUtils.LogMessage("&aThe plugin enabled succesfully!"));
    }

    @Override
    public void onDisable() {
        
        Bukkit.getLogger().info(MessageUtils.LogMessage("&aThe plugin disabled succesfully!"));
    }

    public void registerCommands() {
        if (getCommand("debuggy") != null) {
            getCommand("debuggy").setExecutor(new InspectCommand());
            getCommand("debuggy").setTabCompleter(new CommandsTabcompleter());
        }
    }
}