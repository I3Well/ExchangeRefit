package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.combat.ShieldAPI.ShieldType;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.combat.WeaponAPI.AIHints;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import java.util.ArrayList;
import java.util.List;

public class X1FleetAdvisorHelper {

    public static class ShipWeaknessAlert {
        public int shipIndex;
        public FleetMemberAPI member;
        public String label;
        public String issue;
        public ShipWeaknessAlert(int idx, FleetMemberAPI m, String lbl, String iss) {
            this.shipIndex = idx; this.member = m; this.label = lbl; this.issue = iss;
        }
    }

    public static class FleetSummary {
        public int shipCount = 0;
        public int minBurn = 20;
        public String slowestShipName = "";
        public float supplyPerDay = 0f;
        public float fuelPerLY = 0f;
        public float cargoCap = 0f;
        public float fuelCap = 0f;
        public int crewRequired = 0;
        public int crewCurrent = 0;
        public int totalBays = 0;
        public float kineticRatio = 0.5f;
        public float heRatio = 0.5f;
        public List alerts = new ArrayList();
    }

    public static FleetSummary analyserVaisseauSeul(FleetMemberAPI member) {
        FleetSummary fs = new FleetSummary();
        if (member == null || member.getVariant() == null) return fs;

        ShipVariantAPI v = member.getVariant();
        fs.shipCount = 1;
        fs.minBurn = (int) member.getStats().getMaxBurnLevel().getModifiedValue();
        fs.slowestShipName = member.getShipName() + " (" + v.getHullSpec().getHullName() + ", Burn " + fs.minBurn + ")";
        fs.supplyPerDay = member.getStats().getSuppliesPerMonth().getModifiedValue() / 30f;
        fs.fuelPerLY = member.getStats().getFuelUseMod().computeEffective(v.getHullSpec().getFuelPerLY());
        fs.cargoCap = member.getStats().getCargoMod().computeEffective(v.getHullSpec().getCargo());
        fs.fuelCap = member.getStats().getFuelMod().computeEffective(v.getHullSpec().getFuel());
        fs.crewRequired = (int) member.getMinCrew();
        fs.crewCurrent = (Global.getSector() != null && Global.getSector().getPlayerFleet() != null)
                ? Math.min(fs.crewRequired, Global.getSector().getPlayerFleet().getCargo().getCrew())
                : fs.crewRequired;
        fs.totalBays = v.getHullSpec().getFighterBays();

        float totalKin = 0f;
        float totalHe = 0f;
        float wFlux = 0f;
        int pdCount = 0;
        int weaponCount = 0;

        for (String sId : v.getFittedWeaponSlots()) {
            String wId = v.getWeaponId(sId);
            if (wId == null || wId.isEmpty()) continue;
            WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
            if (ws == null) continue;
            weaponCount++;
            float dps = ws.getDerivedStats() != null ? ws.getDerivedStats().getDps() : 0f;
            wFlux += ws.getDerivedStats() != null ? ws.getDerivedStats().getFluxPerSecond() : 0f;
            if (ws.getAIHints() != null && ws.getAIHints().contains(AIHints.PD)) pdCount++;
            if (ws.getDamageType() != null) {
                String d = ws.getDamageType().name();
                if ("KINETIC".equals(d)) totalKin += dps;
                else if ("HIGH_EXPLOSIVE".equals(d)) totalHe += dps;
            }
        }

        float sumDmg = totalKin + totalHe;
        if (sumDmg > 0f) {
            fs.kineticRatio = totalKin / sumDmg;
            fs.heRatio = totalHe / sumDmg;
        }

        String sName = member.getShipName() + " (" + v.getHullSpec().getHullName() + ")";
        float diss = member.getStats().getFluxDissipation().getModifiedValue();
        if (wFlux > diss * 1.45f && diss > 0f) {
            fs.alerts.add(new ShipWeaknessAlert(0, member, sName, X1Localisation.trf("Flux Overload (Weapons: %d/s vs Diss: %d/s)", "Surcharge Flux (Armes : %d/s vs Diss : %d/s)", Integer.valueOf((int) wFlux), Integer.valueOf((int) diss))));
        }
        if (!member.isCivilian() && (member.getCaptain() == null || member.getCaptain().isDefault()) && v.getHullSpec().getHullSize().ordinal() >= 3) {
            fs.alerts.add(new ShipWeaknessAlert(0, member, sName, X1Localisation.tr("Cruiser/Capital without Officer or AI Core", "Croiseur/Capital sans Officier ni Noyau IA")));
        }
        if (!member.isCivilian() && pdCount == 0 && v.getHullSpec().getShieldType() != ShieldType.PHASE) {
            fs.alerts.add(new ShipWeaknessAlert(0, member, sName, X1Localisation.tr("No Point Defense (PD) equipped", "Aucune Defense Point (PD) equipee")));
        }
        if (!member.isCivilian() && weaponCount == 0 && fs.totalBays == 0) {
            fs.alerts.add(new ShipWeaknessAlert(0, member, sName, X1Localisation.tr("No weapons or fighters installed", "Aucun armement ni chasseur installe")));
        }
        if (fs.minBurn <= 7) {
            fs.alerts.add(new ShipWeaknessAlert(0, member, sName, X1Localisation.trf("Low cruise speed (Burn %d)", "Vitesse de croisiere faible (Burn %d)", Integer.valueOf(fs.minBurn))));
        }
        return fs;
    }

