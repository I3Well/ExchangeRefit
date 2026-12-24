package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.fleet.FleetMemberType;
import com.fs.starfarer.api.loading.FighterWingSpecAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class X1RefitStockpileAnalyzer {

    public static X1BilanLogistique analyserImpactPaste(FleetMemberAPI cible, String fileName,
                                                        boolean fWeapons, boolean fHullmods, boolean fSMods,
                                                        boolean fFighters, boolean fOfficer) {
        return analyserImpactPasteComplet(null, cible, fileName, null, fWeapons, fHullmods, fSMods, fFighters, fOfficer);
    }

    public static X1BilanLogistique analyserImpactPasteComplet(X1RefitState state, FleetMemberAPI cible, String fileName,
                                                               FleetMemberAPI sourceDirecte,
                                                               boolean fWeapons, boolean fHullmods, boolean fSMods,
                                                               boolean fFighters, boolean fOfficer) {
        X1BilanLogistique bilan = new X1BilanLogistique();
        if (cible == null || cible.getVariant() == null) return bilan;

        X1StructureArchive arc = null;
        if (sourceDirecte != null) {
            arc = construireArchiveVirtuelleDepuisVaisseau(sourceDirecte);
        } else if (fileName != null && !fileName.isEmpty()) {
            arc = (state != null) ? state.getArchiveChargee(fileName) : X1ArchiveDecoder.chargerDonnéesDepuisArchive(fileName);
        }
        if (arc == null) return bilan;

        ShipVariantAPI v = cible.getVariant();
        CargoAPI soute = (Global.getSector() != null && Global.getSector().getPlayerFleet() != null)
                ? Global.getSector().getPlayerFleet().getCargo() : null;
        X1GlobalInventoryScanner.GlobalInventorySnapshot invSnap = (state != null)
                ? state.getInventaireGlobal(false)
                : X1GlobalInventoryScanner.scannerInventaireGlobal(null);

        Map armesInstallables = new LinkedHashMap();
        List wingsInstallables = new ArrayList();

        if (fWeapons) {
            analyserArmes(cible, v, arc, soute, invSnap, bilan, armesInstallables);
        }
        if (fFighters && v.getHullSpec().getFighterBays() >= 1) {
            analyserChasseurs(cible, v, arc, soute, invSnap, bilan, wingsInstallables);
        }
        if (fHullmods) {
            analyserHullmodsInconnus(arc, bilan);
        }
        if (fSMods) {
            analyserStoryPoints(v, arc, bilan);
        }

        calculerBudgetOP(cible, v, arc, fWeapons, fHullmods, fFighters, bilan);
        simulerImpactStats(cible, arc, fWeapons, fHullmods, fSMods, fFighters, armesInstallables, wingsInstallables, bilan);

        return bilan;
    }

    private static X1StructureArchive construireArchiveVirtuelleDepuisVaisseau(FleetMemberAPI src) {
        if (src == null) return null;
        try {
            String raw = X1FleetArchiveIO.serialiserUnVaisseau(src);
            String tmpFile = "exchangerefit_tmp_preview_src.txt";
            Global.getSettings().writeTextFileToCommon(tmpFile, raw);
            return X1ArchiveDecoder.chargerDonnéesDepuisArchive(tmpFile);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void analyserArmes(FleetMemberAPI cible, ShipVariantAPI v, X1StructureArchive arc, CargoAPI soute,
                                      X1GlobalInventoryScanner.GlobalInventorySnapshot invSnap,
                                      X1BilanLogistique bilan, Map outInstallables) {
        Map pool = new HashMap();
        Map restitue = new HashMap();
        Map preleveSoute = new HashMap();
        Map preleveStockage = new LinkedHashMap();
        Map preleveDonneur = new LinkedHashMap();

        for (String sId : v.getFittedWeaponSlots()) {
            if (v.getHullSpec().getBuiltInWeapons().containsKey(sId)) continue;
            String wId = v.getWeaponId(sId);
            if (wId != null && !wId.isEmpty()) {
                incrementerMap(pool, wId, 1);
                incrementerMap(restitue, wId, 1);
            }
        }

        Map dejaPrisParEntree = new HashMap();
        int nArmes = arc.armesMeta.size();

        for (int i = 0; i != nArmes; i++) {
            X1ArmeArchiveMeta am = (X1ArmeArchiveMeta) arc.armesMeta.get(i);
            if (am == null) continue;
            if (!am.disponibleDansJeu) {
                bilan.contenuModAbsent.add(am.displayName + " [" + am.slotId + "] (" + am.modOrigin + ")");
                continue;
            }
            if (v.getHullSpec().getWeaponSlotAPI(am.slotId) == null) continue;
            if (v.getHullSpec().getBuiltInWeapons().containsKey(am.slotId)) continue;

            int virtuel = getMapCount(pool, am.weaponId);
            int enSoute = (soute != null) ? soute.getNumWeapons(am.weaponId) : 0;

            if (virtuel >= 1) {
                incrementerMap(pool, am.weaponId, -1);
                incrementerMap(restitue, am.weaponId, -1);
                outInstallables.put(am.slotId, am.weaponId);
            } else if (enSoute - getMapCount(preleveSoute, am.weaponId) >= 1) {
                incrementerMap(preleveSoute, am.weaponId, 1);
                outInstallables.put(am.slotId, am.weaponId);
            } else {
                X1GlobalInventoryScanner.ItemLocationEntry loc = trouverSourceExterneDisponible(
                        invSnap, am.weaponId, false, cible, dejaPrisParEntree
                );
                if (loc != null) {
                    String key = am.weaponId + "|" + loc.locationName;
                    if (X1GlobalInventoryScanner.SOURCE_STORAGE.equals(loc.sourceType)) {
                        incrementerMap(preleveStockage, key, 1);
                    } else {
                        incrementerMap(preleveDonneur, key, 1);
                    }
                    outInstallables.put(am.slotId, am.weaponId);
                } else {
                    String remoteHint = trouverIndiceStockageDistant(invSnap, am.weaponId, false);
                    bilan.armesManquantes.add(am.displayName + " [" + am.slotId + "]" + remoteHint);
                }
            }
        }

        formaterCompteurs(restitue, "+", true, bilan.armesRestituees);
        formaterCompteurs(preleveSoute, "-", true, bilan.armesPrelevees);
        formaterCompteursAvecLieu(preleveStockage, true, bilan.armesStockages);
        formaterCompteursAvecLieu(preleveDonneur, true, bilan.armesDonneurs);
    }

    private static void analyserChasseurs(FleetMemberAPI cible, ShipVariantAPI v, X1StructureArchive arc, CargoAPI soute,
                                          X1GlobalInventoryScanner.GlobalInventorySnapshot invSnap,
                                          X1BilanLogistique bilan, List outWingsInstallables) {
        Map pool = new HashMap();
        Map restitue = new HashMap();
        Map preleveSoute = new HashMap();
        Map preleveStockage = new LinkedHashMap();
        Map preleveDonneur = new LinkedHashMap();

        int builtInCount = v.getHullSpec().getBuiltInWings() != null ? v.getHullSpec().getBuiltInWings().size() : 0;
        List fittedWings = v.getFittedWings();
        if (fittedWings != null) {
            int nFitted = fittedWings.size();
            for (int i = builtInCount; i != nFitted; i++) {
                String wId = (String) fittedWings.get(i);
                if (wId != null && !wId.isEmpty()) {
                    incrementerMap(pool, wId, 1);
                    incrementerMap(restitue, wId, 1);
                }
            }
        }

        Map dejaPrisParEntree = new HashMap();
        int maxBays = v.getHullSpec().getFighterBays();
        int limit = Math.min(arc.wingsMeta.size(), maxBays);

        for (int i = 0; i != limit; i++) {
            X1WingArchiveMeta wm = (X1WingArchiveMeta) arc.wingsMeta.get(i);
            if (wm == null) continue;
            if (!wm.disponibleDansJeu) {
                bilan.contenuModAbsent.add("[WING] " + wm.displayName + " (" + wm.modOrigin + ")");
                continue;
            }
            int virtuel = getMapCount(pool, wm.wingId);
            int enSoute = (soute != null) ? soute.getNumFighters(wm.wingId) : 0;

            if (virtuel >= 1) {
                incrementerMap(pool, wm.wingId, -1);
                incrementerMap(restitue, wm.wingId, -1);
                outWingsInstallables.add(wm.wingId);
            } else if (enSoute - getMapCount(preleveSoute, wm.wingId) >= 1) {
                incrementerMap(preleveSoute, wm.wingId, 1);
                outWingsInstallables.add(wm.wingId);
            } else {
                X1GlobalInventoryScanner.ItemLocationEntry loc = trouverSourceExterneDisponible(
                        invSnap, wm.wingId, true, cible, dejaPrisParEntree
                );
                if (loc != null) {
                    String key = wm.wingId + "|" + loc.locationName;
                    if (X1GlobalInventoryScanner.SOURCE_STORAGE.equals(loc.sourceType)) {
                        incrementerMap(preleveStockage, key, 1);
                    } else {
                        incrementerMap(preleveDonneur, key, 1);
                    }
                    outWingsInstallables.add(wm.wingId);
                } else {
String remoteHint = trouverIndiceStockageDistant(invSnap, wm.wingId, true);
bilan.wingsManquants.add(wm.displayName + " [Bay #" + (i + 1) + "]" + remoteHint);
}
}
}
formaterCompteurs(restitue, "+", false, bilan.wingsRestitues);
formaterCompteurs(preleveSoute, "-", false, bilan.wingsPreleves);
formaterCompteursAvecLieu(preleveStockage, false, bilan.wingsStockages);
formaterCompteursAvecLieu(preleveDonneur, false, bilan.wingsDonneurs);
}
private static X1GlobalInventoryScanner.ItemLocationEntry trouverSourceExterneDisponible(
X1GlobalInventoryScanner.GlobalInventorySnapshot invSnap,
String itemId, boolean isWing, FleetMemberAPI cible, Map dejaPrisParEntree) {
if (invSnap == null || itemId == null) return null;
Map map = isWing ? invSnap.wingEntries : invSnap.weaponEntries;
List entries = (List) map.get(itemId);
if (entries == null || entries.isEmpty()) return null;
int nEntries = entries.size();
for (int pass = 0; pass != 2; pass++) {
for (int i = 0; i != nEntries; i++) {
X1GlobalInventoryScanner.ItemLocationEntry e = (X1GlobalInventoryScanner.ItemLocationEntry) entries.get(i);
if (e == null || e.count == 0) continue;
if (pass == 0) {
if (!X1GlobalInventoryScanner.SOURCE_STORAGE.equals(e.sourceType) || !e.isDockedOrNear) continue;
} else {
if (!X1GlobalInventoryScanner.SOURCE_SHIP.equals(e.sourceType)) continue;
if (e.donorShipRef != null && cible != null && e.donorShipRef.getId().equals(cible.getId())) continue;
}
int used = getMapCount(dejaPrisParEntree, String.valueOf(System.identityHashCode(e)));
if (e.count - used >= 1) {
incrementerMap(dejaPrisParEntree, String.valueOf(System.identityHashCode(e)), 1);
return e;
}
}
}
return null;
}
private static String trouverIndiceStockageDistant(X1GlobalInventoryScanner.GlobalInventorySnapshot invSnap,
String itemId, boolean isWing) {
if (invSnap == null || itemId == null) return "";
Map map = isWing ? invSnap.wingEntries : invSnap.weaponEntries;
List entries = (List) map.get(itemId);
if (entries == null || entries.isEmpty()) return "";
int nEntries = entries.size();
for (int i = 0; i != nEntries; i++) {
X1GlobalInventoryScanner.ItemLocationEntry e = (X1GlobalInventoryScanner.ItemLocationEntry) entries.get(i);
if (e != null && X1GlobalInventoryScanner.SOURCE_STORAGE.equals(e.sourceType) && !e.isDockedOrNear && e.count >= 1) {
return X1Localisation.tr(" (In storage: ", " (Reserve : ") + e.locationName + ")";
}
}
return "";
}
private static void analyserHullmodsInconnus(X1StructureArchive arc, X1BilanLogistique bilan) {
int nHm = arc.hullmodsMeta.size();
for (int i = 0; i != nHm; i++) {
X1HullmodArchiveMeta hm = (X1HullmodArchiveMeta) arc.hullmodsMeta.get(i);
if (hm == null || hm.isSMod) continue;
if (!hm.disponibleDansJeu) {
bilan.contenuModAbsent.add("[HULLMOD] " + hm.displayName + " (" + hm.modOrigin + ")");
continue;
}
HullModSpecAPI spec = Global.getSettings().getHullModSpec(hm.modId);
if (spec == null || spec.isAlwaysUnlocked() || spec.isHidden() || spec.isHiddenEverywhere()) {
continue;
}
if (Global.getSector() != null && Global.getSector().getPlayerFaction() != null) {
if (!Global.getSector().getPlayerFaction().getKnownHullMods().contains(hm.modId)) {
bilan.hullmodsInconnus.add(hm.displayName + " (" + hm.modOrigin + ")");
}
}
}
}
private static void analyserStoryPoints(ShipVariantAPI v, X1StructureArchive arc, X1BilanLogistique bilan) {
int nSm = arc.smods.size();
for (int i = 0; i != nSm; i++) {
String smId = (String) arc.smods.get(i);
if (X1ModChecker.existeDansJeu(smId, X1ModChecker.TYPE_HULLMOD) && !v.getSMods().contains(smId)) {
bilan.storyPointsRequis++;
}
}
}
private static void simulerImpactStats(FleetMemberAPI cible, X1StructureArchive arc,
boolean fWeapons, boolean fHullmods, boolean fSMods, boolean fFighters,
Map armesInstallables, List wingsInstallables, X1BilanLogistique bilan) {
try {
X1RefitStatsCalc.TacticalStats avant = X1RefitStatsCalc.calculerStatsVaisseau(cible);
bilan.dpsAvant = avant.totalDps;
bilan.weaponFluxAvant = avant.weaponFluxPerSec;
bilan.fluxDissAvant = avant.fluxDissipation;
bilan.fluxCapAvant = avant.fluxCapacity;
bilan.ventsAvant = avant.vents;
bilan.capsAvant = avant.caps;
bilan.armureAvant = avant.armor;
bilan.coqueAvant = avant.hull;
ShipVariantAPI simVar = (ShipVariantAPI) cible.getVariant().clone();
ShipHullSpecAPI hs = simVar.getHullSpec();
if (fWeapons) {
List curSlots = new ArrayList(simVar.getFittedWeaponSlots());
int nCur = curSlots.size();
for (int i = 0; i != nCur; i++) {
String sId = (String) curSlots.get(i);
if (!hs.getBuiltInWeapons().containsKey(sId)) {
simVar.clearSlot(sId);
}
}
Iterator it = armesInstallables.keySet().iterator();
while (it.hasNext()) {
String sId = (String) it.next();
String wId = (String) armesInstallables.get(sId);
if (wId != null && !wId.isEmpty()) {
simVar.addWeapon(sId, wId);
}
}
}
if (fFighters && hs.getFighterBays() >= 1) {
int builtInWings = hs.getBuiltInWings() != null ? hs.getBuiltInWings().size() : 0;
List wList = simVar.getFittedWings();
while (wList != null && wList.size() - builtInWings >= 1) {
wList.remove(wList.size() - 1);
}
if (wList != null) {
int nWings = wingsInstallables.size();
for (int i = 0; i != nWings; i++) {
wList.add(wingsInstallables.get(i));
}
}
}
if (fHullmods) {
List curMods = new ArrayList(simVar.getHullMods());
int nMods = curMods.size();
for (int i = 0; i != nMods; i++) {
String mId = (String) curMods.get(i);
if (hs.getBuiltInMods().contains(mId)) continue;
if (simVar.getSMods() != null && simVar.getSMods().contains(mId)) continue;
if (X1RefitModDetector.estHullmodAlteration(mId)) continue;
simVar.removeMod(mId);
}
int nArcMods = arc.hullmods.size();
for (int i = 0; i != nArcMods; i++) {
String mId = (String) arc.hullmods.get(i);
if (hs.getBuiltInMods().contains(mId)) continue;
if (arc.smods != null && arc.smods.contains(mId)) continue;
if (X1RefitModDetector.estHullmodAlteration(mId)) continue;
if (X1ModChecker.existeDansJeu(mId, X1ModChecker.TYPE_HULLMOD) && !simVar.hasHullMod(mId)) {
simVar.addMod(mId);
}
}
simVar.setNumFluxVents(arc.fluxVents);
simVar.setNumFluxCapacitors(arc.fluxCapacitors);
}
if (fSMods && !X1Plugin.HAS_PROG_SMODS && arc.smods != null) {
int nSm = arc.smods.size();
for (int i = 0; i != nSm; i++) {
String smId = (String) arc.smods.get(i);
if (X1ModChecker.existeDansJeu(smId, X1ModChecker.TYPE_HULLMOD) && !simVar.getSMods().contains(smId)) {
simVar.addPermaMod(smId, true);
}
}
}
FleetMemberAPI simMember = Global.getFactory().createFleetMember(FleetMemberType.SHIP, simVar);
if (cible.getCaptain() != null) {
simMember.setCaptain(cible.getCaptain());
}
simMember.updateStats();
X1RefitStatsCalc.TacticalStats apres = X1RefitStatsCalc.calculerStatsVaisseau(simMember);
bilan.dpsApres = apres.totalDps;
bilan.weaponFluxApres = apres.weaponFluxPerSec;
bilan.fluxDissApres = apres.fluxDissipation;
bilan.fluxCapApres = apres.fluxCapacity;
bilan.ventsApres = apres.vents;
bilan.capsApres = apres.caps;
bilan.armureApres = apres.armor;
bilan.coqueApres = apres.hull;
} catch (Throwable ignored) {}
}
private static void calculerBudgetOP(FleetMemberAPI cible, ShipVariantAPI v, X1StructureArchive arc,
boolean fWeapons, boolean fHullmods, boolean fFighters, X1BilanLogistique bilan) {
MutableCharacterStatsAPI charStats = (Global.getSector() != null && Global.getSector().getPlayerPerson() != null)
? Global.getSector().getPlayerPerson().getStats() : null;
bilan.opMaxVaisseau = v.getHullSpec().getOrdnancePoints(charStats);
int opEstime = fHullmods ? (arc.fluxCapacitors + arc.fluxVents) : (v.getNumFluxCapacitors() + v.getNumFluxVents());
if (fWeapons) {
int nArm = arc.armesMeta.size();
for (int i = 0; i != nArm; i++) {
X1ArmeArchiveMeta am = (X1ArmeArchiveMeta) arc.armesMeta.get(i);
if (am != null && am.disponibleDansJeu && v.getHullSpec().getWeaponSlotAPI(am.slotId) != null) {
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(am.weaponId);
if (ws != null) opEstime += (int) ws.getOrdnancePointCost(charStats);
}
}
} else {
for (String sId : v.getFittedWeaponSlots()) {
String wId = v.getWeaponId(sId);
if (wId != null && !wId.isEmpty()) {
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
if (ws != null) opEstime += (int) ws.getOrdnancePointCost(charStats);
}
}
}
if (fHullmods) {
int nHm = arc.hullmods.size();
for (int i = 0; i != nHm; i++) {
String hmId = (String) arc.hullmods.get(i);
if (v.getHullSpec().getBuiltInMods().contains(hmId)) continue;
if (v.getSMods() != null && v.getSMods().contains(hmId)) continue;
if (arc.smods != null && arc.smods.contains(hmId)) continue;
if (X1RefitModDetector.estHullmodAlteration(hmId)) continue;
HullModSpecAPI hs = Global.getSettings().getHullModSpec(hmId);
if (hs != null) opEstime += hs.getCostFor(v.getHullSize());
}
} else {
for (String hmId : v.getHullMods()) {
if (v.getHullSpec().getBuiltInMods().contains(hmId)) continue;
if (v.getSMods() != null && v.getSMods().contains(hmId)) continue;
if (X1RefitModDetector.estHullmodAlteration(hmId)) continue;
HullModSpecAPI hs = Global.getSettings().getHullModSpec(hmId);
if (hs != null) opEstime += hs.getCostFor(v.getHullSize());
}
}
if (fFighters) {
int limit = Math.min(arc.wings.size(), v.getHullSpec().getFighterBays());
for (int i = 0; i != limit; i++) {
String wId = (String) arc.wings.get(i);
FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(wId);
if (fs != null) opEstime += (int) fs.getOpCost(cible.getStats());
}
} else {
List curWings = v.getFittedWings();
if (curWings != null) {
int nCurW = curWings.size();
for (int i = 0; i != nCurW; i++) {
String wId = (String) curWings.get(i);
if (wId != null && !wId.isEmpty()) {
FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(wId);
if (fs != null) opEstime += (int) fs.getOpCost(cible.getStats());
}
}
}
}
bilan.opUtilisesEstimes = opEstime;
bilan.depassementOP = (opEstime - bilan.opMaxVaisseau >= 1);
}
private static void incrementerMap(Map m, String key, int delta) {
int next = getMapCount(m, key) + delta;
if (next == 0) m.remove(key);
else m.put(key, Integer.valueOf(next));
}
private static int getMapCount(Map m, String key) {
Object val = m.get(key);
return (val instanceof Integer) ? ((Integer) val).intValue() : 0;
}
private static void formaterCompteurs(Map counts, String prefix, boolean isWeapon, List out) {
Iterator it = counts.keySet().iterator();
while (it.hasNext()) {
String id = (String) it.next();
int qty = getMapCount(counts, id);
if (qty == 0) continue;
String name = id;
if (isWeapon) {
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(id);
if (ws != null) name = ws.getWeaponName();
} else {
FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(id);
if (fs != null) name = fs.getWingName();
}
out.add(prefix + qty + "x " + name);
}
}
private static void formaterCompteursAvecLieu(Map counts, boolean isWeapon, List out) {
Iterator it = counts.keySet().iterator();
while (it.hasNext()) {
String key = (String) it.next();
int qty = getMapCount(counts, key);
if (qty == 0) continue;
int sep = key.indexOf('|');
String id = (sep != -1) ? key.substring(0, sep) : key;
String lieu = (sep != -1) ? key.substring(sep + 1) : "";
String name = id;
if (isWeapon) {
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(id);
if (ws != null) name = ws.getWeaponName();
} else {
FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(id);
if (fs != null) name = fs.getWingName();
}
out.add("-" + qty + "x " + name + (!lieu.isEmpty() ? (" (" + lieu + ")") : ""));
}
}
}