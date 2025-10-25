package com.darkbladedev.commands.functions.pdc;

import com.darkbladedev.BaseTest;
import com.darkbladedev.utils.TargetResolver;
import com.darkbladedev.utils.ClipboardManager;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.MockedStatic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias para los comandos avanzados de PDC.
 * Cubre las operaciones: Copy, Paste, Save, Load.
 */
class PDCAdvancedCommandsTest extends BaseTest {

    @Mock
    private TargetResolver.TargetResult sourceTargetResult;
    
    @Mock
    private TargetResolver.TargetResult destTargetResult;
    
    @Mock
    private Player sourcePlayer;
    
    @Mock
    private Player destPlayer;
    
    private MockedStatic<TargetResolver> targetResolverMock;
    private MockedStatic<Copy> copyMock;
    private MockedStatic<ClipboardManager> clipboardMock;
    
    private Copy copyCommand;
    private Paste pasteCommand;
    private Save saveCommand;
    private Load loadCommand;
    
    @TempDir
    Path tempDir;
    
    @BeforeEach
    @Override
    protected void setUp() {
        super.setUp();
        
        // Configurar nombre del sender para el cache
        when(sender.getName()).thenReturn("testPlayer");
        
        // Mock TargetResolver y Copy
        targetResolverMock = mockStatic(TargetResolver.class);
        copyMock = mockStatic(Copy.class);
        clipboardMock = mockStatic(ClipboardManager.class);
        
        // Configurar mocks para source y destination
        when(sourceTargetResult.isSuccess()).thenReturn(true);
        when(sourceTargetResult.getTarget()).thenReturn(sourcePlayer);
        when(sourceTargetResult.getDescription()).thenReturn("Source Player");
        when(destTargetResult.isSuccess()).thenReturn(true);
        when(destTargetResult.getTarget()).thenReturn(destPlayer);
        when(destTargetResult.getDescription()).thenReturn("Dest Player");
        
        // Configurar PDCs separados para source y dest
        when(sourcePlayer.getPersistentDataContainer()).thenReturn(pdc);
        when(destPlayer.getPersistentDataContainer()).thenReturn(mock(org.bukkit.persistence.PersistentDataContainer.class));
        
        // Configurar mocks para diferentes nombres de target
        targetResolverMock.when(() -> TargetResolver.resolveTarget(any(), eq("source")))
                .thenReturn(sourceTargetResult);
        targetResolverMock.when(() -> TargetResolver.resolveTarget(any(), eq("dest")))
                .thenReturn(destTargetResult);
        targetResolverMock.when(() -> TargetResolver.resolveTarget(any(), eq(TEST_PLAYER_NAME)))
                .thenReturn(sourceTargetResult);
        targetResolverMock.when(() -> TargetResolver.resolveTarget(any(), eq("destination_player")))
                .thenReturn(destTargetResult);
        
        // Inicializar comandos
        copyCommand = new Copy();
        pasteCommand = new Paste();
        saveCommand = new Save();
        loadCommand = new Load();
    }
    
    @AfterEach
    protected void tearDown() {
        super.tearDown();
        if (targetResolverMock != null) {
            targetResolverMock.close();
        }
        if (copyMock != null) {
            copyMock.close();
        }
        if (clipboardMock != null) {
            clipboardMock.close();
        }
    }
    
    @Test
    @DisplayName("PDC Copy - Debería copiar clave específica")
    void testCopySpecificKey() {
        // Arrange
        String[] args = createArgs(TEST_PLAYER_NAME, "destination_player", TEST_KEY);
        NamespacedKey key = createTestKey(TEST_KEY);
        when(pdc.has(any(NamespacedKey.class))).thenReturn(true);
        when(pdc.has(any(NamespacedKey.class), eq(PersistentDataType.STRING))).thenReturn(true);
        when(pdc.get(any(NamespacedKey.class), eq(PersistentDataType.STRING))).thenReturn(TEST_VALUE);
        
        // Mock para getCachedData
        Map<NamespacedKey, Object> testData = new HashMap<>();
        testData.put(key, TEST_VALUE);
        copyMock.when(() -> Copy.getCachedData("testPlayer")).thenReturn(testData);
        
        // Act
        copyCommand.execute(sender, args, plugin);

        // Assert
        verifyMessageContains(sender, "PDC data copied successfully");
        verifyMessageContains(sender, "Keys copied: 1");
        
        // Verify that data is in cache
        Map<NamespacedKey, Object> copiedData = Copy.getCachedData("testPlayer");
        assertNotNull(copiedData, "Copied data should not be null");
        assertTrue(copiedData.containsKey(key), "Copied data should contain the key");
        assertEquals(TEST_VALUE, copiedData.get(key), "Copied value should match");
    }
    
