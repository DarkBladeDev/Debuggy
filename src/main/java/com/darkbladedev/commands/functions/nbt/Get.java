package com.darkbladedev.commands.functions.nbt;

import java.util.Collections;
import java.util.List;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.MM;

import de.tr7zw.changeme.nbtapi.NBT;

public class Get implements SubcommandExecutor, TabCompletable {

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        return Collections.emptyList();
    }

    @SuppressWarnings("unused")
    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        if (args.length < 2) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Use: /nbt get <target> <tag>"));
            return;
        }
        String target = args[1];
        String tag = args[2];
        if (target == null) {
            sender.sendMessage(MM.toComponent("<red>Target not found.</red>"));
            return;
        }

        ItemStack parsedItem = new ItemStack(Material.getMaterial(target));
        if (parsedItem == null) {
            sender.sendMessage(MM.toComponent("<red>Item not found.</red>"));
            return;
        }

        String nbtData = NBT.get(parsedItem, nbtItem -> {
            return nbtItem.toString();
        });

        if (nbtData == null || nbtData.isEmpty()) {
            sender.sendMessage(MM.toComponent("<red>Tag no encontrado.</red>"));
            return;
        }

        sender.sendMessage(MM.toComponent("<green>NBT data for " + args[0] + ":</green>"));
        sender.sendMessage(MM.toComponent("<yellow>" + nbtData + "</yellow>"));


    }


}
