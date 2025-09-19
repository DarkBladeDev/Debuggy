package com.darkbladedev.commands.functions.nbt;

import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.TargetResolver;
import com.darkbladedev.utils.ValidationUtils;
import de.tr7zw.changeme.nbtapi.NBTCompound;
import de.tr7zw.changeme.nbtapi.NBTEntity;
import de.tr7zw.changeme.nbtapi.NBTTileEntity;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.block.TileState;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Comando para limpiar todos los tags NBT de un target.
 * Uso: /nbt clear <target> [confirm]
 */
public class Clear implements SubcommandExecutor, TabCompletable {

    private final JavaPlugin plugin;

    public Clear(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        // Verificar permisos
        if (!ValidationUtils.hasNBTPermission(sender, "clear")) {
            sender.sendMessage("§cNo tienes permisos para usar este comando.");
            return;
        }

        // Validar argumentos mínimos
        if (!ValidationUtils.validateArgsLength(args, 1)) {
            sender.sendMessage("§cUso: /nbt clear <target> [confirm]");
            sender.sendMessage("§7Target puede ser: player:<nombre>, entity:<uuid>, block:<x,y,z[,world]>, o 'looking' para el bloque que miras");
            sender.sendMessage("§7Usa 'confirm' como segundo argumento para confirmar la operación");
            return;
        }

        // Resolver el target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
        if (!targetResult.isSuccess()) {
            sender.sendMessage("§c" + targetResult.getErrorMessage());
            return;
        }

        Object target = targetResult.getTarget();
        if (!TargetResolver.isValidNBTTarget(target)) {
            sender.sendMessage("§cEl target especificado no puede almacenar datos NBT.");
            return;
        }

        try {
            // Obtener el NBTCompound apropiado
            NBTCompound nbtCompound = getNBTCompound(target);
            if (nbtCompound == null) {
                sender.sendMessage("§cNo se pudo acceder a los datos NBT del target.");
                return;
            }

            // Obtener todas las claves antes de limpiar
            Set<String> keys = nbtCompound.getKeys();
            
            if (keys.isEmpty()) {
                sender.sendMessage("§7" + targetResult.getDescription() + " no tiene tags NBT para limpiar.");
                return;
            }

            // Verificar confirmación
            boolean confirmed = args.length >= 2 && "confirm".equalsIgnoreCase(args[1]);
            
            if (!confirmed) {
                sender.sendMessage("§e⚠ Advertencia: Esta operación eliminará TODOS los tags NBT de " + targetResult.getDescription() + ".");
                sender.sendMessage("§7Tags a eliminar: §f" + keys.size());
                sender.sendMessage("§7Para confirmar, usa: §f/nbt clear " + args[0] + " confirm");
                
                // Mostrar algunos tags como ejemplo
                sender.sendMessage("§7Ejemplos de tags que se eliminarán:");
                int count = 0;
                for (String key : keys) {
                    if (count >= 5) {
                        sender.sendMessage("§7  ... y " + (keys.size() - 5) + " más");
                        break;
                    }
                    sender.sendMessage("§7  • " + key);
                    count++;
                }
                return;
            }

            // Realizar la limpieza
            int clearedCount = 0;
            List<String> clearedKeys = new ArrayList<>(keys);
            
            for (String key : clearedKeys) {
                try {
                    nbtCompound.removeKey(key);
                    clearedCount++;
                } catch (Exception e) {
                    // Continuar con las demás claves si una falla
                }
            }
            
            if (clearedCount > 0) {
                sender.sendMessage("§a✓ Tags NBT limpiados correctamente:");
                sender.sendMessage("§7Target: §f" + targetResult.getDescription());
                sender.sendMessage("§7Tags eliminados: §f" + clearedCount + "§7/§f" + keys.size());
                
                if (clearedCount < keys.size()) {
                    sender.sendMessage("§e⚠ Algunos tags no pudieron ser eliminados.");
                }
            } else {
                sender.sendMessage("§cNo se pudieron eliminar los tags NBT.");
            }
            
        } catch (Exception e) {
            sender.sendMessage("§cError al procesar NBT: " + e.getMessage());
        }
    }

    /**
     * Obtiene el NBTCompound apropiado según el tipo de target.
     */
    @SuppressWarnings("deprecation")
    private NBTCompound getNBTCompound(Object target) {
        if (target instanceof Entity) {
            return new NBTEntity((Entity) target);
        } else if (target instanceof TileState) {
            return new NBTTileEntity((TileState) target);
        }
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            // Completar targets
            completions.addAll(getTargetCompletions(sender));
        } else if (args.length == 2) {
            // Completar confirmación
            completions.add("confirm");
        }

        return completions;
    }

    /**
     * Obtiene las completaciones de targets disponibles.
     */
    private List<String> getTargetCompletions(CommandSender sender) {
        List<String> completions = new ArrayList<>();
        
        // Agregar jugadores online
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            completions.add("player:" + player.getName());
        }
        
        // Agregar opciones de target
        completions.add("looking");
        completions.add("entity:<uuid>");
        completions.add("block:<x,y,z>");
        
        return completions;
    }
}