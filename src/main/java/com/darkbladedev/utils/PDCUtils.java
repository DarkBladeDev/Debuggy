package com.darkbladedev.utils;

import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Utilidades para trabajar con PersistentDataContainer
 */
public class PDCUtils {
    
    /**
     * Establece un valor en el PersistentDataContainer
     * @param container El contenedor PDC
     * @param key La clave NamespacedKey
     * @param value El valor a establecer
     * @return true si se estableció correctamente, false en caso contrario
     */
    public static boolean setValue(PersistentDataContainer container, NamespacedKey key, Object value) {
        try {
            if (value instanceof String) {
                container.set(key, PersistentDataType.STRING, (String) value);
            } else if (value instanceof Integer) {
                container.set(key, PersistentDataType.INTEGER, (Integer) value);
            } else if (value instanceof Long) {
                container.set(key, PersistentDataType.LONG, (Long) value);
            } else if (value instanceof Double) {
                container.set(key, PersistentDataType.DOUBLE, (Double) value);
            } else if (value instanceof Float) {
                container.set(key, PersistentDataType.FLOAT, (Float) value);
            } else if (value instanceof Byte) {
                container.set(key, PersistentDataType.BYTE, (Byte) value);
            } else if (value instanceof Short) {
                container.set(key, PersistentDataType.SHORT, (Short) value);
            } else if (value instanceof Boolean) {
                container.set(key, PersistentDataType.BYTE, (byte) ((Boolean) value ? 1 : 0));
            } else if (value instanceof byte[]) {
                container.set(key, PersistentDataType.BYTE_ARRAY, (byte[]) value);
            } else if (value instanceof int[]) {
                container.set(key, PersistentDataType.INTEGER_ARRAY, (int[]) value);
            } else if (value instanceof long[]) {
                container.set(key, PersistentDataType.LONG_ARRAY, (long[]) value);
            } else {
                // Convertir a string como fallback
                container.set(key, PersistentDataType.STRING, value.toString());
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * Obtiene un valor del PersistentDataContainer
     * @param container El contenedor PDC
     * @param key La clave NamespacedKey
     * @return El valor encontrado o null si no existe
     */
    public static Object getValue(PersistentDataContainer container, NamespacedKey key) {
        try {
            // Intentar diferentes tipos de datos
            if (container.has(key, PersistentDataType.STRING)) {
                return container.get(key, PersistentDataType.STRING);
            } else if (container.has(key, PersistentDataType.INTEGER)) {
                return container.get(key, PersistentDataType.INTEGER);
            } else if (container.has(key, PersistentDataType.LONG)) {
                return container.get(key, PersistentDataType.LONG);
            } else if (container.has(key, PersistentDataType.DOUBLE)) {
                return container.get(key, PersistentDataType.DOUBLE);
            } else if (container.has(key, PersistentDataType.FLOAT)) {
                return container.get(key, PersistentDataType.FLOAT);
            } else if (container.has(key, PersistentDataType.BYTE)) {
                return container.get(key, PersistentDataType.BYTE);
            } else if (container.has(key, PersistentDataType.SHORT)) {
                return container.get(key, PersistentDataType.SHORT);
            } else if (container.has(key, PersistentDataType.BYTE_ARRAY)) {
                return container.get(key, PersistentDataType.BYTE_ARRAY);
            } else if (container.has(key, PersistentDataType.INTEGER_ARRAY)) {
                return container.get(key, PersistentDataType.INTEGER_ARRAY);
            } else if (container.has(key, PersistentDataType.LONG_ARRAY)) {
                return container.get(key, PersistentDataType.LONG_ARRAY);
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}