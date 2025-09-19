package com.darkbladedev.utils;

import com.darkbladedev.BaseTest;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.Mock;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias para las utilidades del sistema.
 * Cubre TargetResolver y ValidationUtils.
 */
class UtilsTest extends BaseTest {

    @Mock
    private World world;
    
    @Mock
    private Block block;
    
    @Mock
    private Chest tileState; // Chest implements TileState
    
    @Mock
    private Entity entity;
    
    @Mock
    private Player targetPlayer;
    
    @BeforeEach
    @Override
    protected void setUp() {
        super.setUp();
        
        // Configurar mocks básicos
        when(player.getWorld()).thenReturn(world);
        when(targetPlayer.getName()).thenReturn("TestTarget");
        when(targetPlayer.getUniqueId()).thenReturn(UUID.randomUUID());
        
        // Configurar TileState mock
        Location mockLocation = new Location(world, 10, 64, 20);
        when(tileState.getLocation()).thenReturn(mockLocation);
        when(tileState.getType()).thenReturn(Material.CHEST);
        
        // Configurar Block mock para devolver TileState
        when(block.getState()).thenReturn(tileState);
    }
    
    @AfterEach
    @Override
    protected void tearDown() {
        super.tearDown();
    }
    
    @Test
    @DisplayName("TargetResolver - Debería resolver jugador por nombre")
    void testResolvePlayerByName() {
        // Arrange
        String targetName = "TestTarget";
        bukkit.when(() -> Bukkit.getPlayer(targetName)).thenReturn(targetPlayer);
        
        // Act
        TargetResolver.TargetResult result = TargetResolver.resolveTarget(player, "player:" + targetName);
        
        // Assert
        assertNotNull(result, "El resultado no debería ser null");
        assertEquals(targetPlayer, result.getTarget(), "El target debería ser el jugador correcto");
        assertTrue(result.getDescription().contains("TestTarget"), "La descripción debería contener el nombre del jugador");
    }
    
    @Test
    @DisplayName("TargetResolver - Debería resolver 'me' como el sender")
    void testResolveMeTarget() {
        // Act
        TargetResolver.TargetResult result = TargetResolver.resolveTarget(player, "me");
        
        // Assert
        assertNotNull(result, "El resultado no debería ser null");
        assertEquals(player, result.getTarget(), "El target debería ser el sender");
        assertTrue(result.getDescription().contains("TestPlayer"), "La descripción debería contener el nombre del sender");
    }
    
    @Test
    @DisplayName("TargetResolver - Debería resolver '@s' como el sender")
    void testResolveSelfTarget() {
        // Act
        TargetResolver.TargetResult result = TargetResolver.resolveTarget(player, "@s");
        
        // Assert
        assertNotNull(result, "El resultado no debería ser null");
        assertEquals(player, result.getTarget(), "El target debería ser el sender");
        assertTrue(result.getDescription().contains("TestPlayer"), "La descripción debería contener el nombre del sender");
    }
    
    @Test
    @DisplayName("TargetResolver - Debería manejar jugador no encontrado")
    void testResolveNonExistentPlayer() {
        // Arrange
        String targetName = "NonExistentPlayer";
        bukkit.when(() -> Bukkit.getPlayer(targetName)).thenReturn(null);
        
        // Act
        TargetResolver.TargetResult result = TargetResolver.resolveTarget(player, "player:" + targetName);
        
        // Assert
        assertNotNull(result, "El resultado no debería ser null");
        assertFalse(result.isSuccess(), "El resultado debería indicar fallo");
        assertTrue(result.getErrorMessage().contains("no encontrado"), "El mensaje de error debería indicar que no se encontró");
    }
    
    @Test
    @DisplayName("TargetResolver - Debería manejar coordenadas de bloque")
    void testResolveBlockCoordinates() {
        // Arrange
        String coordinates = "10,64,20";
        when(world.getBlockAt(10, 64, 20)).thenReturn(block);
        
        // Act
        TargetResolver.TargetResult result = TargetResolver.resolveTarget(player, "block:" + coordinates);
        
        // Assert
        assertNotNull(result, "El resultado no debería ser null");
        assertTrue(result.isSuccess(), "El resultado debería ser exitoso");
        assertNotNull(result.getTarget(), "El target no debería ser null");
        assertEquals(tileState, result.getTarget(), "El target debería ser el mock de TileState");
    }
    
    @Test
    @DisplayName("TargetResolver - Debería manejar coordenadas inválidas")
    void testResolveInvalidCoordinates() {
        // Arrange
        String invalidCoordinates = "invalid,coords,here";
        
        // Act
        TargetResolver.TargetResult result = TargetResolver.resolveTarget(player, "block:" + invalidCoordinates);
        
        // Assert
        assertNotNull(result, "El resultado no debería ser null");
        assertFalse(result.isSuccess(), "El resultado debería indicar fallo");
        assertTrue(result.getErrorMessage().contains("no encontrado") || result.getErrorMessage().contains("no válido"), "El mensaje de error debería indicar bloque no encontrado o no válido");
    }
    
