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
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

/**
 * Comando para remover claves específicas del PersistentDataContainer de un target.
 * Uso: /pdc remove <target> <key>
 */
public class Remove implements SubcommandExecutor, TabCompletable {

    private final JavaPlugin plugin;

    public Remove(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Verificar permisos
        if (!sender.hasPermission("heartless.pdc.remove")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>No tienes permisos para usar este comando."));
            return;
        }

        // Verificar argumentos mínimos
        if (args.length < 2) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Uso: /pdc remove <target> <key>"));
            sender.sendMessage(MM.toComponent("<gray>Ejemplos:"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc remove @s my_plugin:data <dark_gray>- Elimina una clave específica"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc remove @looking_at custom:level <dark_gray>- Elimina datos del bloque/entidad"));
            return;
        }

        // Resolver el target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
        if (!targetResult.isSuccess()) {
            sender.sendMessage("<red>" + targetResult.getErrorMessage());
            return;
        }

        PersistentDataContainer container = targetResult.getTarget().getPersistentDataContainer();
        if (container == null) {
            sender.sendMessage("<red>El target especificado no puede almacenar datos PDC.");
            return;
        }

        // Validar y crear la clave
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

        // Verificar si la clave existe
        if (!container.has(key)) {
            sender.sendMessage("<red>La clave '" + key + "' no existe en " + targetResult.getDescription() + ".");
            return;
        }

        // Obtener información del valor antes de eliminarlo (para mostrar confirmación)
        Object oldValue = getValueFromContainer(container, key);
        String oldValueStr = oldValue != null ? oldValue.toString() : "unknown";
        String oldType = oldValue != null ? oldValue.getClass().getSimpleName() : "unknown";

        // Remover la clave
        container.remove(key);

        // Confirmar la eliminación
        sender.sendMessage("<green>✓ Clave removida exitosamente:");
        sender.sendMessage("<gray>Target: <white>" + targetResult.getDescription());
        sender.sendMessage("<gray>Key: <white>" + key);
        sender.sendMessage("<gray>Previous Type: <white>" + oldType);
        sender.sendMessage("<gray>Previous Value: <white>" + (oldValueStr.length() > 50 ? oldValueStr.substring(0, 47) + "..." : oldValueStr));
    }

    /**
     * Intenta obtener un valor del container para mostrar información antes de eliminarlo.
     */
    private Object getValueFromContainer(PersistentDataContainer container, NamespacedKey key) {
        try {
            // Probar diferentes tipos de datos
            if (container.has(key, org.bukkit.persistence.PersistentDataType.STRING)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.STRING);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.INTEGER)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.INTEGER);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.LONG)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.LONG);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.DOUBLE)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.DOUBLE);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.FLOAT)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.FLOAT);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.BOOLEAN)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.BOOLEAN);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.BYTE)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.BYTE);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.SHORT)) {
                return container.get(key, org.bukkit.persistence.PersistentDataType.SHORT);
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.BYTE_ARRAY)) {
                byte[] bytes = container.get(key, org.bukkit.persistence.PersistentDataType.BYTE_ARRAY);
                return bytes != null ? "byte[" + bytes.length + "]" : null;
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.INTEGER_ARRAY)) {
                int[] ints = container.get(key, org.bukkit.persistence.PersistentDataType.INTEGER_ARRAY);
                return ints != null ? "int[" + ints.length + "]" : null;
            }
            if (container.has(key, org.bukkit.persistence.PersistentDataType.LONG_ARRAY)) {
                long[] longs = container.get(key, org.bukkit.persistence.PersistentDataType.LONG_ARRAY);
                return longs != null ? "long[" + longs.length + "]" : null;
            }
        } catch (Exception e) {
            // Si hay error al obtener el valor, continuar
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
            // Completar claves existentes del target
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