package com.darkbladedev.utils;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.NamespacedKey;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Gestor de archivos para datos PDC
 */
public class FileManager {
    
    private static final String SAVE_DIRECTORY = "plugins/Debuggy/pdc_saves";
    private static final Gson gson = new Gson();
    
    /**
     * Carga datos PDC desde un archivo JSON
     */
    public static Map<NamespacedKey, Object> loadData(String filename) {
        File saveDir = new File(SAVE_DIRECTORY);
        if (!saveDir.exists()) {
            return null;
        }
        
        File saveFile = new File(saveDir, filename + ".json");
        if (!saveFile.exists()) {
            return null;
        }
        
        try (FileReader reader = new FileReader(saveFile)) {
            JsonElement element = JsonParser.parseReader(reader);
            if (!element.isJsonObject()) {
                return null;
            }
            
            JsonObject root = element.getAsJsonObject();
            if (!root.has("data")) {
                return null;
            }
            
            JsonObject dataObject = root.getAsJsonObject("data");
            Map<NamespacedKey, Object> result = new HashMap<>();
            
            for (Map.Entry<String, JsonElement> entry : dataObject.entrySet()) {
                NamespacedKey key = NamespacedKey.fromString(entry.getKey());
                if (key != null) {
                    Object value = parseJsonValue(entry.getValue());
                    if (value != null) {
                        result.put(key, value);
                    }
                }
            }
            
            return result;
            
        } catch (IOException e) {
            return null;
        }
    }
    
    /**
     * Convierte un JsonElement a un objeto Java apropiado
     */
    private static Object parseJsonValue(JsonElement element) {
        if (element.isJsonPrimitive()) {
            if (element.getAsJsonPrimitive().isString()) {
                return element.getAsString();
            } else if (element.getAsJsonPrimitive().isNumber()) {
                // Intentar determinar el tipo numérico
                String numStr = element.getAsString();
                if (numStr.contains(".")) {
                    return element.getAsDouble();
                } else {
                    long longVal = element.getAsLong();
                    if (longVal >= Integer.MIN_VALUE && longVal <= Integer.MAX_VALUE) {
                        return (int) longVal;
                    }
                    return longVal;
                }
            } else if (element.getAsJsonPrimitive().isBoolean()) {
                return element.getAsBoolean();
            }
        }
        return element.getAsString(); // Fallback a string
    }
}