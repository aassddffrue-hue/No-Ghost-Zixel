package com.kovak.zixel;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public class ZixelCombat extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Bukkit.getPluginManager().registerEvents(new CombatListener(this), this);
        getLogger().info("NoGhost Zixel Combat System Enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("NoGhost Zixel Combat System Disabled.");
    }
}
