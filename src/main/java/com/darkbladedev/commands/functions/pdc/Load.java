package com.darkbladedev.commands.functions.pdc;

import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataHolder;
import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.FileManager;
import com.darkbladedev.utils.MM;
import com.darkbladedev.utils.PDCUtils;
import com.darkbladedev.utils.TargetResolver;
import com.darkbladedev.utils.TargetResolver.TargetResult;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Comando para cargar datos PDC desde archivos JSON
 * Uso: /pdc load <filename> <target> [key] [--overwrite]
 */
public class Load implements SubcommandExecutor, TabCompletable {

    @SuppressWarnings("unused")
    private static final Gson gson = new Gson();
    private static final String SAVE_DIRECTORY = "plugins/Debuggy/pdc_saves";

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            // Completar archivos guardados
            completions.addAll(Save.getSavedFiles());
        } else if (args.length == 2) {
            // Completar target
            completions.add("@p");
            completions.add("@s");
            completions.add("@looking_at");
            completions.add("player:");
            completions.add("entity:");
            completions.add("block:");
        } else if (args.length == 3) {
            // Completar claves disponibles en el archivo
            try {
                String filename = args[0];
                File saveFile = new File(SAVE_DIRECTORY, filename + ".json");
                if (saveFile.exists()) {
                    try (FileReader reader = new FileReader(saveFile)) {
                        JsonObject saveData = JsonParser.parseReader(reader).getAsJsonObject();
                        if (saveData.has("data")) {
                            JsonObject data = saveData.getAsJsonObject("data");
                            for (String key : data.keySet()) {
                                completions.add(key);
                            }
                        }
                    }
                }
            } catch (Exception e) {
                // Ignorar errores en tab completion
            }
        } else if (args.length == 4) {
            // Completar flags
            completions.add("--overwrite");
        }
        
        return completions;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Verificar permisos
        if (!sender.hasPermission("heartless.pdc.load")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>No tienes permisos para usar este comando."));
            return;
        }

        // Verificar argumentos mínimos
        if (args.length < 2) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Uso: /pdc load <filename> <target> [key]"));
            sender.sendMessage(MM.toComponent("<gray>Ejemplos:"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc load player_data @s <dark_gray>- Carga todos los datos guardados"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc load item_data @looking_at my_plugin:data <dark_gray>- Carga una clave específica"));
            return;
        }

        String filename = args[0];
        String targetString = args[1];
        String specificKey = null;
        boolean overwrite = false;

        // Procesar argumentos adicionales
        for (int i = 2; i < args.length; i++) {
            if (args[i].equals("--overwrite")) {
                overwrite = true;
            } else if (specificKey == null) {
                specificKey = args[i];
            }
        }

        // Verificar si el archivo existe
        Map<NamespacedKey, Object> savedData = FileManager.loadData(filename);
        if (savedData == null) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>El archivo '" + filename + ".json' no existe o no se pudo cargar."));
            return;
        }

        if (savedData.isEmpty()) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>El archivo '" + filename + ".json' está vacío."));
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

        PersistentDataContainer container = targetHolder.getPersistentDataContainer();

        try {
            int loadedKeys = 0;
            int skippedKeys = 0;

            if (specificKey != null) {
                // Cargar clave específica
                NamespacedKey key = NamespacedKey.fromString(specificKey);
                if (key == null) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Clave inválida: " + specificKey));
                    return;
                }

                if (!savedData.containsKey(key)) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>La clave '" + specificKey + "' no existe en el archivo."));
                    sender.sendMessage(MM.toComponent("<gray>Claves disponibles:"));
                    for (NamespacedKey availableKey : savedData.keySet()) {
                        sender.sendMessage(MM.toComponent("<gray>  - " + availableKey.toString()));
                    }
                    return;
                }

                // Verificar si ya existe y no se permite sobrescribir
                if (container.has(key) && !overwrite) {
                    sender.sendMessage(MM.toComponent("<red>⚠ La clave '" + specificKey + "' ya existe en " + targetResult.getDescription() + "."));
                    sender.sendMessage(MM.toComponent("<gray>Usa --overwrite para sobrescribir o especifica otra clave."));
                    return;
                }

                Object value = savedData.get(key);
                if (PDCUtils.setValue(container, key, value)) {
                    loadedKeys = 1;
                } else {
                    sender.sendMessage(MM.toComponent("<red>Error al cargar la clave '" + specificKey + "'."));
                    return;
                }
            } else {
                // Cargar todas las claves
                for (Map.Entry<NamespacedKey, Object> entry : savedData.entrySet()) {
                    NamespacedKey key = entry.getKey();
                    
                    // Verificar si ya existe y no se permite sobrescribir
                    if (container.has(key) && !overwrite) {
                        sender.sendMessage(MM.toComponent("<gray>⚠ Saltando clave existente: " + key.toString() + " (usa --overwrite para sobrescribir)"));
                        skippedKeys++;
                        continue;
                    }

                    if (PDCUtils.setValue(container, key, entry.getValue())) {
                        loadedKeys++;
                    } else {
                        sender.sendMessage(MM.toComponent("<gray>⚠ Error al cargar clave: " + key.toString()));
                        skippedKeys++;
                    }
                }
            }

            // Mostrar resultado
            sender.sendMessage(MM.toComponent("<green>✓ Datos PDC cargados exitosamente:"));
            sender.sendMessage(MM.toComponent("<gray>Archivo: <white>" + filename + ".json"));
            sender.sendMessage(MM.toComponent("<gray>Target: <white>" + targetResult.getDescription()));
            sender.sendMessage(MM.toComponent("<gray>Claves cargadas: <white>" + loadedKeys));
            if (skippedKeys > 0) {
                sender.sendMessage(MM.toComponent("<gray>Claves saltadas: <white>" + skippedKeys));
            }

        } catch (Exception e) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error al cargar datos PDC: " + e.getMessage()));
            Main.getInstance().getLogger().warning("Error en PDC Load: " + e.getMessage());
        }
    }


}