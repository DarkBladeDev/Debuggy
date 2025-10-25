package com.darkbladedev.utils;

import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;

import java.util.HashMap;
import java.util.Map;

/**
 * Gestor de clipboard temporal para datos PDC
 */
public class ClipboardManager {
    
    private static final Map<String, Map<NamespacedKey, Object>> clipboards = new HashMap<>();
    
    /**
     * Verifica si el sender tiene datos en su clipboard
     */
    public static boolean hasData(CommandSender sender) {
        String key = getClipboardKey(sender);
        return clipboards.containsKey(key) && !clipboards.get(key).isEmpty();
    }
    
    /**
     * Obtiene los datos del clipboard del sender
     */
    public static Map<NamespacedKey, Object> getData(CommandSender sender) {
        String key = getClipboardKey(sender);
        return clipboards.get(key);
    }
    
    /**
     * Establece datos en el clipboard del sender
     */
    public static void setData(CommandSender sender, Map<NamespacedKey, Object> data) {
        String key = getClipboardKey(sender);
        clipboards.put(key, new HashMap<>(data));
    }
    
    /**
     * Limpia el clipboard del sender
     */
    public static void clearData(CommandSender sender) {
        String key = getClipboardKey(sender);
        clipboards.remove(key);
    }
    
    /**
     * Obtiene la clave única para el clipboard del sender
     */
    private static String getClipboardKey(CommandSender sender) {
        return sender.getName();
    }
}