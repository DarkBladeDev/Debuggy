package com.darkbladedev.commands.functions.nbt;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.MM;
import com.darkbladedev.utils.TargetResolver;
import com.darkbladedev.utils.ValidationUtils;

import de.tr7zw.changeme.nbtapi.NBT;
import de.tr7zw.changeme.nbtapi.iface.ReadableItemNBT;

/**
 * Comando para copiar datos NBT de un item
 * Uso: /nbt copy <target> [key]
 */
public class Copy implements SubcommandExecutor, TabCompletable {

    // Cache temporal para almacenar datos NBT copiados por jugador
    private static final Map<String, Map<String, Object>> copyCache = new HashMap<>();

    @SuppressWarnings("unused")
    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            // Completar target
            completions.add("@hand");
            completions.add("@offhand");
            completions.add("@helmet");
            completions.add("@chestplate");
            completions.add("@leggings");
            completions.add("@boots");
            completions.add("slot:");
        } else if (args.length == 2) {
            // Completar claves NBT disponibles
            try {
                TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
                if (targetResult.isSuccess() && targetResult.getTarget() instanceof ItemStack) {
                    ItemStack item = (ItemStack) targetResult.getTarget();
                    if (item != null && !item.getType().isAir()) {
                        String nbtData = NBT.get(item, nbtItem -> {
                            return nbtItem.toString();
                        });
                        
                        // Sugerir claves comunes
                        completions.add("display");
                        completions.add("Enchantments");
                        completions.add("Lore");
                        completions.add("CustomModelData");
                        completions.add("Damage");
                        completions.add("Unbreakable");
                        completions.add("HideFlags");
                    }
                }
            } catch (Exception e) {
                // Ignorar errores en tab completion
            }
        }
        
        return completions;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Verificar permisos
        if (!ValidationUtils.hasNBTPermission(sender, "copy")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>No tienes permisos para usar este comando.</red>"));
            return;
        }

        // Validar argumentos mínimos
        if (args.length < 2) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Uso: /nbt copy <source> <destination> [path]</gray>"));
            sender.sendMessage(MM.toComponent("<gray>Ejemplos:</gray>"));
            sender.sendMessage(MM.toComponent("<gray>  /nbt copy @s @p</gray>"));
            sender.sendMessage(MM.toComponent("<gray>  /nbt copy @s @p CustomData</gray>"));
            return;
        }

        // Resolver source target
        TargetResolver.TargetResult sourceResult = TargetResolver.resolveTarget(sender, args[0]);
        if (!sourceResult.isSuccess()) {
            sender.sendMessage(MM.toComponent("<red>Source: " + sourceResult.getErrorMessage() + "</red>"));
            return;
        }

        // Resolver destination target
        TargetResolver.TargetResult destResult = TargetResolver.resolveTarget(sender, args[1]);
        if (!destResult.isSuccess()) {
            sender.sendMessage(MM.toComponent("<red>Destination: " + destResult.getErrorMessage() + "</red>"));
            return;
        }

        Object source = sourceResult.getTarget();
        Object destination = destResult.getTarget();

        if (!TargetResolver.isValidNBTTarget(source)) {
            sender.sendMessage(MM.toComponent("<red>El source especificado no puede almacenar datos NBT.</red>"));
            return;
        }

        if (!TargetResolver.isValidNBTTarget(destination)) {
            sender.sendMessage(MM.toComponent("<red>El destination especificado no puede almacenar datos NBT.</red>"));
            return;
        }

        // Obtener clave específica si se proporciona
        String specificKey = args.length > 2 ? args[2] : null;

        ItemStack item = (ItemStack) sourceResult.getTarget();
        if (item == null || item.getType().isAir()) {
            sender.sendMessage(plugin.getPrefix() + " <red>No hay item en " + sourceResult.getDescription() + ".");
            return;
        }

        try {
            // Obtener datos NBT
            Map<String, Object> copiedData = new HashMap<>();
            int copiedKeys = 0;

            String nbtResult = NBT.get(item, nbtItem -> {
                if (specificKey != null) {
                    // Copiar clave específica
                    if (nbtItem.hasTag(specificKey)) {
                        Object value = getNBTValue(nbtItem, specificKey);
                        if (value != null) {
                            copiedData.put(specificKey, value);
                            return "success";
                        } else {
                            return "error_value";
                        }
                    } else {
                        return "not_found";
                    }
                } else {
                    // Copiar todo el NBT
                    for (String key : nbtItem.getKeys()) {
                        Object value = getNBTValue(nbtItem, key);
                        if (value != null) {
                            copiedData.put(key, value);
                        }
                    }
                    return "success_all";
                }
            });

            // Procesar resultado
            if ("not_found".equals(nbtResult)) {
                sender.sendMessage(plugin.getPrefix() + " <red>La clave '" + specificKey + "' no existe en " + sourceResult.getDescription() + ".");
                return;
            } else if ("error_value".equals(nbtResult)) {
                sender.sendMessage(plugin.getPrefix() + " <red>Error al obtener el valor de la clave '" + specificKey + "'.");
                return;
            }

            if (copiedData.isEmpty()) {
                sender.sendMessage(plugin.getPrefix() + " <gray>" + sourceResult.getDescription() + " no tiene datos NBT para copiar.");
                return;
            }

            // Guardar en cache
            copyCache.put(sender.getName(), copiedData);
            copiedKeys = copiedData.size();

            // Confirmar la operación
            sender.sendMessage(plugin.getPrefix() + " <green>✓ Datos NBT copiados exitosamente:");
            sender.sendMessage("<gray>Origen: <white>" + sourceResult.getDescription());
            if (specificKey != null) {
                sender.sendMessage("<gray>Clave: <white>" + specificKey);
            } else {
                sender.sendMessage("<gray>Claves copiadas: <white>" + copiedKeys);
            }
            sender.sendMessage("<gray>Usa /nbt paste <target> para aplicar los datos copiados.");

            // Mostrar preview de los datos copiados
            if (copiedKeys <= 5) {
                sender.sendMessage("<gray>Datos copiados:");
                for (Map.Entry<String, Object> entry : copiedData.entrySet()) {
                    String value = entry.getValue().toString();
                    if (value.length() > 50) {
                        value = value.substring(0, 47) + "...";
                    }
                    sender.sendMessage("<gray>  • <white>" + entry.getKey() + "<gray>: <white>" + value);
                }
            } else {
                sender.sendMessage("<gray>Datos copiados: " + copiedKeys + " claves (usa /nbt paste para ver detalles)");
            }

        } catch (Exception e) {
            sender.sendMessage(plugin.getPrefix() + " <red>Error al procesar datos NBT: " + e.getMessage());
        }
    }

    /**
     * Obtiene un valor NBT de forma segura
     */
    private Object getNBTValue(ReadableItemNBT nbtItem, String key) {
        try {
            if (!nbtItem.hasTag(key)) {
                return null;
            }

            // Intentar obtener como diferentes tipos básicos
            try {
                return nbtItem.getString(key);
            } catch (Exception e1) {
                try {
                    return nbtItem.getInteger(key);
                } catch (Exception e2) {
                    try {
                        return nbtItem.getDouble(key);
                    } catch (Exception e3) {
                        try {
                            return nbtItem.getBoolean(key);
                        } catch (Exception e4) {
                            try {
                                return nbtItem.getByteArray(key);
                            } catch (Exception e5) {
                                try {
                                    return nbtItem.getIntArray(key);
                                } catch (Exception e6) {
                                    // Como último recurso, devolver indicador de datos complejos
                                    return "<complex_nbt_data>";
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Obtiene los datos copiados para un jugador
     */
    public static Map<String, Object> getCopiedData(String playerName) {
        return copyCache.get(playerName);
    }

    /**
     * Limpia los datos copiados para un jugador
     */
    public static void clearCopiedData(String playerName) {
        copyCache.remove(playerName);
    }

    /**
     * Verifica si un jugador tiene datos copiados
     */
    public static boolean hasCopiedData(String playerName) {
        Map<String, Object> data = copyCache.get(playerName);
        return data != null && !data.isEmpty();
    }
}