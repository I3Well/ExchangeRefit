package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.ModSpecAPI;
import com.fs.starfarer.api.characters.SkillSpecAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.loading.FighterWingSpecAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;

public class X1ModChecker {

    public static final int TYPE_WEAPON = 0;
    public static final int TYPE_HULLMOD = 1;
    public static final int TYPE_FIGHTER = 2;
    public static final int TYPE_SKILL = 3;
    public static final int TYPE_HULL = 4;

    public static String getNomModOrigine(String specId, boolean isHullmod) {
        return getNomModOrigineParType(specId, isHullmod ? TYPE_HULLMOD : TYPE_WEAPON);
    }

    public static String getNomModOrigineParType(String specId, int type) {
        if (specId == null || specId.trim().isEmpty()) return "Vanilla";
        String cleanId = specId.trim();

        try {
            ModSpecAPI modSpec = null;

            if (type == TYPE_HULLMOD) {
                HullModSpecAPI hSpec = Global.getSettings().getHullModSpec(cleanId);
                if (hSpec != null) modSpec = hSpec.getSourceMod();
            } else if (type == TYPE_WEAPON) {
                WeaponSpecAPI wSpec = Global.getSettings().getWeaponSpec(cleanId);
                if (wSpec != null) modSpec = wSpec.getSourceMod();
            } else if (type == TYPE_FIGHTER) {
                FighterWingSpecAPI fSpec = Global.getSettings().getFighterWingSpec(cleanId);
                if (fSpec != null) modSpec = fSpec.getSourceMod();
            } else if (type == TYPE_SKILL) {
                SkillSpecAPI sSpec = Global.getSettings().getSkillSpec(cleanId);
                if (sSpec != null) modSpec = sSpec.getSourceMod();
            } else if (type == TYPE_HULL) {
                ShipHullSpecAPI hullSpec = Global.getSettings().getHullSpec(cleanId);
                if (hullSpec != null) modSpec = hullSpec.getSourceMod();
            }

            if (modSpec == null) return "Vanilla";

            String modId = modSpec.getId();
            if (modId == null || modId.isEmpty() || modId.equals("core") || modId.equals("vacant")) {
                return "Vanilla";
            }

            if (modSpec.getName() != null && !modSpec.getName().isEmpty()) {
                return modSpec.getName();
            }
            return modId;

        } catch (Throwable t) {}

        return "Vanilla";
    }

    public static boolean existeDansJeu(String specId, int type) {
        if (specId == null || specId.trim().isEmpty()) return false;
        String cleanId = specId.trim();
        try {
            if (type == TYPE_WEAPON) return Global.getSettings().getWeaponSpec(cleanId) != null;
            if (type == TYPE_HULLMOD) return Global.getSettings().getHullModSpec(cleanId) != null;
            if (type == TYPE_FIGHTER) return Global.getSettings().getFighterWingSpec(cleanId) != null;
            if (type == TYPE_SKILL) return Global.getSettings().getSkillSpec(cleanId) != null;
            if (type == TYPE_HULL) return Global.getSettings().getHullSpec(cleanId) != null;
        } catch (Throwable t) {}
        return false;
    }
}
