package com.darkbladedev.commands.functions.nbt;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;

import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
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
    public void execute(CommandSender sender, String[] args) {
        // Verificar permisos
        if (!ValidationUtils.hasNBTPermission(sender, "copy")) {
            sender.sendMessage("§cNo tienes permisos para usar este comando.");
            return;
        }

        // Validar argumentos
        if (args.length < 1) {
            sender.sendMessage("§cUso: /nbt copy <target> [key]");
            sender.sendMessage("§7Ejemplos:");
            sender.sendMessage("§7  /nbt copy @hand §8- Copia todo el NBT del item en mano");
            sender.sendMessage("§7  /nbt copy @hand display §8- Copia solo la clave 'display'");
            sender.sendMessage("§7  /nbt copy slot:0 Enchantments §8- Copia encantamientos del slot 0");
            return;
        }

        String targetString = args[0];
        String specificKey = args.length > 1 ? args[1] : null;

        // Resolver target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, targetString);
        if (!targetResult.isSuccess()) {
            sender.sendMessage("§cError en target: " + targetResult.getErrorMessage());
            return;
        }

        // Verificar que el target es un ItemStack
        if (!(targetResult.getTarget() instanceof ItemStack)) {
            sender.sendMessage("§cEl target debe ser un item válido.");
            return;
        }

        ItemStack item = (ItemStack) targetResult.getTarget();
        if (item == null || item.getType().isAir()) {
            sender.sendMessage("§cNo hay item en " + targetResult.getDescription() + ".");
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
                sender.sendMessage("§cLa clave '" + specificKey + "' no existe en " + targetResult.getDescription() + ".");
                return;
            } else if ("error_value".equals(nbtResult)) {
                sender.sendMessage("§cError al obtener el valor de la clave '" + specificKey + "'.");
                return;
            }

            if (copiedData.isEmpty()) {
                sender.sendMessage("§7" + targetResult.getDescription() + " no tiene datos NBT para copiar.");
                return;
            }

            // Guardar en cache
            copyCache.put(sender.getName(), copiedData);
            copiedKeys = copiedData.size();

            // Confirmar la operación
            sender.sendMessage("§a✓ Datos NBT copiados exitosamente:");
            sender.sendMessage("§7Origen: §f" + targetResult.getDescription());
            if (specificKey != null) {
                sender.sendMessage("§7Clave: §f" + specificKey);
            } else {
                sender.sendMessage("§7Claves copiadas: §f" + copiedKeys);
            }
            sender.sendMessage("§7Usa /nbt paste <target> para aplicar los datos copiados.");

            // Mostrar preview de los datos copiados
            if (copiedKeys <= 5) {
                sender.sendMessage("§7Datos copiados:");
                for (Map.Entry<String, Object> entry : copiedData.entrySet()) {
                    String value = entry.getValue().toString();
                    if (value.length() > 50) {
                        value = value.substring(0, 47) + "...";
                    }
                    sender.sendMessage("§7  • §f" + entry.getKey() + "§7: §f" + value);
                }
            } else {
                sender.sendMessage("§7Datos copiados: " + copiedKeys + " claves (usa /nbt paste para ver detalles)");
            }

        } catch (Exception e) {
            sender.sendMessage("§cError al procesar datos NBT: " + e.getMessage());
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