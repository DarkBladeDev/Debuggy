package com.darkbladedev.commands.functions.nbt;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.TargetResolver;
import com.darkbladedev.utils.ValidationUtils;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import de.tr7zw.changeme.nbtapi.NBT;
import de.tr7zw.changeme.nbtapi.iface.ReadableItemNBT;
import java.util.Arrays;

/**
 * Command to save NBT data to JSON files
 * Usage: /nbt save <target> <filename> [key] [--overwrite]
 */
public class Save implements SubcommandExecutor, TabCompletable {

    private static final File NBT_SAVES_DIR = new File("plugins/Debuggy/nbt-saves");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    static {
        // Crear directorio si no existe
        if (!NBT_SAVES_DIR.exists()) {
            NBT_SAVES_DIR.mkdirs();
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            // Completar target
            completions.add("@hand");
            completions.add("@offhand");
            completions.add("@helmet");
            completions.add("@chestplate");
            completions.add("@leggings");
            completions.add("@boots");
            completions.add("slot:");
        } else if (args.length == 2) {
            // Completar nombres de archivo existentes
            File[] files = NBT_SAVES_DIR.listFiles((dir, name) -> name.endsWith(".json"));
            if (files != null) {
                for (File file : files) {
                    String name = file.getName();
                    completions.add(name.substring(0, name.length() - 5)); // Remover .json
                }
            }
            // Sugerir algunos nombres comunes
            completions.add("backup");
            completions.add("template");
            completions.add("custom");
        } else if (args.length == 3) {
            // Completar claves NBT disponibles
            try {
                TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
                if (targetResult.isSuccess() && targetResult.getTarget() instanceof ItemStack) {
                    ItemStack item = (ItemStack) targetResult.getTarget();
                    if (item != null && !item.getType().isAir()) {
                        NBT.get(item, nbtItem -> {
                            completions.addAll(nbtItem.getKeys());
                            return null;
                        });
                    }
                }
            } catch (Exception e) {
                // Ignorar errores en tab completion
            }
            completions.add("--overwrite");
        } else if (args.length == 4) {
            // Completar flags
            completions.add("--overwrite");
        }
        
        return completions;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Verificar permisos
        if (!ValidationUtils.hasNBTPermission(sender, "save")) {
            sender.sendMessage(plugin.getPrefix() + " <red>You don't have permission to use this command.");
            return;
        }

        // Validar argumentos
        if (args.length < 2) {
            sender.sendMessage(plugin.getPrefix() + " <red>Usage: /nbt save <target> <filename> [key] [--overwrite]");
            sender.sendMessage("<gray>Examples:");
            sender.sendMessage("<gray>  /nbt save @hand backup <dark_gray>- Saves all NBT data");
            sender.sendMessage("<gray>  /nbt save @hand custom display <dark_gray>- Saves only the 'display' key");
            sender.sendMessage("<gray>  /nbt save slot:0 template --overwrite <dark_gray>- Overwrites existing file");
            return;
        }

        final String targetString = args[0];
        final String filename = args[1];
        final String specificKey = Arrays.stream(args).skip(2)
                .filter(arg -> !arg.equals("--overwrite"))
                .findFirst()
                .orElse(null);
        final boolean overwrite = Arrays.stream(args).skip(2)
                .anyMatch(arg -> arg.equals("--overwrite"));

        // Validar nombre de archivo
        if (!isValidFilename(filename)) {
            sender.sendMessage(plugin.getPrefix() + " <red>Invalid filename. Only letters, numbers, hyphens and underscores are allowed.");
            return;
        }

        // Resolver target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, targetString);
        if (!targetResult.isSuccess()) {
            sender.sendMessage(plugin.getPrefix() + " <red>Target error: " + targetResult.getErrorMessage());
            return;
        }

        // Verificar que el target es un ItemStack
        if (!(targetResult.getTarget() instanceof ItemStack)) {
            sender.sendMessage(plugin.getPrefix() + " <red>The target must be a valid item.");
            return;
        }

        ItemStack item = (ItemStack) targetResult.getTarget();
        if (item == null || item.getType().isAir()) {
            sender.sendMessage(plugin.getPrefix() + " <red>No item in " + targetResult.getDescription() + ".");
            return;
        }

        // Verificar archivo existente
        File saveFile = new File(NBT_SAVES_DIR, filename + ".json");
        if (saveFile.exists() && !overwrite) {
            sender.sendMessage(plugin.getPrefix() + " <red>⚠ The file '" + filename + ".json' already exists.");
            sender.sendMessage("<gray>Use --overwrite to overwrite or choose another name.");
            return;
        }

        try {
            // Extraer datos NBT
            Map<String, Object> nbtData = NBT.get(item, nbtItem -> {
                Map<String, Object> data = new HashMap<>();
                
                if (specificKey != null) {
                    // Guardar clave específica
                    if (nbtItem.hasTag(specificKey)) {
                        Object value = getNBTValue(nbtItem, specificKey);
                        if (value != null) {
                            data.put(specificKey, value);
                        }
                    }
                } else {
                    // Guardar todas las claves
                    for (String key : nbtItem.getKeys()) {
                        Object value = getNBTValue(nbtItem, key);
                        if (value != null) {
                            data.put(key, value);
                        }
                    }
                }
                
                return data;
            });

            if (nbtData == null || nbtData.isEmpty()) {
                if (specificKey != null) {
                    sender.sendMessage("<red>The key '" + specificKey + "' does not exist in " + targetResult.getDescription() + ".");
                } else {
                    sender.sendMessage("<red>No NBT data in " + targetResult.getDescription() + ".");
                }
                return;
            }

            // Crear estructura de datos para guardar
            Map<String, Object> saveData = new HashMap<>();
            saveData.put("timestamp", System.currentTimeMillis());
            saveData.put("source", targetResult.getDescription());
            saveData.put("item_type", item.getType().name());
            saveData.put("saved_by", sender.getName());
            saveData.put("nbt_data", nbtData);

            // Guardar en archivo JSON
            try (FileWriter writer = new FileWriter(saveFile)) {
                GSON.toJson(saveData, writer);
            }

            // Confirmar la operación
            sender.sendMessage("<green>✓ NBT data saved successfully:");
            sender.sendMessage("<gray>File: <white>" + filename + ".json");
            sender.sendMessage("<gray>Source: <white>" + targetResult.getDescription());
            sender.sendMessage("<gray>Keys saved: <white>" + nbtData.size());
            
            if (specificKey != null) {
                sender.sendMessage("<gray>Specific key: <white>" + specificKey);
            }

            // Mostrar algunas de las claves guardadas
            if (nbtData.size() <= 5) {
                sender.sendMessage("<gray>Saved keys:");
                for (Map.Entry<String, Object> entry : nbtData.entrySet()) {
                    String value = entry.getValue().toString();
                    if (value.length() > 30) {
                        value = value.substring(0, 27) + "...";
                    }
                    sender.sendMessage("<gray>  • <white>" + entry.getKey() + "<gray>: <white>" + value);
                }
            }

            sender.sendMessage("<gray>Full path: <white>" + saveFile.getAbsolutePath());

        } catch (IOException e) {
            sender.sendMessage("<red>Error saving file: " + e.getMessage());
        } catch (Exception e) {
            sender.sendMessage("<red>Error processing NBT data: " + e.getMessage());
        }
    }

