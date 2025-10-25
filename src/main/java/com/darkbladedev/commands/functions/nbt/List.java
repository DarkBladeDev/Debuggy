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
import de.tr7zw.changeme.nbtapi.NBTType;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.block.TileState;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;

/**
 * Comando para listar todos los tags NBT de un target.
 * Uso: /nbt list <target> [filter]
 */
public class List implements SubcommandExecutor, TabCompletable {

    private final JavaPlugin plugin;

    public List(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Verificar permisos
        if (!ValidationUtils.hasNBTPermission(sender, "list")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>No tienes permisos para usar este comando.</red>"));
            return;
        }

        // Validar argumentos mínimos
        if (args.length < 1) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Uso: /nbt list <target> [path]</gray>"));
            sender.sendMessage(MM.toComponent("<gray>Ejemplos:</gray>"));
            sender.sendMessage(MM.toComponent("<gray>  /nbt list @s</gray>"));
            sender.sendMessage(MM.toComponent("<gray>  /nbt list @s CustomData</gray>"));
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

        // Obtener filtro si se proporciona
        String filter = args.length >= 2 ? args[1].toLowerCase() : null;

        try {
            // Obtener el NBTCompound apropiado
            NBTCompound nbtCompound = getNBTCompound(target);
            if (nbtCompound == null) {
                sender.sendMessage(MM.toComponent("<red>No se pudo acceder a los datos NBT del target.</red>"));
                return;
            }

            // Obtener todas las claves
            Set<String> keys = nbtCompound.getKeys();
            
            if (keys.isEmpty()) {
                sender.sendMessage(MM.toComponent("<gray>" + targetResult.getDescription() + " no tiene tags NBT almacenados.</gray>"));
                return;
            }

            // Filtrar claves si se especifica un filtro
            java.util.List<String> filteredKeys = new ArrayList<>();
            for (String key : keys) {
                if (filter == null || key.toLowerCase().contains(filter)) {
                    filteredKeys.add(key);
                }
            }

            if (filteredKeys.isEmpty()) {
                sender.sendMessage(MM.toComponent("<gray>No se encontraron tags NBT que coincidan con el filtro '" + filter + "'.</gray>"));
                return;
            }

            // Mostrar los resultados
            sender.sendMessage(MM.toComponent("<green>=== NBT Tags ====</green>"));
            sender.sendMessage(MM.toComponent("<gray>Target: <white>" + targetResult.getDescription() + "</white></gray>"));
            if (filter != null) {
                sender.sendMessage(MM.toComponent("<gray>Filter: <white>" + filter + "</white></gray>"));
                sender.sendMessage(MM.toComponent("<gray>Matches: <white>" + filteredKeys.size() + "</white><gray>/<white>" + keys.size() + "</white></gray>"));
            } else {
                sender.sendMessage(MM.toComponent("<gray>Total tags: <white>" + keys.size() + "</white></gray>"));
            }
            sender.sendMessage(MM.toComponent(""));

            // Mostrar cada tag con su tipo y valor
            for (String key : filteredKeys) {
                displayNBTTag(sender, nbtCompound, key);
            }
            
        } catch (Exception e) {
            sender.sendMessage(MM.toComponent("<red>Error al procesar NBT: " + e.getMessage() + "</red>"));
        }
    }

    /**
     * Muestra información detallada de un tag NBT específico.
     */
    private void displayNBTTag(CommandSender sender, NBTCompound nbt, String key) {
        try {
            NBTType type = nbt.getType(key);
            Object value = getNBTValue(nbt, key, type);
            
            String typeString = type != null ? type.name() : "UNKNOWN";
            String displayValue = formatValue(value);
            
            sender.sendMessage(MM.toComponent("<gray>• <white>" + key + "</white> <gray>(" + typeString + "): <white>" + displayValue + "</white></gray>"));
            
        } catch (Exception e) {
            sender.sendMessage(MM.toComponent("<gray>• <white>" + key + "</white> <gray>(ERROR): <red>" + e.getMessage() + "</red></gray>"));
        }
    }

    /**
     * Obtiene el valor de un tag NBT según su tipo.
     */
    private Object getNBTValue(NBTCompound nbt, String key, NBTType type) {
        if (type == null) return "<null>";
        
        try {
            switch (type) {
                case NBTTagByte:
                    return nbt.getByte(key);
                case NBTTagShort:
                    return nbt.getShort(key);
                case NBTTagInt:
                    return nbt.getInteger(key);
                case NBTTagLong:
                    return nbt.getLong(key);
                case NBTTagFloat:
                    return nbt.getFloat(key);
                case NBTTagDouble:
                    return nbt.getDouble(key);
                case NBTTagString:
                    return nbt.getString(key);
                case NBTTagByteArray:
                    return "<byte_array>";
                case NBTTagIntArray:
                    return "<int_array>";
                case NBTTagLongArray:
                    return "<long_array>";
                case NBTTagList:
                    return "<list>";
                case NBTTagCompound:
                    return "<compound>";
                default:
                    return "<unknown>";
            }
        } catch (Exception e) {
            return "<error>";
        }
    }

    /**
     * Formatea un valor para mostrar, truncando si es muy largo.
     */
    private String formatValue(Object value) {
        if (value == null) return "<null>";
        
        String stringValue = value.toString();
        if (stringValue.length() > 50) {
            return stringValue.substring(0, 47) + "...";
        }
        return stringValue;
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

    @Override
    public java.util.List<String> onTabComplete(CommandSender sender, String[] args) {
        java.util.List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            // Completar targets
            completions.addAll(getTargetCompletions(sender));
        } else if (args.length == 2) {
            // Completar filtros comunes
            completions.addAll(Arrays.asList(
                "Custom", "Health", "Motion", "Pos", "Rotation",
                "Age", "Fire", "Air", "Ground", "Invul"
            ));
        }

        return completions;
    }

    /**
     * Obtiene las completaciones de targets disponibles.
     */
    private java.util.List<String> getTargetCompletions(CommandSender sender) {
        java.util.List<String> completions = new ArrayList<>();
        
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