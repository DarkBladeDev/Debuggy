package com.darkbladedev.commands.functions.pdc;

import com.darkbladedev.BaseTest;
import com.darkbladedev.utils.TargetResolver;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.Mock;
import org.mockito.MockedStatic;

import java.util.HashSet;
import java.util.Set;

import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias para los comandos PDC (Persistent Data Container).
 * Cubre las operaciones básicas: Get, Set, Remove, List, Clear.
 */
class PDCCommandsTest extends BaseTest {

    @Mock
    private TargetResolver.TargetResult targetResult;
    
    private MockedStatic<TargetResolver> targetResolverMock;
    
    private Get getCommand;
    private com.darkbladedev.commands.functions.pdc.Set setCommand;
    private Remove removeCommand;
    private com.darkbladedev.commands.functions.pdc.List listCommand;
    private Clear clearCommand;
    
    @BeforeEach
    @Override
    protected void setUp() {
        super.setUp();
        
        // Mock TargetResolver
        targetResolverMock = mockStatic(TargetResolver.class);
        when(targetResult.isSuccess()).thenReturn(true);
        when(targetResult.getTarget()).thenReturn(player);
        when(targetResult.getDescription()).thenReturn("Player: " + TEST_PLAYER_NAME);
        targetResolverMock.when(() -> TargetResolver.resolveTarget(any(), anyString()))
                .thenReturn(targetResult);
        
        // Inicializar comandos
        getCommand = new Get(plugin);
        setCommand = new com.darkbladedev.commands.functions.pdc.Set(plugin);
        removeCommand = new Remove(plugin);
        listCommand = new com.darkbladedev.commands.functions.pdc.List(plugin);
        clearCommand = new Clear(plugin);
    }
    
    @AfterEach
    protected void tearDown() {
        super.tearDown();
        if (targetResolverMock != null) {
            targetResolverMock.close();
        }
    }
    
    @Test
    @DisplayName("PDC Get - Debería obtener valor existente")
    void testGetExistingValue() {
        // Arrange
        String[] args = createArgs(TEST_PLAYER_NAME, TEST_KEY);
        setupPDCMock(TEST_KEY, TEST_VALUE);
        
        // Act
        getCommand.execute(sender, args, plugin);
        
        // Assert
        verify(sender, atLeastOnce()).sendMessage(anyString());
    }
    
    @Test
    @DisplayName("PDC Get - Debería manejar clave inexistente")
    void testGetNonExistentKey() {
        // Arrange
        String[] args = createArgs(TEST_PLAYER_NAME, "nonexistent_key");
        NamespacedKey key = createTestKey("nonexistent_key");
        when(pdc.has(key)).thenReturn(false);
        when(pdc.has(key, PersistentDataType.STRING)).thenReturn(false);
        
        // Act
        getCommand.execute(sender, args, plugin);
        
        // Assert
        verify(sender, atLeastOnce()).sendMessage(anyString());
    }
    
    @Test
    @DisplayName("PDC Set - Debería establecer valor correctamente")
    void testSetValue() {
        // Arrange
        String[] args = createArgs(TEST_PLAYER_NAME, TEST_KEY, "string", TEST_VALUE);
        NamespacedKey key = createTestKey(TEST_KEY);
        setupPDCMock(TEST_KEY, TEST_VALUE);
        
        // Act
        setCommand.execute(sender, args, plugin);
        
        // Assert
        verify(pdc).set(key, PersistentDataType.STRING, TEST_VALUE);
        verify(sender, atLeastOnce()).sendMessage(anyString());
    }
    
    @Test
    @DisplayName("PDC Set - Debería manejar diferentes tipos de datos")
    void testSetDifferentDataTypes() {
        // Test Integer
        String[] intArgs = createArgs(TEST_PLAYER_NAME, "int_key", "int", "123");
        NamespacedKey intKey = createTestKey("int_key");
        
        setCommand.execute(sender, intArgs, plugin);
        verify(pdc).set(intKey, PersistentDataType.INTEGER, 123);
        
        // Test Double
        String[] doubleArgs = createArgs(TEST_PLAYER_NAME, "double_key", "double", "123.45");
        NamespacedKey doubleKey = createTestKey("double_key");
        
        setCommand.execute(sender, doubleArgs, plugin);
        verify(pdc).set(doubleKey, PersistentDataType.DOUBLE, 123.45);
    }
    
    @Test
    @DisplayName("PDC Remove - Debería remover clave existente")
    void testRemoveExistingKey() {
        // Arrange
        NamespacedKey key = NamespacedKey.fromString("existing_key");
        when(pdc.has(key)).thenReturn(true);
        when(pdc.has(key, PersistentDataType.STRING)).thenReturn(true);
        when(pdc.get(key, PersistentDataType.STRING)).thenReturn("test_value");
        String[] args = createArgs(TEST_PLAYER_NAME, "existing_key");

        // Act
        removeCommand.execute(sender, args, plugin);

        // Assert
        verify(pdc).remove(key);
        verify(sender, atLeastOnce()).sendMessage(any(net.kyori.adventure.text.Component.class));
    }
    
    @Test
    @DisplayName("PDC Remove - Debería manejar clave inexistente")
    void testRemoveNonExistentKey() {
        // Arrange
        NamespacedKey key = NamespacedKey.fromString("nonexistent_key");
        when(pdc.has(key)).thenReturn(false);
        String[] args = {"remove", "@s", "nonexistent_key"};

        // Act
        removeCommand.execute(sender, args, plugin);

        // Assert
        verify(sender, atLeastOnce()).sendMessage(any(net.kyori.adventure.text.Component.class));
    }
    
    @Test
    @DisplayName("PDC List - Debería listar claves existentes")
    void testListKeys() {
        // Arrange
        String[] args = createArgs(TEST_PLAYER_NAME);
        Set<NamespacedKey> keys = new HashSet<>();
        keys.add(createTestKey("key1"));
        keys.add(createTestKey("key2"));
        keys.add(createTestKey("key3"));
        when(pdc.getKeys()).thenReturn(keys);
        
        // Act
        listCommand.execute(sender, args, plugin);
        
        // Assert
        verify(sender, atLeastOnce()).sendMessage(anyString());
    }
    
    @Test
    @DisplayName("PDC Clear - Debería limpiar todas las claves")
    void testClearAllKeys() {
        // Arrange
        String[] args = createArgs(TEST_PLAYER_NAME, "confirm");
        Set<NamespacedKey> keys = new HashSet<>();
        keys.add(createTestKey("key1"));
        keys.add(createTestKey("key2"));
        when(pdc.getKeys()).thenReturn(keys);
        
        // Act
        clearCommand.execute(sender, args, plugin);
        
        // Assert
        verify(pdc, times(2)).remove(any(NamespacedKey.class));
        verify(sender, atLeastOnce()).sendMessage(anyString());
    }
    
    @Test
    @DisplayName("Validación de argumentos - Debería fallar con argumentos insuficientes")
    void testInsufficientArguments() {
        // Arrange
        String[] args = {"get"}; // Solo un argumento, necesita 2

        // Act
        getCommand.execute(sender, args, plugin);

        // Assert
        verifyMessageContains(sender, "Usage: /pdc get <target> <key>");
    }
    
    @Test
    @DisplayName("Validación de permisos - Debería verificar permisos correctamente")
    void testPermissionValidation() {
        // Arrange
        when(sender.hasPermission("heartless.pdc.get")).thenReturn(false);
        String[] args = {"get", "@s", "test_key"};

        // Act
        getCommand.execute(sender, args, plugin);

        // Assert
        verifyMessageContains(sender, "You don't have permission to use this command");
    }
}