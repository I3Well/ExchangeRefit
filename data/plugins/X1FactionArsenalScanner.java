package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.WeaponAPI.AIHints;
import com.fs.starfarer.api.combat.WeaponAPI.WeaponType;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class X1FactionArsenalScanner {

    public static class RecommendedWeapon {
        public String weaponId = "";
        public String name = "";
        public String size = "";
        public String dmgType = "";
        public String spriteName = "";
        public String modOrigin = "";
        public int range = 0;
        public int effectiveRange = 0;
        public int opCost = 0;
        public int dps = 0;
        public int inCargoCount = 0;
        public int totalAvailableCount = 0;
        public String provenanceText = "";
        public String primaryLocationName = "";
        public com.fs.starfarer.api.campaign.SectorEntityToken primaryEntity = null;
        public boolean isBlueprintKnown = false;
        public String chassisSynergyNote = "";
        public String factionsText = "";
        public int score = 0;
    }

    public static class RecommendedHullmod {
        public String modId = "";
        public String name = "";
        public String description = "";
        public String spriteName = "";
        public String modOrigin = "";
        public int opCost = 0;
        public boolean suggestSMod = false;
        public boolean isKnown = false;
        public String tacticalReason = "";
        public int score = 0;
    }

    public static class RecommendedShipBlueprint {
        public String hullId = "";
        public String hullName = "";
        public String hullSizeLabel = "";
        public String spriteName = "";
        public String modOrigin = "";
        public int dpCost = 0;
        public int opMax = 0;
        public int fighterBays = 0;
        public String tacticalFitReason = "";
        public int score = 0;
    }

    public static List recommanderArmesParSource(String posture, String role, boolean onlyAvailableInInventory,
                                                 FleetMemberAPI member, X1RefitState state, X1TacticalAuditReport audit) {
        List results = new ArrayList();
        X1GlobalInventoryScanner.GlobalInventorySnapshot snap = (state != null)
                ? state.getInventaireGlobal(false)
                : X1GlobalInventoryScanner.scannerInventaireGlobal(null);

        Map weaponFactions = onlyAvailableInInventory ? new HashMap() : mapperFactionsArmes();
        List allWeapons = Global.getSettings().getAllWeaponSpecs();
        if (allWeapons == null) return results;

        float rangeBonusMult = calculerMultiplicateurPorteeChassis(member);
        float fluxHeadroom = (audit != null)
                ? (audit.equippedState.fluxDiss - audit.equippedState.weaponFluxPerSec) : 0f;

        for (int i = 0; i < allWeapons.size(); i++) {
            WeaponSpecAPI ws = (WeaponSpecAPI) allWeapons.get(i);
            if (ws == null) continue;
            if (ws.getAIHints() != null && ws.getAIHints().contains(AIHints.SYSTEM)) continue;
            if (ws.hasTag("built_in_only") || (ws.hasTag("no_drop") && ws.getOrdnancePointCost(null) <= 0f)) continue;

            String wId = ws.getWeaponId();
            int totalAvail = X1GlobalInventoryScanner.getTotalDisponible(snap, wId, false);
            boolean bpKnown = snap != null && snap.knownWeapons.contains(wId);

            if (onlyAvailableInInventory && totalAvail <= 0) continue;
            if (!onlyAvailableInInventory && (totalAvail > 0 || !bpKnown)) continue;

            int rawRange = (int) ws.getMaxRange();
            int effRange = Math.round(rawRange * rangeBonusMult);
            int op = (int) ws.getOrdnancePointCost(null);
            int dps = ws.getDerivedStats() != null ? (int) ws.getDerivedStats().getDps() : 0;
            float wFlux = ws.getDerivedStats() != null ? ws.getDerivedStats().getFluxPerSecond() : 0f;

            int sc = evaluerScoreArmeAvecChassis(ws, posture, role, effRange, op, dps, wFlux, fluxHeadroom, audit);
            if (bpKnown && !onlyAvailableInInventory) sc += 25;
            if (sc <= 0) continue;

            RecommendedWeapon rw = new RecommendedWeapon();
            rw.weaponId = wId;
            rw.name = ws.getWeaponName();
            rw.size = ws.getSize() != null ? ws.getSize().name() : "SMALL";
            rw.dmgType = (ws.getMountType() == WeaponType.MISSILE) ? "MISSILE" : (ws.getDamageType() != null ? ws.getDamageType().name() : "OTHER");
            rw.spriteName = ws.getTurretSpriteName() != null ? ws.getTurretSpriteName() : "";
            rw.modOrigin = X1ModChecker.getNomModOrigineParType(wId, X1ModChecker.TYPE_WEAPON);
            rw.range = rawRange;
            rw.effectiveRange = effRange;
            rw.opCost = op;
            rw.dps = dps;
            rw.totalAvailableCount = totalAvail;
            rw.inCargoCount = compterEnSouteUniquement(snap, wId);
            rw.provenanceText = X1GlobalInventoryScanner.resumerProvenances(snap, wId, false);
            rw.isBlueprintKnown = bpKnown;
            rw.score = sc;

            if (snap != null) {
                List locs = (List) snap.weaponEntries.get(wId);
                if (locs != null && !locs.isEmpty()) {
                    X1GlobalInventoryScanner.ItemLocationEntry first = (X1GlobalInventoryScanner.ItemLocationEntry) locs.get(0);
                    rw.primaryLocationName = first.locationName;
                    rw.primaryEntity = first.targetEntity;
                }
            }

            if (effRange > rawRange + 60) {
                rw.chassisSynergyNote = X1Localisation.trf(
                        "Hull/ITU bonus extends effective range to %d su",
                        "Bonus coque/ITU : portee reelle etendue a %d su",
                        Integer.valueOf(effRange)
                );
            } else if (fluxHeadroom >= wFlux + 150f && wFlux >= 250f) {
                rw.chassisSynergyNote = X1Localisation.tr(
                        "High hull dissipation easily sustains this weapon's flux",
                        "La forte dissipation du chassis absorbe aisement le flux de cette arme"
                );
            }

            if (!onlyAvailableInInventory) {
                List facs = (List) weaponFactions.get(wId);
                rw.factionsText = (facs != null && !facs.isEmpty())
                        ? joindreListe(facs, 3)
                        : X1Localisation.tr("Craftable (Blueprint Known)", "Fabricable (Plan Connu)");
            }
            results.add(rw);
        }

        Collections.sort(results, new Comparator() {
            public int compare(Object o1, Object o2) {
                return ((RecommendedWeapon) o2).score - ((RecommendedWeapon) o1).score;
            }
        });
        return results.size() > 12 ? results.subList(0, 12) : results;
    }

    public static List recommanderCoquesBlueprintsPourFlotte(String posture, String role, X1RefitState state) {
        List results = new ArrayList();
        X1GlobalInventoryScanner.GlobalInventorySnapshot snap = (state != null)
                ? state.getInventaireGlobal(false)
                : X1GlobalInventoryScanner.scannerInventaireGlobal(null);
        if (snap == null || snap.knownHulls == null || snap.knownHulls.isEmpty()) return results;

        Iterator it = snap.knownHulls.iterator();
        while (it.hasNext()) {
            String hId = (String) it.next();
            if (!X1ModChecker.existeDansJeu(hId, X1ModChecker.TYPE_HULL)) continue;
            ShipHullSpecAPI hs = Global.getSettings().getHullSpec(hId);
            if (hs == null || hs.isDHull() || hs.hasTag("restricted") || hs.hasTag("no_sell")) continue;
            if (hs.getHullSize() == HullSize.FIGHTER) continue;

            int sc = 15;
            int bays = hs.getFighterBays();
            int op = hs.getOrdnancePoints(null);
            int dp = (int) hs.getSuppliesToRecover();
            String reason = X1Localisation.tr("Known hull blueprint ready for colony production", "Blueprint de coque connu pret pour production coloniale");

            if ("CARRIER".equals(role) && bays >= 2) {
                sc += 45 + (bays * 10);
                reason = X1Localisation.trf("Carrier hull (%d fighter bays) matching Carrier doctrine", "Coque porte-nefs (%d baies) adaptee a la doctrine Carrier", Integer.valueOf(bays));
            } else if ("LOGISTICS".equals(posture) && (hs.getCargo() >= 300f || hs.getFuel() >= 300f)) {
                sc += 50;
                reason = X1Localisation.tr("High-capacity logistics hull (Cargo/Fuel support)", "Coque logistique haute capacite (soutien Cargo/Carburant)");
            } else if (("LINE".equals(posture) || "LONGRANGE".equals(posture)) && (hs.getHullSize() == HullSize.CRUISER || hs.getHullSize() == HullSize.CAPITAL_SHIP)) {
                sc += 35;
                reason = X1Localisation.tr("Heavy battleline hull to reinforce fleet frontline", "Coque lourde de ligne pour renforcer le front de la flotte");
            } else if ("BRAWL".equals(posture) && hs.getArmorRating() >= 800f) {
                sc += 35;
                reason = X1Localisation.tr("Heavy armor plating suited for close brawl", "Blindage lourd adapte au combat rapproche");
            }

            if (sc <= 20) continue;
RecommendedShipBlueprint rsb = new RecommendedShipBlueprint();
rsb.hullId = hId;
rsb.hullName = hs.getHullName();
rsb.hullSizeLabel = hs.getHullSize().name();
rsb.spriteName = hs.getSpriteName();
rsb.modOrigin = X1ModChecker.getNomModOrigineParType(hId, X1ModChecker.TYPE_HULL);
rsb.dpCost = dp;
rsb.opMax = op;
rsb.fighterBays = bays;
rsb.tacticalFitReason = reason;
rsb.score = sc;
results.add(rsb);
}
Collections.sort(results, new Comparator() {
public int compare(Object o1, Object o2) {
return ((RecommendedShipBlueprint) o2).score - ((RecommendedShipBlueprint) o1).score;
}
});
return results.size() > 6 ? results.subList(0, 6) : results;
}
public static List recommanderHullmodsParStatut(String posture, String role, String logiRole, HullSize hSize,
boolean onlyKnown, X1TacticalAuditReport audit) {
List results = new ArrayList();
if (Global.getSector() == null || Global.getSector().getPlayerFaction() == null) return results;
FactionAPI pf = Global.getSector().getPlayerFaction();
List allMods = Global.getSettings().getAllHullModSpecs();
if (allMods == null) return results;
for (int i = 0; i < allMods.size(); i++) {
HullModSpecAPI hm = (HullModSpecAPI) allMods.get(i);
if (hm == null || hm.isHidden() || hm.isHiddenEverywhere() || hm.hasTag("dmod")) continue;
String mId = hm.getId();
boolean isKnown = pf.getKnownHullMods().contains(mId);
if (onlyKnown && !isKnown) continue;
if (!onlyKnown && isKnown) continue;
int op = hm.getCostFor(hSize);
X1HullmodDeltaCache.HullmodDelta delta = X1HullmodDeltaCache.getDelta(mId);
int sc = evaluerScoreHullmodAvecAudit(hm, delta, op, posture, role, logiRole, audit);
if (sc <= 0) continue;
String realEffects = X1HullmodDeltaCache.formaterResumeEffetsReels(delta);
String cleanDesc = X1RefitInspectTabsHelper.nettoyerDescriptionHullmod(hm, hSize, "");
RecommendedHullmod rh = new RecommendedHullmod();
rh.modId = mId;
rh.name = hm.getDisplayName();
rh.description = !realEffects.isEmpty()
? (realEffects + "\n" + cleanDesc)
: cleanDesc;
rh.spriteName = hm.getSpriteName();
rh.modOrigin = X1ModChecker.getNomModOrigineParType(mId, X1ModChecker.TYPE_HULLMOD);
rh.opCost = op;
rh.isKnown = isKnown;
rh.suggestSMod = (op >= 15 && sc >= 55);
rh.score = sc;
results.add(rh);
}
Collections.sort(results, new Comparator() {
public int compare(Object o1, Object o2) {
return ((RecommendedHullmod) o2).score - ((RecommendedHullmod) o1).score;
}
});
return results.size() > 10 ? results.subList(0, 10) : results;
}
private static float calculerMultiplicateurPorteeChassis(FleetMemberAPI member) {
if (member == null || member.getVariant() == null) return 1.0f;
float mult = 1.0f;
if (member.getVariant().hasHullMod("targetingunit")) {
HullSize sz = member.getHullSpec().getHullSize();
if (sz == HullSize.CAPITAL_SHIP) mult += 0.60f;
else if (sz == HullSize.CRUISER) mult += 0.40f;
else if (sz == HullSize.DESTROYER) mult += 0.25f;
else mult += 0.15f;
} else if (member.getVariant().hasHullMod("dedicated_targeting_core")) {
mult += 0.35f;
}
if (member.getVariant().hasHullMod("advancedoptics")) {
mult += 0.15f;
}
return mult;
}
private static int evaluerScoreArmeAvecChassis(WeaponSpecAPI ws, String posture, String role, int effRange,
int op, int dps, float wFlux, float fluxHeadroom,
X1TacticalAuditReport audit) {
int score = 0;
boolean isPd = ws.getAIHints() != null && ws.getAIHints().contains(AIHints.PD);
DamageType dt = ws.getDamageType();
boolean isMissile = (ws.getMountType() == WeaponType.MISSILE);
int minRng = 0, maxRng = 2500;
if ("BRAWL".equals(posture)) { minRng = 100; maxRng = 720; }
else if ("CLOSE".equals(posture)) { minRng = 450; maxRng = 980; }
else if ("LINE".equals(posture)) { minRng = 700; maxRng = 1450; }
else if ("LONGRANGE".equals(posture)) { minRng = 950; maxRng = 2600; }
if (!isPd && !isMissile) {
if (effRange >= minRng && effRange <= maxRng) score += 35;
else if (effRange >= minRng - 120 && effRange <= maxRng + 150) score += 12;
else return 0;
}
if ("SHIELD_BREAKER".equals(role)) {
if (dt == DamageType.KINETIC) score += 45;
else if (dt == DamageType.ENERGY) score += 15;
else return 0;
} else if ("ARMOR_BREAKER".equals(role)) {
if (dt == DamageType.HIGH_EXPLOSIVE) score += 45;
else if (dt == DamageType.ENERGY) score += 15;
else return 0;
} else if ("MISSILE_SAT".equals(role)) {
if (isMissile) score += 50;
else return 0;
} else if ("HARASS_EMP".equals(role)) {
if (ws.getDerivedStats() != null && ws.getDerivedStats().getEmpPerSecond() > 0f) score += 45;
else if (dt == DamageType.ENERGY && effRange >= 650) score += 20;
else return 0;
} else if ("SHIELD_TANK".equals(role) || "ARMOR_TANK".equals(role) || "CARRIER".equals(role)) {
if (isPd) score += 40;
else if (effRange >= minRng) score += 20;
else return 0;
} else {
score += 22;
}
if (audit != null) {
if (audit.equippedState.pdCount == 0 && isPd) score += 35;
if (audit.equippedState.kinDps > 0 && audit.equippedState.heDps == 0 && dt == DamageType.HIGH_EXPLOSIVE) score += 30;
if (audit.equippedState.heDps > 0 && audit.equippedState.kinDps == 0 && dt == DamageType.KINETIC) score += 30;
if (fluxHeadroom >= wFlux + 100f) score += 15;
}
if (op > 0) score += Math.min(20, dps / Math.max(1, op));
return score;
}
private static int evaluerScoreHullmodAvecAudit(HullModSpecAPI hm, X1HullmodDeltaCache.HullmodDelta d, int opCost,
String posture, String role, String logiRole, X1TacticalAuditReport audit) {
String id = hm.getId().toLowerCase();
String desc = hm.getDescription(HullSize.CRUISER).toLowerCase();
int score = 0;
if ("LOGISTICS".equals(posture)) {
if ("CARGO_SUPPLIES".equals(logiRole)) {
if (d != null && d.cargoPct > 5f) score += Math.round(d.cargoPct * 1.4f);
if (d != null && d.supplyUsePct < -5f) score += Math.round(Math.abs(d.supplyUsePct) * 1.5f);
if (id.contains("cargo") || id.contains("efficiency")) score += 25;
} else if ("FUEL_RANGE".equals(logiRole)) {
if (d != null && d.fuelPct > 5f) score += Math.round(d.fuelPct * 1.4f);
if (d != null && d.fuelUsePct < -5f) score += Math.round(Math.abs(d.fuelUsePct) * 1.6f);
if (id.contains("fuel") || id.contains("drive")) score += 25;
} else if ("STEALTH".equals(logiRole)) {
if (d != null && d.sensorProfilePct < -5f) score += Math.round(Math.abs(d.sensorProfilePct) * 1.8f);
if (id.contains("insulated") || id.contains("phase")) score += 25;
} else if ("BURN_SUPPORT".equals(logiRole)) {
if (d != null && d.maxBurnFlat >= 1f) score += Math.round(d.maxBurnFlat * 35f);
if (id.contains("drive") || id.contains("solar")) score += 25;
} else if ("SALVAGE".equals(logiRole) && (id.contains("salvage") || id.contains("recovery") || desc.contains("salvage"))) {
score += 55;
} else if ("SURVEY_SENSORS".equals(logiRole)) {
if (d != null && d.sensorStrengthPct > 5f) score += Math.round(d.sensorStrengthPct * 1.3f);
if (id.contains("survey") || id.contains("sensor") || desc.contains("survey")) score += 45;
}
} else {
if ("LINE".equals(posture) || "LONGRANGE".equals(posture)) {
if (d != null && d.rangePct > 5f) score += Math.round(d.rangePct * 1.4f);
if (id.contains("targeting") || id.contains("optics") || id.contains("ballistic_range")) score += 30;
}
if ("BRAWL".equals(posture)) {
if (d != null && d.speedPct > 5f) score += Math.round(d.speedPct * 1.2f);
if (d != null && d.armorPct > 5f) score += Math.round(d.armorPct * 1.1f);
if (id.contains("thruster") || id.contains("overdrive")) score += 30;
}
if ("SHIELD_TANK".equals(role)) {
if (d != null && d.shieldEffPct > 5f) score += Math.round(d.shieldEffPct * 1.6f);
if (d != null && d.fluxCapPct > 5f) score += Math.round(d.fluxCapPct * 1.1f);
if (id.contains("shield") || id.contains("hardened") || id.contains("stabilized")) score += 25;
} else if ("ARMOR_TANK".equals(role)) {
if (d != null && d.armorPct > 5f) score += Math.round(d.armorPct * 1.5f);
if (d != null && d.hullPct > 5f) score += Math.round(d.hullPct * 1.2f);
if (id.contains("armor") || id.contains("reinforced") || id.contains("blast")) score += 25;
} else if ("MISSILE_SAT".equals(role) && (id.contains("eccm") || id.contains("missileracks") || id.contains("autoloader"))) {
score += 55;
} else if ("CARRIER".equals(role) && (id.contains("deck") || id.contains("fighter") || id.contains("recovery"))) {
score += 55;
} else if ("PHASE_ECM".equals(role) && (id.contains("phase") || id.contains("ecm") || id.contains("adaptive"))) {
score += 55;
} else if ("BALANCED".equals(role)) {
if (d != null && (d.fluxDissPct > 5f || d.rangePct > 5f || d.armorPct > 5f)) score += 35;
}
}
if (audit != null && audit.equippedState != null) {
if (!audit.equippedState.fluxSustainable && d != null && d.fluxDissPct > 5f) {
score += Math.round(d.fluxDissPct * 1.4f) + 15;
}
if (audit.equippedState.pdCount == 0 && (id.contains("pointdefense") || id.contains("pd"))) {
score += 30;
}
int freeOp = audit.equippedState.opMax - audit.equippedState.opUsed;
if (score > 0 && opCost > 0 && opCost <= freeOp) {
score += 12;
}
}
if (score > 0 && opCost > 0) {
score = Math.max(10, score - (opCost / 5));
}
return score;
}
private static int compterEnSouteUniquement(X1GlobalInventoryScanner.GlobalInventorySnapshot snap, String wId) {
if (snap == null || wId == null) return 0;
List list = (List) snap.weaponEntries.get(wId);
if (list == null) return 0;
int sum = 0;
for (int i = 0; i < list.size(); i++) {
X1GlobalInventoryScanner.ItemLocationEntry e = (X1GlobalInventoryScanner.ItemLocationEntry) list.get(i);
if (X1GlobalInventoryScanner.SOURCE_CARGO.equals(e.sourceType)) sum += e.count;
}
return sum;
}
private static Map mapperFactionsArmes() {
Map map = new HashMap();
if (Global.getSector() == null) return map;
List factions = Global.getSector().getAllFactions();
for (int i = 0; i < factions.size(); i++) {
FactionAPI f = (FactionAPI) factions.get(i);
if (f == null || !f.isShowInIntelTab() || f.isPlayerFaction()) continue;
String fName = f.getDisplayName();
Iterator it = f.getKnownWeapons().iterator();
while (it.hasNext()) {
String wId = (String) it.next();
List list = (List) map.get(wId);
if (list == null) {
list = new ArrayList();
map.put(wId, list);
}
if (!list.contains(fName)) list.add(fName);
}
}
return map;
}
private static String joindreListe(List list, int max) {
StringBuilder sb = new StringBuilder();
int lim = Math.min(max, list.size());
for (int i = 0; i < lim; i++) {
if (i > 0) sb.append(", ");
sb.append((String) list.get(i));
}
if (list.size() > max) sb.append("...");
return sb.toString();
}
}
