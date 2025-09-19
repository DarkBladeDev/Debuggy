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

/**
 * Comando para establecer valores NBT en un target.
 * Uso: /nbt set <target> <path> <type> <value>
 */
public class Set implements SubcommandExecutor, TabCompletable {

    private final JavaPlugin plugin;

    public Set(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        // Verificar permisos
        if (!ValidationUtils.hasNBTPermission(sender, "set")) {
            sender.sendMessage("§cNo tienes permisos para usar este comando.");
            return;
        }

        // Validar argumentos mínimos
        if (!ValidationUtils.validateArgsLength(args, 4)) {
            sender.sendMessage("§cUso: /nbt set <target> <path> <type> <value>");
            sender.sendMessage("§7Target: player:<nombre>, entity:<uuid>, block:<x,y,z[,world]>, 'looking'");
            sender.sendMessage("§7Types: string, int, long, double, float, boolean, byte, short");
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
        String typeString = args[2].toLowerCase();
        String valueString = args[3];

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

            // Establecer el valor según el tipo
            boolean success = setNBTValue(nbtCompound, path, typeString, valueString);
            
            if (success) {
                sender.sendMessage("§a✓ Valor NBT establecido correctamente:");
                sender.sendMessage("§7Target: §f" + targetResult.getDescription());
                sender.sendMessage("§7Path: §f" + path);
                sender.sendMessage("§7Type: §f" + typeString);
                sender.sendMessage("§7Value: §f" + valueString);
            } else {
                sender.sendMessage("§cError al establecer el valor NBT. Verifique el tipo y valor.");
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
     * Establece un valor NBT en el path especificado.
     */
    private boolean setNBTValue(NBTCompound nbt, String path, String type, String valueString) {
        try {
            switch (type) {
                case "string":
                    nbt.setString(path, valueString);
                    return true;
                case "int":
                    nbt.setInteger(path, Integer.parseInt(valueString));
                    return true;
                case "long":
                    nbt.setLong(path, Long.parseLong(valueString));
                    return true;
                case "double":
                    nbt.setDouble(path, Double.parseDouble(valueString));
                    return true;
                case "float":
                    nbt.setFloat(path, Float.parseFloat(valueString));
                    return true;
                case "boolean":
                    nbt.setBoolean(path, Boolean.parseBoolean(valueString));
                    return true;
                case "byte":
                    nbt.setByte(path, Byte.parseByte(valueString));
                    return true;
                case "short":
                    nbt.setShort(path, Short.parseShort(valueString));
                    return true;
                default:
                    return false;
            }
        } catch (NumberFormatException e) {
            return false;
        }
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
            // Completar paths NBT comunes
            completions.addAll(Arrays.asList(
                "CustomName", "Health", "Motion", "Pos", "Rotation",
                "Age", "Fire", "Air", "OnGround", "Invulnerable"
            ));
        } else if (args.length == 3) {
            // Completar tipos de datos
            completions.addAll(Arrays.asList(
                "string", "int", "long", "double", "float", "boolean", "byte", "short"
            ));
        } else if (args.length == 4) {
            // Completar valores de ejemplo según el tipo
            String type = args[2].toLowerCase();
            switch (type) {
                case "boolean":
                    completions.addAll(Arrays.asList("true", "false"));
                    break;
                case "int":
                    completions.addAll(Arrays.asList("0", "1", "10", "100"));
                    break;
                case "string":
                    completions.addAll(Arrays.asList("\"example\"", "\"test\""));
                    break;
                default:
                    completions.add("<value>");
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