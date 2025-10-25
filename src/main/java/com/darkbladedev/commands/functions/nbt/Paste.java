package com.darkbladedev.commands.functions.nbt;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.MM;
import com.darkbladedev.utils.TargetResolver;
import com.darkbladedev.utils.ValidationUtils;

import de.tr7zw.changeme.nbtapi.NBT;

/**
 * Comando para pegar datos NBT desde el cache temporal
 * Uso: /nbt paste <target> [key] [--overwrite]
 */
public class Paste implements SubcommandExecutor, TabCompletable {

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
            // Completar claves disponibles en el cache
            Map<String, Object> copiedData = Copy.getCopiedData(sender.getName());
            if (copiedData != null) {
                completions.addAll(copiedData.keySet());
            }
        } else if (args.length == 3) {
            // Completar flags
            completions.add("--overwrite");
        }
        
        return completions;
    }

    @Override
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Verificar permisos
        if (!ValidationUtils.hasNBTPermission(sender, "paste")) {
            sender.sendMessage(plugin.getPrefix() + " <red>No tienes permisos para usar este comando.");
            return;
        }

        // Validar argumentos
        if (args.length < 1) {
            sender.sendMessage(plugin.getPrefix() + " <red>Uso: /nbt paste <target> [key] [--overwrite]");
            sender.sendMessage("<gray>Ejemplos:");
            sender.sendMessage("<gray>  /nbt paste @hand <dark_gray>- Pega todos los datos NBT copiados");
            sender.sendMessage("<gray>  /nbt paste @hand display <dark_gray>- Pega solo la clave 'display'");
            sender.sendMessage("<gray>  /nbt paste slot:0 --overwrite <dark_gray>- Sobrescribe datos existentes");
            return;
        }

        // Verificar que hay datos copiados
        if (!Copy.hasCopiedData(sender.getName())) {
            sender.sendMessage(plugin.getPrefix() + " <red>No tienes datos NBT copiados. Usa /nbt copy primero.");
            return;
        }

        String targetString = args[0];
        
        // Determinar si se debe sobrescribir (final para lambda)
        final boolean overwrite = java.util.Arrays.stream(args).skip(1)
                .anyMatch(arg -> arg.equals("--overwrite"));
        
        // Determinar clave específica (final para lambda)
        final String specificKey = java.util.Arrays.stream(args).skip(1)
                .filter(arg -> !arg.equals("--overwrite"))
                .findFirst()
                .orElse(null);

        // Resolver target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, targetString);
        if (!targetResult.isSuccess()) {
            sender.sendMessage(plugin.getPrefix() + " <red>Error en target: " + targetResult.getErrorMessage());
            return;
        }

        // Verificar que el target es un ItemStack
        if (!(targetResult.getTarget() instanceof ItemStack)) {
            sender.sendMessage(plugin.getPrefix() + " <red>El target debe ser un item válido.");
            return;
        }

        ItemStack item = (ItemStack) targetResult.getTarget();
        if (item == null || item.getType().isAir()) {
            sender.sendMessage(plugin.getPrefix() + " <red>No hay item en " + targetResult.getDescription() + ".");
            return;
        }

        // Obtener datos copiados
        Map<String, Object> copiedData = Copy.getCopiedData(sender.getName());
        if (copiedData == null || copiedData.isEmpty()) {
            sender.sendMessage(plugin.getPrefix() + " <red>No hay datos NBT copiados disponibles.");
            return;
        }

        try {
            final int[] pastedKeys = {0};
            final int[] skippedKeys = {0};

            if (specificKey != null) {
                // Pegar clave específica
                if (!copiedData.containsKey(specificKey)) {
                    sender.sendMessage("<red>La clave '" + specificKey + "' no está en los datos copiados.");
                    sender.sendMessage("<gray>Claves disponibles:");
                    for (String key : copiedData.keySet()) {
                        sender.sendMessage("<gray>  - " + key);
                    }
                    return;
                }

                Object value = copiedData.get(specificKey);
                boolean success = NBT.modify(item, nbtItem -> {
                    // Verificar si ya existe y no se permite sobrescribir
                    if (nbtItem.hasTag(specificKey) && !overwrite) {
                        return false; // Indicar que no se pudo aplicar
                    }

                    return setNBTValue(nbtItem, specificKey, value);
                });

                if (!success) {
                    sender.sendMessage("<red>⚠ La clave '" + specificKey + "' ya existe en " + targetResult.getDescription() + ".");
                    sender.sendMessage("<gray>Usa --overwrite para sobrescribir o especifica otra clave.");
                    return;
                }
                pastedKeys[0] = 1;
            } else {
                // Pegar todas las claves
                NBT.modify(item, nbtItem -> {
                    for (Map.Entry<String, Object> entry : copiedData.entrySet()) {
                        String key = entry.getKey();
                        Object value = entry.getValue();

                        // Verificar si ya existe y no se permite sobrescribir
                        if (nbtItem.hasTag(key) && !overwrite) {
                            skippedKeys[0]++;
                            continue;
                        }

                        if (setNBTValue(nbtItem, key, value)) {
                            pastedKeys[0]++;
                        } else {
                            skippedKeys[0]++;
                        }
                    }
                });
            }

            // Actualizar el item en el inventario si es necesario
            updateItemInInventory(sender, targetString, item);

            // Confirmar la operación
            sender.sendMessage("<green>✓ Datos NBT pegados exitosamente:");
            sender.sendMessage("<gray>Destino: <white>" + targetResult.getDescription());
            sender.sendMessage("<gray>Claves aplicadas: <white>" + pastedKeys[0]);
            if (skippedKeys[0] > 0) {
                sender.sendMessage("<gray>Claves saltadas: <white>" + skippedKeys[0] + " (usa --overwrite para sobrescribir)");
            }

            // Mostrar algunas de las claves aplicadas
            if (pastedKeys[0] > 0 && pastedKeys[0] <= 5) {
                sender.sendMessage("<gray>Claves aplicadas:");
                int count = 0;
                for (Map.Entry<String, Object> entry : copiedData.entrySet()) {
                    if (specificKey != null && !entry.getKey().equals(specificKey)) {
                        continue;
                    }
                    if (count >= pastedKeys[0] || count >= 5) {
                        break;
                    }
                    String value = entry.getValue().toString();
                    if (value.length() > 30) {
                        value = value.substring(0, 27) + "...";
                    }
                    sender.sendMessage("<gray>  • <white>" + entry.getKey() + "<gray>: <white>" + value);
                    count++;
                }
            }

        } catch (Exception e) {
            sender.sendMessage("<red>Error al aplicar datos NBT: " + e.getMessage());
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
            } else if (value instanceof Integer) {
                nbtItem.setInteger(key, (Integer) value);
            } else if (value instanceof Long) {
                nbtItem.setLong(key, (Long) value);
            } else if (value instanceof Double) {
                nbtItem.setDouble(key, (Double) value);
            } else if (value instanceof Float) {
                nbtItem.setFloat(key, (Float) value);
            } else if (value instanceof Boolean) {
                nbtItem.setBoolean(key, (Boolean) value);
            } else if (value instanceof Byte) {
                nbtItem.setByte(key, (Byte) value);
            } else if (value instanceof Short) {
                nbtItem.setShort(key, (Short) value);
            } else if (value instanceof byte[]) {
                nbtItem.setByteArray(key, (byte[]) value);
            } else if (value instanceof int[]) {
                nbtItem.setIntArray(key, (int[]) value);
            } else {
                // Para tipos complejos, convertir a string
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