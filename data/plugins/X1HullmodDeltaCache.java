package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.fleet.FleetMemberType;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class X1HullmodDeltaCache {

    public static class HullmodDelta {
        public String modId;
        public float armorPct = 0f;
        public float hullPct = 0f;
        public float shieldEffPct = 0f;
        public float fluxCapPct = 0f;
        public float fluxDissPct = 0f;
        public float speedPct = 0f;
        public float rangePct = 0f;
        public float maxBurnFlat = 0f;
        public float cargoPct = 0f;
        public float fuelPct = 0f;
        public float fuelUsePct = 0f;
        public float supplyUsePct = 0f;
        public float sensorProfilePct = 0f;
        public float sensorStrengthPct = 0f;
        public boolean isMeasured = false;
    }

    private static final Map CACHE = new HashMap();
    private static boolean initialized = false;

    public static void clearCache() {
        CACHE.clear();
        initialized = false;
    }

    public static HullmodDelta getDelta(String modId) {
        if (!initialized) {
            buildCache();
        }
        return (HullmodDelta) CACHE.get(modId);
    }

    public static void buildCache() {
        CACHE.clear();
        initialized = true;
        if (Global.getSettings() == null) return;

        List allMods = Global.getSettings().getAllHullModSpecs();
        if (allMods == null || allMods.isEmpty()) return;

        ShipHullSpecAPI refHull = trouverCoqueReference();
        if (refHull == null) return;

        try {
            ShipVariantAPI baseVar = Global.getSettings().createEmptyVariant("x1_sim_base", refHull);
            FleetMemberAPI baseMember = Global.getFactory().createFleetMember(FleetMemberType.SHIP, baseVar);
            baseMember.updateStats();

            float bArmor = Math.max(1f, baseMember.getStats().getArmorBonus().computeEffective(refHull.getArmorRating()));
            float bHull = Math.max(1f, baseMember.getStats().getHullBonus().computeEffective(refHull.getHitpoints()));
            float bShield = Math.max(0.01f, baseMember.getStats().getShieldDamageTakenMult().getModifiedValue());
            float bFluxCap = Math.max(1f, baseMember.getStats().getFluxCapacity().getModifiedValue());
            float bFluxDiss = Math.max(1f, baseMember.getStats().getFluxDissipation().getModifiedValue());
            float bSpeed = Math.max(1f, baseMember.getStats().getMaxSpeed().getModifiedValue());
            float bRange = Math.max(1f, baseMember.getStats().getBallisticWeaponRangeBonus().computeEffective(1000f));
            float bBurn = baseMember.getStats().getMaxBurnLevel().getModifiedValue();
            float bCargo = Math.max(1f, baseMember.getCargoCapacity());
            float bFuel = Math.max(1f, baseMember.getFuelCapacity());
            float bFuelUse = Math.max(0.01f, baseMember.getFuelUse());
            float bSupply = Math.max(0.01f, baseMember.getStats().getSuppliesPerMonth().getModifiedValue());
            float bSensProf = baseMember.getStats().getSensorProfile().getModifiedValue();
            float bSensStr = baseMember.getStats().getSensorStrength().getModifiedValue();

            for (int i = 0; i < allMods.size(); i++) {
                HullModSpecAPI hm = (HullModSpecAPI) allMods.get(i);
                if (hm == null || hm.isHidden() || hm.isHiddenEverywhere()) continue;

                HullmodDelta d = new HullmodDelta();
                d.modId = hm.getId();

                try {
                    ShipVariantAPI testVar = Global.getSettings().createEmptyVariant("x1_sim_test", refHull);
                    testVar.addMod(hm.getId());
                    FleetMemberAPI testMember = Global.getFactory().createFleetMember(FleetMemberType.SHIP, testVar);
                    testMember.updateStats();

                    float tArmor = testMember.getStats().getArmorBonus().computeEffective(refHull.getArmorRating());
                    float tHull = testMember.getStats().getHullBonus().computeEffective(refHull.getHitpoints());
                    float tShield = testMember.getStats().getShieldDamageTakenMult().getModifiedValue();
                    float tFluxCap = testMember.getStats().getFluxCapacity().getModifiedValue();
                    float tFluxDiss = testMember.getStats().getFluxDissipation().getModifiedValue();
                    float tSpeed = testMember.getStats().getMaxSpeed().getModifiedValue();
                    float tRange = Math.max(
                            testMember.getStats().getBallisticWeaponRangeBonus().computeEffective(1000f),
                            testMember.getStats().getEnergyWeaponRangeBonus().computeEffective(1000f)
                    );
                    float tBurn = testMember.getStats().getMaxBurnLevel().getModifiedValue();
                    float tCargo = testMember.getCargoCapacity();
                    float tFuel = testMember.getFuelCapacity();
                    float tFuelUse = testMember.getFuelUse();
                    float tSupply = testMember.getStats().getSuppliesPerMonth().getModifiedValue();
                    float tSensProf = testMember.getStats().getSensorProfile().getModifiedValue();
                    float tSensStr = testMember.getStats().getSensorStrength().getModifiedValue();

                    d.armorPct = ((tArmor - bArmor) / bArmor) * 100f;
                    d.hullPct = ((tHull - bHull) / bHull) * 100f;
                    d.shieldEffPct = ((bShield - tShield) / bShield) * 100f;
                    d.fluxCapPct = ((tFluxCap - bFluxCap) / bFluxCap) * 100f;
                    d.fluxDissPct = ((tFluxDiss - bFluxDiss) / bFluxDiss) * 100f;
                    d.speedPct = ((tSpeed - bSpeed) / bSpeed) * 100f;
                    d.rangePct = ((tRange - bRange) / bRange) * 100f;
                    d.maxBurnFlat = tBurn - bBurn;
                    d.cargoPct = (tCargo > 0f) ? (((tCargo - bCargo) / bCargo) * 100f) : 0f;
                    d.fuelPct = (tFuel > 0f) ? (((tFuel - bFuel) / bFuel) * 100f) : 0f;
                    d.fuelUsePct = (tFuelUse > 0f) ? (((tFuelUse - bFuelUse) / bFuelUse) * 100f) : 0f;
                    d.supplyUsePct = (tSupply > 0f) ? (((tSupply - bSupply) / bSupply) * 100f) : 0f;

                    if (bSensProf > 1f && tSensProf > 1f) {
                        d.sensorProfilePct = ((tSensProf - bSensProf) / bSensProf) * 100f;
                    } else {
                        d.sensorProfilePct = testMember.getStats().getSensorProfile().getPercentMod();
                    }
                    if (bSensStr > 1f && tSensStr > 1f) {
                        d.sensorStrengthPct = ((tSensStr - bSensStr) / bSensStr) * 100f;
                    } else {
                        d.sensorStrengthPct = testMember.getStats().getSensorStrength().getPercentMod();
                    }
                    d.isMeasured = true;
                } catch (Throwable ignored) {}

                CACHE.put(hm.getId(), d);
            }
        } catch (Throwable ignored) {}
    }

    private static ShipHullSpecAPI trouverCoqueReference() {
        List hulls = Global.getSettings().getAllShipHullSpecs();
        if (hulls == null) return null;
        for (int i = 0; i < hulls.size(); i++) {
            ShipHullSpecAPI hs = (ShipHullSpecAPI) hulls.get(i);
            if (hs != null && hs.getHullSize() == HullSize.CRUISER && !hs.isDHull()
                    && hs.getArmorRating() >= 300f && hs.getCargo() >= 50f && hs.getFuel() >= 50f) {
                return hs;
            }
        }
        return null;
    }

    public static String formaterResumeEffetsReels(HullmodDelta d) {
        if (d == null || !d.isMeasured) return "";
        StringBuilder sb = new StringBuilder();
        ajouterDelta(sb, X1Localisation.tr("Armor", "Blindage"), d.armorPct);
        ajouterDelta(sb, X1Localisation.tr("Hull", "Coque"), d.hullPct);
        ajouterDelta(sb, X1Localisation.tr("Shield Eff", "Effic. Bouclier"), d.shieldEffPct);
        ajouterDelta(sb, X1Localisation.tr("Flux Diss", "Dissip. Flux"), d.fluxDissPct);
        ajouterDelta(sb, X1Localisation.tr("Flux Cap", "Cap. Flux"), d.fluxCapPct);
        ajouterDelta(sb, X1Localisation.tr("Range", "Portee"), d.rangePct);
        ajouterDelta(sb, X1Localisation.tr("Speed", "Vitesse"), d.speedPct);
        if (Math.abs(d.maxBurnFlat) >= 0.5f) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(d.maxBurnFlat > 0 ? "+" : "").append(Math.round(d.maxBurnFlat)).append(" Burn");
        }
        ajouterDelta(sb, X1Localisation.tr("Cargo", "Soute"), d.cargoPct);
        ajouterDelta(sb, X1Localisation.tr("Fuel Cap", "Cap. Fuel"), d.fuelPct);
        ajouterDelta(sb, X1Localisation.tr("Fuel Use", "Conso Fuel"), d.fuelUsePct);
        ajouterDelta(sb, X1Localisation.tr("Maint.", "Entretien"), d.supplyUsePct);
        ajouterDelta(sb, X1Localisation.tr("Sensor Prof.", "Profil Radar"), d.sensorProfilePct);
        return sb.toString();
    }

    private static void ajouterDelta(StringBuilder sb, String label, float pct) {
        if (Math.abs(pct) < 1.5f || Math.abs(pct) > 500f) return;
        if (sb.length() > 0) sb.append(" | ");
        int v = Math.round(pct);
        sb.append(v > 0 ? "+" : "").append(v).append("% ").append(label);
    }
}
