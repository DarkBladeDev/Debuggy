package com.darkbladedev.utils;

import org.bukkit.ChatColor;

public class MessageUtils {

    public final static String prefix = "&3[&5Debuggy&3]&a ";
        
        public static String LogMessage(String message) {
            return ChatColor.translateAlternateColorCodes('&', prefix + message);
    }
        public static String Message(String text) {
            return ChatColor.translateAlternateColorCodes('&', text);
        }
}