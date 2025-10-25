package com.darkbladedev.utils;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataHolder;
import org.bukkit.util.RayTraceResult;

import java.util.Optional;
import java.util.UUID;

/**
 * Utility to resolve different types of targets (players, entities, blocks)
 * that can store data in PersistentDataContainer or NBT.
 */
public class TargetResolver {

    /**
     * Result of target resolution.
     */
    public static class TargetResult {
        private final PersistentDataHolder target;
        private final String description;
        private final boolean success;
        private final String errorMessage;

        private TargetResult(PersistentDataHolder target, String description, boolean success, String errorMessage) {
            this.target = target;
            this.description = description;
            this.success = success;
            this.errorMessage = errorMessage;
        }

        public static TargetResult success(PersistentDataHolder target, String description) {
            return new TargetResult(target, description, true, null);
        }

        public static TargetResult failure(String errorMessage) {
            return new TargetResult(null, null, false, errorMessage);
        }

        public PersistentDataHolder getTarget() {
            return target;
        }

        public String getDescription() {
            return description;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getErrorMessage() {
            return errorMessage;
        }
    }

    /**
     * Resolves a target based on a text string.
     * Supported formats:
     * - "player:name" or "player:uuid"
     * - "entity:uuid"
     * - "block:x,y,z" or "block:x,y,z,world"
     * - "looking" (what the player is looking at)
     * 
     * @param sender The CommandSender executing the command
     * @param targetString String describing the target
     * @return TargetResult with the resolution result
     */
    public static TargetResult resolveTarget(CommandSender sender, String targetString) {
        if (targetString.equals("looking")) {
            return resolveLookingAtResult(sender);
        }
        
        // Special cases for the sender
        if (targetString.equals("me") || targetString.equals("@s")) {
            if (sender instanceof Player) {
                return TargetResult.success((Player) sender, getTargetDescription((Player) sender));
            } else {
                return TargetResult.failure("Only players can use 'me' or '@s'");
            }
        }
        
        String[] parts = targetString.split(":", 2);
        if (parts.length != 2) {
            return TargetResult.failure("Invalid target format. Use: player:name, entity:uuid, block:x,y,z or looking");
        }
        
        String type = parts[0].toLowerCase();
        String identifier = parts[1];
        
        switch (type) {
            case "player":
                return resolvePlayerResult(identifier);
            case "entity":
                return resolveEntityResult(identifier);
            case "block":
                return resolveBlockResult(sender, identifier);
            default:
                return TargetResult.failure("Unknown target type: " + type);
        }
    }

    /**
     * Resolves a target based on the provided type and identifier.
     * 
     * @param sender The CommandSender executing the command
     * @param targetType Target type: "player", "entity", "block", "looking"
     * @param identifier Target identifier (name, UUID, coordinates)
     * @return Optional with the found PersistentDataHolder
     */
    public static Optional<PersistentDataHolder> resolveTarget(CommandSender sender, String targetType, String identifier) {
        switch (targetType.toLowerCase()) {
            case "player":
                return resolvePlayer(identifier);
            case "entity":
                return resolveEntity(identifier);
            case "block":
                return resolveBlock(sender, identifier);
            case "looking":
                return resolveLookingAt(sender);
            default:
                return Optional.empty();
        }
    }

    /**
     * Resuelve un jugador por nombre o UUID.
     */
    private static Optional<PersistentDataHolder> resolvePlayer(String identifier) {
        Player player;
        
        // Intentar por UUID primero
        try {
            UUID uuid = UUID.fromString(identifier);
            player = Bukkit.getPlayer(uuid);
        } catch (IllegalArgumentException e) {
            // Si no es UUID, buscar por nombre
            player = Bukkit.getPlayer(identifier);
        }
        
        return Optional.ofNullable(player);
    }

