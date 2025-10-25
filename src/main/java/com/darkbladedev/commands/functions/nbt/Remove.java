package com.darkbladedev.commands.functions.nbt;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.TargetResolver;
import com.darkbladedev.utils.ValidationUtils;
import de.tr7zw.changeme.nbtapi.NBTCompound;
import de.tr7zw.changeme.nbtapi.NBTEntity;
import de.tr7zw.changeme.nbtapi.NBTTileEntity;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.block.TileState;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Command to remove specific NBT tags from a target.
 * Usage: /nbt remove <target> <path>
 */
public class Remove implements SubcommandExecutor, TabCompletable {

    private final JavaPlugin plugin;

    public Remove(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Verificar permisos
        if (!ValidationUtils.hasNBTPermission(sender, "remove")) {
            sender.sendMessage(plugin.getPrefix() + " <red>You don't have permission to use this command.");
            return;
        }

        // Verificar argumentos
        if (args.length < 3) {
            sender.sendMessage(plugin.getPrefix() + " <red>Usage: /nbt remove <target> <path>");
            sender.sendMessage(plugin.getPrefix() + " <gray>Examples:");
            sender.sendMessage(plugin.getPrefix() + " <gray>  /nbt remove @s CustomName");
            sender.sendMessage(plugin.getPrefix() + " <gray>  /nbt remove hand display.Name");
            return;
        }
        // Validar argumentos mínimos
        if (!ValidationUtils.validateArgsLength(args, 2)) {
            sender.sendMessage("<red>Usage: /nbt remove <target> <path>");
            sender.sendMessage("<gray>Target can be: player:<name>, entity:<uuid>, block:<x,y,z[,world]>, or 'looking' for the block you're looking at");
            return;
        }

        // Resolver el target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
        if (!targetResult.isSuccess()) {
            sender.sendMessage("<red>" + targetResult.getErrorMessage());
            return;
        }

        Object target = targetResult.getTarget();
        if (!TargetResolver.isValidNBTTarget(target)) {
            sender.sendMessage("<red>The specified target cannot store NBT data.");
            return;
        }

        String path = args[1];

        // Validar el path NBT
        if (!isValidNBTPath(path)) {
            sender.sendMessage("<red>Invalid NBT path. Use only letters, numbers, dots and underscores.");
            return;
        }

        try {
            // Obtener el NBTCompound apropiado
            NBTCompound nbtCompound = getNBTCompound(target);
            if (nbtCompound == null) {
                sender.sendMessage("<red>Could not access NBT data from the target.");
                return;
            }

            // Verificar si el path existe
            if (!nbtCompound.hasTag(path)) {
                sender.sendMessage("<red>The path '" + path + "' does not exist in " + targetResult.getDescription() + ".");
                return;
            }

            // Obtener el valor antes de eliminarlo para mostrarlo
            Object oldValue = getNBTValue(nbtCompound, path);
            
            // Remover el tag
            nbtCompound.removeKey(path);
            
            sender.sendMessage("<green>✓ NBT tag removed successfully:");
            sender.sendMessage("<gray>Target: <white>" + targetResult.getDescription());
            sender.sendMessage("<gray>Path: <white>" + path);
            if (oldValue != null) {
                sender.sendMessage("<gray>Previous value: <white>" + oldValue);
            }
            
        } catch (Exception e) {
            sender.sendMessage("<red>Error processing NBT: " + e.getMessage());
        }
    }

    /**
     * Gets the appropriate NBTCompound based on the target type.
     */
    @SuppressWarnings("deprecation")
    private NBTCompound getNBTCompound(Object target) {
        if (target instanceof Entity) {
            return new NBTEntity((Entity) target);
        } else if (target instanceof TileState) {
            return new NBTTileEntity((TileState) target);
        }
        return null;
    }

    /**
     * Gets the value of an NBT path.
     */
    private Object getNBTValue(NBTCompound nbt, String path) {
        try {
            // Intentar obtener como diferentes tipos
            if (nbt.hasTag(path)) {
                // Primero intentar como string
                try {
                    return nbt.getString(path);
                } catch (Exception e1) {
                    try {
                        return nbt.getInteger(path);
                    } catch (Exception e2) {
                        try {
                            return nbt.getDouble(path);
                        } catch (Exception e3) {
                            try {
                                return nbt.getBoolean(path);
                            } catch (Exception e4) {
                                return "<complex_value>";
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            // Ignorar errores al obtener el valor
        }
        return null;
    }

    /**
     * Validates if an NBT path is valid.
     */
    private boolean isValidNBTPath(String path) {
        return path != null && path.matches("[a-zA-Z0-9._-]+");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            // Completar targets
            completions.addAll(getTargetCompletions(sender));
        } else if (args.length == 2) {
            // Completar paths NBT existentes si es posible
            try {
                TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
                if (targetResult.isSuccess() && TargetResolver.isValidNBTTarget(targetResult.getTarget())) {
                    NBTCompound nbt = getNBTCompound(targetResult.getTarget());
                    if (nbt != null) {
                        Set<String> keys = nbt.getKeys();
                        completions.addAll(keys);
                    }
                }
            } catch (Exception e) {
                // Si no se puede obtener las claves, mostrar paths comunes
                completions.addAll(Arrays.asList(
                    "CustomName", "Health", "Motion", "Pos", "Rotation",
                    "Age", "Fire", "Air", "OnGround", "Invulnerable"
                ));
            }
        }

        return completions;
    }

    /**
     * Gets the available target completions.
     */
    private List<String> getTargetCompletions(CommandSender sender) {
        List<String> completions = new ArrayList<>();
        
        // Agregar jugadores online
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            completions.add("player:" + player.getName());
        }
        
        // Agregar opciones de target
        completions.add("looking");
        completions.add("entity:<uuid>");
        completions.add("block:<x,y,z>");
        
        return completions;
    }
}