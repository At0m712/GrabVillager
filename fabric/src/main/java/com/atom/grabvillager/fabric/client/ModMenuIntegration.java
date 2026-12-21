package com.atom.grabvillager.fabric.client;

import com.atom.grabvillager.client.GrabVillagerConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return GrabVillagerConfigScreen::new;
    }
}
