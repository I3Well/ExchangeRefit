package data.plugins;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.Global;
import lunalib.lunaSettings.LunaSettings;
import lunalib.lunaSettings.LunaSettingsListener;

public class X1Plugin extends BaseModPlugin {

    public static boolean ENABLE_SMOD_HANDLING = true;
    public static boolean ENABLE_FIGHTER_HANDLING = true;
    public static boolean ENABLE_WEAPON_GROUP_HANDLING = true;
    public static boolean HAS_PROG_SMODS = false;
    public static boolean HAS_AGC = false;
    public static boolean HAS_AI_TWEAKS = false;
    public static boolean HAS_LUNALIB = false;

    @Override
    public void onApplicationLoad() {
        ENABLE_SMOD_HANDLING = true;
        ENABLE_FIGHTER_HANDLING = true;
        ENABLE_WEAPON_GROUP_HANDLING = true;
        HAS_PROG_SMODS = false;
        HAS_AGC = false;
        HAS_AI_TWEAKS = false;
        HAS_LUNALIB = false;

        try {
            if (Global.getSettings().getModManager().isModEnabled("progsmods")) {
                ENABLE_SMOD_HANDLING = false;
                HAS_PROG_SMODS = true;
            }
            if (Global.getSettings().getModManager().isModEnabled("advanced_gunnery_control")
                    || Global.getSettings().getModManager().isModEnabled("agc")) {
                HAS_AGC = true;
            }
            if (Global.getSettings().getModManager().isModEnabled("aitweaks")) {
                HAS_AI_TWEAKS = true;
            }
            if (Global.getSettings().getModManager().isModEnabled("lunalib")) {
                HAS_LUNALIB = true;
                enregistrerEcouteurLunaLib();
            }
        } catch (Throwable t) {}
    }

    private void enregistrerEcouteurLunaLib() {
        try {
            LunaSettings.addSettingsListener(new LunaSettingsListener() {
                @Override
                public void settingsChanged(String modID) {
                    if ("exchangerefit".equals(modID)) {
                        X1Localisation.setFrenchOverride(null);
                        X1Localisation.isFrench();
                    }
                }
            });
        } catch (Throwable t) {}
    }

    @Override
    public void onGameLoad(boolean newGame) {
        super.onGameLoad(newGame);
        X1Localisation.setFrenchOverride(null);
        try {
            if (Global.getSector() != null) {
                if (Global.getSector().getMemoryWithoutUpdate() != null) {
                    Global.getSector().getMemoryWithoutUpdate().set("$exchangerefit_hasProgSMods", HAS_PROG_SMODS);
                    Global.getSector().getMemoryWithoutUpdate().set("$exchangerefit_hasAGC", HAS_AGC);
                    Global.getSector().getMemoryWithoutUpdate().set("$exchangerefit_hasAITweaks", HAS_AI_TWEAKS);
                    Global.getSector().getMemoryWithoutUpdate().set("$exchangerefit_hasLunaLib", HAS_LUNALIB);
                }
                Global.getSector().addTransientScript(new X1ClavierScript());
            }
        } catch (Throwable t) {}
    }
}
