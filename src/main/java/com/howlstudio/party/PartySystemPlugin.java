package com.howlstudio.party;

import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;

public final class PartySystemPlugin extends JavaPlugin {

    private PartyManager partyManager;

    public PartySystemPlugin(JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        System.out.println("[PartySystem] Loading...");
        partyManager = new PartyManager();
        new PartyListener(partyManager).register();
        CommandManager.get().register(new PartyCommand(partyManager));
        System.out.println("[PartySystem] Ready. /party available.");
    }
}
