package atom.grabvillager.client.compat;

import atom.grabvillager.client.gui.GrabVillagerConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

// Optional Mod Menu integration to open the config screen from the mods list
public class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> new GrabVillagerConfigScreen(parent);
    }
}