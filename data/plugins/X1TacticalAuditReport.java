package data.plugins;

import com.fs.starfarer.api.fleet.FleetMemberAPI;
import java.util.ArrayList;
import java.util.List;

public class X1TacticalAuditReport {

    public static class StateSnapshot {
        public String stateKey = "EQUIPPED";
        public String stateLabel = "";

        public int opUsed = 0;
        public int opMax = 0;
        public int vents = 0;
        public int caps = 0;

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

        public int hull = 0;
        public int armor = 0;
        public int topSpeed = 0;
        public int fluxCap = 0;
        public int fluxDiss = 0;
        public float weaponFluxPerSec = 0f;
        public float fluxRatio = 0f;
        public boolean fluxSustainable = true;
        public int overloadSec = 0;

        public int baseHull = 0;
        public int baseArmor = 0;
        public int baseTopSpeed = 0;
        public int baseFluxCap = 0;
        public int baseFluxDiss = 0;
        public int equippedFluxCap = 0;
        public int equippedFluxDiss = 0;

        public String hullSources = "";
        public String armorSources = "";
        public String speedSources = "";
        public String fluxCapSources = "";
        public String fluxDissSources = "";

        public int shieldEffectiveHp = 0;
        public float shieldEfficiency = 1.0f;
        public float fullVentSeconds = 0f;

        public int baseTotalDps = 0;
        public int totalDps = 0;
        public int sustainedDps = 0;
        public float baseWeaponFluxPerSec = 0f;

        public String totalDpsSources = "";
        public String rangeSources = "";

        public int baseKinDps = 0;
        public int kinDps = 0;
        public String kinSources = "";

        public int baseHeDps = 0;
        public int heDps = 0;
        public String heSources = "";

        public int baseEnDps = 0;
        public int enDps = 0;
        public String enSources = "";

        public int baseFragDps = 0;
        public int fragDps = 0;
        public String fragSources = "";

        public int baseMisDps = 0;
        public int misDps = 0;
        public String misSources = "";

        public int baseEmpDps = 0;
        public int empDps = 0;
        public String empSources = "";

        public int basePdDps = 0;
        public int pdDps = 0;
        public int pdCount = 0;
        public String pdSources = "";

        public int baseWeightedRange = 0;
        public int weightedRange = 0;
        public int maxRange = 0;

        public int dpBase = 0;
        public int dpEffective = 0;
        public float suppliesPerMonth = 0f;
        public int maxBurn = 0;
        public int fuelCap = 0;
        public float fuelPerLY = 0f;
        public int cargoCap = 0;
        public int minCrew = 0;
        public int maxCrew = 0;
        public int sensorStrength = 0;
        public int sensorProfile = 0;
        public int crCurrentPct = 0;
        public int crMaxPct = 0;

        public List modifierGains = new ArrayList();
    }

    public static class PlayerSkillAudit {
        public int playerLevel = 0;
        public int combatPts = 0;
        public int leadershipPts = 0;
        public int technologyPts = 0;
        public int industryPts = 0;
        public String detectedPlaystyle = "";
        public List activeAdmiralSkills = new ArrayList();
        public List fleetSynergies = new ArrayList();
        public List synergiesWithFleet = new ArrayList();
        public List discoveryOpportunities = new ArrayList();
        public List recommendations = new ArrayList();
        public List playstyleWarnings = new ArrayList();
    }

    public FleetMemberAPI memberRef;
    public X1StructureArchive archiveRef;
    public String entityTitle = "";
    public String hullId = "";

    public String primaryRole = "";
    public String damageFocus = "";
    public String defenseStyle = "";
    public String officerSynergy = "";

    public boolean hasAGCActive = false;
    public boolean hasAITweaksActive = false;
    public boolean hasProgSModsActive = false;

    public StateSnapshot bareState = new StateSnapshot();
    public StateSnapshot equippedState = new StateSnapshot();
    public StateSnapshot preferredState = new StateSnapshot();

    public List strengths = new ArrayList();
    public List weaknesses = new ArrayList();
    public List weaponFamilyDiagnostics = new ArrayList();
    public List passiveModTips = new ArrayList();

    public StateSnapshot getSnapshotPourMode(String mode) {
        if ("BARE".equals(mode)) return bareState;
        if ("PREFERRED".equals(mode)) return preferredState;
        return equippedState;
    }
}