    @Test
    @DisplayName("TargetResolver - Debería resolver UUID")
    void testResolvePlayerByUUID() {
        // Arrange
        UUID targetUUID = targetPlayer.getUniqueId();
        String uuidString = targetUUID.toString();
        bukkit.when(() -> Bukkit.getPlayer(targetUUID)).thenReturn(targetPlayer);
        
        // Act
        TargetResolver.TargetResult result = TargetResolver.resolveTarget(player, "player:" + uuidString);
        
        // Assert
        assertNotNull(result, "El resultado no debería ser null");
        assertEquals(targetPlayer, result.getTarget(), "El target debería ser el jugador correcto");
        assertTrue(result.getDescription().contains("TestTarget"), "La descripción debería contener el nombre del jugador");
    }
    
    @Test
    @DisplayName("ValidationUtils - Debería validar permisos correctamente")
    void testValidatePermissions() {
        // Arrange
        String permission = "debuggy.test.permission";
        when(player.hasPermission(permission)).thenReturn(true);
        
        // Act
        boolean hasPermission = ValidationUtils.hasPermission(player, permission);
        
        // Assert
        assertTrue(hasPermission, "El jugador debería tener el permiso");
        verify(player).hasPermission(permission);
    }
    
    @Test
    @DisplayName("ValidationUtils - Debería rechazar permisos faltantes")
    void testValidatePermissionsDenied() {
        // Arrange
        String permission = "debuggy.test.permission";
        when(player.hasPermission(permission)).thenReturn(false);
        
        // Act
        boolean hasPermission = ValidationUtils.hasPermission(player, permission);
        
        // Assert
        assertFalse(hasPermission, "El jugador no debería tener el permiso");
        verify(player).hasPermission(permission);
    }
    
    @Test
    @DisplayName("ValidationUtils - Debería validar argumentos mínimos")
    void testValidateMinimumArguments() {
        // Arrange
        String[] args = {"arg1", "arg2", "arg3"};
        int minRequired = 2;
        
        // Act
        boolean isValid = ValidationUtils.hasMinimumArgs(args, minRequired);
        
        // Assert
        assertTrue(isValid, "Los argumentos deberían ser suficientes");
    }
    
    @Test
    @DisplayName("ValidationUtils - Debería rechazar argumentos insuficientes")
    void testValidateInsufficientArguments() {
        // Arrange
        String[] args = {"arg1"};
        int minRequired = 3;
        
        // Act
        boolean isValid = ValidationUtils.hasMinimumArgs(args, minRequired);
        
        // Assert
        assertFalse(isValid, "Los argumentos deberían ser insuficientes");
    }
    
    @Test
    @DisplayName("ValidationUtils - Debería validar números enteros")
    void testValidateInteger() {
        // Test casos válidos
        assertTrue(ValidationUtils.isValidInteger("123"), "'123' debería ser un entero válido");
        assertTrue(ValidationUtils.isValidInteger("-456"), "'-456' debería ser un entero válido");
        assertTrue(ValidationUtils.isValidInteger("0"), "'0' debería ser un entero válido");
        
        // Test casos inválidos
        assertFalse(ValidationUtils.isValidInteger("abc"), "'abc' no debería ser un entero válido");
        assertFalse(ValidationUtils.isValidInteger("12.34"), "'12.34' no debería ser un entero válido");
        assertFalse(ValidationUtils.isValidInteger(""), "Cadena vacía no debería ser un entero válido");
        assertFalse(ValidationUtils.isValidInteger(null), "null no debería ser un entero válido");
    }
    
    @Test
    @DisplayName("ValidationUtils - Debería validar números decimales")
    void testValidateDouble() {
        // Test casos válidos
        assertTrue(ValidationUtils.isValidDouble("123.45"), "'123.45' debería ser un double válido");
        assertTrue(ValidationUtils.isValidDouble("-67.89"), "'-67.89' debería ser un double válido");
        assertTrue(ValidationUtils.isValidDouble("0.0"), "'0.0' debería ser un double válido");
        assertTrue(ValidationUtils.isValidDouble("42"), "'42' debería ser un double válido");
        
        // Test casos inválidos
        assertFalse(ValidationUtils.isValidDouble("abc"), "'abc' no debería ser un double válido");
        assertFalse(ValidationUtils.isValidDouble("12.34.56"), "'12.34.56' no debería ser un double válido");
        assertFalse(ValidationUtils.isValidDouble(""), "Cadena vacía no debería ser un double válido");
        assertFalse(ValidationUtils.isValidDouble(null), "null no debería ser un double válido");
    }
    
