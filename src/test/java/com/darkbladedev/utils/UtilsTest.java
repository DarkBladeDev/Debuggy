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
 * Unit tests for system utilities.
 * Covers TargetResolver and ValidationUtils.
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
        
        // Configure basic mocks
        when(player.getWorld()).thenReturn(world);
        when(targetPlayer.getName()).thenReturn("TestTarget");
        when(targetPlayer.getUniqueId()).thenReturn(UUID.randomUUID());
        
        // Configure TileState mock
        Location mockLocation = new Location(world, 10, 64, 20);
        when(tileState.getLocation()).thenReturn(mockLocation);
        when(tileState.getType()).thenReturn(Material.CHEST);
        
        // Configure Block mock to return TileState
        when(block.getState()).thenReturn(tileState);
    }
    
    @AfterEach
    @Override
    protected void tearDown() {
        super.tearDown();
    }
    
    @Test
    @DisplayName("TargetResolver - Should resolve player by name")
    void testResolvePlayerByName() {
        // Arrange
        String targetName = "TestTarget";
        bukkit.when(() -> Bukkit.getPlayer(targetName)).thenReturn(targetPlayer);
        
        // Act
        TargetResolver.TargetResult result = TargetResolver.resolveTarget(player, "player:" + targetName);
        
        // Assert
        assertNotNull(result, "Result should not be null");
        assertEquals(targetPlayer, result.getTarget(), "Target should be the correct player");
        assertTrue(result.getDescription().contains("TestTarget"), "Description should contain the player name");
    }
    
    @Test
    @DisplayName("TargetResolver - Should resolve 'me' as the sender")
    void testResolveMeTarget() {
        // Act
        TargetResolver.TargetResult result = TargetResolver.resolveTarget(player, "me");
        
        // Assert
        assertNotNull(result, "Result should not be null");
        assertEquals(player, result.getTarget(), "Target should be the sender");
        assertTrue(result.getDescription().contains("TestPlayer"), "Description should contain the sender name");
    }
    
    @Test
    @DisplayName("TargetResolver - Should resolve '@s' as the sender")
    void testResolveSelfTarget() {
        // Act
        TargetResolver.TargetResult result = TargetResolver.resolveTarget(player, "@s");
        
        // Assert
        assertNotNull(result, "Result should not be null");
        assertEquals(player, result.getTarget(), "Target should be the sender");
        assertTrue(result.getDescription().contains("TestPlayer"), "Description should contain the sender name");
    }
    
    @Test
    @DisplayName("TargetResolver - Should handle player not found")
    void testResolveNonExistentPlayer() {
        // Arrange
        String targetName = "NonExistentPlayer";
        bukkit.when(() -> Bukkit.getPlayer(targetName)).thenReturn(null);
        
        // Act
        TargetResolver.TargetResult result = TargetResolver.resolveTarget(player, "player:" + targetName);
        
        // Assert
        assertNotNull(result, "Result should not be null");
        assertFalse(result.isSuccess(), "Result should indicate failure");
        assertTrue(result.getErrorMessage().contains("no encontrado"), "Error message should indicate not found");
    }
    
    @Test
    @DisplayName("TargetResolver - Should handle block coordinates")
    void testResolveBlockCoordinates() {
        // Arrange
        String coordinates = "10,64,20";
        when(world.getBlockAt(10, 64, 20)).thenReturn(block);
        
        // Act
        TargetResolver.TargetResult result = TargetResolver.resolveTarget(player, "block:" + coordinates);
        
        // Assert
        assertNotNull(result, "Result should not be null");
        assertTrue(result.isSuccess(), "Result should be successful");
        assertNotNull(result.getTarget(), "Target should not be null");
        assertEquals(tileState, result.getTarget(), "Target should be the TileState mock");
    }
    
    @Test
    @DisplayName("TargetResolver - Should handle invalid coordinates")
    void testResolveInvalidCoordinates() {
        // Arrange
        String invalidCoordinates = "invalid,coords,here";
        
        // Act
        TargetResolver.TargetResult result = TargetResolver.resolveTarget(player, "block:" + invalidCoordinates);
        
        // Assert
        assertNotNull(result, "Result should not be null");
        assertFalse(result.isSuccess(), "Result should indicate failure");
        assertTrue(result.getErrorMessage().contains("not found") || result.getErrorMessage().contains("invalid"), "Error message should indicate block not found or invalid");
    }
    
    @Test
    @DisplayName("TargetResolver - Should resolve UUID")
    void testResolvePlayerByUUID() {
        // Arrange
        UUID targetUUID = targetPlayer.getUniqueId();
        String uuidString = targetUUID.toString();
        bukkit.when(() -> Bukkit.getPlayer(targetUUID)).thenReturn(targetPlayer);
        
        // Act
        TargetResolver.TargetResult result = TargetResolver.resolveTarget(player, "player:" + uuidString);
        
        // Assert
        assertNotNull(result, "Result should not be null");
        assertEquals(targetPlayer, result.getTarget(), "Target should be the correct player");
        assertTrue(result.getDescription().contains("TestTarget"), "Description should contain the player name");
    }
    
    @Test
    @DisplayName("ValidationUtils - Should validate permissions correctly")
    void testValidatePermissions() {
        // Arrange
        String permission = "debuggy.test.permission";
        when(player.hasPermission(permission)).thenReturn(true);
        
        // Act
        boolean hasPermission = ValidationUtils.hasPermission(player, permission);
        
        // Assert
        assertTrue(hasPermission, "Player should have the permission");
        verify(player).hasPermission(permission);
    }
    
    @Test
    @DisplayName("ValidationUtils - Should reject missing permissions")
    void testValidatePermissionsDenied() {
        // Arrange
        String permission = "debuggy.test.permission";
        when(player.hasPermission(permission)).thenReturn(false);
        
        // Act
        boolean hasPermission = ValidationUtils.hasPermission(player, permission);
        
        // Assert
        assertFalse(hasPermission, "Player should not have the permission");
        verify(player).hasPermission(permission);
    }
    
    @Test
    @DisplayName("ValidationUtils - Should validate minimum arguments")
    void testValidateMinimumArguments() {
        // Arrange
        String[] args = {"arg1", "arg2", "arg3"};
        int minRequired = 2;
        
        // Act
        boolean isValid = ValidationUtils.hasMinimumArgs(args, minRequired);
        
        // Assert
        assertTrue(isValid, "Arguments should be sufficient");
    }
    
    @Test
    @DisplayName("ValidationUtils - Should reject insufficient arguments")
    void testValidateInsufficientArguments() {
        // Arrange
        String[] args = {"arg1"};
        int minRequired = 3;
        
        // Act
        boolean isValid = ValidationUtils.hasMinimumArgs(args, minRequired);
        
        // Assert
        assertFalse(isValid, "Arguments should be insufficient");
    }
    
    @Test
    @DisplayName("ValidationUtils - Should validate integers")
    void testValidateInteger() {
        // Test valid cases
        assertTrue(ValidationUtils.isValidInteger("123"), "'123' should be a valid integer");
        assertTrue(ValidationUtils.isValidInteger("-456"), "'-456' should be a valid integer");
        assertTrue(ValidationUtils.isValidInteger("0"), "'0' should be a valid integer");
        
        // Test invalid cases
        assertFalse(ValidationUtils.isValidInteger("abc"), "'abc' should not be a valid integer");
        assertFalse(ValidationUtils.isValidInteger("12.34"), "'12.34' should not be a valid integer");
        assertFalse(ValidationUtils.isValidInteger(""), "Empty string should not be a valid integer");
        assertFalse(ValidationUtils.isValidInteger(null), "null should not be a valid integer");
    }
    
    @Test
    @DisplayName("ValidationUtils - Should validate decimal numbers")
    void testValidateDouble() {
        // Test valid cases
        assertTrue(ValidationUtils.isValidDouble("123.45"), "'123.45' should be a valid double");
        assertTrue(ValidationUtils.isValidDouble("-67.89"), "'-67.89' should be a valid double");
        assertTrue(ValidationUtils.isValidDouble("0.0"), "'0.0' should be a valid double");
        assertTrue(ValidationUtils.isValidDouble("42"), "'42' should be a valid double");
        
        // Test invalid cases
        assertFalse(ValidationUtils.isValidDouble("abc"), "'abc' should not be a valid double");
        assertFalse(ValidationUtils.isValidDouble("12.34.56"), "'12.34.56' should not be a valid double");
        assertFalse(ValidationUtils.isValidDouble(""), "Empty string should not be a valid double");
        assertFalse(ValidationUtils.isValidDouble(null), "null should not be a valid double");
    }
    
    @Test
    @DisplayName("ValidationUtils - Should validate boolean values")
    void testValidateBoolean() {
        // Test valid cases
        assertTrue(ValidationUtils.isValidBoolean("true"), "'true' should be a valid boolean");
        assertTrue(ValidationUtils.isValidBoolean("false"), "'false' should be a valid boolean");
        assertTrue(ValidationUtils.isValidBoolean("TRUE"), "'TRUE' should be a valid boolean");
        assertTrue(ValidationUtils.isValidBoolean("FALSE"), "'FALSE' should be a valid boolean");
        
        // Test invalid cases
        assertFalse(ValidationUtils.isValidBoolean("yes"), "'yes' should not be a valid boolean");
        assertFalse(ValidationUtils.isValidBoolean("no"), "'no' should not be a valid boolean");
        assertFalse(ValidationUtils.isValidBoolean("1"), "'1' should not be a valid boolean");
        assertFalse(ValidationUtils.isValidBoolean("0"), "'0' should not be a valid boolean");
        assertFalse(ValidationUtils.isValidBoolean(""), "Empty string should not be a valid boolean");
        assertFalse(ValidationUtils.isValidBoolean(null), "null should not be a valid boolean");
    }
    
    @Test
    @DisplayName("ValidationUtils - Should validate file names")
    void testValidateFileName() {
        // Test valid cases
        assertTrue(ValidationUtils.isValidFileName("test.json"), "'test.json' should be a valid name");
        assertTrue(ValidationUtils.isValidFileName("data_backup.yml"), "'data_backup.yml' should be a valid name");
        assertTrue(ValidationUtils.isValidFileName("config-2024.txt"), "'config-2024.txt' should be a valid name");
        
        // Test invalid cases
        assertFalse(ValidationUtils.isValidFileName("test/file.json"), "Names with '/' should not be valid");
        assertFalse(ValidationUtils.isValidFileName("test\\file.json"), "Names with '\\' should not be valid");
        assertFalse(ValidationUtils.isValidFileName("test:file.json"), "Names with ':' should not be valid");
        assertFalse(ValidationUtils.isValidFileName("test*file.json"), "Names with '*' should not be valid");
        assertFalse(ValidationUtils.isValidFileName("test?file.json"), "Names with '?' should not be valid");
        assertFalse(ValidationUtils.isValidFileName("test<file.json"), "Names with '<' should not be valid");
        assertFalse(ValidationUtils.isValidFileName("test>file.json"), "Names with '>' should not be valid");
        assertFalse(ValidationUtils.isValidFileName("test|file.json"), "Names with '|' should not be valid");
        assertFalse(ValidationUtils.isValidFileName(""), "Empty string should not be a valid name");
        assertFalse(ValidationUtils.isValidFileName(null), "null should not be a valid name");
    }

    @Test
    @DisplayName("ValidationUtils - Should validate PDC keys correctly")
    void testValidateKey() {
        // Test valid cases - simple format
        assertTrue(ValidationUtils.isValidKey("simple_key"), "'simple_key' should be a valid key");
        assertTrue(ValidationUtils.isValidKey("test123"), "'test123' should be a valid key");
        assertTrue(ValidationUtils.isValidKey("data-backup"), "'data-backup' should be a valid key");
        assertTrue(ValidationUtils.isValidKey("config.value"), "'config.value' should be a valid key");
        
        // Test valid cases - namespace:key format
        assertTrue(ValidationUtils.isValidKey("heartless:zombie_infection_counter"), "'heartless:zombie_infection_counter' should be a valid key");
        assertTrue(ValidationUtils.isValidKey("minecraft:custom_data"), "'minecraft:custom_data' should be a valid key");
        assertTrue(ValidationUtils.isValidKey("plugin:player_data"), "'plugin:player_data' should be a valid key");
        assertTrue(ValidationUtils.isValidKey("namespace:sub/path"), "'namespace:sub/path' should be a valid key");
        
        // Test invalid cases
        assertFalse(ValidationUtils.isValidKey(""), "Empty string should not be a valid key");
        assertFalse(ValidationUtils.isValidKey(null), "null should not be a valid key");
        assertFalse(ValidationUtils.isValidKey("   "), "Whitespace should not be a valid key");
        assertFalse(ValidationUtils.isValidKey("key with spaces"), "Keys with spaces should not be valid");
        assertFalse(ValidationUtils.isValidKey("key@invalid"), "Keys with '@' should not be valid");
        assertFalse(ValidationUtils.isValidKey("key#invalid"), "Keys with '#' should not be valid");
        assertFalse(ValidationUtils.isValidKey("key$invalid"), "Keys with '$' should not be valid");
    }
}