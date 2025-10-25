package com.darkbladedev.commands.functions.nbt;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.MM;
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
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Verificar permisos
        if (!ValidationUtils.hasNBTPermission(sender, "set")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>No tienes permisos para usar este comando.</red>"));
            return;
        }

        // Validar argumentos mínimos
        if (args.length < 4) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Uso: /nbt set <target> <path> <type> <value></gray>"));
            return;
        }

        // Resolver el target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
        if (!targetResult.isSuccess()) {
            sender.sendMessage(MM.toComponent("<red>" + targetResult.getErrorMessage() + "</red>"));
            return;
        }

        Object target = targetResult.getTarget();
        if (!TargetResolver.isValidNBTTarget(target)) {
            sender.sendMessage(MM.toComponent("<red>El target especificado no puede almacenar datos NBT.</red>"));
            return;
        }

        String path = args[1];
        String typeString = args[2].toLowerCase();
        String valueString = args[3];

        // Validar el path NBT
        if (!isValidNBTPath(path)) {
            sender.sendMessage(MM.toComponent("<red>Path NBT inválido. Use solo letras, números, puntos y guiones bajos.</red>"));
            return;
        }

        try {
            // Obtener el NBTCompound apropiado
            NBTCompound nbtCompound = getNBTCompound(target);
            if (nbtCompound == null) {
                sender.sendMessage(MM.toComponent("<red>No se pudo acceder a los datos NBT del target.</red>"));
                return;
            }

            // Establecer el valor según el tipo
            boolean success = setNBTValue(nbtCompound, path, typeString, valueString);
            
            if (success) {
                sender.sendMessage(MM.toComponent("<green>✓ Valor NBT establecido correctamente:</green>"));
                sender.sendMessage(MM.toComponent("<gray>Target: <white>" + targetResult.getDescription() + "</white></gray>"));
                sender.sendMessage(MM.toComponent("<gray>Path: <white>" + path + "</white></gray>"));
                sender.sendMessage(MM.toComponent("<gray>Type: <white>" + typeString + "</white></gray>"));
                sender.sendMessage(MM.toComponent("<gray>Value: <white>" + valueString + "</white></gray>"));
            } else {
                sender.sendMessage(MM.toComponent("<red>Error al establecer el valor NBT. Verifique el tipo y valor.</red>"));
            }
            
        } catch (Exception e) {
            sender.sendMessage(MM.toComponent("<red>Error al procesar NBT: " + e.getMessage() + "</red>"));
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