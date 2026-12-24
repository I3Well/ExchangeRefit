package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI.SkillLevelAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShieldAPI.ShieldType;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class X1RefitTacticalAnalyzer {

    private static final Map AUDIT_CACHE = new HashMap();
    private static final Map PROFILE_CACHE = new HashMap();
    private static final Map STATE_CACHE = new HashMap();

    public static void viderCacheAudits() {
        AUDIT_CACHE.clear();
        PROFILE_CACHE.clear();
        STATE_CACHE.clear();
    }

    private static String construireCleVaisseau(FleetMemberAPI m) {
        if (m == null) return "null";
        StringBuilder sb = new StringBuilder();
        sb.append(m.getId()).append('|')
          .append(X1Localisation.isFrench()).append('|');
        if (m.getVariant() != null) {
            ShipVariantAPI v = m.getVariant();
            sb.append(v.getHullVariantId()).append('|')
              .append(v.getNumFluxVents()).append(':')
              .append(v.getNumFluxCapacitors()).append('|')
              .append(v.getFittedWeaponSlots().size()).append('|')
              .append(v.getHullMods().hashCode()).append('|')
              .append(v.getSMods().hashCode()).append('|')
              .append(v.getFittedWings().hashCode()).append('|');
        }
        PersonAPI cap = m.getCaptain();
        if (cap != null && !cap.isDefault()) {
            sb.append(cap.getId()).append(':').append(cap.getStats() != null ? cap.getStats().getLevel() : 0);
        } else {
            sb.append("nocap");
        }
        return sb.toString();
    }

    private static String construireCleArchive(X1StructureArchive arc, FleetMemberAPI fallback) {
        if (arc == null) return "null";
        StringBuilder sb = new StringBuilder();
        sb.append("ARC|").append(X1Localisation.isFrench()).append('|')
          .append(arc.hullId).append('|')
          .append(arc.buildTag).append('|')
          .append(arc.fluxVents).append(':').append(arc.fluxCapacitors).append('|')
          .append(arc.armes.hashCode()).append('|')
          .append(arc.hullmods.hashCode()).append('|')
          .append(arc.smods.hashCode()).append('|')
          .append(arc.wings.hashCode()).append('|')
          .append(arc.officier).append('|')
          .append(fallback != null ? fallback.getId() : "nofb");
        return sb.toString();
    }

    public static class TacticalState {
        public String title = "";
        public String hullName = "";
        public String hullId = "";
        public HullSize hullSize = HullSize.CRUISER;
        public boolean isArchive = false;

        public String roleTag = "";
        public String aiFocusTag = "";
        public String shieldTypeLabel = "";
        public String officerSummary = "";
        public String agcProfileLabel = "";
        public List agcRuleLines = new ArrayList();

        public int opUsed = 0;
        public int opMax = 0;
        public int vents = 0;
        public int caps = 0;
        public int dpBase = 0;
        public int dpEffective = 0;

        public int totalBays = 0;
        public int wingCount = 0;
        public int wingCountFighters = 0;
        public int wingCountInterceptors = 0;
        public int wingCountBombers = 0;
        public int wingCountSupport = 0;
        public int wingBaseDps = 0;
        public int wingModDps = 0;
        public int wingKinDps = 0;
        public int wingHeDps = 0;
        public int wingEnDps = 0;
        public int wingFragDps = 0;
        public int wingMaxRange = 0;
        public float wingBaseAvgRefit = 0f;
        public float wingModAvgRefit = 0f;
        public String wingNamesSummary = "";

        public int baseHull = 0;
        public int modHull = 0;
        public String hullSources = "";

        public int baseArmor = 0;
        public int modArmor = 0;
        public String armorSources = "";

        public int baseSpeed = 0;
        public int modSpeed = 0;
        public String speedSources = "";

        public int baseFluxDiss = 0;
        public int equippedFluxDiss = 0;
        public int modFluxDiss = 0;
        public String fluxDissSources = "";

        public int baseFluxCap = 0;
        public int equippedFluxCap = 0;
        public int modFluxCap = 0;
        public String fluxCapSources = "";

        public int shieldEffHp = 0;
        public float shieldEfficiency = 1.0f;
        public float fullVentSeconds = 0f;

        public float suppliesPerMonth = 0f;
        public int maxBurn = 0;
        public int fuelCap = 0;
        public float fuelPerLY = 0f;
        public int cargoCap = 0;
        public int minCrew = 0;
        public int maxCrew = 0;
        public int sensorStrength = 0;
        public int sensorProfile = 0;

        public int baseTotalDps = 0;
        public int modTotalDps = 0;
        public int sustainedDps = 0;
        public String totalDpsSources = "";

        public int baseWeaponFlux = 0;
        public int modWeaponFlux = 0;
        public float baseDpsPerFlux = 0f;
        public float modDpsPerFlux = 0f;

        public int baseWeightedRange = 0;
        public int weightedRange = 0;
        public String rangeSources = "";
        public int minCombatRange = 0;
        public int maxWeaponRange = 0;

        public int baseKinDps = 0;
        public int modKinDps = 0;
        public String kinSources = "";

        public int baseHeDps = 0;
        public int modHeDps = 0;
        public String heSources = "";

        public int baseEnDps = 0;
        public int modEnDps = 0;
        public String enSources = "";

        public int baseFragDps = 0;
        public int modFragDps = 0;
        public String fragSources = "";

        public int baseMisDps = 0;
        public int modMisDps = 0;
        public String misSources = "";

        public int baseEmpPerSec = 0;
        public int modEmpPerSec = 0;
        public String empSources = "";

        public int pdCount = 0;
        public int basePdDps = 0;
        public int modPdDps = 0;
        public String pdSources = "";

        public List weaponDetails = new ArrayList();
        public List modifierGains = new ArrayList();
        public List strengths = new ArrayList();
        public List weaknesses = new ArrayList();
        public List synergyAdvice = new ArrayList();
    }

    public static class TacticalReport {
        public TacticalState bareState;
        public TacticalState currentState;
        public TacticalState refState;
        public boolean hasReference = false;
        public String refSourceLabel = "";
    }

    public static TacticalReport analyserContexte(X1RefitState state) {
        TacticalReport rep = new TacticalReport();
        if (state == null) return rep;

        boolean inspectRight = "RIGHT".equals(state.inspectSide);
        FleetMemberAPI activeMember = inspectRight ? state.targetShip : state.leftShip;
        String activeMode = inspectRight ? state.rightTargetMode : state.leftSourceMode;
        String activeArcFile = inspectRight ? state.getRightArchiveFile() : state.getSelectedArchiveFile();

        if ("ARCHIVE".equals(activeMode) && !activeArcFile.isEmpty()) {
            X1StructureArchive arc = state.getArchiveChargee(activeArcFile);
            rep.bareState = calculerChassisNu(arc.hullId, arc.hullName);
            rep.currentState = calculerEtatArchive(arc, state.targetShip);
        } else if ("SLOT".equals(activeMode)) {
            FleetMemberAPI refHullMember = (state.leftShip != null) ? state.leftShip : state.targetShip;
            String hullId = (refHullMember != null && refHullMember.getHullSpec() != null) ? refHullMember.getHullSpec().getHullId() : "";
            String slotFile = (!hullId.isEmpty()) ? X1MecaniqueIO.assainirNomFichier(hullId, state.selectedSlot) : "";
            if (!slotFile.isEmpty() && Global.getSettings().fileExistsInCommon(slotFile)) {
                X1StructureArchive arc = state.getArchiveChargee(slotFile);
                rep.bareState = calculerChassisNu(arc.hullId, arc.hullName);
                rep.currentState = calculerEtatArchive(arc, refHullMember);
            } else if (refHullMember != null) {
                rep.bareState = calculerChassisNu(refHullMember.getHullSpec().getHullId(), refHullMember.getHullSpec().getHullName());
                rep.currentState = calculerEtatVaisseau(refHullMember);
            }
        } else if (activeMember != null) {
            rep.bareState = calculerChassisNu(activeMember.getHullSpec().getHullId(), activeMember.getHullSpec().getHullName());
            rep.currentState = calculerEtatVaisseau(activeMember);
        } else if (!activeArcFile.isEmpty()) {
            X1StructureArchive arc = state.getArchiveChargee(activeArcFile);
            rep.bareState = calculerChassisNu(arc.hullId, arc.hullName);
            rep.currentState = calculerEtatArchive(arc, state.targetShip);
        }

        if (rep.bareState == null) rep.bareState = new TacticalState();
        if (rep.currentState == null) rep.currentState = rep.bareState;

        if (!inspectRight) {
            if ("FLEET".equals(state.rightTargetMode) && state.targetShip != null && state.targetShip != activeMember) {
                rep.hasReference = true;
                rep.refSourceLabel = X1Localisation.tr("Target Ship: ", "Cible Vaisseau : ") + state.targetShip.getShipName();
                rep.refState = calculerEtatVaisseau(state.targetShip);
} else if ("ARCHIVE".equals(state.rightTargetMode) && !state.getRightArchiveFile().isEmpty()) {
X1StructureArchive rArc = state.getArchiveChargee(state.getRightArchiveFile());
rep.hasReference = true;
rep.refSourceLabel = X1Localisation.tr("Target Archive: ", "Archive Cible : ") + rArc.hullName;
rep.refState = calculerEtatArchive(rArc, activeMember);
} else if ("SLOT".equals(state.rightTargetMode) && rep.currentState != null && !rep.currentState.hullId.isEmpty()) {
String sFile = X1MecaniqueIO.assainirNomFichier(rep.currentState.hullId, state.selectedSlot);
if (Global.getSettings().fileExistsInCommon(sFile)) {
X1StructureArchive sArc = state.getArchiveChargee(sFile);
rep.hasReference = true;
rep.refSourceLabel = X1Localisation.trf("Reference Slot #%d", "Slot Reference #%d", Integer.valueOf(state.selectedSlot));
rep.refState = calculerEtatArchive(sArc, activeMember);
}
}
} else if (state.leftShip != null && state.leftShip != activeMember) {
rep.hasReference = true;
rep.refSourceLabel = X1Localisation.tr("Source Ship: ", "Source Vaisseau : ") + state.leftShip.getShipName();
rep.refState = calculerEtatVaisseau(state.leftShip);
}
return rep;
}
public static TacticalState calculerChassisNu(String hullId, String fallbackName) {
String key = "BARE|" + X1Localisation.isFrench() + "|" + (hullId != null ? hullId : "");
if (STATE_CACHE.containsKey(key)) {
return (TacticalState) STATE_CACHE.get(key);
}
TacticalState st = new TacticalState();
st.hullId = hullId != null ? hullId : "";
st.hullName = fallbackName != null ? fallbackName : st.hullId;
st.title = X1Localisation.tr("BARE HULL: ", "CHASSIS NU : ") + st.hullName;
if (st.hullId.isEmpty() || !X1ModChecker.existeDansJeu(st.hullId, X1ModChecker.TYPE_HULL)) return st;
ShipHullSpecAPI hs = Global.getSettings().getHullSpec(st.hullId);
if (hs == null) return st;
st.hullName = hs.getHullName();
st.title = X1Localisation.tr("BARE HULL: ", "CHASSIS NU : ") + st.hullName;
st.hullSize = hs.getHullSize();
st.opMax = hs.getOrdnancePoints(null);
st.dpBase = (int) hs.getSuppliesToRecover();
st.dpEffective = st.dpBase;
st.totalBays = hs.getFighterBays();
st.baseHull = (int) hs.getHitpoints();
st.modHull = st.baseHull;
st.baseArmor = (int) hs.getArmorRating();
st.modArmor = st.baseArmor;
st.baseSpeed = hs.getEngineSpec() != null ? (int) hs.getEngineSpec().getMaxSpeed() : 0;
st.modSpeed = st.baseSpeed;
st.baseFluxDiss = (int) hs.getFluxDissipation();
st.equippedFluxDiss = st.baseFluxDiss;
st.modFluxDiss = st.baseFluxDiss;
st.baseFluxCap = (int) hs.getFluxCapacity();
st.equippedFluxCap = st.baseFluxCap;
st.modFluxCap = st.baseFluxCap;
st.suppliesPerMonth = hs.getSuppliesPerMonth();
st.maxBurn = 0;
st.fuelCap = (int) hs.getFuel();
st.fuelPerLY = hs.getFuelPerLY();
st.cargoCap = (int) hs.getCargo();
st.minCrew = (int) hs.getMinCrew();
st.maxCrew = (int) hs.getMaxCrew();
st.sensorStrength = 0;
st.sensorProfile = 0;
ShieldType shType = hs.getShieldType();
if (shType == ShieldType.NONE || shType == null) {
st.shieldTypeLabel = X1Localisation.tr("No Shield (Armor Tank)", "Sans Bouclier (Tank Blindage)");
} else {
float eff = hs.getShieldSpec() != null ? hs.getShieldSpec().getFluxPerDamageAbsorbed() : 1.0f;
st.shieldEfficiency = Math.max(0.05f, eff);
st.shieldEffHp = Math.round(st.modFluxCap / st.shieldEfficiency);
st.shieldTypeLabel = (shType == ShieldType.OMNI ? "Omni-Shield" : "Front Shield") + String.format(" (Eff. %.2f)", Float.valueOf(st.shieldEfficiency));
}
st.roleTag = determinerRoleChassi(hs);
st.aiFocusTag = X1Localisation.tr("Balanced / Unarmed", "Equilibre / Non arme");
st.officerSummary = X1Localisation.tr("No Officer (Base Hull)", "Aucun Officier (Coque Nue)");
st.agcProfileLabel = X1Localisation.tr("Default AI", "IA Standard");
st.strengths.add(X1Localisation.tr("Factory hull baseline before weapons, hullmods, and officer skills.", "Reference d'usine de la coque avant armement, hullmods et competences."));
if (STATE_CACHE.size() > 128) STATE_CACHE.clear();
STATE_CACHE.put(key, st);
return st;
}
    public static TacticalState calculerEtatVaisseau(FleetMemberAPI m) {
        if (m == null || m.getVariant() == null) return new TacticalState();
        String key = "SHIP|" + construireCleVaisseau(m);
        if (STATE_CACHE.containsKey(key)) {
            return (TacticalState) STATE_CACHE.get(key);
        }
        ShipVariantAPI v = m.getVariant();
        ShipHullSpecAPI hs = v.getHullSpec();
        MutableShipStatsAPI mStats = m.getStats();
        TacticalState st = calculerChassisNu(hs.getHullId(), hs.getHullName());
        st.title = m.getShipName() + " (" + hs.getHullName() + ")";
        st.opUsed = st.opMax - v.getUnusedOP(null);
        st.vents = v.getNumFluxVents();
        st.caps = v.getNumFluxCapacitors();
        st.dpEffective = (int) m.getDeploymentPointsCost();
        X1RefitStatsCalc.TacticalStats calc = X1RefitStatsCalc.calculerStatsVaisseau(m);
        appliquerTacticalStats(st, calc);
        st.suppliesPerMonth = mStats.getSuppliesPerMonth().getModifiedValue();
        st.maxBurn = (int) mStats.getMaxBurnLevel().getModifiedValue();
        st.fuelCap = (int) m.getFuelCapacity();
        st.fuelPerLY = m.getFuelUse();
        st.cargoCap = (int) m.getCargoCapacity();
        st.minCrew = (int) m.getMinCrew();
        st.maxCrew = (int) m.getMaxCrew();
        st.sensorStrength = (int) mStats.getSensorStrength().getModifiedValue();
        st.sensorProfile = (int) mStats.getSensorProfile().getModifiedValue();
        PersonAPI cap = m.getCaptain();
        if (cap != null && !cap.isDefault()) {
            String pName = cap.getPersonalityAPI() != null ? cap.getPersonalityAPI().getDisplayName() : "Steady";
            st.officerSummary = cap.getNameString() + " (" + pName + ", Niv." + cap.getStats().getLevel() + ")";
        } else {
            st.officerSummary = X1Localisation.tr("No Officer Assigned", "Aucun Officier Assigne");
        }
        if (X1RefitModDetector.aReglageAGC(m)) {
            st.agcProfileLabel = X1Localisation.tr("AGC Active (Custom Rules)", "AGC Actif (Regles personnalisees)");
            st.agcRuleLines = extraireReglesAGCVaisseau(v);
        } else if (X1RefitModDetector.aReglageAITweaks(m)) {
            st.agcProfileLabel = "AI Tweaks Active";
        } else {
            st.agcProfileLabel = X1Localisation.tr("Vanilla Weapon Groups", "Groupes d'armes Vanilla");
        }
        evaluerForcesFaiblessesEtConseils(st, false);
        if (STATE_CACHE.size() > 128) STATE_CACHE.clear();
        STATE_CACHE.put(key, st);
        return st;
    }

    public static TacticalState calculerEtatArchive(X1StructureArchive arc, FleetMemberAPI cibleFallback) {
        if (arc == null) return new TacticalState();
        String key = construireCleArchive(arc, cibleFallback);
        if (STATE_CACHE.containsKey(key)) {
            return (TacticalState) STATE_CACHE.get(key);
        }
        TacticalState st = calculerChassisNu(arc.hullId, arc.hullName);
        st.isArchive = true;
        st.title = X1Localisation.tr("ARCHIVE: ", "ARCHIVE : ") + arc.hullName + (arc.buildTag.isEmpty() ? "" : (" ['" + arc.buildTag + "']"));
        st.vents = arc.fluxVents;
        st.caps = arc.fluxCapacitors;
        X1RefitStatsCalc.TacticalStats calc = X1RefitStatsCalc.calculerStatsArchive(arc, cibleFallback);
        appliquerTacticalStats(st, calc);
        st.opUsed = calc.opUsed;
        if (calc.opMax > 0) st.opMax = calc.opMax;
        if (calc.dpBase > 0) st.dpBase = calc.dpBase;
        if (calc.dpEffective > 0) st.dpEffective = calc.dpEffective;
        if (calc.suppliesPerMonth > 0f) st.suppliesPerMonth = calc.suppliesPerMonth;
        if (calc.maxBurn > 0) st.maxBurn = calc.maxBurn;
        if (calc.fuelCap > 0) st.fuelCap = calc.fuelCap;
        if (calc.fuelPerLY > 0f) st.fuelPerLY = calc.fuelPerLY;
        if (calc.cargoCap > 0) st.cargoCap = calc.cargoCap;
        if (calc.minCrew > 0) st.minCrew = calc.minCrew;
        if (calc.maxCrew > 0) st.maxCrew = calc.maxCrew;
        if (calc.sensorStrength > 0) st.sensorStrength = calc.sensorStrength;
        if (calc.sensorProfile > 0) st.sensorProfile = calc.sensorProfile;
        st.officerSummary = arc.officier + arc.niveau + (arc.personality.isEmpty() ? "" : (" (" + arc.personality + ")"));
        if (!arc.agcTags.isEmpty()) {
            st.agcProfileLabel = X1Localisation.trf("AGC Archived (%d rules)", "AGC Archive (%d regles)", Integer.valueOf(arc.agcTags.size()));
            st.agcRuleLines = extraireReglesAGCArchive(arc);
        } else {
            st.agcProfileLabel = X1Localisation.tr("Vanilla Weapon Groups", "Groupes d'armes Vanilla");
        }
        evaluerForcesFaiblessesEtConseils(st, true);
        if (STATE_CACHE.size() > 128) STATE_CACHE.clear();
        STATE_CACHE.put(key, st);
        return st;
    }

    private static void appliquerTacticalStats(TacticalState st, X1RefitStatsCalc.TacticalStats c) {
        if (c == null) return;
        st.totalBays = c.totalBays > 0 ? c.totalBays : st.totalBays;
        st.wingCount = c.wingCount;
        st.wingCountFighters = c.wingCountFighters;
        st.wingCountInterceptors = c.wingCountInterceptors;
        st.wingCountBombers = c.wingCountBombers;
        st.wingCountSupport = c.wingCountSupport;
        st.wingBaseDps = c.wingBaseDps;
        st.wingModDps = c.wingModDps;
        st.wingKinDps = c.wingKinDps;
        st.wingHeDps = c.wingHeDps;
        st.wingEnDps = c.wingEnDps;
        st.wingFragDps = c.wingFragDps;
        st.wingMaxRange = c.wingMaxRange;
        st.wingBaseAvgRefit = c.wingBaseAvgRefit;
        st.wingModAvgRefit = c.wingModAvgRefit;
        st.wingNamesSummary = c.wingNamesSummary != null ? c.wingNamesSummary : "";

        st.baseHull = c.baseHull > 0 ? c.baseHull : st.baseHull;
        st.modHull = c.hull > 0 ? c.hull : st.modHull;
        st.hullSources = c.hullSources != null ? c.hullSources : "";
        st.baseArmor = c.baseArmor > 0 ? c.baseArmor : st.baseArmor;
        st.modArmor = c.armor > 0 ? c.armor : st.modArmor;
        st.armorSources = c.armorSources != null ? c.armorSources : "";
        st.baseSpeed = c.baseTopSpeed > 0 ? c.baseTopSpeed : st.baseSpeed;
        st.modSpeed = c.topSpeed > 0 ? c.topSpeed : st.modSpeed;
        st.speedSources = c.speedSources != null ? c.speedSources : "";
        st.baseFluxDiss = c.baseFluxDissipation > 0 ? c.baseFluxDissipation : st.baseFluxDiss;
        st.modFluxDiss = c.fluxDissipation > 0 ? c.fluxDissipation : st.modFluxDiss;
        st.equippedFluxDiss = c.equippedFluxDissipation > 0 ? c.equippedFluxDissipation : (st.baseFluxDiss + st.vents * 10);
        st.fluxDissSources = c.fluxDissSources != null ? c.fluxDissSources : "";
        st.baseFluxCap = c.baseFluxCapacity > 0 ? c.baseFluxCapacity : st.baseFluxCap;
        st.modFluxCap = c.fluxCapacity > 0 ? c.fluxCapacity : st.modFluxCap;
        st.equippedFluxCap = c.equippedFluxCapacity > 0 ? c.equippedFluxCapacity : (st.baseFluxCap + st.caps * 200);
        st.fluxCapSources = c.fluxCapSources != null ? c.fluxCapSources : "";
        st.shieldEfficiency = c.shieldEfficiency;
        st.shieldEffHp = c.shieldEffectiveHp;
        st.fullVentSeconds = c.fullVentSeconds;
        st.baseTotalDps = c.baseTotalDps;
        st.modTotalDps = c.totalDps;
        st.sustainedDps = c.sustainedDps;
        st.totalDpsSources = c.totalDpsSources != null ? c.totalDpsSources : "";
        st.baseWeaponFlux = c.baseWeaponFluxPerSec;
        st.modWeaponFlux = c.weaponFluxPerSec;
        st.baseDpsPerFlux = c.baseDpsPerFlux;
        st.modDpsPerFlux = c.modDpsPerFlux;
        st.baseWeightedRange = c.baseWeightedRange;
        st.weightedRange = c.weightedRange;
        st.rangeSources = c.rangeSources != null ? c.rangeSources : "";
        st.minCombatRange = c.minCombatRange;
        st.maxWeaponRange = c.maxWeaponRange;
        st.baseKinDps = c.baseKinDps;
        st.modKinDps = c.kinDps;
        st.kinSources = c.kinSources != null ? c.kinSources : "";
        st.baseHeDps = c.baseHeDps;
        st.modHeDps = c.heDps;
        st.heSources = c.heSources != null ? c.heSources : "";
        st.baseEnDps = c.baseEnDps;
        st.modEnDps = c.enDps;
        st.enSources = c.enSources != null ? c.enSources : "";
        st.baseFragDps = c.baseFragDps;
        st.modFragDps = c.fragDps;
        st.fragSources = c.fragSources != null ? c.fragSources : "";
        st.baseMisDps = c.baseMisDps;
        st.modMisDps = c.misDps;
        st.misSources = c.misSources != null ? c.misSources : "";
        st.baseEmpPerSec = c.baseEmpPerSec;
        st.modEmpPerSec = c.empPerSec;
        st.empSources = c.empSources != null ? c.empSources : "";
        st.pdCount = c.pdCount;
        st.basePdDps = c.basePdDps;
        st.modPdDps = c.pdDps;
        st.pdSources = c.pdSources != null ? c.pdSources : "";
        st.weaponDetails = c.weaponDetails;
        st.modifierGains = c.modifierGains;
    }

    private static List extraireReglesAGCVaisseau(ShipVariantAPI v) {
        List out = new ArrayList();
        if (v == null || v.getWeaponGroups() == null) return out;
        Map perGroup = new HashMap();
        for (String hm : v.getHullMods()) {
            if (!hm.startsWith("AGC_")) continue;
            String rest = hm.substring(4);
            int u = rest.indexOf('_');
            if (u <= 0) continue;
            String gStr = rest.substring(0, u);
            String tag = rest.substring(u + 1);
            List tags = (List) perGroup.get(gStr);
            if (tags == null) {
                tags = new ArrayList();
                perGroup.put(gStr, tags);
            }
            tags.add(tag);
        }
        List groups = v.getWeaponGroups();
        for (int i = 0; i < groups.size(); i++) {
            com.fs.starfarer.api.loading.WeaponGroupSpec g = (com.fs.starfarer.api.loading.WeaponGroupSpec) groups.get(i);
            String gKey = String.valueOf(i + 1);
List tags = (List) perGroup.get(gKey);
if (tags == null || tags.isEmpty()) continue;
List wNames = new ArrayList();
for (String sId : g.getSlots()) {
String wId = v.getWeaponId(sId);
if (wId != null && !wId.isEmpty()) {
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
String wn = (ws != null) ? ws.getWeaponName() : wId;
if (!wNames.contains(wn)) wNames.add(wn);
}
}
String wLabel = wNames.isEmpty() ? X1Localisation.tr("(empty)", "(vide)") : joinStrings(wNames, ", ");
String mode = g.getType() != null ? g.getType().name() : "LINKED";
String autoStr = g.isAutofireOnByDefault() ? " / AUTO" : "";
out.add("[G" + gKey + "] (" + mode + autoStr + ") " + wLabel + " -> " + joinStrings(tags, ", "));
}
return out;
}
private static List extraireReglesAGCArchive(X1StructureArchive arc) {
List out = new ArrayList();
if (arc == null || arc.agcTags == null) return out;
for (int i = 0; i < arc.agcTags.size(); i++) {
out.add(String.valueOf(arc.agcTags.get(i)));
}
return out;
}
private static String joinStrings(List list, String sep) {
StringBuilder sb = new StringBuilder();
for (int i = 0; i < list.size(); i++) {
if (i > 0) sb.append(sep);
sb.append(String.valueOf(list.get(i)));
}
return sb.toString();
}
private static String determinerRoleChassi(ShipHullSpecAPI hs) {
if (hs == null) return X1Localisation.tr("POLYVALENT", "POLYVALENT");
if (hs.getFighterBays() >= 2) return X1Localisation.tr("CARRIER / HANGAR", "PORTE-NEFS / HANGAR");
if (hs.getHullSize() == HullSize.CAPITAL_SHIP) return X1Localisation.tr("HEAVY LINE / ANCHOR", "LIGNE LOURDE / ANCRE");
if (hs.getHullSize() == HullSize.FRIGATE) return X1Localisation.tr("HARASSMENT / FLANK", "HARCELEMENT / FLANC");
if (hs.getEngineSpec() != null && hs.getEngineSpec().getMaxSpeed() >= 100f) return X1Localisation.tr("STRIKE / SKIRMISHER", "ASSAUT RAPIDE / ESCARMOUCHE");
return X1Localisation.tr("LINE / POLYVALENT", "LIGNE / POLYVALENT");
}
private static void evaluerForcesFaiblessesEtConseils(TacticalState st, boolean isArchive) {
int totalOff = Math.max(1, st.modKinDps + st.modHeDps + st.modEnDps + st.modFragDps);
float kinPct = (st.modKinDps * 100f) / totalOff;
float hePct = (st.modHeDps * 100f) / totalOff;
float enPct = (st.modEnDps * 100f) / totalOff;
if (st.totalBays >= 2 && (st.modTotalDps <= 0 || st.wingModDps >= st.modTotalDps)) {
st.aiFocusTag = X1Localisation.tr("Carrier Strike / Squadron Air Wing", "Frappe Aeronavale / Escadrilles");
} else if (kinPct >= 45f && hePct >= 25f) {
st.aiFocusTag = X1Localisation.tr("Balanced (Kinetic + HE)", "Equilibre (Cinetique + HE)");
st.strengths.add(X1Localisation.tr("Complete Kinetic/HE synergy: breaks shields then shatters armor.", "Synergie complete Cinetique/HE : perce les boucliers puis brise le blindage."));
} else if (kinPct >= 55f) {
st.aiFocusTag = X1Localisation.tr("Anti-Shields (Kinetic)", "Anti-Boucliers (Cinetique)");
st.strengths.add(X1Localisation.trf("Heavy Kinetic pressure (%d%% of firepower) to overload shields.", "Forte pression Cinetique (%d%% du feu) pour surcharger les boucliers.", Integer.valueOf(Math.round(kinPct))));
if (hePct < 15f && enPct < 20f && st.wingHeDps <= 0) {
st.weaknesses.add(X1Localisation.tr("Low High-Explosive (HE) damage: slow to finish heavily armored targets.", "Faible degat Haut Explosif (HE) : lent pour achever les cibles tres blindees."));
}
} else if (hePct >= 55f) {
st.aiFocusTag = X1Localisation.tr("Anti-Armor (HE)", "Anti-Blindage (HE)");
st.strengths.add(X1Localisation.trf("Massive High-Explosive punch (%d%%) against exposed hulls.", "Impact Haut Explosif massif (%d%%) contre coques exposees.", Integer.valueOf(Math.round(hePct))));
if (kinPct < 15f && enPct < 25f && st.wingKinDps <= 0) {
st.weaknesses.add(X1Localisation.tr("Low Kinetic pressure: struggles against high-efficiency shields.", "Faible pression Cinetique : peine face aux boucliers efficaces."));
}
} else if (enPct >= 55f) {
st.aiFocusTag = X1Localisation.tr("Energy / Versatile", "Energie / Polyvalent");
st.strengths.add(X1Localisation.tr("Pure Energy profile: neutral damage across shields and armor.", "Profil Energie pur : degats neutres sur boucliers et blindage."));
} else {
st.aiFocusTag = X1Localisation.tr("Mixed / Support", "Mixte / Soutien");
}
if (st.totalBays > 0) {
int emptyBays = Math.max(0, st.totalBays - st.wingCount);
if (emptyBays > 0) {
st.weaknesses.add(X1Localisation.trf(
"[Wings] %d empty fighter bay(s) out of %d.",
"[Wings] %d baie(s) de chasseurs vide(s) sur %d.",
Integer.valueOf(emptyBays), Integer.valueOf(st.totalBays)
));
}
if (st.wingCount > 0) {
st.strengths.add(X1Localisation.trf(
"[Wings] %d/%d active bay(s): %d Wing DPS (Avg. Refit %.1fs).",
"[Wings] %d/%d baie(s) active(s) : %d DPS Escadrilles (Refit moy. %.1fs).",
Integer.valueOf(st.wingCount), Integer.valueOf(st.totalBays),
Integer.valueOf(st.wingModDps), Float.valueOf(st.wingModAvgRefit)
));
if (st.wingCountBombers > 0 && st.wingCountFighters == 0 && st.wingCountInterceptors == 0) {
st.weaknesses.add(X1Localisation.tr(
"[Wings] Unescorted bombers: vulnerable to enemy interceptors without fighter cover.",
"[Wings] Bombardiers sans escorte : vulnerables aux intercepteurs ennemis sans couverture."
));
}
}
}
if (st.modWeaponFlux > 0) {
float fluxRatio = (float) st.modFluxDiss / (float) st.modWeaponFlux;
if (fluxRatio >= 1.15f) {
st.strengths.add(X1Localisation.tr("Flux-positive: dissipates faster than full salvo firing.", "Flux-positif : dissipe plus vite que le tir continu de toutes les armes."));
} else if (fluxRatio < 0.65f) {
st.weaknesses.add(X1Localisation.trf("High weapon flux load (%d/s vs %d/s diss.): requires staggered groups.", "Charge flux elevee (%d/s vs %d/s diss.) : necessite des groupes alternes.", Integer.valueOf(st.modWeaponFlux), Integer.valueOf(st.modFluxDiss)));
}
}
if (st.pdCount == 0 && st.hullSize != HullSize.FRIGATE) {
st.weaknesses.add(X1Localisation.tr("No Point Defense (PD): vulnerable to missiles and fighter wings.", "Aucune Defense Point (PD) : vulnerable aux missiles et escadrilles."));
} else if (st.pdCount >= 3) {
st.strengths.add(X1Localisation.trf("[PD] %d PD weapon(s) (%d PD DPS): strong anti-missile and anti-fighter screen.", "[PD] %d arme(s) PD (%d DPS PD) : ecran anti-missiles et anti-chasseurs actif.", Integer.valueOf(st.pdCount), Integer.valueOf(st.modPdDps)));
}
if (st.weightedRange >= 900 || st.totalBays >= 2) {
st.synergyAdvice.add(X1Localisation.tr("[Officer] Cautious or Steady personality recommended to hold long-range standoff.", "[Officier] Personnalite Prudent ou Pose conseillee pour maintenir la distance de tir."));
} else if (st.weightedRange > 0 && st.weightedRange <= 650) {
st.synergyAdvice.add(X1Localisation.tr("[Officer] Aggressive or Reckless personality recommended to close in fast.", "[Officier] Personnalite Agressif ou Temeraire conseillee pour engager au contact."));
}
if (st.totalBays >= 2) {
st.synergyAdvice.add(X1Localisation.tr("[Wings] Carrier Group (Officer) & Fighter Uplink (Commander) boost fighter refit speed and damage.", "[Wings] Carrier Group (Officier) & Fighter Uplink (Commandant) accelerent le refit et les degats des chasseurs."));
}
if (st.modKinDps > 0 && st.modHeDps > 0) {
st.synergyAdvice.add(X1Localisation.tr("[AGC Tip] Set Kinetic weapons to 'Shields / Avoid Armor' and HE weapons to 'No Shields / Opportunist' to save flux.", "[Conseil AGC] Regle les armes Cinetiques sur 'Shields / Avoid Armor' et les armes HE sur 'No Shields / Opportunist' pour economiser ton flux."));
}
if (st.modMisDps > 0) {
st.synergyAdvice.add(X1Localisation.tr("[AGC Tip] Set Missile groups to 'Conserve Ammo' or 'Finisher' so AI saves salvos for overloaded targets.", "[Conseil AGC] Regle les groupes Missiles sur 'Conserve Ammo' ou 'Finisher' pour que l'IA garde ses salves sur cible surchargee."));
}
}
private static X1TacticalAuditReport.StateSnapshot convertirEnSnapshot(TacticalState st, String key, String label) {
X1TacticalAuditReport.StateSnapshot sn = new X1TacticalAuditReport.StateSnapshot();
if (st == null) return sn;
sn.stateKey = key;
sn.stateLabel = label;
sn.opUsed = st.opUsed;
sn.opMax = st.opMax;
sn.vents = st.vents;
sn.caps = st.caps;
sn.totalBays = st.totalBays;
sn.wingCount = st.wingCount;
sn.wingCountFighters = st.wingCountFighters;
sn.wingCountInterceptors = st.wingCountInterceptors;
sn.wingCountBombers = st.wingCountBombers;
sn.wingCountSupport = st.wingCountSupport;
sn.wingBaseDps = st.wingBaseDps;
sn.wingModDps = st.wingModDps;
sn.wingKinDps = st.wingKinDps;
sn.wingHeDps = st.wingHeDps;
sn.wingEnDps = st.wingEnDps;
sn.wingFragDps = st.wingFragDps;
sn.wingMaxRange = st.wingMaxRange;
sn.wingBaseAvgRefit = st.wingBaseAvgRefit;
sn.wingModAvgRefit = st.wingModAvgRefit;
sn.wingNamesSummary = st.wingNamesSummary;
sn.hull = st.modHull;
sn.armor = st.modArmor;
sn.topSpeed = st.modSpeed;
sn.fluxCap = st.modFluxCap;
sn.fluxDiss = st.modFluxDiss;
sn.weaponFluxPerSec = st.modWeaponFlux;
sn.fluxRatio = (st.modFluxDiss > 0) ? ((float) st.modWeaponFlux / (float) st.modFluxDiss) : 0f;
sn.fluxSustainable = (sn.fluxRatio <= 1.0f);
if (!sn.fluxSustainable && (st.modWeaponFlux - st.modFluxDiss) > 0) {
sn.overloadSec = Math.max(1, Math.round(st.modFluxCap / (float) (st.modWeaponFlux - st.modFluxDiss)));
}
sn.baseHull = st.baseHull;
sn.baseArmor = st.baseArmor;
sn.baseTopSpeed = st.baseSpeed;
sn.baseFluxCap = st.baseFluxCap;
sn.baseFluxDiss = st.baseFluxDiss;
sn.equippedFluxCap = st.equippedFluxCap;
sn.equippedFluxDiss = st.equippedFluxDiss;
sn.hullSources = st.hullSources;
sn.armorSources = st.armorSources;
sn.speedSources = st.speedSources;
sn.fluxCapSources = st.fluxCapSources;
sn.fluxDissSources = st.fluxDissSources;
sn.shieldEffectiveHp = st.shieldEffHp;
sn.shieldEfficiency = st.shieldEfficiency;
sn.fullVentSeconds = st.fullVentSeconds;
sn.baseTotalDps = st.baseTotalDps;
sn.totalDps = st.modTotalDps;
sn.sustainedDps = st.sustainedDps;
sn.totalDpsSources = st.totalDpsSources;
sn.baseWeaponFluxPerSec = st.baseWeaponFlux;
sn.baseKinDps = st.baseKinDps;
sn.kinDps = st.modKinDps;
sn.kinSources = st.kinSources;
sn.baseHeDps = st.baseHeDps;
sn.heDps = st.modHeDps;
sn.heSources = st.heSources;
sn.baseEnDps = st.baseEnDps;
sn.enDps = st.modEnDps;
sn.enSources = st.enSources;
sn.baseFragDps = st.baseFragDps;
sn.fragDps = st.modFragDps;
sn.fragSources = st.fragSources;
sn.baseMisDps = st.baseMisDps;
sn.misDps = st.modMisDps;
sn.misSources = st.misSources;
sn.baseEmpDps = st.baseEmpPerSec;
sn.empDps = st.modEmpPerSec;
sn.empSources = st.empSources;
sn.basePdDps = st.basePdDps;
sn.pdDps = st.modPdDps;
sn.pdCount = st.pdCount;
sn.pdSources = st.pdSources;
sn.baseWeightedRange = st.baseWeightedRange;
sn.weightedRange = st.weightedRange;
sn.rangeSources = st.rangeSources;
sn.maxRange = st.maxWeaponRange;
sn.modifierGains = st.modifierGains;
sn.dpBase = st.dpBase;
sn.dpEffective = st.dpEffective;
sn.suppliesPerMonth = st.suppliesPerMonth;
sn.maxBurn = st.maxBurn;
sn.fuelCap = st.fuelCap;
sn.fuelPerLY = st.fuelPerLY;
sn.cargoCap = st.cargoCap;
sn.minCrew = st.minCrew;
sn.maxCrew = st.maxCrew;
sn.sensorStrength = st.sensorStrength;
sn.sensorProfile = st.sensorProfile;
return sn;
}
public static X1TacticalAuditReport.StateSnapshot calculerEtatVaisseauEquipe(FleetMemberAPI m) {
TacticalState st = calculerEtatVaisseau(m);
X1TacticalAuditReport.StateSnapshot sn = convertirEnSnapshot(st, "EQUIPPED", X1Localisation.tr("Current", "Equipe"));
if (m != null && m.getRepairTracker() != null) {
sn.crCurrentPct = Math.round(m.getRepairTracker().getCR() * 100f);
sn.crMaxPct = Math.round(m.getRepairTracker().getMaxCR() * 100f);
}
return sn;
}
public static X1TacticalAuditReport genererAuditCompletVaisseau(FleetMemberAPI m, X1RefitState state) {
if (m == null || m.getHullSpec() == null) return new X1TacticalAuditReport();
String cacheKey = "AUDIT_SHIP|" + construireCleVaisseau(m);
if (AUDIT_CACHE.containsKey(cacheKey)) {
return (X1TacticalAuditReport) AUDIT_CACHE.get(cacheKey);
}
X1TacticalAuditReport rep = new X1TacticalAuditReport();
rep.memberRef = m;
rep.hullId = m.getHullSpec().getHullId();
TacticalState bare = calculerChassisNu(rep.hullId, m.getHullSpec().getHullName());
TacticalState cur = calculerEtatVaisseau(m);
rep.entityTitle = cur.title;
rep.primaryRole = cur.roleTag;
rep.damageFocus = cur.aiFocusTag;
rep.defenseStyle = cur.shieldTypeLabel;
rep.officerSynergy = cur.officerSummary;
rep.hasAGCActive = X1RefitModDetector.aReglageAGC(m);
rep.hasAITweaksActive = X1RefitModDetector.aReglageAITweaks(m);
rep.hasProgSModsActive = X1RefitModDetector.aProgressiveSMods(m);
rep.bareState = convertirEnSnapshot(bare, "BARE", X1Localisation.tr("Bare Hull", "Chassis Nu"));
rep.equippedState = calculerEtatVaisseauEquipe(m);
rep.preferredState = rep.equippedState;
rep.strengths = cur.strengths;
rep.weaknesses = cur.weaknesses;
rep.weaponFamilyDiagnostics = cur.synergyAdvice;
rep.passiveModTips = X1WeaponAgcAdvisor.genererRappelResumeAGC(state, m, null);
if (AUDIT_CACHE.size() > 64) AUDIT_CACHE.clear();
AUDIT_CACHE.put(cacheKey, rep);
return rep;
}
public static X1TacticalAuditReport genererAuditCompletArchive(X1StructureArchive arc, FleetMemberAPI cibleFallback, X1RefitState state) {
if (arc == null) return new X1TacticalAuditReport();
String cacheKey = "AUDIT_ARC|" + construireCleArchive(arc, cibleFallback);
if (AUDIT_CACHE.containsKey(cacheKey)) {
return (X1TacticalAuditReport) AUDIT_CACHE.get(cacheKey);
}
X1TacticalAuditReport rep = new X1TacticalAuditReport();
rep.archiveRef = arc;
rep.hullId = arc.hullId;
TacticalState bare = calculerChassisNu(arc.hullId, arc.hullName);
TacticalState cur = calculerEtatArchive(arc, cibleFallback);
rep.entityTitle = cur.title;
rep.primaryRole = cur.roleTag;
rep.damageFocus = cur.aiFocusTag;
rep.defenseStyle = cur.shieldTypeLabel;
rep.officerSynergy = cur.officerSummary;
rep.hasAGCActive = !arc.agcTags.isEmpty();
rep.bareState = convertirEnSnapshot(bare, "BARE", X1Localisation.tr("Bare Hull", "Chassis Nu"));
rep.equippedState = convertirEnSnapshot(cur, "EQUIPPED", X1Localisation.tr("Archived", "Archive"));
rep.preferredState = rep.equippedState;
rep.strengths = cur.strengths;
rep.weaknesses = cur.weaknesses;
rep.weaponFamilyDiagnostics = cur.synergyAdvice;
rep.passiveModTips = X1WeaponAgcAdvisor.genererRappelResumeAGC(state, null, arc);
if (AUDIT_CACHE.size() > 64) AUDIT_CACHE.clear();
AUDIT_CACHE.put(cacheKey, rep);
return rep;
}
public static X1TacticalProfile analyserVaisseau(FleetMemberAPI m) {
if (m == null) return new X1TacticalProfile();
String cacheKey = "PROF_SHIP|" + construireCleVaisseau(m);
if (PROFILE_CACHE.containsKey(cacheKey)) {
return (X1TacticalProfile) PROFILE_CACHE.get(cacheKey);
}
X1TacticalProfile p = new X1TacticalProfile();
TacticalState st = calculerEtatVaisseau(m);
p.primaryRole = st.roleTag;
p.damageFocus = st.aiFocusTag;
p.defenseStyle = st.shieldTypeLabel;
p.officerSynergy = st.officerSummary;
p.weightedRange = st.weightedRange;
p.pdCount = st.pdCount;
p.fluxRatio = (st.modFluxDiss > 0) ? ((float) st.modWeaponFlux / (float) st.modFluxDiss) : 0f;
p.strengths = st.strengths;
p.weaknesses = st.weaknesses;
if (PROFILE_CACHE.size() > 128) PROFILE_CACHE.clear();
PROFILE_CACHE.put(cacheKey, p);
return p;
}
public static X1TacticalProfile analyserVaisseau(FleetMemberAPI m, X1TacticalAuditReport.StateSnapshot snap) {
return analyserVaisseau(m);
}
public static X1TacticalProfile analyserArchive(X1StructureArchive arc) {
if (arc == null) return new X1TacticalProfile();
String cacheKey = "PROF_ARC|" + construireCleArchive(arc, null);
if (PROFILE_CACHE.containsKey(cacheKey)) {
return (X1TacticalProfile) PROFILE_CACHE.get(cacheKey);
}
X1TacticalProfile p = new X1TacticalProfile();
TacticalState st = calculerEtatArchive(arc, null);
p.primaryRole = st.roleTag;
p.damageFocus = st.aiFocusTag;
p.defenseStyle = st.shieldTypeLabel;
p.officerSynergy = st.officerSummary;
p.weightedRange = st.weightedRange;
p.pdCount = st.pdCount;
p.fluxRatio = (st.modFluxDiss > 0) ? ((float) st.modWeaponFlux / (float) st.modFluxDiss) : 0f;
p.strengths = st.strengths;
p.weaknesses = st.weaknesses;
if (PROFILE_CACHE.size() > 128) PROFILE_CACHE.clear();
PROFILE_CACHE.put(cacheKey, p);
return p;
}
public static X1TacticalProfile analyserArchive(X1StructureArchive arc, FleetMemberAPI cibleFallback, X1TacticalAuditReport.StateSnapshot snap) {
return analyserArchive(arc);
}
public static X1TacticalAuditReport.PlayerSkillAudit auditerCompetencesJoueur(X1RefitState state) {
X1TacticalAuditReport.PlayerSkillAudit pa = new X1TacticalAuditReport.PlayerSkillAudit();
PersonAPI player = (Global.getSector() != null) ? Global.getSector().getPlayerPerson() : null;
if (player == null || player.getStats() == null) return pa;
pa.playerLevel = player.getStats().getLevel();
List skills = player.getStats().getSkillsCopy();
for (int i = 0; i < skills.size(); i++) {
SkillLevelAPI sl = (SkillLevelAPI) skills.get(i);
if (sl == null || sl.getLevel() <= 0f || sl.getSkill() == null || sl.getSkill().isAptitudeEffect()) continue;
String gov = sl.getSkill().getGoverningAptitudeId();
int pts = (int) sl.getLevel();
if ("combat".equalsIgnoreCase(gov)) pa.combatPts += pts;
else if ("leadership".equalsIgnoreCase(gov)) pa.leadershipPts += pts;
else if ("technology".equalsIgnoreCase(gov)) pa.technologyPts += pts;
else if ("industry".equalsIgnoreCase(gov)) pa.industryPts += pts;
}
int maxPts = Math.max(Math.max(pa.combatPts, pa.leadershipPts), Math.max(pa.technologyPts, pa.industryPts));
if (maxPts == 0) pa.detectedPlaystyle = X1Localisation.tr("Balanced / Early Career", "Polyvalent / Debut de carriere");
else if (maxPts == pa.leadershipPts) pa.detectedPlaystyle = X1Localisation.tr("Fleet Commander & Officer Synergy", "Commandant de Flotte & Synergie Officiers");
else if (maxPts == pa.technologyPts) pa.detectedPlaystyle = X1Localisation.tr("High-Tech / Energy & Flux Mastery", "High-Tech / Maitrise Energie & Flux");
else if (maxPts == pa.industryPts) pa.detectedPlaystyle = X1Localisation.tr("Logistics, Armor & D-Mod Salvage", "Logistique, Blindage & Recuperation");
else pa.detectedPlaystyle = X1Localisation.tr("Ace Pilot / Direct Flagship Combat", "Pilote d'Elite / Combat Direct");
return pa;
}
}