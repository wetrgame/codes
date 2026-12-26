package com.example.codeplugin;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class CodePlugin extends JavaPlugin {
    private Economy economy;
    private CodeManager codeManager;
    private CodeEditMenu editMenu;
    private CodeAdminMenu adminMenu;

    @Override
    public void onEnable() {
        if (getServer().getPluginManager().getPlugin("Vault") != null) {
            RegisteredServiceProvider<Economy> rsp =
                    getServer().getServicesManager().getRegistration(Economy.class);
            if (rsp != null) economy = rsp.getProvider();
        }

        codeManager = new CodeManager(this);
        editMenu = new CodeEditMenu(this, codeManager);
        adminMenu = new CodeAdminMenu(this, codeManager, editMenu);
        getCommand("code").setExecutor(new CodeCommand(this, codeManager, editMenu, adminMenu));
        getLogger().info("CodePlugin включён");
    }

    @Override
    public void onDisable() {
        if (codeManager != null) codeManager.save();
    }

    public Economy getEconomy() { return economy; }
}