    /**
     * Resuelve una entidad por UUID.
     */
    private static Optional<PersistentDataHolder> resolveEntity(String identifier) {
        try {
            UUID uuid = UUID.fromString(identifier);
            for (World world : Bukkit.getWorlds()) {
                for (Entity entity : world.getEntities()) {
                    if (entity.getUniqueId().equals(uuid)) {
                        return Optional.of(entity);
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            // UUID inválido
        }
        return Optional.empty();
    }

    /**
     * Resuelve un bloque por coordenadas (x,y,z,world).
     */
    private static Optional<PersistentDataHolder> resolveBlock(CommandSender sender, String identifier) {
        String[] parts = identifier.split(",");
        if (parts.length < 3) {
            return Optional.empty();
        }

        try {
            int x = Integer.parseInt(parts[0]);
            int y = Integer.parseInt(parts[1]);
            int z = Integer.parseInt(parts[2]);
            
            World world;
            if (parts.length >= 4) {
                world = Bukkit.getWorld(parts[3]);
                if (world == null) {
                    return Optional.empty();
                }
            } else if (sender instanceof Player) {
                world = ((Player) sender).getWorld();
            } else {
                return Optional.empty();
            }

            Block block = world.getBlockAt(x, y, z);
            if (block.getState() instanceof TileState) {
                return Optional.of((TileState) block.getState());
            }
        } catch (NumberFormatException e) {
            // Coordenadas inválidas
        }
        return Optional.empty();
    }

    /**
     * Resuelve el target al que está mirando el jugador.
     */
    private static Optional<PersistentDataHolder> resolveLookingAt(CommandSender sender) {
        if (!(sender instanceof Player)) {
            return Optional.empty();
        }

        Player player = (Player) sender;
        RayTraceResult result = player.rayTraceBlocks(10.0);
        
        if (result != null && result.getHitBlock() != null) {
            Block block = result.getHitBlock();
            if (block.getState() instanceof TileState) {
                return Optional.of((TileState) block.getState());
            }
        }
        
        // Si no hay bloque, buscar entidades
        RayTraceResult entityResult = player.getWorld().rayTraceEntities(
            player.getEyeLocation(), 
            player.getEyeLocation().getDirection(), 
            10.0,
            entity -> !entity.equals(player)
        );
        
        if (entityResult != null && entityResult.getHitEntity() != null) {
            return Optional.of(entityResult.getHitEntity());
        }
        
        return Optional.empty();
    }

    /**
     * Obtiene una descripción legible del target.
     */
    public static String getTargetDescription(PersistentDataHolder target) {
        if (target instanceof Player) {
            Player player = (Player) target;
            return "Jugador: " + player.getName() + " (" + player.getUniqueId() + ")";
        } else if (target instanceof Entity) {
            Entity entity = (Entity) target;
            return "Entidad: " + entity.getType() + " (" + entity.getUniqueId() + ")";
        } else if (target instanceof TileState) {
            TileState tileState = (TileState) target;
            Location loc = tileState.getLocation();
            return "Bloque: " + tileState.getType() + " en (" + 
                   loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")";
        }
        return "Target desconocido";
    }

    /**
     * Verifica si un target es válido para operaciones PDC.
     */
    public static boolean isValidPDCTarget(Object target) {
        return target instanceof PersistentDataHolder;
    }

    /**
     * Verifica si un target es válido para operaciones NBT.
     */
    public static boolean isValidNBTTarget(Object target) {
        return target instanceof Entity || target instanceof TileState;
    }

    // Métodos que devuelven TargetResult
    
    private static TargetResult resolvePlayerResult(String identifier) {
        Optional<PersistentDataHolder> result = resolvePlayer(identifier);
        if (result.isPresent()) {
            return TargetResult.success(result.get(), getTargetDescription(result.get()));
        } else {
            return TargetResult.failure("Jugador no encontrado: " + identifier);
        }
    }
    
    private static TargetResult resolveEntityResult(String identifier) {
        Optional<PersistentDataHolder> result = resolveEntity(identifier);
        if (result.isPresent()) {
            return TargetResult.success(result.get(), getTargetDescription(result.get()));
        } else {
            return TargetResult.failure("Entidad no encontrada: " + identifier);
        }
    }
    
    private static TargetResult resolveBlockResult(CommandSender sender, String identifier) {
        Optional<PersistentDataHolder> result = resolveBlock(sender, identifier);
        if (result.isPresent()) {
            return TargetResult.success(result.get(), getTargetDescription(result.get()));
        } else {
            return TargetResult.failure("Bloque no encontrado o no válido: " + identifier);
        }
    }
    
    private static TargetResult resolveLookingAtResult(CommandSender sender) {
        Optional<PersistentDataHolder> result = resolveLookingAt(sender);
        if (result.isPresent()) {
            return TargetResult.success(result.get(), getTargetDescription(result.get()));
        } else {
            return TargetResult.failure("No se encontró un target válido en la dirección de la mirada");
        }
    }
}