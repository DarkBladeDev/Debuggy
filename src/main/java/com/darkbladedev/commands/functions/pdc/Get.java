package com.darkbladedev.commands.functions.pdc;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.MM;
import com.darkbladedev.utils.TargetResolver;
import com.darkbladedev.utils.ValidationUtils;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Comando para obtener valores del PersistentDataContainer de un target.
 * Uso: /pdc get <target> [key]
 */
public class Get implements SubcommandExecutor, TabCompletable {

    private final JavaPlugin plugin;

    public Get(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Verificar permisos
        if (!sender.hasPermission("heartless.pdc.get")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>No tienes permisos para usar este comando."));
            return;
        }

        // Verificar argumentos mínimos
        if (args.length < 2) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Uso: /pdc get <target> <key>"));
            sender.sendMessage(MM.toComponent("<gray>Ejemplos:"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc get @s my_plugin:data <dark_gray>- Obtiene el valor de una clave"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc get @looking_at custom:level <dark_gray>- Obtiene datos del bloque/entidad"));
            return;
        }

        // Resolver el target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
        if (!targetResult.isSuccess()) {
            sender.sendMessage(MM.toComponent("<red>" + targetResult.getErrorMessage()));
            return;
        }

        PersistentDataContainer container = targetResult.getTarget().getPersistentDataContainer();
        if (container == null) {
            sender.sendMessage(MM.toComponent("<red>El target especificado no puede almacenar datos PDC."));
            return;
        }

        // Si se especifica una clave, mostrar solo ese valor
        if (args.length >= 2) {
            String keyString = args[1];
            if (!ValidationUtils.isValidKey(keyString)) {
                sender.sendMessage("<red>Clave inválida. Use solo letras, números, guiones y puntos.");
                return;
            }

            NamespacedKey key = NamespacedKey.fromString(keyString, plugin);
            if (key == null) {
                sender.sendMessage("<red>Formato de clave inválido. Use 'namespace:key' o solo 'key'.");
                return;
            }

            displaySingleValue(sender, container, key, targetResult.getDescription());
        } else {
            // Mostrar todas las claves y valores
            displayAllValues(sender, container, targetResult.getDescription());
        }
    }

    /**
     * Muestra un valor específico del PDC.
     */
    private void displaySingleValue(CommandSender sender, PersistentDataContainer container, NamespacedKey key, String targetDesc) {
        if (!container.has(key)) {
            sender.sendMessage("<red>La clave '" + key + "' no existe en " + targetDesc + ".");
            return;
        }

        // Intentar obtener el valor con diferentes tipos
        Object value = getValueFromContainer(container, key);
        if (value != null) {
            sender.sendMessage("<green>=== PDC Value ====");
            sender.sendMessage("<gray>Target: <white>" + targetDesc);
            sender.sendMessage("<gray>Key: <white>" + key);
            sender.sendMessage("<gray>Type: <white>" + value.getClass().getSimpleName());
            sender.sendMessage("<gray>Value: <white>" + value);
        } else {
            sender.sendMessage("<red>No se pudo obtener el valor para la clave '" + key + "'.");
        }
    }

    /**
     * Muestra todos los valores del PDC.
     */
    private void displayAllValues(CommandSender sender, PersistentDataContainer container, String targetDesc) {
        Set<NamespacedKey> keys = container.getKeys();
        
        if (keys.isEmpty()) {
            sender.sendMessage("<gray>" + targetDesc + " no tiene datos PDC almacenados.");
            return;
        }

        sender.sendMessage("<green>=== PDC Data ====");
        sender.sendMessage("<gray>Target: <white>" + targetDesc);
        sender.sendMessage("<gray>Total keys: <white>" + keys.size());
        sender.sendMessage("");

        for (NamespacedKey key : keys) {
            Object value = getValueFromContainer(container, key);
            if (value != null) {
                String type = value.getClass().getSimpleName();
                String displayValue = value.toString();
                
                // Truncar valores muy largos
                if (displayValue.length() > 50) {
                    displayValue = displayValue.substring(0, 47) + "...";
                }
                
                sender.sendMessage("<gray>• <white>" + key + " <gray>(" + type + "): <white>" + displayValue);
            }
        }
    }

    /**
     * Intenta obtener un valor del container probando diferentes tipos de datos.
     */
    private Object getValueFromContainer(PersistentDataContainer container, NamespacedKey key) {
        // Probar diferentes tipos de datos en orden de probabilidad
        try {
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
            if (container.has(key, PersistentDataType.BOOLEAN)) {
                return container.get(key, PersistentDataType.BOOLEAN);
            }
            if (container.has(key, PersistentDataType.BYTE)) {
                return container.get(key, PersistentDataType.BYTE);
            }
            if (container.has(key, PersistentDataType.SHORT)) {
                return container.get(key, PersistentDataType.SHORT);
            }
            if (container.has(key, PersistentDataType.BYTE_ARRAY)) {
                byte[] bytes = container.get(key, PersistentDataType.BYTE_ARRAY);
                return bytes != null ? "byte[" + bytes.length + "]" : null;
            }
            if (container.has(key, PersistentDataType.INTEGER_ARRAY)) {
                int[] ints = container.get(key, PersistentDataType.INTEGER_ARRAY);
                return ints != null ? "int[" + ints.length + "]" : null;
            }
            if (container.has(key, PersistentDataType.LONG_ARRAY)) {
                long[] longs = container.get(key, PersistentDataType.LONG_ARRAY);
                return longs != null ? "long[" + longs.length + "]" : null;
            }
        } catch (Exception e) {
            // Si hay error al obtener el valor, continuar con el siguiente tipo
        }
        
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            // Completar targets
            completions.add("player:");
            completions.add("entity:");
            completions.add("block:");
            completions.add("looking");
            
            // Agregar nombres de jugadores online
            if (sender instanceof Player) {
                plugin.getServer().getOnlinePlayers().forEach(p -> 
                    completions.add("player:" + p.getName()));
            }
        } else if (args.length == 2) {
            // Completar claves existentes si es posible
            try {
                TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
                if (targetResult.isSuccess() && targetResult.getTarget().getPersistentDataContainer() != null) {
                     PersistentDataContainer container = targetResult.getTarget().getPersistentDataContainer();
                    container.getKeys().forEach(key -> completions.add(key.toString()));
                }
            } catch (Exception e) {
                // Ignorar errores en tab completion
            }
        }
        
        return completions;
    }
}