    public static FleetSummary analyserArchiveSeule(X1StructureArchive arc) {
        FleetSummary fs = new FleetSummary();
        if (arc == null) return fs;
        fs.shipCount = 1;
        fs.minBurn = 8;
        fs.totalBays = arc.wingsMeta != null ? arc.wingsMeta.size() : 0;

        ShipHullSpecAPI hs = (!arc.hullId.isEmpty() && X1ModChecker.existeDansJeu(arc.hullId, X1ModChecker.TYPE_HULL))
                ? Global.getSettings().getHullSpec(arc.hullId) : null;
        if (hs != null) {
            fs.minBurn = 8;
            fs.supplyPerDay = hs.getSuppliesPerMonth() / 30f;
            fs.fuelPerLY = hs.getFuelPerLY();
            fs.cargoCap = hs.getCargo();
            fs.fuelCap = hs.getFuel();
            fs.crewRequired = (int) hs.getMinCrew();
            fs.crewCurrent = fs.crewRequired;
        }

        float totalKin = 0f;
        float totalHe = 0f;
        float totalDps = 0f;
        int pdCount = 0;

        if (arc.armesMeta != null) {
            for (int i = 0; i < arc.armesMeta.size(); i++) {
                X1ArmeArchiveMeta am = (X1ArmeArchiveMeta) arc.armesMeta.get(i);
                totalDps += am.dps;
                if ("KINETIC".equalsIgnoreCase(am.damageType)) totalKin += am.dps;
                else if ("HIGH_EXPLOSIVE".equalsIgnoreCase(am.damageType)) totalHe += am.dps;
                if (am.disponibleDansJeu) {
                    WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(am.weaponId);
                    if (ws != null && ws.getAIHints() != null && ws.getAIHints().contains(AIHints.PD)) pdCount++;
                } else if ("SMALL".equalsIgnoreCase(am.size) && am.range <= 500) {
                    pdCount++;
                }
            }
        }

        float sumDmg = totalKin + totalHe;
        if (sumDmg > 0f) {
            fs.kineticRatio = totalKin / sumDmg;
            fs.heRatio = totalHe / sumDmg;
        }

        String sName = (arc.hullName != null && !arc.hullName.isEmpty()) ? arc.hullName : arc.hullId;
        if (hs != null) {
            float diss = hs.getFluxDissipation() + (arc.fluxVents * 10f);
            if (diss > 0f && (totalDps * 0.85f) > diss * 1.45f) {
                fs.alerts.add(new ShipWeaknessAlert(0, null, sName, X1Localisation.tr("Estimated Flux Overload", "Surcharge Flux estimee")));
            }
        }
        if (pdCount == 0 && (hs == null || hs.getShieldType() != ShieldType.PHASE)) {
            fs.alerts.add(new ShipWeaknessAlert(0, null, sName, X1Localisation.tr("No Point Defense (PD) detected", "Aucune Defense Point (PD) detectee")));
        }
        return fs;
    }

