package com.darkbladedev.commands.functions.pdc;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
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
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

/**
 * Comando para guardar datos PDC en archivos JSON
 * Uso: /pdc save <target> <filename> [key]
 */
public class Save implements SubcommandExecutor, TabCompletable {

    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private static final String SAVE_DIRECTORY = "plugins/Debuggy/pdc_saves";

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
            // Sugerir nombres de archivo
            completions.add("backup_" + System.currentTimeMillis());
            completions.add("player_data");
            completions.add("entity_data");
            completions.add("block_data");
        } else if (args.length == 3) {
            // Completar claves PDC disponibles del target
            try {
                TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
                if (targetResult.isSuccess()) {
                    PersistentDataContainer container = targetResult.getTarget().getPersistentDataContainer();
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
        if (!sender.hasPermission("heartless.pdc.save")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>No tienes permisos para usar este comando."));
            return;
        }

        // Verificar argumentos mínimos
        if (args.length < 2) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Uso: /pdc save <target> <filename> [key]"));
            sender.sendMessage(MM.toComponent("<gray>Ejemplos:"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc save @s player_data <dark_gray>- Guarda todos los datos PDC"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc save @looking_at item_data my_plugin:data <dark_gray>- Guarda una clave específica"));
            return;
        }

        String targetString = args[0];
        String filename = args[1];
        String specificKey = args.length > 2 ? args[2] : null;

        // Validar nombre de archivo
        if (!isValidFilename(filename)) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Nombre de archivo inválido. Solo se permiten letras, números, guiones y guiones bajos."));
            return;
        }

        // Resolver target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, targetString);
        if (!targetResult.isSuccess()) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error en target: " + targetResult.getErrorMessage()));
            return;
        }

        // Obtener container
        PersistentDataContainer container = targetResult.getTarget().getPersistentDataContainer();
        if (container == null) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>El target especificado no puede almacenar datos PDC."));
            return;
        }

        try {
            // Crear directorio si no existe
            File saveDir = new File(SAVE_DIRECTORY);
            if (!saveDir.exists()) {
                saveDir.mkdirs();
            }

            // Preparar datos para guardar
            Map<String, Object> dataToSave = new HashMap<>();
            int savedKeys = 0;

            if (specificKey != null) {
                // Guardar clave específica
                NamespacedKey key = NamespacedKey.fromString(specificKey);
                if (key == null) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Clave inválida: " + specificKey));
                    return;
                }

                if (!container.has(key)) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>La clave '" + specificKey + "' no existe en " + targetResult.getDescription() + "."));
                    return;
                }

                Object value = getValue(container, key);
                if (value != null) {
                    dataToSave.put(key.toString(), value);
                    savedKeys = 1;
                } else {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error al obtener el valor de la clave '" + specificKey + "'."));
                    return;
                }
            } else {
                // Guardar todas las claves
                Set<NamespacedKey> keys = container.getKeys();
                
                if (keys.isEmpty()) {
                    sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>" + targetResult.getDescription() + " no tiene datos PDC para guardar."));
                    return;
                }

                for (NamespacedKey key : keys) {
                    Object value = getValue(container, key);
                    if (value != null) {
                        dataToSave.put(key.toString(), value);
                        savedKeys++;
                    }
                }
            }

            // Crear metadata
            JsonObject saveData = new JsonObject();
            JsonObject metadata = new JsonObject();
            metadata.addProperty("saved_by", sender.getName());
            metadata.addProperty("saved_at", System.currentTimeMillis());
            metadata.addProperty("target_type", targetResult.getTarget().getClass().getSimpleName());
            metadata.addProperty("target_description", targetResult.getDescription());
            metadata.addProperty("keys_count", savedKeys);
            
            saveData.add("metadata", metadata);
            saveData.add("data", gson.toJsonTree(dataToSave));

            // Guardar archivo
            File saveFile = new File(saveDir, filename + ".json");
            
            // Verificar si el archivo ya existe
            if (saveFile.exists()) {
                sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>⚠ El archivo '" + filename + ".json' ya existe."));
                sender.sendMessage(MM.toComponent("<gray>¿Deseas sobrescribirlo? Usa /pdc save " + targetString + " " + filename + "_" + System.currentTimeMillis() + " para crear uno nuevo."));
                return;
            }

            try (FileWriter writer = new FileWriter(saveFile)) {
                gson.toJson(saveData, writer);
            }

            // Confirmar la operación
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <green>✓ Datos PDC guardados exitosamente:"));
            sender.sendMessage(MM.toComponent("<gray>Target: <white>" + targetResult.getDescription()));
            sender.sendMessage(MM.toComponent("<gray>Archivo: <white>" + saveFile.getName()));
            sender.sendMessage(MM.toComponent("<gray>Claves guardadas: <white>" + savedKeys));
            sender.sendMessage(MM.toComponent("<gray>Ruta: <white>" + saveFile.getAbsolutePath()));
            sender.sendMessage(MM.toComponent("<gray>Usa /pdc load " + filename + " <target> para restaurar los datos."));

        } catch (IOException e) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error al guardar el archivo: " + e.getMessage()));
            Main.getInstance().getLogger().severe("Error al guardar PDC: " + e.getMessage());
        } catch (Exception e) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Error al procesar datos PDC: " + e.getMessage()));
            Main.getInstance().getLogger().warning("Error en PDC Save: " + e.getMessage());
        }
    }

    /**
     * Obtiene un valor del container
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
            byte[] array = container.get(key, PersistentDataType.BYTE_ARRAY);
            // Convertir a lista para JSON
            List<Integer> list = new ArrayList<>();
            for (byte b : array) {
                list.add((int) b);
            }
            return list;
        }
        if (container.has(key, PersistentDataType.INTEGER_ARRAY)) {
            int[] array = container.get(key, PersistentDataType.INTEGER_ARRAY);
            // Convertir a lista para JSON
            List<Integer> list = new ArrayList<>();
            for (int i : array) {
                list.add(i);
            }
            return list;
        }
        if (container.has(key, PersistentDataType.LONG_ARRAY)) {
            long[] array = container.get(key, PersistentDataType.LONG_ARRAY);
            // Convertir a lista para JSON
            List<Long> list = new ArrayList<>();
            for (long l : array) {
                list.add(l);
            }
            return list;
        }
        return null;
    }

    /**
     * Valida si un nombre de archivo es válido
     */
    private boolean isValidFilename(String filename) {
        if (filename == null || filename.trim().isEmpty()) {
            return false;
        }
        
        // Solo permitir letras, números, guiones y guiones bajos
        return filename.matches("^[a-zA-Z0-9_-]+$") && filename.length() <= 50;
    }

    /**
     * Obtiene la lista de archivos guardados
     */
    public static List<String> getSavedFiles() {
        List<String> files = new ArrayList<>();
        File saveDir = new File(SAVE_DIRECTORY);
        
        if (saveDir.exists() && saveDir.isDirectory()) {
            File[] fileList = saveDir.listFiles((dir, name) -> name.endsWith(".json"));
            if (fileList != null) {
                for (File file : fileList) {
                    String name = file.getName();
                    files.add(name.substring(0, name.length() - 5)); // Remover .json
                }
            }
        }
        
        return files;
    }
}