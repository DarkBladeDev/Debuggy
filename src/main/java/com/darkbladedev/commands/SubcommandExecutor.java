package com.darkbladedev.commands;

import org.bukkit.command.CommandSender;
import com.darkbladedev.Main;

public interface SubcommandExecutor {
    void execute(CommandSender sender, String[] args, Main plugin);
}