    public static FleetSummary analyserFlotteJoueur(FleetMemberAPI excludeMember) {
        FleetSummary fs = new FleetSummary();
        if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return fs;
        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        List members = fleet.getFleetData().getMembersInPriorityOrder();
        if (members == null || members.isEmpty()) return fs;

        fs.shipCount = members.size();
        fs.minBurn = (int) fleet.getFleetData().getMinBurnLevel();
        fs.supplyPerDay = fleet.getStats().getDynamic().getMod("maintenance_cost_mult").computeEffective(0f);
        if (fleet.getLogistics() != null) {
            fs.supplyPerDay = fleet.getLogistics().getShipMaintenanceSupplyCost();
            fs.fuelPerLY = fleet.getLogistics().getFuelCostPerLightYear();
        }
        fs.cargoCap = fleet.getCargo().getMaxCapacity();
        fs.fuelCap = fleet.getCargo().getMaxFuel();
        fs.crewCurrent = fleet.getCargo().getCrew();

        float totalKin = 0f, totalHe = 0f;
        for (int i = 0; i < members.size(); i++) {
            FleetMemberAPI m = (FleetMemberAPI) members.get(i);
            if (m == null || m.getVariant() == null) continue;
            ShipVariantAPI v = m.getVariant();
            fs.crewRequired += (int) m.getMinCrew();
            fs.totalBays += v.getHullSpec().getFighterBays();

            int shipBurn = (int) m.getStats().getMaxBurnLevel().getModifiedValue();
            if (shipBurn <= fs.minBurn && fs.slowestShipName.isEmpty()) {
                fs.slowestShipName = m.getShipName() + " (" + v.getHullSpec().getHullName() + ", Burn " + shipBurn + ")";
            }

            float wFlux = 0f;
            int pdCount = 0;
            for (String sId : v.getFittedWeaponSlots()) {
                String wId = v.getWeaponId(sId);
                if (wId == null || wId.isEmpty()) continue;
                WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
if (ws == null) continue;
float dps = ws.getDerivedStats() != null ? ws.getDerivedStats().getDps() : 0f;
wFlux += ws.getDerivedStats() != null ? ws.getDerivedStats().getFluxPerSecond() : 0f;
if (ws.getAIHints() != null && ws.getAIHints().contains(AIHints.PD)) pdCount++;
if (ws.getDamageType() != null) {
String d = ws.getDamageType().name();
if ("KINETIC".equals(d)) totalKin += dps;
else if ("HIGH_EXPLOSIVE".equals(d)) totalHe += dps;
}
}
if (m == excludeMember) continue;
String sName = m.getShipName() + " (" + v.getHullSpec().getHullName() + ")";
float diss = m.getStats().getFluxDissipation().getModifiedValue();
if (wFlux > diss * 1.45f && diss > 0f) {
fs.alerts.add(new ShipWeaknessAlert(i, m, sName, X1Localisation.trf("Flux Overload (Weapons: %d/s vs Diss: %d/s)", "Surcharge Flux (Armes : %d/s vs Diss : %d/s)", Integer.valueOf((int) wFlux), Integer.valueOf((int) diss))));
} else if (!m.isCivilian() && (m.getCaptain() == null || m.getCaptain().isDefault()) && v.getHullSpec().getHullSize().ordinal() >= 3) {
fs.alerts.add(new ShipWeaknessAlert(i, m, sName, X1Localisation.tr("Cruiser/Capital without Officer or AI Core", "Croiseur/Capital sans Officier ni Noyau IA")));
} else if (!m.isCivilian() && pdCount == 0 && v.getHullSpec().getShieldType() != ShieldType.PHASE) {
fs.alerts.add(new ShipWeaknessAlert(i, m, sName, X1Localisation.tr("No Point Defense (PD) equipped", "Aucune Defense Point (PD) equipee")));
} else if (shipBurn <= fs.minBurn && fs.minBurn <= 8) {
fs.alerts.add(new ShipWeaknessAlert(i, m, sName, X1Localisation.trf("Slows down entire fleet (Burn %d)", "Freine la vitesse de toute la flotte (Burn %d)", Integer.valueOf(shipBurn))));
}
}
float sumDmg = totalKin + totalHe;
if (sumDmg > 0f) {
fs.kineticRatio = totalKin / sumDmg;
fs.heRatio = totalHe / sumDmg;
}
return fs;
}
    public static int trouverProchainSlotLibre(String hullId) {
        if (hullId == null || hullId.isEmpty()) return 1;
        for (int slot = 1; slot <= 10; slot++) {
            String fName = "exchangerefit_" + hullId + "_slot" + slot + ".txt";
            if (!Global.getSettings().fileExistsInCommon(fName)) {
                return slot;
            }
        }
        return 1;
    }

}