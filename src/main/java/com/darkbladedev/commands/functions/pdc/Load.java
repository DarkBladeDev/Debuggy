package com.darkbladedev.commands.functions.pdc;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.TargetResolver;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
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
    public void execute(CommandSender sender, String[] args) {
        // Verificar permisos
        if (!sender.hasPermission("debuggy.pdc.load")) {
            sender.sendMessage("§cNo tienes permisos para usar este comando.");
            return;
        }

        // Validar argumentos
        if (args.length < 2) {
            sender.sendMessage("§cUso: /pdc load <filename> <target> [key] [--overwrite]");
            sender.sendMessage("§7Ejemplos:");
            sender.sendMessage("§7  /pdc load player_backup @s §8- Carga todos los datos");
            sender.sendMessage("§7  /pdc load block_data @looking_at my_plugin:data §8- Carga una clave específica");
            sender.sendMessage("§7  /pdc load backup @p --overwrite §8- Sobrescribe datos existentes");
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

        // Verificar que el archivo existe
        File saveFile = new File(SAVE_DIRECTORY, filename + ".json");
        if (!saveFile.exists()) {
            sender.sendMessage("§cEl archivo '" + filename + ".json' no existe.");
            sender.sendMessage("§7Archivos disponibles:");
            List<String> savedFiles = Save.getSavedFiles();
            if (savedFiles.isEmpty()) {
                sender.sendMessage("§7  (ninguno)");
            } else {
                for (String file : savedFiles) {
                    sender.sendMessage("§7  - " + file);
                }
            }
            return;
        }

        // Resolver target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, targetString);
        if (!targetResult.isSuccess()) {
            sender.sendMessage("§cError en target: " + targetResult.getErrorMessage());
            return;
        }

        // Obtener container
        PersistentDataContainer container = targetResult.getTarget().getPersistentDataContainer();
        if (container == null) {
            sender.sendMessage("§cEl target especificado no puede almacenar datos PDC.");
            return;
        }

        try {
            // Leer archivo
            JsonObject saveData;
            try (FileReader reader = new FileReader(saveFile)) {
                saveData = JsonParser.parseReader(reader).getAsJsonObject();
            }

            // Verificar estructura del archivo
            if (!saveData.has("data")) {
                sender.sendMessage("§cEl archivo no tiene el formato correcto (falta 'data').");
                return;
            }

            JsonObject data = saveData.getAsJsonObject("data");
            int loadedKeys = 0;
            int skippedKeys = 0;

            if (specificKey != null) {
                // Cargar clave específica
                if (!data.has(specificKey)) {
                    sender.sendMessage("§cLa clave '" + specificKey + "' no existe en el archivo.");
                    sender.sendMessage("§7Claves disponibles:");
                    for (String key : data.keySet()) {
                        sender.sendMessage("§7  - " + key);
                    }
                    return;
                }

                NamespacedKey key = NamespacedKey.fromString(specificKey);
                if (key == null) {
                    sender.sendMessage("§cClave inválida: " + specificKey);
                    return;
                }

                // Verificar si ya existe y no se permite sobrescribir
                if (container.has(key) && !overwrite) {
                    sender.sendMessage("§c⚠ La clave '" + specificKey + "' ya existe en " + targetResult.getDescription() + ".");
                    sender.sendMessage("§7Usa --overwrite para sobrescribir o especifica otra clave.");
                    return;
                }

                JsonElement valueElement = data.get(specificKey);
                if (setValue(container, key, valueElement)) {
                    loadedKeys = 1;
                } else {
                    sender.sendMessage("§cError al cargar la clave '" + specificKey + "'.");
                    return;
                }
            } else {
                // Cargar todas las claves
                for (Map.Entry<String, JsonElement> entry : data.entrySet()) {
                    String keyString = entry.getKey();
                    NamespacedKey key = NamespacedKey.fromString(keyString);
                    
                    if (key == null) {
                        sender.sendMessage("§7⚠ Saltando clave inválida: " + keyString);
                        skippedKeys++;
                        continue;
                    }

                    // Verificar si ya existe y no se permite sobrescribir
                    if (container.has(key) && !overwrite) {
                        sender.sendMessage("§7⚠ Saltando clave existente: " + keyString + " (usa --overwrite para sobrescribir)");
                        skippedKeys++;
                        continue;
                    }

                    if (setValue(container, key, entry.getValue())) {
                        loadedKeys++;
                    } else {
                        sender.sendMessage("§7⚠ Error al cargar clave: " + keyString);
                        skippedKeys++;
                    }
                }
            }

            // Mostrar información del archivo si está disponible
            if (saveData.has("metadata")) {
                JsonObject metadata = saveData.getAsJsonObject("metadata");
                sender.sendMessage("§a✓ Datos PDC cargados exitosamente:");
                sender.sendMessage("§7Archivo: §f" + filename + ".json");
                sender.sendMessage("§7Target: §f" + targetResult.getDescription());
                sender.sendMessage("§7Claves cargadas: §f" + loadedKeys);
                if (skippedKeys > 0) {
                    sender.sendMessage("§7Claves saltadas: §f" + skippedKeys);
                }
                
                if (metadata.has("saved_by")) {
                    sender.sendMessage("§7Guardado por: §f" + metadata.get("saved_by").getAsString());
                }
                if (metadata.has("saved_at")) {
                    long timestamp = metadata.get("saved_at").getAsLong();
                    sender.sendMessage("§7Fecha: §f" + new java.util.Date(timestamp));
                }
            } else {
                sender.sendMessage("§a✓ Datos cargados: " + loadedKeys + " claves");
                if (skippedKeys > 0) {
                    sender.sendMessage("§7Claves saltadas: " + skippedKeys);
                }
            }

        } catch (IOException e) {
            sender.sendMessage("§cError al leer el archivo: " + e.getMessage());
            Main.getInstance().getLogger().severe("Error al cargar PDC: " + e.getMessage());
        } catch (Exception e) {
            sender.sendMessage("§cError al procesar datos PDC: " + e.getMessage());
            Main.getInstance().getLogger().warning("Error en PDC Load: " + e.getMessage());
        }
    }

    /**
     * Establece un valor en el container desde un JsonElement
     */
    private boolean setValue(PersistentDataContainer container, NamespacedKey key, JsonElement valueElement) {
        try {
            if (valueElement.isJsonPrimitive()) {
                if (valueElement.getAsJsonPrimitive().isString()) {
                    container.set(key, PersistentDataType.STRING, valueElement.getAsString());
                    return true;
                } else if (valueElement.getAsJsonPrimitive().isNumber()) {
                    Number number = valueElement.getAsNumber();
                    
                    // Intentar determinar el tipo de número
                    if (number instanceof Integer || (number.doubleValue() == number.intValue() && number.doubleValue() >= Integer.MIN_VALUE && number.doubleValue() <= Integer.MAX_VALUE)) {
                        container.set(key, PersistentDataType.INTEGER, number.intValue());
                    } else if (number instanceof Long || (number.doubleValue() == number.longValue() && number.doubleValue() >= Long.MIN_VALUE && number.doubleValue() <= Long.MAX_VALUE)) {
                        container.set(key, PersistentDataType.LONG, number.longValue());
                    } else if (number instanceof Float) {
                        container.set(key, PersistentDataType.FLOAT, number.floatValue());
                    } else {
                        container.set(key, PersistentDataType.DOUBLE, number.doubleValue());
                    }
                    return true;
                } else if (valueElement.getAsJsonPrimitive().isBoolean()) {
                    // Guardar booleanos como byte (0 o 1)
                    container.set(key, PersistentDataType.BYTE, (byte) (valueElement.getAsBoolean() ? 1 : 0));
                    return true;
                }
            } else if (valueElement.isJsonArray()) {
                // Manejar arrays
                List<JsonElement> list = new ArrayList<>();
                valueElement.getAsJsonArray().forEach(list::add);
                
                if (!list.isEmpty()) {
                    JsonElement first = list.get(0);
                    if (first.isJsonPrimitive() && first.getAsJsonPrimitive().isNumber()) {
                        // Determinar tipo de array
                        boolean allIntegers = true;
                        boolean allLongs = true;
                        boolean allBytes = true;
                        
                        for (JsonElement element : list) {
                            if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
                                allIntegers = allLongs = allBytes = false;
                                break;
                            }
                            
                            Number num = element.getAsNumber();
                            if (num.doubleValue() != num.intValue()) {
                                allIntegers = allLongs = allBytes = false;
                            } else if (num.intValue() < Byte.MIN_VALUE || num.intValue() > Byte.MAX_VALUE) {
                                allBytes = false;
                            } else if (num.longValue() < Integer.MIN_VALUE || num.longValue() > Integer.MAX_VALUE) {
                                // Mantener como long
                            }
                        }
                        
                        if (allBytes) {
                            byte[] array = new byte[list.size()];
                            for (int i = 0; i < list.size(); i++) {
                                array[i] = list.get(i).getAsByte();
                            }
                            container.set(key, PersistentDataType.BYTE_ARRAY, array);
                            return true;
                        } else if (allIntegers) {
                            int[] array = new int[list.size()];
                            for (int i = 0; i < list.size(); i++) {
                                array[i] = list.get(i).getAsInt();
                            }
                            container.set(key, PersistentDataType.INTEGER_ARRAY, array);
                            return true;
                        } else if (allLongs) {
                            long[] array = new long[list.size()];
                            for (int i = 0; i < list.size(); i++) {
                                array[i] = list.get(i).getAsLong();
                            }
                            container.set(key, PersistentDataType.LONG_ARRAY, array);
                            return true;
                        }
                    }
                }
                
                // Si no se puede determinar el tipo, convertir a string
                container.set(key, PersistentDataType.STRING, valueElement.toString());
                return true;
            } else {
                // Para objetos JSON, convertir a string
                container.set(key, PersistentDataType.STRING, valueElement.toString());
                return true;
            }
        } catch (Exception e) {
            Main.getInstance().getLogger().warning("Error al establecer valor PDC para clave " + key + ": " + e.getMessage());
        }
        
        return false;
    }
}