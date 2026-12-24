package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.ModPlugin;
import com.fs.starfarer.api.ModSpecAPI;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.WeaponGroupSpec;
import java.util.*;

public class X1MecaniqueIO {

    private static FleetMemberAPI lastBackupMember = null;
    private static ShipVariantAPI lastBackupVariant = null;
    private static ModPlugin cachedAgcPlugin = null;
    private static boolean agcPluginChecked = false;

    public static boolean hasBackupFor(FleetMemberAPI member) {
        return member != null && lastBackupMember == member && lastBackupVariant != null;
    }

    public static void sauvegarderBackupTemporaire(FleetMemberAPI member) {
        if (member == null || member.getVariant() == null) return;
        try {
            lastBackupMember = member;
            lastBackupVariant = (ShipVariantAPI) member.getVariant().clone();
        } catch (Throwable t) {
            lastBackupMember = null;
            lastBackupVariant = null;
        }
    }

    public static boolean restaurerBackupTemporaire(FleetMemberAPI member) {
        if (!hasBackupFor(member)) return false;
        try {
            CargoAPI soute = (Global.getSector() != null && Global.getSector().getPlayerFleet() != null)
                    ? Global.getSector().getPlayerFleet().getCargo() : null;
            ShipVariantAPI actuel = member.getVariant();

            if (soute != null) {
                for (String sId : actuel.getFittedWeaponSlots()) {
                    String wId = actuel.getWeaponId(sId);
                    if (wId != null && !wId.isEmpty()) soute.addWeapons(wId, 1);
                }
                for (int i = 0; i < actuel.getFittedWings().size(); i++) {
                    String wingId = (String) actuel.getFittedWings().get(i);
                    if (wingId != null && !wingId.isEmpty()) soute.addFighters(wingId, 1);
                }
                for (String sId : lastBackupVariant.getFittedWeaponSlots()) {
                    String wId = lastBackupVariant.getWeaponId(sId);
                    if (wId != null && !wId.isEmpty()) {
                        if (soute.getNumWeapons(wId) > 0) soute.removeWeapons(wId, 1);
                        else lastBackupVariant.clearSlot(sId);
                    }
                }
                for (int i = 0; i < lastBackupVariant.getFittedWings().size(); i++) {
                    String wingId = (String) lastBackupVariant.getFittedWings().get(i);
                    if (wingId != null && !wingId.isEmpty()) {
                        if (soute.getNumFighters(wingId) > 0) soute.removeFighters(wingId, 1);
                        else lastBackupVariant.setWingId(i, null);
                    }
                }
            }

            member.setVariant(lastBackupVariant, false, true);
            member.updateStats();
            lastBackupMember = null;
            lastBackupVariant = null;
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String assainirNomFichier(String hullId, int slot) {
        if (hullId == null) return "exchangerefit_unknown_slot" + slot + ".txt";
        String clean = hullId.toLowerCase().trim().replaceAll("[^a-z0-9_-]", "_");
        return "exchangerefit_" + clean + "_slot" + slot + ".txt";
    }

    public static void exporterGabaritFile(FleetMemberAPI member, int slot, TextPanelAPI textPanel) {
        X1MecaniqueExport.executerExportationBrute(member, slot, textPanel);
    }

    public static List executerApplicationArchive(FleetMemberAPI cible, int slot,
                                                  boolean fWeapons, boolean fHullmods, boolean fSMods,
                                                  boolean fTags, boolean fFighters, boolean fGroups, boolean fOfficer) {
        return executerApplicationArchive(cible, slot, fWeapons, fHullmods, fSMods, fTags, fFighters, fGroups, fOfficer, true, true);
    }

    public static List executerApplicationArchive(FleetMemberAPI cible, int slot,
                                                  boolean fWeapons, boolean fHullmods, boolean fSMods,
                                                  boolean fTags, boolean fFighters, boolean fGroups, boolean fOfficer, boolean fImplants) {
        return executerApplicationArchive(cible, slot, fWeapons, fHullmods, fSMods, fTags, fFighters, fGroups, fOfficer, fImplants, true);
    }

    public static List executerApplicationArchive(FleetMemberAPI cible, int slot,
                                                  boolean fWeapons, boolean fHullmods, boolean fSMods,
                                                  boolean fTags, boolean fFighters, boolean fGroups, boolean fOfficer, boolean fImplants, boolean fAlterations) {
        if (cible == null) return new ArrayList();
        String fileName = assainirNomFichier(cible.getHullSpec().getHullId(), slot);
        return executerApplicationFichier(cible, fileName, fWeapons, fHullmods, fSMods, fTags, fFighters, fGroups, fOfficer, fImplants, fAlterations);
    }

    public static List executerApplicationFichier(FleetMemberAPI cible, String fileName,
                                                  boolean fWeapons, boolean fHullmods, boolean fSMods,
                                                  boolean fTags, boolean fFighters, boolean fGroups, boolean fOfficer) {
        return executerApplicationFichier(cible, fileName, fWeapons, fHullmods, fSMods, fTags, fFighters, fGroups, fOfficer, true, true);
    }

    public static List executerApplicationFichier(FleetMemberAPI cible, String fileName,
                                                  boolean fWeapons, boolean fHullmods, boolean fSMods,
                                                  boolean fTags, boolean fFighters, boolean fGroups, boolean fOfficer, boolean fImplants) {
        return executerApplicationFichier(cible, fileName, fWeapons, fHullmods, fSMods, fTags, fFighters, fGroups, fOfficer, fImplants, true);
    }

    public static List executerApplicationFichier(FleetMemberAPI cible, String fileName,
                                                  boolean fWeapons, boolean fHullmods, boolean fSMods,
                                                  boolean fTags, boolean fFighters, boolean fGroups, boolean fOfficer, boolean fImplants, boolean fAlterations) {
        List manquants = new ArrayList();
        if (cible == null || cible.getVariant() == null || fileName == null || fileName.isEmpty()) return manquants;
        if (!Global.getSettings().fileExistsInCommon(fileName)) return manquants;

        try {
            sauvegarderBackupTemporaire(cible);
            String contenu = Global.getSettings().readTextFileFromCommon(fileName);
            if (contenu == null || contenu.isEmpty()) return manquants;

            X1StructureArchive arc = X1ArchiveDecoder.chargerDonnéesDepuisArchive(fileName);
            ShipVariantAPI v = cible.getVariant();
            CargoAPI soute = (Global.getSector() != null && Global.getSector().getPlayerFleet() != null)
                    ? Global.getSector().getPlayerFleet().getCargo() : null;

            nettoyerEquipementExistant(cible, v, soute, fWeapons, fFighters, fHullmods, fTags, fGroups);

            String[] lignes = contenu.replace("\r", "").split("\n");
            String currentSlot = "";
            int wingIdx = 0;

            for (int i = 0; i < lignes.length; i++) {
                String l = lignes[i].trim();
                if (l.isEmpty() || l.startsWith("#")) continue;
                currentSlot = X1LigneParser.traiterLigneImport(
                        l, v, soute, currentSlot, wingIdx,
                        fWeapons, fHullmods, fSMods, fTags, fFighters, manquants
                );
                if ((l.startsWith("FIGHTER_WING:") || l.startsWith("WING:")) && fFighters) wingIdx++;
            }

            if (fAlterations) {
                if (arc.alterations != null && !arc.alterations.isEmpty()) {
                    for (int i = 0; i < arc.alterations.size(); i++) {
                        String altId = (String) arc.alterations.get(i);
                        if (altId == null || altId.isEmpty()) continue;
                        if (X1ModChecker.existeDansJeu(altId, X1ModChecker.TYPE_HULLMOD)) {
                            if (!v.hasHullMod(altId)) {
                                v.addPermaMod(altId, false);
                            }
                        } else {
                            manquants.add("Missing Alteration: " + altId);
                        }
                    }
                }
                if (arc.upgradeTags != null && !arc.upgradeTags.isEmpty()) {
                    for (int i = 0; i < arc.upgradeTags.size(); i++) {
                        String tag = (String) arc.upgradeTags.get(i);
                        if (tag != null && !tag.isEmpty() && !estCleOuTagAGC(tag)) {
                            v.addTag(tag);
                        }
                    }
                }
            }

            if (fGroups && !arc.weaponGroups.isEmpty()) {
                v.getWeaponGroups().clear();
                for (int i = 0; i < arc.weaponGroups.size(); i++) {
                    X1LigneParser.appliquerGroupeArmes((String) arc.weaponGroups.get(i), v);
                }
            }

            if ((fGroups || fTags || fSMods) && !arc.agcMemory.isEmpty()) {
                appliquerMemoireAGCetProgSMods(cible, arc.agcMemory, (fGroups || fTags), fSMods);
                if (fGroups || fTags) {
                    rafraichirCacheRAM_AGC();
                }
            } else if (fGroups || fTags) {
rafraichirCacheRAM_AGC();
}
cible.updateStats();
} catch (Throwable t) {}
return manquants;
}
public static void rafraichirCacheRAM_AGC() {
try {
if (!agcPluginChecked) {
agcPluginChecked = true;
List specs = Global.getSettings().getModManager().getEnabledModsCopy();
for (int i = 0; i < specs.size(); i++) {
ModSpecAPI ms = (ModSpecAPI) specs.get(i);
if (ms == null) continue;
String idLow = ms.getId() != null ? ms.getId().toLowerCase() : "";
String nameLow = ms.getName() != null ? ms.getName().toLowerCase() : "";
if (idLow.contains("gunnery") || idLow.equals("agc") || nameLow.contains("advanced gunnery control")) {
String pluginClass = ms.getModPluginClassName();
if (pluginClass != null && !pluginClass.trim().isEmpty()) {
Class cls = Global.getSettings().getScriptClassLoader().loadClass(pluginClass);
Object inst = cls.newInstance();
if (inst instanceof ModPlugin) {
cachedAgcPlugin = (ModPlugin) inst;
}
}
break;
}
}
}
if (cachedAgcPlugin != null) {
cachedAgcPlugin.onGameLoad(false);
}
} catch (Throwable ignored) {}
}
public static void copierReglesAGCEntreVaisseaux(FleetMemberAPI source, FleetMemberAPI cible) {
if (source == null || cible == null || source == cible || Global.getSector() == null) return;
try {
ShipVariantAPI srcVar = source.getVariant();
ShipVariantAPI dstVar = cible.getVariant();
if (srcVar != null && dstVar != null) {
if (dstVar.getTags() != null) {
List oldTags = new ArrayList(dstVar.getTags());
for (int i = 0; i < oldTags.size(); i++) {
String t = (String) oldTags.get(i);
if (t != null && estCleOuTagAGC(t)) dstVar.removeTag(t);
}
}
if (srcVar.getTags() != null) {
List srcTags = new ArrayList(srcVar.getTags());
for (int i = 0; i < srcTags.size(); i++) {
String t = (String) srcTags.get(i);
if (t != null && estCleOuTagAGC(t)) dstVar.addTag(t);
}
}
if (srcVar.getWeaponGroups() != null && dstVar.getWeaponGroups() != null) {
dstVar.getWeaponGroups().clear();
List srcGroups = srcVar.getWeaponGroups();
for (int g = 0; g < srcGroups.size(); g++) {
WeaponGroupSpec wg = (WeaponGroupSpec) srcGroups.get(g);
if (wg == null) continue;
WeaponGroupSpec copy = new WeaponGroupSpec(wg.getType());
copy.setAutofireOnByDefault(wg.isAutofireOnByDefault());
if (wg.getSlots() != null) {
for (int s = 0; s < wg.getSlots().size(); s++) {
String slotId = (String) wg.getSlots().get(s);
if (dstVar.hasHullMod("weapon_overhaul") || dstVar.getHullSpec().getWeaponSlotAPI(slotId) != null) {
copy.addSlot(slotId);
}
}
}
dstVar.addWeaponGroup(copy);
}
}
}
purgerDonneesAGC(cible);
String srcId = source.getId();
String dstId = cible.getId();
if (srcId == null || srcId.isEmpty() || dstId == null || dstId.isEmpty()) return;
MemoryAPI mem = Global.getSector().getMemoryWithoutUpdate();
if (mem != null) {
List keys = new ArrayList(mem.getKeys());
for (int i = 0; i < keys.size(); i++) {
String k = (String) keys.get(i);
if (k != null && k.contains(srcId) && estCleOuTagAGC(k)) {
Object val = mem.get(k);
if (val != null) {
mem.set(k.replace(srcId, dstId), clonerObjetAGC(val));
}
}
}
}
Map pData = Global.getSector().getPersistentData();
if (pData != null) {
Iterator it = pData.keySet().iterator();
while (it.hasNext()) {
Object topObj = it.next();
if (topObj == null) continue;
String topKey = topObj.toString();
if (!estCleOuTagAGC(topKey)) continue;
Object container = pData.get(topObj);
if (container instanceof Map) {
Map map = (Map) container;
List subKeys = new ArrayList(map.keySet());
for (int i = 0; i < subKeys.size(); i++) {
Object sk = subKeys.get(i);
if (sk == null) continue;
String skStr = sk.toString();
if (skStr.contains(srcId)) {
map.put(skStr.replace(srcId, dstId), clonerObjetAGC(map.get(sk)));
}
}
}
}
}
rafraichirCacheRAM_AGC();
} catch (Throwable ignored) {}
}
private static Object clonerObjetAGC(Object obj) {
if (obj instanceof Set) {
Set copy = new LinkedHashSet();
Iterator it = ((Set) obj).iterator();
while (it.hasNext()) copy.add(clonerObjetAGC(it.next()));
return copy;
}
if (obj instanceof List) {
List list = (List) obj;
List copy = new ArrayList(list.size());
for (int i = 0; i < list.size(); i++) copy.add(clonerObjetAGC(list.get(i)));
return copy;
}
if (obj instanceof Map) {
Map map = (Map) obj;
Map copy = new LinkedHashMap();
Iterator it = map.keySet().iterator();
while (it.hasNext()) {
Object k = it.next();
copy.put(k, clonerObjetAGC(map.get(k)));
}
return copy;
}
return obj;
}
private static boolean estCleOuTagAGC(String s) {
if (s == null) return false;
String low = s.toLowerCase();
return low.contains("agc") || low.contains("gunnery") || low.contains("weaponai")
|| low.startsWith("aitweaks_") || low.contains("ai_tweaks");
}
public static void purgerDonneesAGC(FleetMemberAPI cible) {
if (cible == null || Global.getSector() == null) return;
try {
String targetId = cible.getId();
if (targetId == null || targetId.isEmpty()) return;
MemoryAPI mem = Global.getSector().getMemoryWithoutUpdate();
if (mem != null) {
List keys = new ArrayList(mem.getKeys());
for (int i = 0; i < keys.size(); i++) {
String k = (String) keys.get(i);
if (k != null && k.contains(targetId) && estCleOuTagAGC(k)) {
mem.unset(k);
}
}
}
Map pData = Global.getSector().getPersistentData();
if (pData != null) {
Iterator it = pData.keySet().iterator();
while (it.hasNext()) {
Object topObj = it.next();
if (topObj == null) continue;
String topKey = topObj.toString();
if (!estCleOuTagAGC(topKey)) continue;
Object container = pData.get(topObj);
if (container instanceof Map) {
Map map = (Map) container;
List subKeys = new ArrayList(map.keySet());
for (int i = 0; i < subKeys.size(); i++) {
Object sk = subKeys.get(i);
if (sk != null && sk.toString().contains(targetId)) {
map.remove(sk);
}
}
}
}
}
} catch (Throwable ignored) {}
}
private static Object decoderCleTypée(String rawSubKey) {
if (rawSubKey == null) return "";
if (rawSubKey.startsWith("INT§§") || rawSubKey.startsWith("INT:")) {
int offset = rawSubKey.startsWith("INT§§") ? 5 : 4;
try {
return Integer.valueOf(Integer.parseInt(rawSubKey.substring(offset).trim()));
} catch (Throwable t) {
return rawSubKey.substring(offset);
}
}
if (rawSubKey.startsWith("STR§§")) {
return X1ArchiveMetaParser.unescape(rawSubKey.substring(5));
}
if (rawSubKey.startsWith("STR:")) {
return X1ArchiveMetaParser.unescape(rawSubKey.substring(4));
}
return X1ArchiveMetaParser.unescape(rawSubKey);
}
private static void appliquerMemoireAGCetProgSMods(FleetMemberAPI cible, List agcMemory, boolean applyAgc, boolean applyProgSMods) {
try {
if (cible == null || Global.getSector() == null) return;
String targetId = cible.getId();
String targetVarId = (cible.getVariant() != null) ? cible.getVariant().getHullVariantId() : "";
if (targetId == null || targetId.isEmpty()) return;
if (applyAgc) {
purgerDonneesAGC(cible);
}
MemoryAPI mem = Global.getSector().getMemoryWithoutUpdate();
Map pData = Global.getSector().getPersistentData();
for (int i = 0; i < agcMemory.size(); i++) {
String row = (String) agcMemory.get(i);
String[] parts = row.split("[|]", 3);
if (parts.length < 3) continue;
String rawEscapedKey = parts[0].trim();
String lowKey = rawEscapedKey.toLowerCase();
boolean isProg = lowKey.contains("progsmod");
if (isProg && !applyProgSMods) continue;
if (!isProg && !applyAgc) continue;
String type = parts[1].trim();
String rawVal = parts[2];
if (rawEscapedKey.startsWith("PDATALISTSET§§")) {
if (pData == null) continue;
String[] segs = rawEscapedKey.substring("PDATALISTSET§§".length()).split("§§", 3);
if (segs.length < 3) continue;
String topKey = X1ArchiveMetaParser.unescape(segs[0]);
String entryKey = X1ArchiveMetaParser.unescape(segs[1]).replace("{{SHIP_ID}}", targetId).replace("{{VARIANT_ID}}", targetVarId);
int listIdx = 0;
try { listIdx = Integer.parseInt(segs[2].trim()); } catch (Throwable ignored) {}
Object container = pData.get(topKey);
if (!(container instanceof Map)) {
container = new LinkedHashMap();
pData.put(topKey, container);
}
Map map = (Map) container;
Object listObj = map.get(entryKey);
List targetList;
if (listObj instanceof List) {
targetList = (List) listObj;
} else {
targetList = new ArrayList();
map.put(entryKey, targetList);
}
while (targetList.size() <= listIdx) {
if ("SET".equals(type)) targetList.add(new LinkedHashSet());
else targetList.add(new ArrayList());
}
targetList.set(listIdx, deserialiserValeur(type, rawVal));
} else if (rawEscapedKey.startsWith("PDATAMAP§§")) {
if (pData == null) continue;
String[] segs = rawEscapedKey.substring("PDATAMAP§§".length()).split("§§", 4);
if (segs.length < 4) continue;
String topKey = X1ArchiveMetaParser.unescape(segs[0]);
String entryKey = X1ArchiveMetaParser.unescape(segs[1]).replace("{{SHIP_ID}}", targetId).replace("{{VARIANT_ID}}", targetVarId);
Object subKeyObj = decoderCleTypée(segs[2] + "§§" + segs[3]);
Object container = pData.get(topKey);
if (!(container instanceof Map)) {
container = new LinkedHashMap();
pData.put(topKey, container);
}
Map map = (Map) container;
Object subObj = map.get(entryKey);
if (!(subObj instanceof Map)) {
subObj = new LinkedHashMap();
map.put(entryKey, subObj);
}
((Map) subObj).put(subKeyObj, deserialiserValeur(type, rawVal));
} else if (rawEscapedKey.startsWith("PDATA§§")) {
if (pData == null) continue;
String[] segs = rawEscapedKey.substring("PDATA§§".length()).split("§§", 2);
if (segs.length < 2) continue;
String topKey = X1ArchiveMetaParser.unescape(segs[0]);
String entryKey = X1ArchiveMetaParser.unescape(segs[1]).replace("{{SHIP_ID}}", targetId).replace("{{VARIANT_ID}}", targetVarId);
Object container = pData.get(topKey);
if (!(container instanceof Map)) {
container = new LinkedHashMap();
pData.put(topKey, container);
}
((Map) container).put(entryKey, deserialiserValeur(type, rawVal));
} else if (mem != null) {
String key = X1ArchiveMetaParser.unescape(rawEscapedKey).replace("{{SHIP_ID}}", targetId).replace("{{VARIANT_ID}}", targetVarId);
mem.set(key, deserialiserValeur(type, rawVal));
}
}
} catch (Throwable t) {}
}
private static Object deserialiserValeur(String type, String rawVal) {
if ("SET".equals(type)) {
Set set = new LinkedHashSet();
if (rawVal != null && !rawVal.isEmpty()) {
String[] items = rawVal.split(";");
for (int i = 0; i < items.length; i++) {
String item = X1ArchiveMetaParser.unescape(items[i]).trim();
if (!item.isEmpty()) set.add(item);
}
}
return set;
}
if ("LIST".equals(type)) {
List list = new ArrayList();
if (rawVal != null && !rawVal.isEmpty()) {
String[] items = rawVal.split(";");
for (int i = 0; i < items.length; i++) {
String item = X1ArchiveMetaParser.unescape(items[i]).trim();
if (!item.isEmpty()) list.add(item);
}
}
return list;
}
String unesc = X1ArchiveMetaParser.unescape(rawVal);
if ("BOOL".equals(type)) return Boolean.valueOf("true".equalsIgnoreCase(unesc));
if ("INT".equals(type)) {
try { return Integer.valueOf(Integer.parseInt(unesc)); } catch (Throwable t) { return Integer.valueOf(0); }
}
if ("FLOAT".equals(type)) {
try { return Float.valueOf(Float.parseFloat(unesc)); } catch (Throwable t) { return Float.valueOf(0f); }
}
return unesc;
}
private static void nettoyerEquipementExistant(FleetMemberAPI cible, ShipVariantAPI v, CargoAPI soute,
boolean fWeapons, boolean fFighters, boolean fHullmods,
boolean fTags, boolean fGroups) {
if (fWeapons) {
List oldSlots = new ArrayList(v.getFittedWeaponSlots());
for (int i = 0; i < oldSlots.size(); i++) {
String sId = (String) oldSlots.get(i);
String oldW = v.getWeaponId(sId);
if (oldW != null && !oldW.isEmpty()) {
if (soute != null) soute.addWeapons(oldW, 1);
v.clearSlot(sId);
}
}
}
if (fFighters && v.getHullSpec().getFighterBays() > 0) {
List oldWings = new ArrayList(v.getFittedWings());
for (int i = 0; i < oldWings.size(); i++) {
String oldWing = (String) oldWings.get(i);
if (oldWing != null && !oldWing.isEmpty() && soute != null) soute.addFighters(oldWing, 1);
}
for (int b = 0; b < v.getHullSpec().getFighterBays(); b++) v.setWingId(b, null);
}
if (fHullmods) {
List builtIn = v.getHullSpec().getBuiltInMods();
List curMods = new ArrayList(v.getHullMods());
for (int i = 0; i < curMods.size(); i++) {
String mId = (String) curMods.get(i);
if (mId.equals("progsmod_xptracker") || mId.startsWith("aitweaks_") || mId.startsWith("ai_tweaks_")) continue;
if (builtIn != null && builtIn.contains(mId)) continue;
if (v.getSMods() != null && v.getSMods().contains(mId)) continue;
if (X1RefitModDetector.estHullmodAlteration(mId)) continue;
v.removeMod(mId);
}
v.setNumFluxCapacitors(0);
v.setNumFluxVents(0);
}
if (fTags || fGroups) {
purgerDonneesAGC(cible);
}
if (fTags) {
List curMods = new ArrayList(v.getHullMods());
for (int i = 0; i < curMods.size(); i++) {
String mId = (String) curMods.get(i);
if (mId != null && (mId.startsWith("aitweaks_") || mId.startsWith("ai_tweaks_"))) v.removeMod(mId);
}
if (v.getTags() != null) {
List oldTags = new ArrayList(v.getTags());
for (int i = 0; i < oldTags.size(); i++) {
String t = (String) oldTags.get(i);
if (t != null && estCleOuTagAGC(t)) {
v.removeTag(t);
}
}
}
}
}
public static String lireNomOfficierDepuisFichier(String fileName) {
return X1ArchiveDecoder.chargerDonnéesDepuisArchive(fileName).officier;
}
public static String lireCycleDepuisFichier(String fileName) {
return X1ArchiveDecoder.chargerDonnéesDepuisArchive(fileName).cycle;
}
public static String lireArmeDepuisSlotFichier(String fileName, String slotId) {
Object w = X1ArchiveDecoder.chargerDonnéesDepuisArchive(fileName).armes.get(slotId);
return w != null ? (String) w : "";
}
public static List lireHullmodsDepuisFichier(String fileName, FleetMemberAPI secours) {
X1StructureArchive sa = X1ArchiveDecoder.chargerDonnéesDepuisArchive(fileName);
if (!sa.hullmods.isEmpty()) return sa.hullmods;
List list = new ArrayList();
if (secours != null && secours.getVariant() != null) {
for (String hm : secours.getVariant().getHullMods()) {
if (!secours.getVariant().getSMods().contains(hm)) list.add(hm);
}
}
return list;
}
public static List lireSModsDepuisFichier(String fileName, FleetMemberAPI secours) {
X1StructureArchive sa = X1ArchiveDecoder.chargerDonnéesDepuisArchive(fileName);
if (!sa.smods.isEmpty()) return sa.smods;
List list = new ArrayList();
if (secours != null && secours.getVariant() != null && secours.getVariant().getSMods() != null) {
list.addAll(secours.getVariant().getSMods());
}
return list;
}
public static List lireUpgradesDepuisFichier(String fileName) {
return X1ArchiveDecoder.chargerDonnéesDepuisArchive(fileName).upgradeTags;
}
}