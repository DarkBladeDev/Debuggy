package com.darkbladedev;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import java.util.UUID;

import static org.mockito.Mockito.*;

/**
 * Clase base para todas las pruebas unitarias del plugin Debuggy.
 * Proporciona configuración común y utilidades para mocking de Bukkit.
 */
public abstract class BaseTest {

    @Mock
    protected Server server;
    
    @Mock
    protected JavaPlugin plugin;
    
    @Mock
    protected Player player;
    
    @Mock
    protected CommandSender sender;
    
    @Mock
    protected PlayerInventory inventory;
    
    @Mock
    protected PersistentDataContainer pdc;
    
    @Mock
    protected ItemStack itemStack;
    
    protected MockedStatic<Bukkit> bukkit;
    
    protected static final String TEST_PLAYER_NAME = "TestPlayer";
    protected static final UUID TEST_PLAYER_UUID = UUID.randomUUID();
    protected static final String TEST_KEY = "test_key";
    protected static final String TEST_VALUE = "test_value";
    
    @BeforeEach
    protected void setUp() {
        MockitoAnnotations.openMocks(this);
        
        // Mock Bukkit estático
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(Bukkit::getServer).thenReturn(server);
        
        // Configurar mock del plugin
        when(plugin.getName()).thenReturn("Debuggy");
        
        // Configurar permisos para el sender
        when(sender.hasPermission(anyString())).thenReturn(true);
        doNothing().when(sender).sendMessage(anyString());
        
        // Configurar mocks básicos
        setupPlayerMock();
        setupItemStackMock();
        setupServerMock();
    }
    
    /**
     * Configura el mock del jugador con comportamientos básicos.
     */
    protected void setupPlayerMock() {
        when(player.getName()).thenReturn(TEST_PLAYER_NAME);
        when(player.getUniqueId()).thenReturn(TEST_PLAYER_UUID);
        when(player.isOnline()).thenReturn(true);
        when(player.hasPermission(anyString())).thenReturn(true);
        when(player.getInventory()).thenReturn(inventory);
        when(player.getPersistentDataContainer()).thenReturn(pdc);
        
        // Mock para envío de mensajes
        doNothing().when(player).sendMessage(anyString());
    }
    
    /**
     * Configura el mock del ItemStack con comportamientos básicos.
     */
    protected void setupItemStackMock() {
        when(itemStack.getType()).thenReturn(Material.DIAMOND_SWORD);
        when(itemStack.getAmount()).thenReturn(1);
        when(inventory.getItemInMainHand()).thenReturn(itemStack);
    }
    
    /**
     * Configura el mock del servidor con comportamientos básicos.
     */
    protected void setupServerMock() {
        when(server.getPlayer(TEST_PLAYER_NAME)).thenReturn(player);
        when(server.getPlayer(TEST_PLAYER_UUID)).thenReturn(player);
    }
    
    /**
     * Crea un NamespacedKey de prueba.
     */
    protected NamespacedKey createTestKey(String key) {
        return new NamespacedKey(plugin, key);
    }
    
    /**
     * Configura el PDC mock para devolver valores específicos.
     */
    protected void setupPDCMock(String key, String value) {
        NamespacedKey namespacedKey = createTestKey(key);
        when(pdc.has(namespacedKey)).thenReturn(true);
        when(pdc.has(namespacedKey, PersistentDataType.STRING)).thenReturn(true);
        when(pdc.get(namespacedKey, PersistentDataType.STRING)).thenReturn(value);
    }
    
    /**
     * Verifica que se haya enviado un mensaje específico al sender.
     */
    protected void verifyMessageSent(CommandSender sender, String expectedMessage) {
        verify(sender).sendMessage(argThat((String message) -> 
            message.contains(expectedMessage)));
    }
    
    /**
     * Verifica que se haya enviado un mensaje que contenga el texto esperado.
     */
    protected void verifyMessageContains(CommandSender sender, String expectedText) {
        verify(sender, atLeastOnce()).sendMessage(argThat((String message) -> 
            message.toLowerCase().contains(expectedText.toLowerCase())));
    }
    
    /**
     * Crea argumentos de comando simulados.
     */
    protected String[] createArgs(String... args) {
        return args;
    }
    
    /**
     * Limpia los mocks estáticos después de cada prueba.
     */
    @AfterEach
    protected void tearDown() {
        if (bukkit != null) {
            bukkit.close();
        }
    }
}