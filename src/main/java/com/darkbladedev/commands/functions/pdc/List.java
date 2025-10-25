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
import java.util.Set;

/**
 * Comando para listar todas las claves del PersistentDataContainer de un target.
 * Uso: /pdc list <target> [filter]
 */
public class List implements SubcommandExecutor, TabCompletable {

    private final JavaPlugin plugin;

    public List(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Verificar permisos
        if (!ValidationUtils.hasPDCPermission(sender, "list")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>No tienes permisos para usar este comando."));
            return;
        }

        // Validar argumentos mínimos
        if (!ValidationUtils.validateArgsLength(args, 1)) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Uso: /pdc list <target> [filter]"));
            sender.sendMessage(MM.toComponent("<gray>Target puede ser: player:<nombre>, entity:<uuid>, block:<x,y,z[,world]>, o 'looking' para el bloque que miras"));
            sender.sendMessage(MM.toComponent("<gray>Filter: filtro opcional para buscar claves específicas"));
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

        // Obtener filtro si se proporciona
        String filter = args.length >= 2 ? args[1].toLowerCase() : null;

        // Obtener todas las claves
        Set<NamespacedKey> keys = container.getKeys();
        
        if (keys.isEmpty()) {
            sender.sendMessage("<gray>" + targetResult.getDescription() + " no tiene datos PDC almacenados.");
            return;
        }

        // Filtrar claves si se especifica un filtro
        java.util.List<NamespacedKey> filteredKeys = new ArrayList<>();
        for (NamespacedKey key : keys) {
            if (filter == null || key.toString().toLowerCase().contains(filter)) {
                filteredKeys.add(key);
            }
        }

        if (filteredKeys.isEmpty()) {
            sender.sendMessage("<gray>No se encontraron claves que coincidan con el filtro '" + filter + "' en " + targetResult.getDescription() + ".");
            return;
        }

        // Mostrar resultados
        sender.sendMessage("<green>=== PDC Keys ====");
        sender.sendMessage("<gray>Target: <white>" + targetResult.getDescription());
        if (filter != null) {
            sender.sendMessage("<gray>Filter: <white>" + filter);
            sender.sendMessage("<gray>Matching keys: <white>" + filteredKeys.size() + "<gray>/<white>" + keys.size());
        } else {
            sender.sendMessage("<gray>Total keys: <white>" + keys.size());
        }
        sender.sendMessage("");

        // Agrupar por namespace para mejor organización
        java.util.Map<String, java.util.List<NamespacedKey>> keysByNamespace = new java.util.HashMap<>();
        for (NamespacedKey key : filteredKeys) {
            String namespace = key.getNamespace();
            keysByNamespace.computeIfAbsent(namespace, k -> new ArrayList<>()).add(key);
        }

        // Mostrar claves agrupadas por namespace
        for (java.util.Map.Entry<String, java.util.List<NamespacedKey>> entry : keysByNamespace.entrySet()) {
            String namespace = entry.getKey();
            java.util.List<NamespacedKey> namespaceKeys = entry.getValue();
            
            sender.sendMessage("<gold>" + namespace + "<gray>: (" + namespaceKeys.size() + " keys)");
            
            for (NamespacedKey key : namespaceKeys) {
                String keyInfo = getKeyInfo(container, key);
                sender.sendMessage("  <gray>• <white>" + key.getKey() + " <gray>" + keyInfo);
            }
            
            if (keysByNamespace.size() > 1) {
                sender.sendMessage(""); // Separador entre namespaces
            }
        }

        // Mostrar comandos útiles
        sender.sendMessage("");
        sender.sendMessage("<gray>Comandos útiles:");
        sender.sendMessage("<gray>• <white>/pdc get " + args[0] + " <key> <gray>- Ver valor específico");
        sender.sendMessage("<gray>• <white>/pdc remove " + args[0] + " <key> <gray>- Eliminar clave");
        sender.sendMessage("<gray>• <white>/pdc clear " + args[0] + " <gray>- Eliminar todas las claves");
    }

    /**
     * Obtiene información adicional sobre una clave (tipo y preview del valor).
     */
    private String getKeyInfo(PersistentDataContainer container, NamespacedKey key) {
        try {
            // Determinar el tipo y obtener un preview del valor
            if (container.has(key, PersistentDataType.STRING)) {
                String value = container.get(key, PersistentDataType.STRING);
                String preview = value != null && value.length() > 20 ? value.substring(0, 17) + "..." : value;
                return "(String: \"" + preview + "\")"; 
            }
            if (container.has(key, PersistentDataType.INTEGER)) {
                Integer value = container.get(key, PersistentDataType.INTEGER);
                return "(Integer: " + value + ")";
            }
            if (container.has(key, PersistentDataType.LONG)) {
                Long value = container.get(key, PersistentDataType.LONG);
                return "(Long: " + value + ")";
            }
            if (container.has(key, PersistentDataType.DOUBLE)) {
                Double value = container.get(key, PersistentDataType.DOUBLE);
                return "(Double: " + value + ")";
            }
            if (container.has(key, PersistentDataType.FLOAT)) {
                Float value = container.get(key, PersistentDataType.FLOAT);
                return "(Float: " + value + ")";
            }
            if (container.has(key, PersistentDataType.BOOLEAN)) {
                Boolean value = container.get(key, PersistentDataType.BOOLEAN);
                return "(Boolean: " + value + ")";
            }
            if (container.has(key, PersistentDataType.BYTE)) {
                Byte value = container.get(key, PersistentDataType.BYTE);
                return "(Byte: " + value + ")";
            }
            if (container.has(key, PersistentDataType.SHORT)) {
                Short value = container.get(key, PersistentDataType.SHORT);
                return "(Short: " + value + ")";
            }
            if (container.has(key, PersistentDataType.BYTE_ARRAY)) {
                byte[] value = container.get(key, PersistentDataType.BYTE_ARRAY);
                return "(ByteArray[" + (value != null ? value.length : 0) + "])";
            }
            if (container.has(key, PersistentDataType.INTEGER_ARRAY)) {
                int[] value = container.get(key, PersistentDataType.INTEGER_ARRAY);
                return "(IntArray[" + (value != null ? value.length : 0) + "])";
            }
            if (container.has(key, PersistentDataType.LONG_ARRAY)) {
                long[] value = container.get(key, PersistentDataType.LONG_ARRAY);
                return "(LongArray[" + (value != null ? value.length : 0) + "])";
            }
        } catch (Exception e) {
            return "(Error reading value)";
        }
        
        return "(Unknown type)";
    }

    @Override
    public java.util.List<String> onTabComplete(CommandSender sender, String[] args) {
        java.util.List<String> completions = new ArrayList<>();
        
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
            // Sugerir filtros comunes
            completions.add("minecraft:");
            completions.add(plugin.getName().toLowerCase() + ":");
            completions.add("custom");
            completions.add("player");
            completions.add("data");
        }
        
        return completions;
    }
}