    @Test
    @DisplayName("ValidationUtils - Debería validar valores booleanos")
    void testValidateBoolean() {
        // Test casos válidos
        assertTrue(ValidationUtils.isValidBoolean("true"), "'true' debería ser un boolean válido");
        assertTrue(ValidationUtils.isValidBoolean("false"), "'false' debería ser un boolean válido");
        assertTrue(ValidationUtils.isValidBoolean("TRUE"), "'TRUE' debería ser un boolean válido");
        assertTrue(ValidationUtils.isValidBoolean("FALSE"), "'FALSE' debería ser un boolean válido");
        
        // Test casos inválidos
        assertFalse(ValidationUtils.isValidBoolean("yes"), "'yes' no debería ser un boolean válido");
        assertFalse(ValidationUtils.isValidBoolean("no"), "'no' no debería ser un boolean válido");
        assertFalse(ValidationUtils.isValidBoolean("1"), "'1' no debería ser un boolean válido");
        assertFalse(ValidationUtils.isValidBoolean("0"), "'0' no debería ser un boolean válido");
        assertFalse(ValidationUtils.isValidBoolean(""), "Cadena vacía no debería ser un boolean válido");
        assertFalse(ValidationUtils.isValidBoolean(null), "null no debería ser un boolean válido");
    }
    
    @Test
    @DisplayName("ValidationUtils - Debería validar nombres de archivos")
    void testValidateFileName() {
        // Test casos válidos
        assertTrue(ValidationUtils.isValidFileName("test.json"), "'test.json' debería ser un nombre válido");
        assertTrue(ValidationUtils.isValidFileName("data_backup.yml"), "'data_backup.yml' debería ser un nombre válido");
        assertTrue(ValidationUtils.isValidFileName("config-2024.txt"), "'config-2024.txt' debería ser un nombre válido");
        
        // Test casos inválidos
        assertFalse(ValidationUtils.isValidFileName("test/file.json"), "Nombres con '/' no deberían ser válidos");
        assertFalse(ValidationUtils.isValidFileName("test\\file.json"), "Nombres con '\\' no deberían ser válidos");
        assertFalse(ValidationUtils.isValidFileName("test:file.json"), "Nombres con ':' no deberían ser válidos");
        assertFalse(ValidationUtils.isValidFileName("test*file.json"), "Nombres con '*' no deberían ser válidos");
        assertFalse(ValidationUtils.isValidFileName("test?file.json"), "Nombres con '?' no deberían ser válidos");
        assertFalse(ValidationUtils.isValidFileName("test<file.json"), "Nombres con '<' no deberían ser válidos");
        assertFalse(ValidationUtils.isValidFileName("test>file.json"), "Nombres con '>' no deberían ser válidos");
        assertFalse(ValidationUtils.isValidFileName("test|file.json"), "Nombres con '|' no deberían ser válidos");
        assertFalse(ValidationUtils.isValidFileName(""), "Cadena vacía no debería ser un nombre válido");
        assertFalse(ValidationUtils.isValidFileName(null), "null no debería ser un nombre válido");
    }

    @Test
    @DisplayName("ValidationUtils - Debería validar claves PDC correctamente")
    void testValidateKey() {
        // Test casos válidos - formato simple
        assertTrue(ValidationUtils.isValidKey("simple_key"), "'simple_key' debería ser una clave válida");
        assertTrue(ValidationUtils.isValidKey("test123"), "'test123' debería ser una clave válida");
        assertTrue(ValidationUtils.isValidKey("data-backup"), "'data-backup' debería ser una clave válida");
        assertTrue(ValidationUtils.isValidKey("config.value"), "'config.value' debería ser una clave válida");
        
        // Test casos válidos - formato namespace:key
        assertTrue(ValidationUtils.isValidKey("heartless:zombie_infection_counter"), "'heartless:zombie_infection_counter' debería ser una clave válida");
        assertTrue(ValidationUtils.isValidKey("minecraft:custom_data"), "'minecraft:custom_data' debería ser una clave válida");
        assertTrue(ValidationUtils.isValidKey("plugin:player_data"), "'plugin:player_data' debería ser una clave válida");
        assertTrue(ValidationUtils.isValidKey("namespace:sub/path"), "'namespace:sub/path' debería ser una clave válida");
        
        // Test casos inválidos
        assertFalse(ValidationUtils.isValidKey(""), "Cadena vacía no debería ser una clave válida");
        assertFalse(ValidationUtils.isValidKey(null), "null no debería ser una clave válida");
        assertFalse(ValidationUtils.isValidKey("   "), "Espacios en blanco no deberían ser una clave válida");
        assertFalse(ValidationUtils.isValidKey("key with spaces"), "Claves con espacios no deberían ser válidas");
        assertFalse(ValidationUtils.isValidKey("key@invalid"), "Claves con '@' no deberían ser válidas");
        assertFalse(ValidationUtils.isValidKey("key#invalid"), "Claves con '#' no deberían ser válidas");
        assertFalse(ValidationUtils.isValidKey("key$invalid"), "Claves con '$' no deberían ser válidas");
    }
}