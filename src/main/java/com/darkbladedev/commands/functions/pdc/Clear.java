package com.darkbladedev.commands.functions.pdc;

import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.TargetResolver;
import com.darkbladedev.utils.ValidationUtils;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Comando para limpiar todas las claves del PersistentDataContainer de un target.
 * Uso: /pdc clear <target> [confirm]
 */
public class Clear implements SubcommandExecutor, TabCompletable {

    private final JavaPlugin plugin;

    public Clear(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        // Verificar permisos
        if (!ValidationUtils.hasPDCPermission(sender, "clear")) {
            sender.sendMessage("§cNo tienes permisos para usar este comando.");
            return;
        }

        // Validar argumentos mínimos
        if (!ValidationUtils.validateArgsLength(args, 1)) {
            sender.sendMessage("§cUso: /pdc clear <target> [confirm]");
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

        PersistentDataContainer container = targetResult.getTarget().getPersistentDataContainer();
        if (container == null) {
            sender.sendMessage("§cEl target especificado no puede almacenar datos PDC.");
            return;
        }

        // Obtener todas las claves antes de limpiar
        Set<NamespacedKey> keys = container.getKeys();
        
        if (keys.isEmpty()) {
            sender.sendMessage("§7" + targetResult.getDescription() + " no tiene datos PDC para limpiar.");
            return;
        }

        // Verificar confirmación
        boolean confirmed = args.length >= 2 && args[1].equalsIgnoreCase("confirm");
        
        if (!confirmed) {
            // Mostrar advertencia y solicitar confirmación
            sender.sendMessage("§c⚠ ADVERTENCIA: Esta operación eliminará TODAS las claves PDC del target.");
            sender.sendMessage("§7Target: §f" + targetResult.getDescription());
            sender.sendMessage("§7Claves a eliminar: §f" + keys.size());
            sender.sendMessage("");
            
            // Mostrar preview de las claves que se eliminarán
            sender.sendMessage("§7Claves que serán eliminadas:");
            int count = 0;
            for (NamespacedKey key : keys) {
                if (count >= 10) {
                    sender.sendMessage("§7  ... y " + (keys.size() - count) + " más");
                    break;
                }
                sender.sendMessage("§7  • §f" + key);
                count++;
            }
            
            sender.sendMessage("");
            sender.sendMessage("§ePara confirmar, ejecuta: §f/pdc clear " + args[0] + " confirm");
            return;
        }

        // Realizar la limpieza
        List<NamespacedKey> removedKeys = new ArrayList<>(keys);
        
        // Limpiar todas las claves
        for (NamespacedKey key : keys) {
            container.remove(key);
        }

        // Confirmar la operación
        sender.sendMessage("§a✓ PDC limpiado exitosamente:");
        sender.sendMessage("§7Target: §f" + targetResult.getDescription());
        sender.sendMessage("§7Claves eliminadas: §f" + removedKeys.size());
        
        // Mostrar algunas de las claves eliminadas
        if (!removedKeys.isEmpty()) {
            sender.sendMessage("");
            sender.sendMessage("§7Claves eliminadas:");
            int count = 0;
            for (NamespacedKey key : removedKeys) {
                if (count >= 5) {
                    sender.sendMessage("§7  ... y " + (removedKeys.size() - count) + " más");
                    break;
                }
                sender.sendMessage("§7  • §f" + key);
                count++;
            }
        }
        
        // Verificar que realmente se limpiaron todas las claves
        Set<NamespacedKey> remainingKeys = container.getKeys();
        if (!remainingKeys.isEmpty()) {
            sender.sendMessage("§6⚠ Advertencia: Algunas claves no pudieron ser eliminadas (" + remainingKeys.size() + " restantes)");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            // Completar targets
            completions.add("player:");
            completions.add("entity:");
            completions.add("block:");
            completions.add("looking");
            
            // Agregar nombres de jugadores online
            if (sender instanceof Player) {
                plugin.getServer().getOnlinePlayers().forEach(p -> 
                    completions.add("player:" + p.getName()));
            }
        } else if (args.length == 2) {
            // Completar confirmación
            completions.add("confirm");
        }
        
        return completions;
    }
}