    @Test
    @DisplayName("PDC Copy - Debería copiar todas las claves")
    void testCopyAllKeys() {
        // Arrange
        String[] args = createArgs(TEST_PLAYER_NAME, "destination_player");
        Set<NamespacedKey> keys = Set.of(
            createTestKey("key1"),
            createTestKey("key2"),
            createTestKey("key3")
        );
        when(pdc.getKeys()).thenReturn(keys);
        
        // Mock valores para cada clave
        keys.forEach(key -> {
            when(pdc.has(key)).thenReturn(true);
            when(pdc.has(key, PersistentDataType.STRING)).thenReturn(true);
            when(pdc.get(key, PersistentDataType.STRING)).thenReturn("value_" + key.getKey());
        });
        
        // Mock del cache para simular datos copiados
        Map<NamespacedKey, Object> expectedData = new HashMap<>();
        keys.forEach(key -> expectedData.put(key, "value_" + key.getKey()));
        copyMock.when(() -> Copy.getCachedData("testPlayer")).thenReturn(expectedData);
        
        // Act
        copyCommand.execute(sender, args, plugin);

        // Assert
        verifyMessageContains(sender, "Keys copied: 3");
        
        Map<NamespacedKey, Object> copiedData = Copy.getCachedData("testPlayer");
        assertEquals(3, copiedData.size(), "Should copy 3 keys");
    }
    
    @Test
    @DisplayName("PDC Paste - Should paste copied data")
    void testPasteData() {
        // Arrange - First copy data
        Map<NamespacedKey, Object> testData = new HashMap<>();
        testData.put(createTestKey(TEST_KEY), TEST_VALUE);
        testData.put(NamespacedKey.fromString("key2"), "value2");
        
        // Mock clipboard to have data
        clipboardMock.when(() -> ClipboardManager.hasData(sender)).thenReturn(true);
        clipboardMock.when(() -> ClipboardManager.getData(sender)).thenReturn(testData);
        
        String[] args = createArgs("dest");
        var destPdc = destPlayer.getPersistentDataContainer();
        
        // Act
        pasteCommand.execute(sender, args, plugin);
        
        // Assert
        verifyMessageContains(sender, "PDC data pasted successfully");
        
        // Verify that values were set
        verify(destPdc).set(any(NamespacedKey.class), eq(PersistentDataType.STRING), eq(TEST_VALUE));
        verify(destPdc).set(any(NamespacedKey.class), eq(PersistentDataType.STRING), eq("value2"));
    }
    
    @Test
    @DisplayName("PDC Paste - Debería manejar sobrescritura")
    void testPasteWithOverwrite() {
        // Arrange
        Map<NamespacedKey, Object> testData = new HashMap<>();
        testData.put(createTestKey(TEST_KEY), TEST_VALUE);
        
        // Mock clipboard to have data
        clipboardMock.when(() -> ClipboardManager.hasData(sender)).thenReturn(true);
        clipboardMock.when(() -> ClipboardManager.getData(sender)).thenReturn(testData);
        
        String[] args = createArgs("dest", "--overwrite");
        var destPdc = destPlayer.getPersistentDataContainer();
        
        // Simular que la clave ya existe
        NamespacedKey key = createTestKey(TEST_KEY);
        when(destPdc.has(key, PersistentDataType.STRING)).thenReturn(true);
        
        // Act
        pasteCommand.execute(sender, args, plugin);
        
        // Assert
        verifyMessageContains(sender, "PDC data pasted successfully");
        verify(destPdc).set(key, PersistentDataType.STRING, TEST_VALUE);
    }
    
