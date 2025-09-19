package com.darkbladedev.commands.nodes;

import java.util.HashMap;
import java.util.Map;

import com.darkbladedev.commands.CommandFunction;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.functions.pdc.*;
import com.darkbladedev.Main;

public class PDC implements CommandFunction {

    private final Map<String, SubcommandExecutor> subcommands = new HashMap<>();

    public PDC() {
        // Comandos básicos implementados
        subcommands.put("get", new Get(Main.getInstance()));
        subcommands.put("set", new Set(Main.getInstance()));
        subcommands.put("remove", new Remove(Main.getInstance()));
        subcommands.put("list", new List(Main.getInstance()));
        subcommands.put("clear", new Clear(Main.getInstance()));
        
        // Comandos avanzados implementados
        subcommands.put("copy", new Copy());
        subcommands.put("paste", new Paste());
        subcommands.put("save", new Save());
        subcommands.put("load", new Load());
    }

    @Override
    public Map<String, SubcommandExecutor> getSubcommands() {
        return subcommands;
    }

}
