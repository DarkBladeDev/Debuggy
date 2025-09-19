package com.darkbladedev.commands.nodes;

import java.util.HashMap;
import java.util.Map;

import com.darkbladedev.commands.CommandFunction;
import com.darkbladedev.commands.SubcommandExecutor;
import com.darkbladedev.commands.functions.nbt.*;
import com.darkbladedev.Main;

public class NBT implements CommandFunction {

    private final Map<String, SubcommandExecutor> subcommands = new HashMap<>();

    public NBT() {
        // Comandos básicos implementados
        subcommands.put("get", new Get()); // Mantener la implementación existente por ahora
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
