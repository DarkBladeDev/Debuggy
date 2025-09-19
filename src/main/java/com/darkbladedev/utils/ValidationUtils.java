package com.darkbladedev.utils;

import org.bukkit.command.CommandSender;
import org.bukkit.persistence.PersistentDataType;

/**
 * Utilidades para validación de permisos, argumentos y tipos de datos.
 */
public class ValidationUtils {

    /**
     * Verifica si el sender tiene el permiso especificado.
     */
    public static boolean hasPermission(CommandSender sender, String permission) {
        return sender.hasPermission(permission) || sender.isOp();
    }

    /**
     * Verifica si el sender tiene permiso para operaciones PDC.
     */
    public static boolean hasPDCPermission(CommandSender sender, String operation) {
        return hasPermission(sender, "debuggy.pdc." + operation.toLowerCase());
    }

    /**
     * Verifica si el sender tiene permiso para operaciones NBT.
     */
    public static boolean hasNBTPermission(CommandSender sender, String operation) {
        return hasPermission(sender, "debuggy.nbt." + operation.toLowerCase());
    }

    /**
     * Valida que los argumentos tengan la longitud mínima requerida.
     */
    public static boolean validateArgsLength(String[] args, int minLength) {
        return args.length >= minLength;
    }

    /**
     * Alias para validateArgsLength - usado por las pruebas unitarias.
     */
    public static boolean hasMinimumArgs(String[] args, int minLength) {
        return validateArgsLength(args, minLength);
    }

    /**
     * Valida que una clave sea válida (no nula, no vacía, formato correcto).
     */
    public static boolean isValidKey(String key) {
        if (key == null || key.trim().isEmpty()) {
            return false;
        }
        
        // Verificar que no contenga caracteres especiales problemáticos
        // Permite letras, números, guiones bajos, puntos, guiones y dos puntos (para namespace:key)
        return key.matches("^[a-zA-Z0-9_.:/-]+$");
    }

    /**
     * Intenta parsear un valor a un tipo específico de PersistentDataType.
     */
    public static Object parseValue(String value, String type) {
        try {
            switch (type.toLowerCase()) {
                case "string":
                    return value;
                case "int":
                case "integer":
                    return Integer.parseInt(value);
                case "long":
                    return Long.parseLong(value);
                case "double":
                    return Double.parseDouble(value);
                case "float":
                    return Float.parseFloat(value);
                case "boolean":
                case "bool":
                    return Boolean.parseBoolean(value);
                case "byte":
                    return Byte.parseByte(value);
                case "short":
                    return Short.parseShort(value);
                default:
                    return value; // Por defecto, tratar como string
            }
        } catch (NumberFormatException e) {
            return null; // Valor inválido para el tipo especificado
        }
    }

    /**
     * Obtiene el PersistentDataType correspondiente a un tipo de dato.
     */
    @SuppressWarnings("unchecked")
    public static <T> PersistentDataType<T, T> getPersistentDataType(String type) {
        switch (type.toLowerCase()) {
            case "string":
                return (PersistentDataType<T, T>) PersistentDataType.STRING;
            case "int":
            case "integer":
                return (PersistentDataType<T, T>) PersistentDataType.INTEGER;
            case "long":
                return (PersistentDataType<T, T>) PersistentDataType.LONG;
            case "double":
                return (PersistentDataType<T, T>) PersistentDataType.DOUBLE;
            case "float":
                return (PersistentDataType<T, T>) PersistentDataType.FLOAT;
            case "boolean":
            case "bool":
                return (PersistentDataType<T, T>) PersistentDataType.BOOLEAN;
            case "byte":
                return (PersistentDataType<T, T>) PersistentDataType.BYTE;
            case "short":
                return (PersistentDataType<T, T>) PersistentDataType.SHORT;
            default:
                return (PersistentDataType<T, T>) PersistentDataType.STRING;
        }
    }

    /**
     * Valida coordenadas en formato "x,y,z" o "x,y,z,world".
     */
    public static boolean isValidCoordinates(String coords) {
        if (coords == null || coords.trim().isEmpty()) {
            return false;
        }
        
        String[] parts = coords.split(",");
        if (parts.length < 3 || parts.length > 4) {
            return false;
        }
        
        try {
            Integer.parseInt(parts[0].trim());
            Integer.parseInt(parts[1].trim());
            Integer.parseInt(parts[2].trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Valida que un UUID tenga el formato correcto.
     */
    public static boolean isValidUUID(String uuid) {
        if (uuid == null || uuid.trim().isEmpty()) {
            return false;
        }
        
        try {
            java.util.UUID.fromString(uuid);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Obtiene el tipo de dato de un valor basado en su contenido.
     */
    public static String inferDataType(String value) {
        if (value == null) {
            return "string";
        }
        
        // Intentar boolean
        if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) {
            return "boolean";
        }
        
        // Intentar números
        try {
            if (value.contains(".")) {
                Double.parseDouble(value);
                return "double";
            } else {
                long longValue = Long.parseLong(value);
                if (longValue >= Integer.MIN_VALUE && longValue <= Integer.MAX_VALUE) {
                    return "int";
                } else {
                    return "long";
                }
            }
        } catch (NumberFormatException e) {
            // No es un número
        }
        
        return "string";
    }

    /**
     * Valida si una cadena representa un número entero válido.
     */
    public static boolean isValidInteger(String value) {
        if (value == null || value.trim().isEmpty()) {
            return false;
        }
        try {
            Integer.parseInt(value.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Valida si una cadena representa un número decimal válido.
     */
    public static boolean isValidDouble(String value) {
        if (value == null || value.trim().isEmpty()) {
            return false;
        }
        try {
            Double.parseDouble(value.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Valida si una cadena representa un valor booleano válido.
     */
    public static boolean isValidBoolean(String value) {
        if (value == null || value.trim().isEmpty()) {
            return false;
        }
        String trimmed = value.trim().toLowerCase();
        return trimmed.equals("true") || trimmed.equals("false");
    }

    /**
     * Valida si un nombre de archivo es válido (sin caracteres especiales).
     */
    public static boolean isValidFileName(String filename) {
        if (filename == null || filename.trim().isEmpty()) {
            return false;
        }
        
        // Verificar que no contenga caracteres problemáticos para nombres de archivo
        return !filename.matches(".*[/\\\\:*?\"<>|].*") && filename.length() <= 255;
    }
}