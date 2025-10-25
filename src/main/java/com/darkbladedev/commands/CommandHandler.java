package com.darkbladedev.commands;

import com.darkbladedev.Main;
import com.darkbladedev.commands.nodes.*;
import com.darkbladedev.utils.MM;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CommandHandler implements CommandExecutor, TabCompleter {

    private final Map<String, CommandFunction> commands = new HashMap<>();
    @SuppressWarnings("unused")
    private final Map<String, CommandFunction> subcommands = new HashMap<>();

    public CommandHandler() {
        register("commons", new Common());
        register("nbt", new NBT());
        register("pdc", new PDC());
    }

    private void register(String name, CommandFunction function) {
        commands.put(name.toLowerCase(), function);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // Verificar permisos básicos
        if (!sender.hasPermission("heartless.use")) {
            sender.sendMessage(MM.toComponent(Main.getInstance().getPrefix() + " <red>No tienes permisos para usar este plugin."));
            return true;
        }

        // Mostrar ayuda si no hay argumentos
        if (args.length == 0) {
            sender.sendMessage(MM.toComponent(Main.getInstance().getPrefix() + " <gray>Uso: /" + label + " <group> <action> [args...]"));
            sender.sendMessage(MM.toComponent("<gray>Grupos disponibles: <white>pdc<gray>, <white>nbt<gray>, <white>commons"));
            sender.sendMessage(MM.toComponent("<gray>Usa /" + label + " <group> para ver comandos específicos"));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(MM.toComponent(Main.getInstance().getPrefix() + " <gray>Uso: /" + label + " <group> <action> [args...]"));
            return true;
        }

        String group = args[0].toLowerCase();
        String action = args[1].toLowerCase();

        CommandFunction function = commands.get(group);
        if (function == null) {
            sender.sendMessage(MM.toComponent(Main.getInstance().getPrefix() + " <red>Comando desconocido: " + group));
            return true;
        }

        SubcommandExecutor executor = function.getSubcommands().get(action);
        if (executor == null) {
            sender.sendMessage(MM.toComponent(Main.getInstance().getPrefix() + " <red>Acción desconocida: " + action));
            return true;
        }

        // Ejecutar el comando
        try {
            executor.execute(sender, Arrays.copyOfRange(args, 2, args.length), Main.getInstance());
        } catch (Exception e) {
            sender.sendMessage(MM.toComponent(Main.getInstance().getPrefix() + " <red>Error al ejecutar comando: " + e.getMessage()));
            Main.getInstance().getLogger().severe("Error ejecutando comando " + group + " " + action + ": " + e.getMessage());
            e.printStackTrace();
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            // Autocompletar grupo
            return commands.keySet().stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 2) {
            // Autocompletar acción dentro del grupo
            String group = args[0].toLowerCase();
            CommandFunction func = commands.get(group);
            if (func == null) return Collections.emptyList();

            return func.getSubcommands().keySet().stream()
                    .filter(s -> s.startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length >= 3) {
            String group = args[0].toLowerCase();
            String action = args[1].toLowerCase();
            CommandFunction func = commands.get(group);
            if (func == null) return Collections.emptyList();

            SubcommandExecutor executor = func.getSubcommands().get(action);
            if (executor instanceof TabCompletable) {
                // Si el executor soporta autocompletado custom, se lo delegamos
                // Recortamos los primeros dos argumentos (grupo y acción)
                String[] remainingArgs = new String[args.length - 2];
                System.arraycopy(args, 2, remainingArgs, 0, remainingArgs.length);
                return ((TabCompletable) executor).onTabComplete(sender, remainingArgs);
            }
        }

        return Collections.emptyList();
    }

}