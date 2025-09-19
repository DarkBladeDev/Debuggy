package com.darkbladedev.commands.functions.nbt;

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
 * Comando para remover tags NBT específicos de un target.
 * Uso: /nbt remove <target> <path>
 */
public class Remove implements SubcommandExecutor, TabCompletable {

    private final JavaPlugin plugin;

    public Remove(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        // Verificar permisos
        if (!ValidationUtils.hasNBTPermission(sender, "remove")) {
            sender.sendMessage("§cNo tienes permisos para usar este comando.");
            return;
        }

        // Validar argumentos mínimos
        if (!ValidationUtils.validateArgsLength(args, 2)) {
            sender.sendMessage("§cUso: /nbt remove <target> <path>");
            sender.sendMessage("§7Target puede ser: player:<nombre>, entity:<uuid>, block:<x,y,z[,world]>, o 'looking' para el bloque que miras");
            return;
        }

        // Resolver el target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
        if (!targetResult.isSuccess()) {
            sender.sendMessage("§c" + targetResult.getErrorMessage());
            return;
        }

        Object target = targetResult.getTarget();
        if (!TargetResolver.isValidNBTTarget(target)) {
            sender.sendMessage("§cEl target especificado no puede almacenar datos NBT.");
            return;
        }

        String path = args[1];

        // Validar el path NBT
        if (!isValidNBTPath(path)) {
            sender.sendMessage("§cPath NBT inválido. Use solo letras, números, puntos y guiones bajos.");
            return;
        }

        try {
            // Obtener el NBTCompound apropiado
            NBTCompound nbtCompound = getNBTCompound(target);
            if (nbtCompound == null) {
                sender.sendMessage("§cNo se pudo acceder a los datos NBT del target.");
                return;
            }

            // Verificar si el path existe
            if (!nbtCompound.hasTag(path)) {
                sender.sendMessage("§cEl path '" + path + "' no existe en " + targetResult.getDescription() + ".");
                return;
            }

            // Obtener el valor antes de eliminarlo para mostrarlo
            Object oldValue = getNBTValue(nbtCompound, path);
            
            // Remover el tag
            nbtCompound.removeKey(path);
            
            sender.sendMessage("§a✓ Tag NBT removido correctamente:");
            sender.sendMessage("§7Target: §f" + targetResult.getDescription());
            sender.sendMessage("§7Path: §f" + path);
            if (oldValue != null) {
                sender.sendMessage("§7Valor anterior: §f" + oldValue);
            }
            
        } catch (Exception e) {
            sender.sendMessage("§cError al procesar NBT: " + e.getMessage());
        }
    }

    /**
     * Obtiene el NBTCompound apropiado según el tipo de target.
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
     * Obtiene el valor de un path NBT.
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
     * Valida si un path NBT es válido.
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
     * Obtiene las completaciones de targets disponibles.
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