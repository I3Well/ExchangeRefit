package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.combat.WeaponAPI.AIHints;
import com.fs.starfarer.api.combat.WeaponAPI.WeaponSize;
import com.fs.starfarer.api.combat.WeaponAPI.WeaponType;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.FighterWingSpecAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.loading.WeaponSlotAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import com.fs.starfarer.api.loading.WingRole;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class X1FleetAutoOptimizer {

    public static final String ITEM_WEAPON = "WEAPON";
    public static final String ITEM_WING = "WING";
    public static final String ITEM_HULLMOD = "HULLMOD";

    public static class CrossTransferStep {
        public String itemType = ITEM_WEAPON;
        public String itemId = "";
        public String itemName = "";
        public String sourceType = "";
        public String sourceName = "";
        public FleetMemberAPI donorShip = null;
        public X1GlobalInventoryScanner.ItemLocationEntry storageEntry = null;
        public FleetMemberAPI targetShip = null;
        public String slotId = "";
        public int bayIndex = -1;
        public boolean requiresTravel = false;
        public boolean isBlueprintCraft = false;
    }

    public static class FleetPlanSummary {
        public List steps = new ArrayList();
        public List previewLines = new ArrayList();
        public int targetShipsCount = 0;
        public int donorShipsCount = 0;
        public int lockedShipsCount = 0;
        public int remoteItemsNeeded = 0;
        public int blueprintCraftsNeeded = 0;
    }

    public static FleetPlanSummary calculerPlanFlotte(X1RefitState state) {
        FleetPlanSummary plan = new FleetPlanSummary();
        if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null || state == null) return plan;

        List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
        if (members == null || members.isEmpty()) return plan;

        X1GlobalInventoryScanner.GlobalInventorySnapshot inv = state.getInventaireGlobal(true);
        Map virtualWeaponPool = construirePoolVirtuelDisponible(inv.weaponEntries, state);
        Map virtualWingPool = construirePoolVirtuelDisponible(inv.wingEntries, state);

        List shipsToOptimize = new ArrayList();
        for (int i = 0; i < members.size(); i++) {
            FleetMemberAPI m = (FleetMemberAPI) members.get(i);
            if (m == null || m.getHullSpec() == null) continue;
            X1RefitState.ShipDoctrineConfig cfg = state.getDoctrinePourVaisseau(m.getId());
            if (state.estVaisseauVerrouille(m.getId())) {
                plan.lockedShipsCount++;
            } else if (X1RefitState.SHIP_POLICY_DONOR_ONLY.equals(cfg.policy)) {
                plan.donorShipsCount++;
            } else {
                plan.targetShipsCount++;
                shipsToOptimize.add(m);
            }
        }

        if (shipsToOptimize.isEmpty()) {
            plan.previewLines.add(X1Localisation.tr(
                    "No ship set to [INCLUDE]. Adjust ship policies on the left panel.",
                    "Aucun vaisseau en mode [INCLUS]. Ajuste les politiques a gauche."
            ));
            return plan;
        }

        for (int i = 0; i < shipsToOptimize.size(); i++) {
            FleetMemberAPI target = (FleetMemberAPI) shipsToOptimize.get(i);
            X1RefitState.ShipDoctrineConfig cfg = state.getDoctrinePourVaisseau(target.getId());
            String role = cfg.role;
            String posture = cfg.posture;
            if ("AUTO".equals(role) || "AUTO".equals(posture)) {
                X1HullDoctrineEvaluator.ChassisAnalysis ca = X1HullDoctrineEvaluator.analyserChassisNu(target.getHullSpec(), true, target);
                if (!ca.top3.isEmpty()) {
                    X1HullDoctrineEvaluator.DirectionOption opt = (X1HullDoctrineEvaluator.DirectionOption) ca.top3.get(0);
                    if ("AUTO".equals(role)) role = opt.role;
                    if ("AUTO".equals(posture)) posture = opt.posture;
                } else {
                    if ("AUTO".equals(role)) role = "BALANCED";
                    if ("AUTO".equals(posture)) posture = "LINE";
                }
            }

            plan.previewLines.add("• " + target.getShipName() + " [" + posture + " / " + role + "]");
            planifierEchangesArmes(target, posture, role, virtualWeaponPool, inv, plan);
            planifierEchangesChasseurs(target, posture, role, virtualWingPool, inv, plan);
            planifierHullmodsAppris(target, posture, role, inv, plan);
        }

        if (plan.steps.isEmpty()) {
            plan.previewLines.add(X1Localisation.tr(
                    "Current loadouts already match available stock, blueprints and doctrines.",
                    "Les configurations actuelles correspondent deja aux stocks, blueprints et doctrines."
            ));
        }

        return plan;
    }

    private static Map construirePoolVirtuelDisponible(Map sourceEntries, X1RefitState state) {
        Map pool = new HashMap();
        if (sourceEntries == null) return pool;
        Iterator it = sourceEntries.keySet().iterator();
        while (it.hasNext()) {
            String itemId = (String) it.next();
            List list = (List) sourceEntries.get(itemId);
            List clones = new ArrayList();
            for (int i = 0; i < list.size(); i++) {
                X1GlobalInventoryScanner.ItemLocationEntry src = (X1GlobalInventoryScanner.ItemLocationEntry) list.get(i);
                if (X1GlobalInventoryScanner.SOURCE_STORAGE.equals(src.sourceType) && state != null && !state.includeRemoteStorages && !src.isDockedOrNear) {
                    continue;
                }
                X1GlobalInventoryScanner.ItemLocationEntry copy = new X1GlobalInventoryScanner.ItemLocationEntry();
                copy.itemId = src.itemId;
                copy.displayName = src.displayName;
                copy.isWing = src.isWing;
                copy.sourceType = src.sourceType;
                copy.locationId = src.locationId;
                copy.locationName = src.locationName;
                copy.count = src.count;
                copy.isDockedOrNear = src.isDockedOrNear;
                copy.targetEntity = src.targetEntity;
                copy.submarketRef = src.submarketRef;
                copy.donorShipRef = src.donorShipRef;
                clones.add(copy);
            }
            if (!clones.isEmpty()) pool.put(itemId, clones);
        }
        return pool;
    }

    private static void planifierEchangesArmes(FleetMemberAPI target, String posture, String role,
                                               Map virtualPool, X1GlobalInventoryScanner.GlobalInventorySnapshot inv,
                                               FleetPlanSummary plan) {
        if (target == null || target.getVariant() == null) return;
        ShipVariantAPI v = target.getVariant();
        List allSlots = v.getHullSpec().getAllWeaponSlotsCopy();
        if (allSlots == null) return;

        for (int s = 0; s < allSlots.size(); s++) {
            WeaponSlotAPI slot = (WeaponSlotAPI) allSlots.get(s);
            if (slot == null || slot.isDecorative() || slot.isSystemSlot() || slot.isStationModule() || slot.isBuiltIn()) continue;

            String slotId = slot.getId();
            String curWId = v.getWeaponId(slotId);
            WeaponSpecAPI curSpec = (curWId != null && !curWId.isEmpty()) ? Global.getSettings().getWeaponSpec(curWId) : null;
            int curScore = (curSpec != null) ? evaluerAdaptationSlot(curSpec, slot, posture, role) : -1;

            X1GlobalInventoryScanner.ItemLocationEntry bestSource = trouverMeilleureSourcePourSlot(slot, posture, role, curScore, target, virtualPool);
            if (bestSource != null) {
                WeaponSpecAPI newSpec = Global.getSettings().getWeaponSpec(bestSource.itemId);
                if (newSpec == null) continue;

                CrossTransferStep step = new CrossTransferStep();
                step.itemType = ITEM_WEAPON;
                step.itemId = bestSource.itemId;
                step.itemName = newSpec.getWeaponName();
                step.sourceType = bestSource.sourceType;
                step.sourceName = bestSource.locationName;
                step.donorShip = bestSource.donorShipRef;
                step.storageEntry = bestSource;
                step.targetShip = target;
                step.slotId = slotId;
                step.requiresTravel = X1GlobalInventoryScanner.SOURCE_STORAGE.equals(bestSource.sourceType) && !bestSource.isDockedOrNear;

                bestSource.count--;
                plan.steps.add(step);
                if (step.requiresTravel) plan.remoteItemsNeeded++;

                String travelTag = step.requiresTravel ? X1Localisation.tr(" [INTEL LIST]", " [LISTE INTEL]") : "";
                plan.previewLines.add("   -> [" + slotId + "] " + step.itemName + " (" + step.sourceName + ")" + travelTag);
            } else if (curSpec == null && inv != null && inv.knownWeapons != null) {
                WeaponSpecAPI bpSpec = trouverMeilleurBlueprintArmePourSlot(slot, posture, role, inv.knownWeapons);
                if (bpSpec != null) {
                    CrossTransferStep bpStep = new CrossTransferStep();
                    bpStep.itemType = ITEM_WEAPON;
bpStep.itemId = bpSpec.getWeaponId();
bpStep.itemName = bpSpec.getWeaponName();
bpStep.sourceType = "BLUEPRINT";
bpStep.sourceName = X1Localisation.tr("Known Blueprint", "Blueprint Connu");
bpStep.targetShip = target;
bpStep.slotId = slotId;
bpStep.isBlueprintCraft = true;
plan.steps.add(bpStep);
plan.blueprintCraftsNeeded++;
plan.previewLines.add("   -> [" + slotId + "] " + bpStep.itemName + X1Localisation.tr(" [BLUEPRINT -> INTEL]", " [BLUEPRINT -> INTEL]"));
}
}
}
}
private static void planifierEchangesChasseurs(FleetMemberAPI target, String posture, String role,
Map virtualWingPool, X1GlobalInventoryScanner.GlobalInventorySnapshot inv,
FleetPlanSummary plan) {
if (target == null || target.getVariant() == null) return;
ShipVariantAPI v = target.getVariant();
int totalBays = v.getHullSpec().getFighterBays();
if (totalBays <= 0) return;
int builtInBays = v.getHullSpec().getBuiltInWings() != null ? v.getHullSpec().getBuiltInWings().size() : 0;
List fitted = v.getFittedWings();
for (int b = builtInBays; b < totalBays; b++) {
String curWingId = (fitted != null && b < fitted.size()) ? (String) fitted.get(b) : "";
FighterWingSpecAPI curSpec = (curWingId != null && !curWingId.isEmpty()) ? Global.getSettings().getFighterWingSpec(curWingId) : null;
int curScore = (curSpec != null) ? evaluerAdaptationWing(curSpec, posture, role) : -1;
X1GlobalInventoryScanner.ItemLocationEntry bestSource = trouverMeilleureSourceWing(posture, role, curScore, target, virtualWingPool);
if (bestSource != null) {
FighterWingSpecAPI newSpec = Global.getSettings().getFighterWingSpec(bestSource.itemId);
if (newSpec == null) continue;
CrossTransferStep step = new CrossTransferStep();
step.itemType = ITEM_WING;
step.itemId = bestSource.itemId;
step.itemName = newSpec.getWingName();
step.sourceType = bestSource.sourceType;
step.sourceName = bestSource.locationName;
step.donorShip = bestSource.donorShipRef;
step.storageEntry = bestSource;
step.targetShip = target;
step.bayIndex = b;
step.requiresTravel = X1GlobalInventoryScanner.SOURCE_STORAGE.equals(bestSource.sourceType) && !bestSource.isDockedOrNear;
bestSource.count--;
plan.steps.add(step);
if (step.requiresTravel) plan.remoteItemsNeeded++;
String travelTag = step.requiresTravel ? X1Localisation.tr(" [INTEL LIST]", " [LISTE INTEL]") : "";
plan.previewLines.add("   -> [Bay #" + (b + 1) + "] " + step.itemName + " (" + step.sourceName + ")" + travelTag);
} else if (curSpec == null && inv != null && inv.knownFighters != null) {
FighterWingSpecAPI bpWing = trouverMeilleurBlueprintWing(posture, role, inv.knownFighters);
if (bpWing != null) {
CrossTransferStep bpStep = new CrossTransferStep();
bpStep.itemType = ITEM_WING;
bpStep.itemId = bpWing.getId();
bpStep.itemName = bpWing.getWingName();
bpStep.sourceType = "BLUEPRINT";
bpStep.sourceName = X1Localisation.tr("Known Fighter Blueprint", "Blueprint Chasseur Connu");
bpStep.targetShip = target;
bpStep.bayIndex = b;
bpStep.isBlueprintCraft = true;
plan.steps.add(bpStep);
plan.blueprintCraftsNeeded++;
plan.previewLines.add("   -> [Bay #" + (b + 1) + "] " + bpStep.itemName + X1Localisation.tr(" [WING BLUEPRINT -> INTEL]", " [BLUEPRINT CHASSEUR -> INTEL]"));
}
}
}
}
private static void planifierHullmodsAppris(FleetMemberAPI target, String posture, String role,
X1GlobalInventoryScanner.GlobalInventorySnapshot inv,
FleetPlanSummary plan) {
if (target == null || target.getVariant() == null || inv == null || inv.knownHullmods == null) return;
ShipVariantAPI v = target.getVariant();
HullSize hSize = v.getHullSpec().getHullSize();
MutableCharacterStatsAPI charStats = (Global.getSector() != null && Global.getSector().getPlayerPerson() != null)
? Global.getSector().getPlayerPerson().getStats() : null;
int freeOp = v.getUnusedOP(charStats);
if (freeOp < 8) return;
List candidates = new ArrayList();
if ("LONGRANGE".equals(posture)) {
candidates.add("targetingunit");
candidates.add("dedicated_targeting_core");
candidates.add("advancedoptics");
} else if ("BRAWL".equals(posture)) {
candidates.add("heavyarmor");
candidates.add("safetyoverrides");
candidates.add("reinforcedhull");
} else if ("CARRIER".equals(role)) {
candidates.add("expanded_deck_crew");
candidates.add("recovery_shuttles");
} else if ("LOGISTICS".equals(posture)) {
candidates.add("expanded_cargo_holds");
candidates.add("auxiliary_fuel_tanks");
candidates.add("surveying_equipment");
candidates.add("hiressensors");
} else {
candidates.add("targetingunit");
candidates.add("hardenedshieldemitter");
candidates.add("fluxdistributor");
}
for (int i = 0; i < candidates.size(); i++) {
String hmId = (String) candidates.get(i);
if (!inv.knownHullmods.contains(hmId) || v.hasHullMod(hmId)) continue;
HullModSpecAPI spec = Global.getSettings().getHullModSpec(hmId);
if (spec == null || spec.isHidden() || spec.isHiddenEverywhere()) continue;
int cost = spec.getCostFor(hSize);
if (cost > 0 && cost <= freeOp) {
CrossTransferStep hmStep = new CrossTransferStep();
hmStep.itemType = ITEM_HULLMOD;
hmStep.itemId = hmId;
hmStep.itemName = spec.getDisplayName();
hmStep.sourceType = "LEARNED_HULLMOD";
hmStep.sourceName = X1Localisation.tr("Learned Hullmod", "Hullmod Appris");
hmStep.targetShip = target;
plan.steps.add(hmStep);
plan.previewLines.add("   -> [HULLMOD] " + hmStep.itemName + " (" + cost + " OP)");
break;
}
}
}
private static WeaponSpecAPI trouverMeilleurBlueprintArmePourSlot(WeaponSlotAPI slot, String posture, String role, java.util.Set knownWeapons) {
WeaponSpecAPI best = null;
int bestScore = 35;
Iterator it = knownWeapons.iterator();
while (it.hasNext()) {
String wId = (String) it.next();
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
if (ws == null || !estCompatibleAvecSlot(ws, slot)) continue;
int sc = evaluerAdaptationSlot(ws, slot, posture, role);
if (sc > bestScore) {
bestScore = sc;
best = ws;
}
}
return best;
}
private static X1GlobalInventoryScanner.ItemLocationEntry trouverMeilleureSourceWing(
String posture, String role, int minScore, FleetMemberAPI targetShip, Map virtualWingPool) {
X1GlobalInventoryScanner.ItemLocationEntry best = null;
int bestTotalScore = minScore + 8;
Iterator it = virtualWingPool.keySet().iterator();
while (it.hasNext()) {
String fId = (String) it.next();
FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(fId);
if (fs == null) continue;
int fitScore = evaluerAdaptationWing(fs, posture, role);
if (fitScore <= 0) continue;
List entries = (List) virtualWingPool.get(fId);
for (int i = 0; i < entries.size(); i++) {
X1GlobalInventoryScanner.ItemLocationEntry e = (X1GlobalInventoryScanner.ItemLocationEntry) entries.get(i);
if (e.count <= 0 || e.donorShipRef == targetShip) continue;
int bonus = X1GlobalInventoryScanner.SOURCE_CARGO.equals(e.sourceType) ? 12 : (e.isDockedOrNear ? 10 : 4);
if (fitScore + bonus > bestTotalScore) {
bestTotalScore = fitScore + bonus;
best = e;
}
}
}
return best;
}
private static FighterWingSpecAPI trouverMeilleurBlueprintWing(String posture, String role, java.util.Set knownFighters) {
FighterWingSpecAPI best = null;
int bestScore = 25;
Iterator it = knownFighters.iterator();
while (it.hasNext()) {
String fId = (String) it.next();
FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(fId);
if (fs == null) continue;
int sc = evaluerAdaptationWing(fs, posture, role);
if (sc > bestScore) {
bestScore = sc;
best = fs;
}
}
return best;
}
private static int evaluerAdaptationWing(FighterWingSpecAPI fs, String posture, String role) {
int score = 20;
WingRole wr = fs.getRole();
if ("ARMOR_BREAKER".equals(role) || "MISSILE_SAT".equals(role) || "CARRIER".equals(role)) {
if (wr == WingRole.BOMBER) score += 35;
else if (wr == WingRole.FIGHTER) score += 20;
} else if ("SHIELD_TANK".equals(role) || "LONGRANGE".equals(posture)) {
if (wr == WingRole.INTERCEPTOR) score += 35;
else if (wr == WingRole.FIGHTER) score += 20;
} else {
if (wr == WingRole.FIGHTER) score += 28;
else score += 18;
}
return score;
}
private static X1GlobalInventoryScanner.ItemLocationEntry trouverMeilleureSourcePourSlot(
WeaponSlotAPI slot, String posture, String role, int minScore, FleetMemberAPI targetShip, Map virtualPool) {
X1GlobalInventoryScanner.ItemLocationEntry best = null;
int bestTotalScore = minScore + 8;
Iterator it = virtualPool.keySet().iterator();
while (it.hasNext()) {
String wId = (String) it.next();
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
if (ws == null || !estCompatibleAvecSlot(ws, slot)) continue;
int fitScore = evaluerAdaptationSlot(ws, slot, posture, role);
if (fitScore <= 0) continue;
List entries = (List) virtualPool.get(wId);
for (int i = 0; i < entries.size(); i++) {
X1GlobalInventoryScanner.ItemLocationEntry e = (X1GlobalInventoryScanner.ItemLocationEntry) entries.get(i);
if (e.count <= 0) continue;
if (e.donorShipRef == targetShip) continue;
int priorityBonus = 0;
if (X1GlobalInventoryScanner.SOURCE_CARGO.equals(e.sourceType)) priorityBonus = 12;
else if (X1GlobalInventoryScanner.SOURCE_STORAGE.equals(e.sourceType) && e.isDockedOrNear) priorityBonus = 10;
else if (X1GlobalInventoryScanner.SOURCE_SHIP.equals(e.sourceType)) priorityBonus = 4;
else priorityBonus = 2;
if (fitScore + priorityBonus > bestTotalScore) {
bestTotalScore = fitScore + priorityBonus;
best = e;
}
}
}
return best;
}
private static boolean estCompatibleAvecSlot(WeaponSpecAPI ws, WeaponSlotAPI slot) {
WeaponSize wSz = ws.getSize();
WeaponSize sSz = slot.getSlotSize();
if (wSz == WeaponSize.LARGE && sSz != WeaponSize.LARGE) return false;
if (wSz == WeaponSize.MEDIUM && sSz == WeaponSize.SMALL) return false;
WeaponType wt = ws.getMountType();
WeaponType st = slot.getWeaponType();
if (st == WeaponType.UNIVERSAL) return true;
if (st == WeaponType.HYBRID) return wt == WeaponType.BALLISTIC || wt == WeaponType.ENERGY;
if (st == WeaponType.COMPOSITE) return wt == WeaponType.BALLISTIC || wt == WeaponType.MISSILE;
if (st == WeaponType.SYNERGY) return wt == WeaponType.ENERGY || wt == WeaponType.MISSILE;
return wt == st;
}
private static int evaluerAdaptationSlot(WeaponSpecAPI ws, WeaponSlotAPI slot, String posture, String role) {
int score = 10;
if (ws.getSize() == slot.getSlotSize()) score += 25;
boolean isPd = ws.getAIHints() != null && ws.getAIHints().contains(AIHints.PD);
DamageType dt = ws.getDamageType();
int rng = (int) ws.getMaxRange();
if (slot.getArc() >= 220f && isPd) score += 20;
if ("LONGRANGE".equals(posture) && rng >= 950) score += 25;
else if ("LINE".equals(posture) && rng >= 700 && rng <= 1350) score += 25;
else if ("BRAWL".equals(posture) && rng <= 700) score += 25;
if ("SHIELD_BREAKER".equals(role) && dt == DamageType.KINETIC) score += 30;
if ("ARMOR_BREAKER".equals(role) && dt == DamageType.HIGH_EXPLOSIVE) score += 30;
if ("MISSILE_SAT".equals(role) && ws.getMountType() == WeaponType.MISSILE) score += 35;
if (("SHIELD_TANK".equals(role) || "CARRIER".equals(role)) && isPd) score += 28;
return score;
}
public static List simulerApercuReamenagement(X1RefitState state) {
FleetPlanSummary plan = calculerPlanFlotte(state);
return plan.previewLines;
}
public static void executerReamenagementGlobalFlotte(X1RefitState state) {
if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null || state == null) return;
X1FleetArchiveIO.sauvegarderAutoBackupFlotte();
FleetPlanSummary plan = calculerPlanFlotte(state);
CargoAPI playerCargo = Global.getSector().getPlayerFleet().getCargo();
MutableCharacterStatsAPI charStats = (Global.getSector().getPlayerPerson() != null)
? Global.getSector().getPlayerPerson().getStats() : null;
int appliedCount = 0;
int intelAddedCount = 0;
for (int i = 0; i < plan.steps.size(); i++) {
CrossTransferStep step = (CrossTransferStep) plan.steps.get(i);
if (step.isBlueprintCraft) {
boolean isWing = ITEM_WING.equals(step.itemType);
X1ShoppingListIntel.ajouterArticle(
step.itemId, step.itemName, isWing, 1,
step.targetShip.getId(), step.targetShip.getShipName(),
X1Localisation.tr("Colony Production (Known Blueprint)", "Production Colonie (Blueprint Connu)"), null
);
intelAddedCount++;
continue;
}
if (step.requiresTravel) {
boolean isWing = ITEM_WING.equals(step.itemType);
X1ShoppingListIntel.ajouterArticle(
step.itemId, step.itemName, isWing, 1,
step.targetShip.getId(), step.targetShip.getShipName(),
step.sourceName, step.storageEntry != null ? step.storageEntry.targetEntity : null
);
intelAddedCount++;
continue;
}
if (ITEM_HULLMOD.equals(step.itemType)) {
ShipVariantAPI v = step.targetShip.getVariant();
if (!v.hasHullMod(step.itemId)) {
v.addMod(step.itemId);
reajusterFluxVaisseau(step.targetShip, charStats);
step.targetShip.updateStats();
appliedCount++;
}
continue;
}
boolean isWing = ITEM_WING.equals(step.itemType);
boolean obtained = false;
if (X1GlobalInventoryScanner.SOURCE_CARGO.equals(step.sourceType)) {
if (!isWing && playerCargo.getNumWeapons(step.itemId) > 0) {
playerCargo.removeWeapons(step.itemId, 1);
obtained = true;
} else if (isWing && playerCargo.getNumFighters(step.itemId) > 0) {
playerCargo.removeFighters(step.itemId, 1);
obtained = true;
}
} else if (X1GlobalInventoryScanner.SOURCE_STORAGE.equals(step.sourceType)) {
obtained = X1GlobalInventoryScanner.preleverDepuisStockageProche(step.storageEntry, 1);
if (obtained) {
if (!isWing && playerCargo.getNumWeapons(step.itemId) > 0) playerCargo.removeWeapons(step.itemId, 1);
else if (isWing && playerCargo.getNumFighters(step.itemId) > 0) playerCargo.removeFighters(step.itemId, 1);
}
} else if (X1GlobalInventoryScanner.SOURCE_SHIP.equals(step.sourceType) && step.donorShip != null) {
obtained = isWing
? retirerUnWingDeVaisseauDonneur(step.donorShip, step.itemId)
: retirerUneArmeDeVaisseauDonneur(step.donorShip, step.itemId);
if (obtained) step.donorShip.updateStats();
}
if (!obtained) continue;
ShipVariantAPI v = step.targetShip.getVariant();
if (isWing) {
String oldWing = v.getWingId(step.bayIndex);
if (oldWing != null && !oldWing.isEmpty()) {
playerCargo.addFighters(oldWing, 1);
}
v.setWingId(step.bayIndex, step.itemId);
} else {
String oldW = v.getWeaponId(step.slotId);
if (oldW != null && !oldW.isEmpty()) {
v.clearSlot(step.slotId);
playerCargo.addWeapons(oldW, 1);
}
v.addWeapon(step.slotId, step.itemId);
}
reajusterFluxVaisseau(step.targetShip, charStats);
step.targetShip.updateStats();
appliedCount++;
}
state.getInventaireGlobal(true);
state.fleetStatusMessage = X1Localisation.trf(
"Plan executed: %d immediate swap(s) | %d storage/blueprint order(s) sent to Intel List.",
"Plan execute : %d modification(s) immediate(s) | %d commande(s) stockage/blueprint envoyee(s) dans Intel.",
Integer.valueOf(appliedCount), Integer.valueOf(intelAddedCount)
);
}
private static boolean retirerUneArmeDeVaisseauDonneur(FleetMemberAPI donor, String weaponId) {
if (donor == null || donor.getVariant() == null) return false;
ShipVariantAPI dv = donor.getVariant();
for (String sId : dv.getFittedWeaponSlots()) {
if (dv.getHullSpec().getBuiltInWeapons().containsKey(sId)) continue;
if (weaponId.equals(dv.getWeaponId(sId))) {
dv.clearSlot(sId);
return true;
}
}
return false;
}
private static boolean retirerUnWingDeVaisseauDonneur(FleetMemberAPI donor, String wingId) {
if (donor == null || donor.getVariant() == null) return false;
ShipVariantAPI dv = donor.getVariant();
int builtIn = dv.getHullSpec().getBuiltInWings() != null ? dv.getHullSpec().getBuiltInWings().size() : 0;
int bays = dv.getHullSpec().getFighterBays();
for (int b = builtIn; b < bays; b++) {
if (wingId.equals(dv.getWingId(b))) {
dv.setWingId(b, null);
return true;
}
}
return false;
}
private static void reajusterFluxVaisseau(FleetMemberAPI m, MutableCharacterStatsAPI charStats) {
if (m == null || m.getVariant() == null) return;
ShipVariantAPI v = m.getVariant();
int freeOp = v.getUnusedOP(charStats);
while (freeOp < 0 && (v.getNumFluxCapacitors() > 0 || v.getNumFluxVents() > 0)) {
if (v.getNumFluxCapacitors() > 0) v.setNumFluxCapacitors(v.getNumFluxCapacitors() - 1);
else if (v.getNumFluxVents() > 0) v.setNumFluxVents(v.getNumFluxVents() - 1);
freeOp = v.getUnusedOP(charStats);
}
int maxVents = getMaxVentsCap(v.getHullSpec().getHullSize());
while (freeOp > 0 && v.getNumFluxVents() < maxVents) {
v.setNumFluxVents(v.getNumFluxVents() + 1);
freeOp = v.getUnusedOP(charStats);
}
while (freeOp > 0 && v.getNumFluxCapacitors() < maxVents) {
v.setNumFluxCapacitors(v.getNumFluxCapacitors() + 1);
freeOp = v.getUnusedOP(charStats);
}
}
private static int getMaxVentsCap(HullSize size) {
if (size == HullSize.CAPITAL_SHIP) return 50;
if (size == HullSize.CRUISER) return 30;
if (size == HullSize.DESTROYER) return 20;
return 10;
}
public static void envoyerManquantsVersListeCourses(X1RefitState state) {
if (state == null) return;
FleetPlanSummary plan = calculerPlanFlotte(state);
int added = 0;
for (int i = 0; i < plan.steps.size(); i++) {
CrossTransferStep step = (CrossTransferStep) plan.steps.get(i);
if (step.requiresTravel || step.isBlueprintCraft) {
boolean isWing = ITEM_WING.equals(step.itemType);
String loc = step.isBlueprintCraft
? X1Localisation.tr("Colony Production (Known Blueprint)", "Production Colonie (Blueprint Connu)")
: step.sourceName;
X1ShoppingListIntel.ajouterArticle(
step.itemId, step.itemName, isWing, 1,
step.targetShip.getId(), step.targetShip.getShipName(),
loc, step.storageEntry != null ? step.storageEntry.targetEntity : null
);
added++;
}
}
state.fleetStatusMessage = (added > 0)
? X1Localisation.trf("%d storage/blueprint item(s) sent to Intel Shopping List (Press E -> Intel).", "%d article(s) stockage/blueprint envoye(s) dans la Liste Intel (Touche E -> Intel).", Integer.valueOf(added))
: X1Localisation.tr("No remote storage or blueprint craft needed for the current fleet plan.", "Aucun stockage distant ou blueprint requis pour le plan actuel.");
}
public static void preleverStocksAmarresPourFlotte(X1RefitState state) {
if (state == null || Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return;
FleetPlanSummary plan = calculerPlanFlotte(state);
int pulled = 0;
for (int i = 0; i < plan.steps.size(); i++) {
CrossTransferStep step = (CrossTransferStep) plan.steps.get(i);
if (X1GlobalInventoryScanner.SOURCE_STORAGE.equals(step.sourceType) && step.storageEntry != null && step.storageEntry.isDockedOrNear) {
if (X1GlobalInventoryScanner.preleverDepuisStockageProche(step.storageEntry, 1)) {
pulled++;
}
}
}
state.getInventaireGlobal(true);
state.fleetStatusMessage = (pulled > 0)
? X1Localisation.trf("Pulled %d item(s) from docked storage into Cargo.", "%d equipement(s) preleve(s) depuis le stockage amarre vers la soute.", Integer.valueOf(pulled))
: X1Localisation.tr("No needed item found in docked storage.", "Aucun equipement requis trouvee dans le stockage amarre.");
}
}