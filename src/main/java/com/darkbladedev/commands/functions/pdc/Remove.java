package com.darkbladedev.commands.functions.pdc;

import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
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
    public void execute(CommandSender sender, String[] args) {
        // Verificar permisos
        if (!ValidationUtils.hasPDCPermission(sender, "remove")) {
            sender.sendMessage("§cNo tienes permisos para usar este comando.");
            return;
        }

        // Validar argumentos mínimos
        if (!ValidationUtils.validateArgsLength(args, 2)) {
            sender.sendMessage("§cUso: /pdc remove <target> <key>");
            sender.sendMessage("§7Target puede ser: player:<nombre>, entity:<uuid>, block:<x,y,z[,world]>, o 'looking' para el bloque que miras");
            return;
        }

        // Resolver el target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
        if (!targetResult.isSuccess()) {
            sender.sendMessage("§c" + targetResult.getErrorMessage());
            return;
        }

        PersistentDataContainer container = targetResult.getTarget().getPersistentDataContainer();
        if (container == null) {
            sender.sendMessage("§cEl target especificado no puede almacenar datos PDC.");
            return;
        }

        // Validar y crear la clave
        String keyString = args[1];
        if (!ValidationUtils.isValidKey(keyString)) {
            sender.sendMessage("§cClave inválida. Use solo letras, números, guiones y puntos.");
            return;
        }

        NamespacedKey key = NamespacedKey.fromString(keyString, plugin);
        if (key == null) {
            sender.sendMessage("§cFormato de clave inválido. Use 'namespace:key' o solo 'key'.");
            return;
        }

        // Verificar si la clave existe
        if (!container.has(key)) {
            sender.sendMessage("§cLa clave '" + key + "' no existe en " + targetResult.getDescription() + ".");
            return;
        }

        // Obtener información del valor antes de eliminarlo (para mostrar confirmación)
        Object oldValue = getValueFromContainer(container, key);
        String oldValueStr = oldValue != null ? oldValue.toString() : "unknown";
        String oldType = oldValue != null ? oldValue.getClass().getSimpleName() : "unknown";

        // Remover la clave
        container.remove(key);

        // Confirmar la eliminación
        sender.sendMessage("§a✓ Clave removida exitosamente:");
        sender.sendMessage("§7Target: §f" + targetResult.getDescription());
        sender.sendMessage("§7Key: §f" + key);
        sender.sendMessage("§7Previous Type: §f" + oldType);
        sender.sendMessage("§7Previous Value: §f" + (oldValueStr.length() > 50 ? oldValueStr.substring(0, 47) + "..." : oldValueStr));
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