package com.darkbladedev.commands.functions.pdc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.MM;
import com.darkbladedev.utils.TargetResolver;

/**
 * Comando para copiar datos PDC de un target a otro
 * Uso: /pdc copy <source_target> <destination_target> [key]
 */
public class Copy implements SubcommandExecutor, TabCompletable {

    // Cache temporal para almacenar datos copiados por jugador
    private static final Map<String, Map<NamespacedKey, Object>> copyCache = new HashMap<>();

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            // Completar source target
            completions.add("@p");
            completions.add("@s");
            completions.add("@looking_at");
            completions.add("player:");
            completions.add("entity:");
            completions.add("block:");
        } else if (args.length == 2) {
            // Completar destination target
            completions.add("@p");
            completions.add("@s");
            completions.add("@looking_at");
            completions.add("player:");
            completions.add("entity:");
            completions.add("block:");
        } else if (args.length == 3) {
            // Completar claves PDC disponibles del source target
            try {
                TargetResolver.TargetResult sourceResult = TargetResolver.resolveTarget(sender, args[0]);
                if (sourceResult.isSuccess()) {
                    PersistentDataContainer container = sourceResult.getTarget().getPersistentDataContainer();
                    if (container != null) {
                        Set<NamespacedKey> keys = container.getKeys();
                        for (NamespacedKey key : keys) {
                            completions.add(key.toString());
                        }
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
        if (!sender.hasPermission("heartless.pdc.copy")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>No tienes permisos para usar este comando."));
            return;
        }

        // Verificar argumentos mínimos
        if (args.length < 2) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Uso: /pdc copy <source_target> <destination_target> [key]"));
            sender.sendMessage(MM.toComponent("<gray>Ejemplos:"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc copy @s @p <dark_gray>- Copia todos los datos PDC de ti al jugador más cercano"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc copy player:Steve @looking_at my_plugin:data <dark_gray>- Copia una clave específica"));
            return;
        }

        String sourceTarget = args[0];
        String destinationTarget = args[1];
        String specificKey = args.length > 2 ? args[2] : null;

        // Resolver source target
        TargetResolver.TargetResult sourceResult = TargetResolver.resolveTarget(sender, sourceTarget);
        if (!sourceResult.isSuccess()) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error en source target: " + sourceResult.getErrorMessage()));
            return;
        }

        // Resolver destination target
        TargetResolver.TargetResult destResult = TargetResolver.resolveTarget(sender, destinationTarget);
        if (!destResult.isSuccess()) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error en destination target: " + destResult.getErrorMessage()));
            return;
        }

        // Obtener containers
        PersistentDataContainer sourceContainer = sourceResult.getTarget().getPersistentDataContainer();
        PersistentDataContainer destContainer = destResult.getTarget().getPersistentDataContainer();

        if (sourceContainer == null) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>El source target no puede almacenar datos PDC."));
            return;
        }

        if (destContainer == null) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>El destination target no puede almacenar datos PDC."));
            return;
        }

        try {
            int copiedKeys = 0;
            
            if (specificKey != null) {
                // Copiar clave específica
                NamespacedKey key = NamespacedKey.fromString(specificKey);
                if (key == null) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Clave inválida: " + specificKey));
                    return;
                }

                if (!sourceContainer.has(key)) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>La clave '" + specificKey + "' no existe en " + sourceResult.getDescription() + "."));
                    return;
                }

                // Copiar el valor usando diferentes tipos de datos
                if (copyValue(sourceContainer, destContainer, key)) {
                    copiedKeys = 1;
                } else {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error al copiar la clave '" + specificKey + "'."));
                    return;
                }
            } else {
                // Copiar todas las claves
                Set<NamespacedKey> keys = sourceContainer.getKeys();
                
                if (keys.isEmpty()) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>" + sourceResult.getDescription() + " no tiene datos PDC para copiar."));
                    return;
                }

                for (NamespacedKey key : keys) {
                    if (copyValue(sourceContainer, destContainer, key)) {
                        copiedKeys++;
                    }
                }
            }

            // Guardar en cache para posible paste posterior
            String cacheKey = sender.getName();
            Map<NamespacedKey, Object> cachedData = new HashMap<>();
            
            if (specificKey != null) {
                NamespacedKey key = NamespacedKey.fromString(specificKey);
                Object value = getValue(sourceContainer, key);
                if (value != null) {
                    cachedData.put(key, value);
                }
            } else {
                for (NamespacedKey key : sourceContainer.getKeys()) {
                    Object value = getValue(sourceContainer, key);
                    if (value != null) {
                        cachedData.put(key, value);
                    }
                }
            }
            
            copyCache.put(cacheKey, cachedData);

            // Confirmar la operación
            sender.sendMessage(MM.toComponent("<green>✓ Datos PDC copiados exitosamente:"));
            sender.sendMessage(MM.toComponent("<gray>Source: <white>" + sourceResult.getDescription()));
            sender.sendMessage(MM.toComponent("<gray>Destination: <white>" + destResult.getDescription()));
            sender.sendMessage(MM.toComponent("<gray>Claves copiadas: <white>" + copiedKeys));
            sender.sendMessage(MM.toComponent("<gray>Los datos también se guardaron en tu clipboard para usar con /pdc paste"));

        } catch (Exception e) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error al copiar datos PDC: " + e.getMessage()));
            Main.getInstance().getLogger().warning("Error en PDC Copy: " + e.getMessage());
        }
    }

    /**
     * Copia un valor específico entre containers
     */
    private boolean copyValue(PersistentDataContainer source, PersistentDataContainer dest, NamespacedKey key) {
        try {
            // Intentar diferentes tipos de datos
            if (source.has(key, PersistentDataType.STRING)) {
                String value = source.get(key, PersistentDataType.STRING);
                dest.set(key, PersistentDataType.STRING, value);
                return true;
            }
            if (source.has(key, PersistentDataType.INTEGER)) {
                Integer value = source.get(key, PersistentDataType.INTEGER);
                dest.set(key, PersistentDataType.INTEGER, value);
                return true;
            }
            if (source.has(key, PersistentDataType.LONG)) {
                Long value = source.get(key, PersistentDataType.LONG);
                dest.set(key, PersistentDataType.LONG, value);
                return true;
            }
            if (source.has(key, PersistentDataType.DOUBLE)) {
                Double value = source.get(key, PersistentDataType.DOUBLE);
                dest.set(key, PersistentDataType.DOUBLE, value);
                return true;
            }
            if (source.has(key, PersistentDataType.FLOAT)) {
                Float value = source.get(key, PersistentDataType.FLOAT);
                dest.set(key, PersistentDataType.FLOAT, value);
                return true;
            }
            if (source.has(key, PersistentDataType.BYTE)) {
                Byte value = source.get(key, PersistentDataType.BYTE);
                dest.set(key, PersistentDataType.BYTE, value);
                return true;
            }
            if (source.has(key, PersistentDataType.SHORT)) {
                Short value = source.get(key, PersistentDataType.SHORT);
                dest.set(key, PersistentDataType.SHORT, value);
                return true;
            }
            if (source.has(key, PersistentDataType.BYTE_ARRAY)) {
                byte[] value = source.get(key, PersistentDataType.BYTE_ARRAY);
                dest.set(key, PersistentDataType.BYTE_ARRAY, value);
                return true;
            }
            if (source.has(key, PersistentDataType.INTEGER_ARRAY)) {
                int[] value = source.get(key, PersistentDataType.INTEGER_ARRAY);
                dest.set(key, PersistentDataType.INTEGER_ARRAY, value);
                return true;
            }
            if (source.has(key, PersistentDataType.LONG_ARRAY)) {
                long[] value = source.get(key, PersistentDataType.LONG_ARRAY);
                dest.set(key, PersistentDataType.LONG_ARRAY, value);
                return true;
            }
            
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Obtiene un valor del container para el cache
     */
    private Object getValue(PersistentDataContainer container, NamespacedKey key) {
        if (container.has(key, PersistentDataType.STRING)) {
            return container.get(key, PersistentDataType.STRING);
        }
        if (container.has(key, PersistentDataType.INTEGER)) {
            return container.get(key, PersistentDataType.INTEGER);
        }
        if (container.has(key, PersistentDataType.LONG)) {
            return container.get(key, PersistentDataType.LONG);
        }
        if (container.has(key, PersistentDataType.DOUBLE)) {
            return container.get(key, PersistentDataType.DOUBLE);
        }
        if (container.has(key, PersistentDataType.FLOAT)) {
            return container.get(key, PersistentDataType.FLOAT);
        }
        if (container.has(key, PersistentDataType.BYTE)) {
            return container.get(key, PersistentDataType.BYTE);
        }
        if (container.has(key, PersistentDataType.SHORT)) {
            return container.get(key, PersistentDataType.SHORT);
        }
        if (container.has(key, PersistentDataType.BYTE_ARRAY)) {
            return container.get(key, PersistentDataType.BYTE_ARRAY);
        }
        if (container.has(key, PersistentDataType.INTEGER_ARRAY)) {
            return container.get(key, PersistentDataType.INTEGER_ARRAY);
        }
        if (container.has(key, PersistentDataType.LONG_ARRAY)) {
            return container.get(key, PersistentDataType.LONG_ARRAY);
        }
        return null;
    }

    /**
     * Obtiene los datos copiados del cache para un jugador
     */
    public static Map<NamespacedKey, Object> getCachedData(String playerName) {
        return copyCache.get(playerName);
    }

    /**
     * Limpia el cache de un jugador
     */
    public static void clearCache(String playerName) {
        copyCache.remove(playerName);
    }
}