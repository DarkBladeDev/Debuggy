package com.darkbladedev.commands.functions.pdc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataHolder;
import org.bukkit.persistence.PersistentDataType;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.ClipboardManager;
import com.darkbladedev.utils.MM;
import com.darkbladedev.utils.TargetResolver;
import com.darkbladedev.utils.TargetResolver.TargetResult;

/**
 * Comando para pegar datos PDC desde el clipboard a un target
 * Uso: /pdc paste <target> [key] [--overwrite]
 */
public class Paste implements SubcommandExecutor, TabCompletable {

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            // Completar target
            completions.add("@p");
            completions.add("@s");
            completions.add("@looking_at");
            completions.add("player:");
            completions.add("entity:");
            completions.add("block:");
        } else if (args.length == 2) {
            // Completar claves disponibles en el clipboard
            Map<NamespacedKey, Object> cachedData = Copy.getCachedData(sender.getName());
            if (cachedData != null && !cachedData.isEmpty()) {
                for (NamespacedKey key : cachedData.keySet()) {
                    completions.add(key.toString());
                }
            }
            completions.add("--overwrite");
        } else if (args.length == 3) {
            completions.add("--overwrite");
        }
        
        return completions;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Verificar permisos
        if (!sender.hasPermission("heartless.pdc.paste")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>No tienes permisos para usar este comando."));
            return;
        }

        // Verificar argumentos mínimos
        if (args.length < 1) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Uso: /pdc paste <target> [key]"));
            sender.sendMessage(MM.toComponent("<gray>Ejemplos:"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc paste @s <dark_gray>- Pega todos los datos del clipboard a ti"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc paste @looking_at my_plugin:data <dark_gray>- Pega una clave específica"));
            return;
        }

        String targetString = args[0];
        String specificKey = null;
        boolean overwrite = false;

        // Procesar argumentos adicionales
        for (int i = 1; i < args.length; i++) {
            if (args[i].equals("--overwrite")) {
                overwrite = true;
            } else if (specificKey == null) {
                specificKey = args[i];
            }
        }

        // Verificar si hay datos en el clipboard
        if (!ClipboardManager.hasData(sender)) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>No tienes datos en tu clipboard. Usa /pdc copy primero."));
            return;
        }

        // Resolver target
        TargetResult targetResult = TargetResolver.resolveTarget(sender, targetString);
        if (!targetResult.isSuccess()) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error en target: " + targetResult.getErrorMessage()));
            return;
        }

        // Verificar que el target pueda almacenar PDC
        PersistentDataHolder targetHolder = targetResult.getTarget();
        if (targetHolder == null) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>El target no puede almacenar datos PDC."));
            return;
        }

        try {
            Map<NamespacedKey, Object> clipboardData = ClipboardManager.getData(sender);
            PersistentDataContainer container = targetHolder.getPersistentDataContainer();
            
            int pastedKeys = 0;
            int skippedKeys = 0;
            List<String> conflicts = new ArrayList<>();

            if (specificKey != null) {
                // Pegar clave específica
                NamespacedKey key = NamespacedKey.fromString(specificKey);
                if (key == null) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Clave inválida: " + specificKey));
                    return;
                }

                if (!clipboardData.containsKey(key)) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>La clave '" + specificKey + "' no está en tu clipboard."));
                    sender.sendMessage(MM.toComponent("<gray>Claves disponibles: " + String.join(", ", 
                        clipboardData.keySet().stream().map(NamespacedKey::toString).toArray(String[]::new))));
                    return;
                }

                if (container.has(key) && !overwrite) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>La clave '" + specificKey + "' ya existe en " + targetResult.getDescription() + "."));
                    sender.sendMessage(MM.toComponent("<gray>Usa --overwrite para sobrescribir o /pdc remove para eliminarla primero."));
                    return;
                }

                if (pasteValue(container, key, clipboardData.get(key))) {
                    pastedKeys = 1;
                } else {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error al pegar la clave '" + specificKey + "'."));
                    return;
                }
            } else {
                // Pegar todas las claves
                for (Map.Entry<NamespacedKey, Object> entry : clipboardData.entrySet()) {
                    NamespacedKey key = entry.getKey();
                    Object value = entry.getValue();

                    if (container.has(key) && !overwrite) {
                        skippedKeys++;
                        conflicts.add(key.toString());
                        continue;
                    }

                    if (pasteValue(container, key, value)) {
                        pastedKeys++;
                    } else {
                        skippedKeys++;
                    }
                }
            }

            // Mostrar resultados
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <green>✓ Datos PDC pegados exitosamente:"));
            sender.sendMessage(MM.toComponent("<gray>Target: <white>" + targetResult.getDescription()));
            sender.sendMessage(MM.toComponent("<gray>Claves pegadas: <white>" + pastedKeys));
            
            if (skippedKeys > 0) {
                sender.sendMessage(MM.toComponent("<gray>Claves omitidas: <white>" + skippedKeys));
                if (!conflicts.isEmpty()) {
                    sender.sendMessage(MM.toComponent("<gray>Conflictos (usa --overwrite): <white>" + String.join(", ", conflicts)));
                }
            }

            if (pastedKeys > 0) {
                sender.sendMessage(MM.toComponent("<gray>Tip: Usa /pdc list " + targetString + " para ver los datos pegados."));
            }

        } catch (Exception e) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error al pegar datos PDC: " + e.getMessage()));
            Main.getInstance().getLogger().warning("Error en PDC Paste: " + e.getMessage());
        }
    }

    /**
     * Pega un valor específico en el container
     */
    private boolean pasteValue(PersistentDataContainer container, NamespacedKey key, Object value) {
        try {
            if (value instanceof String) {
                container.set(key, PersistentDataType.STRING, (String) value);
                return true;
            }
            if (value instanceof Integer) {
                container.set(key, PersistentDataType.INTEGER, (Integer) value);
                return true;
            }
            if (value instanceof Long) {
                container.set(key, PersistentDataType.LONG, (Long) value);
                return true;
            }
            if (value instanceof Double) {
                container.set(key, PersistentDataType.DOUBLE, (Double) value);
                return true;
            }
            if (value instanceof Float) {
                container.set(key, PersistentDataType.FLOAT, (Float) value);
                return true;
            }
            if (value instanceof Byte) {
                container.set(key, PersistentDataType.BYTE, (Byte) value);
                return true;
            }
            if (value instanceof Short) {
                container.set(key, PersistentDataType.SHORT, (Short) value);
                return true;
            }
            if (value instanceof byte[]) {
                container.set(key, PersistentDataType.BYTE_ARRAY, (byte[]) value);
                return true;
            }
            if (value instanceof int[]) {
                container.set(key, PersistentDataType.INTEGER_ARRAY, (int[]) value);
                return true;
            }
            if (value instanceof long[]) {
                container.set(key, PersistentDataType.LONG_ARRAY, (long[]) value);
                return true;
            }
            
            return false;
        } catch (Exception e) {
            return false;
        }
    }
}