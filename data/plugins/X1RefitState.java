package data.plugins;

import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.TextFieldAPI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class X1RefitState {

    public static final String SHIP_POLICY_INCLUDE = "INCLUDE";
    public static final String SHIP_POLICY_DONOR_ONLY = "DONOR_ONLY";
    public static final String SHIP_POLICY_LOCKED = "LOCKED";

    public static class ShipDoctrineConfig {
        public String policy = SHIP_POLICY_INCLUDE;
        public String posture = "AUTO";
        public String role = "AUTO";
    }

    public String activeView = "WORKSHOP";
    public String previousView = "WORKSHOP";
    public String workshopEntityMode = "SHIP";

    public String leftSourceMode = "FLEET";
    public String rightTargetMode = "NONE";

    public FleetMemberAPI leftShip = null;
    public int leftShipIndex = 0;

    public FleetMemberAPI targetShip = null;
    public int targetShipIndex = -1;

    public List archiveFiles = new ArrayList();
    public int selectedArchiveIndex = 0;
    public int rightArchiveIndex = 0;

    public int selectedSlot = 1;
    public int selectedFleetSlot = 1;
    public int leftFleetArchiveSlot = 1;
    public int rightFleetArchiveSlot = 1;

    public String customArchiveTag = "";

    public String hoveredAction = "";
    public String pendingAction = "";
    public String lastStatusMessage = "";
    public boolean lastStatusIsError = false;
    public String fleetStatusMessage = "";
    public String advisorStatusMsg = "";

    public boolean officerMemoActive = false;
    public String officerMemoTitle = "";
    public List officerMemoLines = new ArrayList();

    public boolean fleetAutoConfirmPending = false;
    public boolean hoveredFleetAutoOpt = false;
    public boolean includeRemoteStorages = true;
    public boolean filterArchivesByTargetHull = false;

    public ButtonAPI btnValidateRef = null;
    public ButtonAPI btnPasteRef = null;
    public ButtonAPI btnCopyRef = null;
    public ButtonAPI btnStripRef = null;
    public ButtonAPI btnStripModeRef = null;
    public ButtonAPI btnDeleteRef = null;
    public ButtonAPI btnCompareRef = null;
    public ButtonAPI btnUndoRef = null;
    public ButtonAPI btnFleetAutoOptRef = null;
    public TextFieldAPI tagInputFieldRef = null;

    public boolean filterWeapons = true;
    public boolean filterHullmods = true;
    public boolean filterSMods = true;
    public boolean filterTags = true;
    public boolean filterFighters = true;
    public boolean filterGroups = true;
    public boolean filterOfficer = false;
    public boolean filterImplants = true;
    public boolean filterAlterations = true;
    public boolean stripWipeTotal = false;

    public String inspectSide = "LEFT";
    public String inspectTab = "FULL";
    public String previousInspectTab = "FULL";
    public String weaponSortMode = "GROUPS";
    public String compareStateMode = "EQUIPPED";
    public String auditStateMode = "EQUIPPED";
    public String hoveredWeaponSlotId = "";
    public List inspectSlotButtons = new ArrayList();
    public List inspectSlotIds = new ArrayList();

    public boolean showApplicationFilters = false;
    public boolean showWeaponAgcAdvice = false;
    public boolean advisorShowChassis = false;
    public boolean advisorShowFleet = false;
    public boolean advisorShowManual = false;
    public boolean advisorShowResults = true;
    public boolean advisorUseFleetContext = true;
    public String advisorPosture = "LINE";
    public String advisorRole = "BALANCED";
    public String advisorLogiRole = "CARGO_SUPPLIES";
    public String discoveryFocus = "BALANCED_DISCOVERY";

    public Set lockedShipIds = new HashSet();
    public Map shipDoctrines = new HashMap();
    private X1GlobalInventoryScanner.GlobalInventorySnapshot cachedInventory = null;
    private Map cachedArchives = new HashMap();
    public Map cachedHoverBoxes = new HashMap();

    public String getSelectedArchiveFile() {
        if (archiveFiles == null || archiveFiles.isEmpty()) return "";
        if (selectedArchiveIndex < 0) selectedArchiveIndex = 0;
        if (selectedArchiveIndex >= archiveFiles.size()) selectedArchiveIndex = archiveFiles.size() - 1;
        return (String) archiveFiles.get(selectedArchiveIndex);
    }

    public String getRightArchiveFile() {
        if (archiveFiles == null || archiveFiles.isEmpty()) return "";
        if (rightArchiveIndex < 0) rightArchiveIndex = 0;
        if (rightArchiveIndex >= archiveFiles.size()) rightArchiveIndex = archiveFiles.size() - 1;
        return (String) archiveFiles.get(rightArchiveIndex);
    }

    public X1StructureArchive getArchiveChargee(String fileName) {
        if (fileName == null || fileName.isEmpty()) return null;
        if (cachedArchives.containsKey(fileName)) {
            return (X1StructureArchive) cachedArchives.get(fileName);
        }
        X1StructureArchive arc = X1ArchiveDecoder.chargerDonnéesDepuisArchive(fileName);
        if (arc != null) {
            cachedArchives.put(fileName, arc);
        }
        return arc;
    }

    public void invaliderCaches() {
        cachedInventory = null;
        cachedArchives.clear();
        cachedHoverBoxes.clear();
        X1RefitTacticalAnalyzer.viderCacheAudits();
    }

    public ShipDoctrineConfig getDoctrinePourVaisseau(String shipId) {
        if (shipId == null) return new ShipDoctrineConfig();
        ShipDoctrineConfig cfg = (ShipDoctrineConfig) shipDoctrines.get(shipId);
        if (cfg == null) {
            cfg = new ShipDoctrineConfig();
            if (lockedShipIds.contains(shipId)) cfg.policy = SHIP_POLICY_LOCKED;
            shipDoctrines.put(shipId, cfg);
        }
        return cfg;
    }

    public boolean estVaisseauVerrouille(String shipId) {
        if (shipId == null) return false;
        if (lockedShipIds.contains(shipId)) return true;
        ShipDoctrineConfig cfg = (ShipDoctrineConfig) shipDoctrines.get(shipId);
        return cfg != null && SHIP_POLICY_LOCKED.equals(cfg.policy);
    }

    public void basculerPolitiqueVaisseau(String shipId) {
        if (shipId == null) return;
        ShipDoctrineConfig cfg = getDoctrinePourVaisseau(shipId);
        if (SHIP_POLICY_INCLUDE.equals(cfg.policy)) {
            cfg.policy = SHIP_POLICY_DONOR_ONLY;
            lockedShipIds.remove(shipId);
        } else if (SHIP_POLICY_DONOR_ONLY.equals(cfg.policy)) {
            cfg.policy = SHIP_POLICY_LOCKED;
            lockedShipIds.add(shipId);
        } else {
            cfg.policy = SHIP_POLICY_INCLUDE;
            lockedShipIds.remove(shipId);
        }
        cachedHoverBoxes.clear();
    }

    public X1GlobalInventoryScanner.GlobalInventorySnapshot getInventaireGlobal(boolean forceRefresh) {
        if (cachedInventory == null || forceRefresh) {
            cachedInventory = X1GlobalInventoryScanner.scannerInventaireGlobal(this);
        }
        return cachedInventory;
    }
}
