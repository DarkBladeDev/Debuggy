package com.darkbladedev.commands.functions.pdc;

import com.darkbladedev.Main;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.TabCompletable;
import com.darkbladedev.utils.MM;
import com.darkbladedev.utils.TargetResolver;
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
    public void execute(CommandSender sender, String[] args, Main plugin) {
        // Verificar permisos
        if (!sender.hasPermission("heartless.pdc.clear")) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <red>No tienes permisos para usar este comando."));
            return;
        }

        // Verificar argumentos mínimos
        if (args.length < 1) {
            sender.sendMessage(MM.toComponent(plugin.getPrefix() + " <gray>Uso: /pdc clear <target> [--confirm]"));
            sender.sendMessage(MM.toComponent("<gray>Ejemplos:"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc clear @s --confirm <dark_gray>- Limpia todos los datos PDC del jugador"));
            sender.sendMessage(MM.toComponent("<gray>  /pdc clear @looking_at --confirm <dark_gray>- Limpia datos del bloque/entidad"));
            return;
        }

        // Resolver el target
        TargetResolver.TargetResult targetResult = TargetResolver.resolveTarget(sender, args[0]);
        if (!targetResult.isSuccess()) {
            sender.sendMessage("<red>" + targetResult.getErrorMessage());
            return;
        }

        PersistentDataContainer container = targetResult.getTarget().getPersistentDataContainer();
        if (container == null) {
            sender.sendMessage("<red>El target especificado no puede almacenar datos PDC.");
            return;
        }

        // Obtener todas las claves antes de limpiar
        Set<NamespacedKey> keys = container.getKeys();
        
        if (keys.isEmpty()) {
            sender.sendMessage("<gray>" + targetResult.getDescription() + " no tiene datos PDC para limpiar.");
            return;
        }

        // Verificar confirmación
        boolean confirmed = args.length >= 2 && args[1].equalsIgnoreCase("confirm");
        
        if (!confirmed) {
            // Mostrar advertencia y solicitar confirmación
            sender.sendMessage("<red>⚠ ADVERTENCIA: Esta operación eliminará TODAS las claves PDC del target.");
            sender.sendMessage("<gray>Target: <white>" + targetResult.getDescription());
            sender.sendMessage("<gray>Claves a eliminar: <white>" + keys.size());
            sender.sendMessage("");
            
            // Mostrar preview de las claves que se eliminarán
            sender.sendMessage("<gray>Claves que serán eliminadas:");
            int count = 0;
            for (NamespacedKey key : keys) {
                if (count >= 10) {
                    sender.sendMessage("<gray>  ... y " + (keys.size() - count) + " más");
                    break;
                }
                sender.sendMessage("<gray>  • <white>" + key);
                count++;
            }
            
            sender.sendMessage("");
            sender.sendMessage("<yellow>Para confirmar, ejecuta: <white>/pdc clear " + args[0] + " confirm");
            return;
        }

        // Realizar la limpieza
        List<NamespacedKey> removedKeys = new ArrayList<>(keys);
        
        // Limpiar todas las claves
        for (NamespacedKey key : keys) {
            container.remove(key);
        }

        // Confirmar la operación
        sender.sendMessage("<green>✓ PDC limpiado exitosamente:");
        sender.sendMessage("<gray>Target: <white>" + targetResult.getDescription());
        sender.sendMessage("<gray>Claves eliminadas: <white>" + removedKeys.size());
        
        // Mostrar algunas de las claves eliminadas
        if (!removedKeys.isEmpty()) {
            sender.sendMessage("");
            sender.sendMessage("<gray>Claves eliminadas:");
            int count = 0;
            for (NamespacedKey key : removedKeys) {
                if (count >= 5) {
                    sender.sendMessage("<gray>  ... y " + (removedKeys.size() - count) + " más");
                    break;
                }
                sender.sendMessage("<gray>  • <white>" + key);
                count++;
            }
        }
        
        // Verificar que realmente se limpiaron todas las claves
        Set<NamespacedKey> remainingKeys = container.getKeys();
        if (!remainingKeys.isEmpty()) {
            sender.sendMessage("<gold>⚠ Advertencia: Algunas claves no pudieron ser eliminadas (" + remainingKeys.size() + " restantes)");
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