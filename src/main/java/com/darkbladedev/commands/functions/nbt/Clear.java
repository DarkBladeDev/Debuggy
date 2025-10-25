package com.darkbladedev.commands.functions.nbt;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.MM;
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
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Verificar permisos
        if (!ValidationUtils.hasNBTPermission(sender, "clear")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>No tienes permisos para usar este comando.</red>"));
            return;
        }

        // Verificar argumentos
        if (args.length < 2) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>Uso: /nbt clear <target> [confirm]</red>"));
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Ejemplos:</gray>"));
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>  /nbt clear @s</gray>"));
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>  /nbt clear hand confirm</gray>"));
            return;
        }
        // Validar argumentos mínimos
        if (!ValidationUtils.validateArgsLength(args, 1)) {
            sender.sendMessage(MM.toComponent("<red>Uso: /nbt clear <target> [confirm]</red>"));
            sender.sendMessage(MM.toComponent("<gray>Target puede ser: player:<nombre>, entity:<uuid>, block:<x,y,z[,world]>, o 'looking' para el bloque que miras</gray>"));
            sender.sendMessage(MM.toComponent("<gray>Usa 'confirm' como segundo argumento para confirmar la operación</gray>"));
            return;
        }

        // Resolver el target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
        if (!targetResult.isSuccess()) {
            sender.sendMessage(MM.toComponent("<red>" + targetResult.getErrorMessage() + "</red>"));
            return;
        }

        Object target = targetResult.getTarget();
        if (!TargetResolver.isValidNBTTarget(target)) {
            sender.sendMessage(MM.toComponent("<red>El target especificado no puede almacenar datos NBT.</red>"));
            return;
        }

        try {
            // Obtener el NBTCompound apropiado
            NBTCompound nbtCompound = getNBTCompound(target);
            if (nbtCompound == null) {
                sender.sendMessage("<red>No se pudo acceder a los datos NBT del target.");
                return;
            }

            // Obtener todas las claves antes de limpiar
            Set<String> keys = nbtCompound.getKeys();
            
            if (keys.isEmpty()) {
                sender.sendMessage(MM.toComponent("<gray>" + targetResult.getDescription() + " no tiene tags NBT para limpiar.</gray>"));
                return;
            }

            // Verificar confirmación
            boolean confirmed = args.length >= 2 && "confirm".equalsIgnoreCase(args[1]);
            
            if (!confirmed) {
                sender.sendMessage(MM.toComponent("<yellow>⚠ Advertencia: Esta operación eliminará TODOS los tags NBT de " + targetResult.getDescription() + ".</yellow>"));
                sender.sendMessage(MM.toComponent("<gray>Tags a eliminar: <white>" + keys.size() + "</white></gray>"));
                sender.sendMessage(MM.toComponent("<gray>Para confirmar, usa: <white>/nbt clear " + args[0] + " confirm</white></gray>"));
                
                // Mostrar algunos tags como ejemplo
                sender.sendMessage(MM.toComponent("<gray>Ejemplos de tags que se eliminarán:</gray>"));
                int count = 0;
                for (String key : keys) {
                    if (count >= 5) {
                        sender.sendMessage(MM.toComponent("<gray>  ... y " + (keys.size() - 5) + " más</gray>"));
                        break;
                    }
                    sender.sendMessage(MM.toComponent("<gray>  • " + key + "</gray>"));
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
                sender.sendMessage(MM.toComponent("<green>✓ Tags NBT limpiados correctamente:</green>"));
                sender.sendMessage(MM.toComponent("<gray>Target: <white>" + targetResult.getDescription() + "</white></gray>"));
                sender.sendMessage(MM.toComponent("<gray>Tags eliminados: <white>" + clearedCount + "</white><gray>/</gray><white>" + keys.size() + "</white></gray>"));
                
                if (clearedCount < keys.size()) {
                    sender.sendMessage(MM.toComponent("<yellow>⚠ Algunos tags no pudieron ser eliminados.</yellow>"));
                }
            } else {
                sender.sendMessage(MM.toComponent("<red>No se pudieron eliminar los tags NBT.</red>"));
            }
            
        } catch (Exception e) {
            sender.sendMessage(MM.toComponent("<red>Error al procesar NBT: " + e.getMessage() + "</red>"));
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