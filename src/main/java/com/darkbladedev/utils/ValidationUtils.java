package com.darkbladedev.utils;

import org.bukkit.command.CommandSender;
import org.bukkit.persistence.PersistentDataType;

/**
 * Utilities for validation of permissions, arguments and data types.
 */
public class ValidationUtils {

    /**
     * Checks if the sender has the specified permission.
     */
    public static boolean hasPermission(CommandSender sender, String permission) {
        return sender.hasPermission(permission) || sender.isOp();
    }

    /**
     * Checks if the sender has permission for PDC operations.
     */
    public static boolean hasPDCPermission(CommandSender sender, String operation) {
        return hasPermission(sender, "debuggy.pdc." + operation.toLowerCase());
    }

    /**
     * Checks if the sender has permission for NBT operations.
     */
    public static boolean hasNBTPermission(CommandSender sender, String operation) {
        return hasPermission(sender, "debuggy.nbt." + operation.toLowerCase());
    }

    /**
     * Validates that arguments have the required minimum length.
     */
    public static boolean validateArgsLength(String[] args, int minLength) {
        return args.length >= minLength;
    }

    /**
     * Alias for validateArgsLength - used by unit tests.
     */
    public static boolean hasMinimumArgs(String[] args, int minLength) {
        return validateArgsLength(args, minLength);
    }

    /**
     * Validates that a key is valid (not null, not empty, correct format).
     */
    public static boolean isValidKey(String key) {
        if (key == null || key.trim().isEmpty()) {
            return false;
        }
        
        // Check that it doesn't contain problematic special characters
        // Allows letters, numbers, underscores, dots, hyphens and colons (for namespace:key)
        return key.matches("^[a-zA-Z0-9_.:/-]+$");
    }

    /**
     * Attempts to parse a value to a specific PersistentDataType type.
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
                    return value; // By default, treat as string
            }
        } catch (NumberFormatException e) {
            return null; // Invalid value for the specified type
        }
    }

    /**
     * Gets the PersistentDataType corresponding to a data type.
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
     * Validates coordinates in format "x,y,z" or "x,y,z,world".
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
     * Validates that a UUID has the correct format.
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
     * Gets the data type of a value based on its content.
     */
    public static String inferDataType(String value) {
        if (value == null) {
            return "string";
        }
        
        // Try boolean
        if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) {
            return "boolean";
        }
        
        // Try numbers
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
            // Not a number
        }
        
        return "string";
    }

    /**
     * Validates if a string represents a valid integer.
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
     * Validates if a string represents a valid decimal number.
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
     * Validates if a string represents a valid boolean value.
     */
    public static boolean isValidBoolean(String value) {
        if (value == null || value.trim().isEmpty()) {
            return false;
        }
        String trimmed = value.trim().toLowerCase();
        return trimmed.equals("true") || trimmed.equals("false");
    }

    /**
     * Validates if a filename is valid (without special characters).
     */
    public static boolean isValidFileName(String filename) {
        if (filename == null || filename.trim().isEmpty()) {
            return false;
        }
        
        // Check that it doesn't contain problematic characters for filenames
        return !filename.matches(".*[/\\\\:*?\"<>|].*") && filename.length() <= 255;
    }
}