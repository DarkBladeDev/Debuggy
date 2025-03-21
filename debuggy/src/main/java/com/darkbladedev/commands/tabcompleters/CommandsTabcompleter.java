package com.darkbladedev.commands.tabcompleters;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.annotation.Nullable;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class CommandsTabcompleter implements TabCompleter{

    @Override
    public @Nullable List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        List<String> completions = new ArrayList<>();
        if (command.getName().equalsIgnoreCase("debuggy")) {
            if (args.length == 1) {
                completions.addAll(
                    Arrays.asList(
                        "inspect"
                    )
                );
            }  else if (args[0].equalsIgnoreCase("inspect")) {
                if (args.length == 2) {
                    completions.addAll(
                        Arrays.asList(
                        "hand",
                        "block",
                        "entity",
                        "player"
                        )
                    );
                } else if (args.length == 3) {
                    if (args[1].equalsIgnoreCase("player")) {
                        for (Player player : Bukkit.getOnlinePlayers()) {
                            completions.add(player.getName());
                        }
                    }
                }
            }
        }
        return completions;
    }
}