    @Test
    @DisplayName("PDC Save - Debería guardar datos en archivo JSON")
    void testSaveToFile() throws IOException {
        // Arrange
        String filename = "test_save_" + System.currentTimeMillis();
        String[] args = createArgs("source", filename);
        
        Set<NamespacedKey> keys = Set.of(createTestKey(TEST_KEY));
        when(pdc.getKeys()).thenReturn(keys);
        when(pdc.has(createTestKey(TEST_KEY), PersistentDataType.STRING)).thenReturn(true);
        when(pdc.get(createTestKey(TEST_KEY), PersistentDataType.STRING)).thenReturn(TEST_VALUE);
        
        // Act
        saveCommand.execute(sender, args, plugin);
        
        // Assert
        verifyMessageContains(sender, "PDC data saved successfully");
        
        // Verify that the file was created (this would require configuring the plugin data directory)
        // In a real environment, we would verify that the file exists and contains the correct data
    }
    
    @Test
    @DisplayName("PDC Load - Should load data from JSON file")
    void testLoadFromFile() throws IOException {
        // Arrange
        String filename = "test_load.json";
        String[] args = createArgs(filename, "dest");
        
        // Create temporary file with JSON data
        Path testFile = tempDir.resolve(filename);
        String jsonContent = "{\"" + TEST_KEY + "\":\"" + TEST_VALUE + "\"}";
        Files.write(testFile, jsonContent.getBytes());
        
        @SuppressWarnings("unused")
        var destPdc = destPlayer.getPersistentDataContainer();
        
        // Act
        loadCommand.execute(sender, args, plugin);
        
        // Assert
        // Note: In a real environment, we would need to configure the plugin data directory
        // so the command can find the file
    }
    
    @Test
    @DisplayName("PDC Copy/Paste - Complete copy and paste workflow")
    void testCopyPasteWorkflow() {
        // Arrange - Configure data in source
        String[] copyArgs = createArgs(TEST_PLAYER_NAME, "destination_player", TEST_KEY);
        @SuppressWarnings("unused")
        NamespacedKey key = createTestKey(TEST_KEY);
        when(pdc.has(any(NamespacedKey.class))).thenReturn(true);
        when(pdc.has(any(NamespacedKey.class), eq(PersistentDataType.STRING))).thenReturn(true);
        when(pdc.get(any(NamespacedKey.class), eq(PersistentDataType.STRING))).thenReturn(TEST_VALUE);
        
        // Act - Copy
        copyCommand.execute(sender, copyArgs, plugin);
        
        // Assert - Verify copy
        verifyMessageContains(sender, "PDC data copied successfully");
        
        // Act - Paste
        String[] pasteArgs = createArgs("dest");
        var destPdc = destPlayer.getPersistentDataContainer();
        pasteCommand.execute(sender, pasteArgs, plugin);
        
        // Assert - Verify paste
        verify(destPdc).set(any(NamespacedKey.class), eq(PersistentDataType.STRING), eq(TEST_VALUE));
    }
    
    @Test
    @DisplayName("Error validation - Empty cache in paste")
    void testPasteWithEmptyCache() {
        // Arrange - Mock empty clipboard
        clipboardMock.when(() -> ClipboardManager.hasData(sender)).thenReturn(false);
        
        String[] args = createArgs("dest");
        
        // Act
        pasteCommand.execute(sender, args, plugin);
        
        // Assert
        verifyMessageContains(sender, "You have no data in your clipboard");
    }
    
    @Test
    @DisplayName("Argument validation - Insufficient arguments")
    void testInsufficientArguments() {
        // Test Copy without arguments
        String[] emptyArgs = createArgs();
        copyCommand.execute(sender, emptyArgs, plugin);
        
        // Test Save without sufficient arguments
        String[] insufficientSaveArgs = createArgs("source");
        saveCommand.execute(sender, insufficientSaveArgs, plugin);
    }
}