    /**
     * Gets an NBT value safely
     */
    private Object getNBTValue(ReadableItemNBT nbtItem, String key) {
        try {
            // Intentar obtener como diferentes tipos
            if (nbtItem.hasTag(key)) {
                // Primero intentar como tipos primitivos
                try {
                    return nbtItem.getString(key);
                } catch (Exception e1) {
                    try {
                        return nbtItem.getInteger(key);
                    } catch (Exception e2) {
                        try {
                            return nbtItem.getLong(key);
                        } catch (Exception e3) {
                            try {
                                return nbtItem.getDouble(key);
                            } catch (Exception e4) {
                                try {
                                    return nbtItem.getFloat(key);
                                } catch (Exception e5) {
                                    try {
                                        return nbtItem.getBoolean(key);
                                    } catch (Exception e6) {
                                        try {
                                            return nbtItem.getByte(key);
                                        } catch (Exception e7) {
                                            try {
                                                return nbtItem.getShort(key);
                                            } catch (Exception e8) {
                                                // Como último recurso, devolver indicador de datos complejos
                                                return "<complex_nbt_data>";
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Validates that the filename is safe
     */
    private boolean isValidFilename(String filename) {
        if (filename == null || filename.trim().isEmpty()) {
            return false;
        }
        
        // Solo permitir letras, números, guiones y guiones bajos
        return filename.matches("^[a-zA-Z0-9_-]+$") && filename.length() <= 50;
    }

    /**
     * Gets the list of saved files
     */
    public static List<String> getSavedFiles() {
        List<String> files = new ArrayList<>();
        File[] fileArray = NBT_SAVES_DIR.listFiles((dir, name) -> name.endsWith(".json"));
        if (fileArray != null) {
            for (File file : fileArray) {
                String name = file.getName();
                files.add(name.substring(0, name.length() - 5)); // Remove .json
            }
        }
        return files;
    }

    /**
     * Gets the save directory
     */
    public static File getSavesDirectory() {
        return NBT_SAVES_DIR;
    }
}