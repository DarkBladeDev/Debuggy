package com.darkbladedev.commands.functions.nbt;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;

import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.TargetResolver;
import com.darkbladedev.utils.ValidationUtils;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import de.tr7zw.changeme.nbtapi.NBT;

/**
 * Comando para cargar datos NBT desde archivos JSON
 * Uso: /nbt load <filename> <target> [key] [--overwrite]
 */
public class Load implements SubcommandExecutor, TabCompletable {

    private static final Gson GSON = new Gson();

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            // Completar nombres de archivo disponibles
            completions.addAll(Save.getSavedFiles());
        } else if (args.length == 2) {
            // Completar target
            completions.add("@hand");
            completions.add("@offhand");
            completions.add("@helmet");
            completions.add("@chestplate");
            completions.add("@leggings");
            completions.add("@boots");
            completions.add("slot:");
        } else if (args.length == 3) {
            // Completar claves disponibles en el archivo
            try {
                String filename = args[0];
                File loadFile = new File(Save.getSavesDirectory(), filename + ".json");
                if (loadFile.exists()) {
                    Map<String, Object> fileData = loadFileData(loadFile);
                    if (fileData != null && fileData.containsKey("nbt_data")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> nbtData = (Map<String, Object>) fileData.get("nbt_data");
                        completions.addAll(nbtData.keySet());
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
    public void execute(CommandSender sender, String[] args) {
        // Verificar permisos
        if (!ValidationUtils.hasNBTPermission(sender, "load")) {
            sender.sendMessage("§cNo tienes permisos para usar este comando.");
            return;
        }

        // Validar argumentos
        if (args.length < 2) {
            sender.sendMessage("§cUso: /nbt load <filename> <target> [key] [--overwrite]");
            sender.sendMessage("§7Ejemplos:");
            sender.sendMessage("§7  /nbt load backup @hand §8- Carga todos los datos NBT");
            sender.sendMessage("§7  /nbt load custom @hand display §8- Carga solo la clave 'display'");
            sender.sendMessage("§7  /nbt load template slot:0 --overwrite §8- Sobrescribe datos existentes");
            
            // Mostrar archivos disponibles
            List<String> savedFiles = Save.getSavedFiles();
            if (!savedFiles.isEmpty()) {
                sender.sendMessage("§7Archivos disponibles:");
                for (String file : savedFiles) {
                    sender.sendMessage("§7  • " + file);
                }
            } else {
                sender.sendMessage("§7No hay archivos NBT guardados.");
            }
            return;
        }

        final String filename = args[0];
        final String targetString = args[1];
        final String specificKey = Arrays.stream(args).skip(2)
                .filter(arg -> !arg.equals("--overwrite"))
                .findFirst()
                .orElse(null);
        final boolean overwrite = Arrays.stream(args).skip(2)
                .anyMatch(arg -> arg.equals("--overwrite"));

        // Verificar que el archivo existe
        File loadFile = new File(Save.getSavesDirectory(), filename + ".json");
        if (!loadFile.exists()) {
            sender.sendMessage("§cEl archivo '" + filename + ".json' no existe.");
            
            // Sugerir archivos similares
            List<String> savedFiles = Save.getSavedFiles();
            List<String> suggestions = new ArrayList<>();
            for (String file : savedFiles) {
                if (file.toLowerCase().contains(filename.toLowerCase()) || 
                    filename.toLowerCase().contains(file.toLowerCase())) {
                    suggestions.add(file);
                }
            }
            
            if (!suggestions.isEmpty()) {
                sender.sendMessage("§7¿Quisiste decir?");
                for (String suggestion : suggestions) {
                    sender.sendMessage("§7  • " + suggestion);
                }
            } else if (!savedFiles.isEmpty()) {
                sender.sendMessage("§7Archivos disponibles:");
                for (String file : savedFiles) {
                    sender.sendMessage("§7  • " + file);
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

        // Verificar que el target es un ItemStack
        if (!(targetResult.getTarget() instanceof ItemStack)) {
            sender.sendMessage("§cEl target debe ser un item válido.");
            return;
        }

        ItemStack item = (ItemStack) targetResult.getTarget();
        if (item == null || item.getType().isAir()) {
            sender.sendMessage("§cNo hay item en " + targetResult.getDescription() + ".");
            return;
        }

        try {
            // Cargar datos del archivo
            Map<String, Object> fileData = loadFileData(loadFile);
            if (fileData == null) {
                sender.sendMessage("§cError al leer el archivo. El formato puede estar corrupto.");
                return;
            }

            // Verificar estructura del archivo
            if (!fileData.containsKey("nbt_data")) {
                sender.sendMessage("§cEl archivo no contiene datos NBT válidos.");
                return;
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> nbtData = (Map<String, Object>) fileData.get("nbt_data");
            if (nbtData == null || nbtData.isEmpty()) {
                sender.sendMessage("§cEl archivo no contiene datos NBT.");
                return;
            }

            // Mostrar información del archivo
            sender.sendMessage("§7Cargando desde archivo: §f" + filename + ".json");
            if (fileData.containsKey("source")) {
                sender.sendMessage("§7Origen original: §f" + fileData.get("source"));
            }
            if (fileData.containsKey("saved_by")) {
                sender.sendMessage("§7Guardado por: §f" + fileData.get("saved_by"));
            }
            if (fileData.containsKey("timestamp")) {
                long timestamp = ((Number) fileData.get("timestamp")).longValue();
                java.util.Date date = new java.util.Date(timestamp);
                sender.sendMessage("§7Fecha: §f" + date.toString());
            }

            final int[] loadedKeys = {0};
            final int[] skippedKeys = {0};

            if (specificKey != null) {
                // Cargar clave específica
                if (!nbtData.containsKey(specificKey)) {
                    sender.sendMessage("§cLa clave '" + specificKey + "' no está en el archivo.");
                    sender.sendMessage("§7Claves disponibles:");
                    for (String key : nbtData.keySet()) {
                        sender.sendMessage("§7  - " + key);
                    }
                    return;
                }

                Object value = nbtData.get(specificKey);
                boolean success = NBT.modify(item, nbtItem -> {
                    // Verificar si ya existe y no se permite sobrescribir
                    if (nbtItem.hasTag(specificKey) && !overwrite) {
                        return false; // Indicar que no se pudo aplicar
                    }

                    return setNBTValue(nbtItem, specificKey, value);
                });

                if (!success) {
                    sender.sendMessage("§c⚠ La clave '" + specificKey + "' ya existe en " + targetResult.getDescription() + ".");
                    sender.sendMessage("§7Usa --overwrite para sobrescribir o especifica otra clave.");
                    return;
                }
                loadedKeys[0] = 1;
            } else {
                // Cargar todas las claves
                NBT.modify(item, nbtItem -> {
                    for (Map.Entry<String, Object> entry : nbtData.entrySet()) {
                        String key = entry.getKey();
                        Object value = entry.getValue();

                        // Verificar si ya existe y no se permite sobrescribir
                        if (nbtItem.hasTag(key) && !overwrite) {
                            skippedKeys[0]++;
                            continue;
                        }

                        if (setNBTValue(nbtItem, key, value)) {
                            loadedKeys[0]++;
                        } else {
                            skippedKeys[0]++;
                        }
                    }
                });
            }

            // Actualizar el item en el inventario si es necesario
            updateItemInInventory(sender, targetString, item);

            // Confirmar la operación
            sender.sendMessage("§a✓ Datos NBT cargados exitosamente:");
            sender.sendMessage("§7Destino: §f" + targetResult.getDescription());
            sender.sendMessage("§7Claves aplicadas: §f" + loadedKeys[0]);
            if (skippedKeys[0] > 0) {
                sender.sendMessage("§7Claves saltadas: §f" + skippedKeys[0] + " (usa --overwrite para sobrescribir)");
            }

            // Mostrar algunas de las claves aplicadas
            if (loadedKeys[0] > 0 && loadedKeys[0] <= 5) {
                sender.sendMessage("§7Claves aplicadas:");
                int count = 0;
                for (Map.Entry<String, Object> entry : nbtData.entrySet()) {
                    if (specificKey != null && !entry.getKey().equals(specificKey)) {
                        continue;
                    }
                    if (count >= loadedKeys[0] || count >= 5) {
                        break;
                    }
                    String value = entry.getValue().toString();
                    if (value.length() > 30) {
                        value = value.substring(0, 27) + "...";
                    }
                    sender.sendMessage("§7  • §f" + entry.getKey() + "§7: §f" + value);
                    count++;
                }
            }

        } catch (IOException e) {
            sender.sendMessage("§cError al leer el archivo: " + e.getMessage());
        } catch (Exception e) {
            sender.sendMessage("§cError al procesar datos NBT: " + e.getMessage());
        }
    }

    /**
     * Carga los datos de un archivo JSON
     */
    private Map<String, Object> loadFileData(File file) throws IOException {
        try (FileReader reader = new FileReader(file)) {
            return GSON.fromJson(reader, new TypeToken<Map<String, Object>>(){}.getType());
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Establece un valor NBT de forma segura
     */
    private boolean setNBTValue(de.tr7zw.changeme.nbtapi.iface.ReadWriteItemNBT nbtItem, String key, Object value) {
        try {
            if (value == null) {
                return false;
            }

            // Determinar el tipo y establecer el valor
            if (value instanceof String) {
                nbtItem.setString(key, (String) value);
            } else if (value instanceof Number) {
                Number num = (Number) value;
                // Gson puede deserializar números como Double por defecto
                if (num instanceof Double) {
                    Double d = (Double) num;
                    // Intentar determinar si es realmente un entero
                    if (d == d.intValue()) {
                        nbtItem.setInteger(key, d.intValue());
                    } else {
                        nbtItem.setDouble(key, d);
                    }
                } else if (num instanceof Integer) {
                    nbtItem.setInteger(key, (Integer) num);
                } else if (num instanceof Long) {
                    nbtItem.setLong(key, (Long) num);
                } else if (num instanceof Float) {
                    nbtItem.setFloat(key, (Float) num);
                } else {
                    nbtItem.setDouble(key, num.doubleValue());
                }
            } else if (value instanceof Boolean) {
                nbtItem.setBoolean(key, (Boolean) value);
            } else {
                // Para tipos complejos, establecer como string
                nbtItem.setString(key, value.toString());
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Actualiza el item en el inventario del jugador si es necesario
     */
    private void updateItemInInventory(CommandSender sender, String targetString, ItemStack item) {
        if (!(sender instanceof org.bukkit.entity.Player)) {
            return;
        }

        org.bukkit.entity.Player player = (org.bukkit.entity.Player) sender;
        
        try {
            if (targetString.equals("@hand")) {
                player.getInventory().setItemInMainHand(item);
            } else if (targetString.equals("@offhand")) {
                player.getInventory().setItemInOffHand(item);
            } else if (targetString.equals("@helmet")) {
                player.getInventory().setHelmet(item);
            } else if (targetString.equals("@chestplate")) {
                player.getInventory().setChestplate(item);
            } else if (targetString.equals("@leggings")) {
                player.getInventory().setLeggings(item);
            } else if (targetString.equals("@boots")) {
                player.getInventory().setBoots(item);
            } else if (targetString.startsWith("slot:")) {
                try {
                    int slot = Integer.parseInt(targetString.substring(5));
                    if (slot >= 0 && slot < player.getInventory().getSize()) {
                        player.getInventory().setItem(slot, item);
                    }
                } catch (NumberFormatException e) {
                    // Ignorar error de formato
                }
            }
        } catch (Exception e) {
            // Ignorar errores de actualización
        }
    }
}