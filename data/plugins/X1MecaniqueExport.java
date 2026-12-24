package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI.SkillLevelAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.HullModEffect;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.FighterWingSpecAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.loading.WeaponGroupSpec;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class X1MecaniqueExport {

    public static String echapperValeur(String text) {
        if (text == null) return "";
        return text.replace(":", "§§").replace("|", "/").replace("\n", " ").replace("\r", "");
    }

    public static String nettoyerDescriptionHullmod(HullModSpecAPI hmSpec, ShipAPI.HullSize size, String fallback) {
        if (hmSpec == null) return fallback != null ? fallback : "";
        String desc = hmSpec.getDescription(size);
        if (desc == null || desc.trim().isEmpty()) return fallback != null ? fallback : "";
        HullModEffect effect = null;
        try {
            effect = hmSpec.getEffect();
        } catch (Throwable t) {}
        for (int i = 0; i < 10; i++) {
            int idx = desc.indexOf("%s");
            if (idx < 0) break;
            String param = null;
            if (effect != null) {
                try {
                    param = effect.getDescriptionParam(i, size);
                } catch (Throwable t) {}
            }
            if (param == null) param = "?";
            desc = desc.substring(0, idx) + param + desc.substring(idx + 2);
        }
        return desc.replace("%%", "%").replace("\r", " ").replace("\n", " ").trim();
    }

    public static void executerExportationBrute(FleetMemberAPI member, int slot, TextPanelAPI textPanel) {
        executerExportationBruteAvecTag(member, slot, "", textPanel);
    }

    public static String executerExportationBruteAvecTag(FleetMemberAPI member, int slot, String buildTag, TextPanelAPI textPanel) {
        return executerExportationBruteAvecFiltres(member, slot, buildTag, null, textPanel);
    }

    public static String executerExportationBruteAvecFiltres(FleetMemberAPI member, int slot, String buildTag, X1RefitState state, TextPanelAPI textPanel) {
        if (member == null || member.getVariant() == null) return "ERR: member/variant null";
        try {
            boolean fWeapons = (state == null) || state.filterWeapons;
            boolean fHullmods = (state == null) || state.filterHullmods;
            boolean fSMods = (state == null) || state.filterSMods;
            boolean fFighters = (state == null) || state.filterFighters;
            boolean fGroups = (state == null) || state.filterGroups;
            boolean fImplants = (state == null) || state.filterImplants;
            boolean fAlterations = (state == null) || state.filterAlterations;

            String data = serialiserAvecFiltres(member, buildTag, fWeapons, fHullmods, fSMods, fFighters, fGroups, fImplants, fAlterations);
            String hullId = (member.getHullSpec() != null) ? member.getHullSpec().getHullId() : member.getVariant().getHullSpec().getHullId();
            String fileName = X1MecaniqueIO.assainirNomFichier(hullId, slot);
            Global.getSettings().writeTextFileToCommon(fileName, data);
            if (textPanel != null) {
                textPanel.addParagraph("[OK] Blueprint saved to universal slot " + slot + "!", Color.CYAN);
            }
            return "OK:" + fileName;
        } catch (Throwable t) {
            Global.getLogger(X1MecaniqueExport.class).error("X1MecaniqueExport failed", t);
            if (textPanel != null) {
                textPanel.addParagraph("[ERROR] Export failed: " + t.getMessage(), Color.RED);
            }
            return "ERR:" + t.getClass().getSimpleName() + " - " + t.getMessage();
        }
    }

    public static String serialiserCompletPourFlotte(FleetMemberAPI member, String buildTag) {
        return serialiserAvecFiltres(member, buildTag, true, true, true, true, true, true, true);
    }

    public static String serialiserAvecFiltres(FleetMemberAPI member, String buildTag,
                                               boolean fWeapons, boolean fHullmods, boolean fSMods,
                                               boolean fFighters, boolean fGroups, boolean fImplants, boolean fAlterations) {
        if (member == null || member.getVariant() == null) return "";
        ShipVariantAPI v = member.getVariant();
        ShipHullSpecAPI hull = v.getHullSpec();
        StringBuilder sb = new StringBuilder();
        List modsList = new ArrayList();

        sb.append("SHIP_NAME:").append(echapperValeur(member.getShipName())).append("\n");
        if (member.getRepairTracker() != null) {
            sb.append("CURRENT_CR_PCT:").append(Math.round(member.getRepairTracker().getCR() * 100f)).append("\n");
        }
        ecrireEnTeteEtOfficier(member, buildTag, fImplants, sb, modsList);
        ecrireCoqueEtFlux(member, v, hull, fHullmods, sb, modsList);
        ecrireHullmodsEtArmes(v, hull, fWeapons, fHullmods, fSMods, fGroups, fAlterations, sb, modsList);
        ecrireChasseursGroupesEtTags(member, v, fFighters, fGroups, fSMods, fAlterations, sb, modsList);
        ecrireListeModsRequis(sb, modsList);
        return sb.toString();
    }

    private static void ajouterModUnique(List modsList, String modName) {
        if (modName == null || modName.trim().isEmpty()) return;
        String clean = modName.trim();
        if (!modsList.contains(clean)) modsList.add(clean);
    }

    private static void ecrireListeModsRequis(StringBuilder sb, List modsList) {
        if (modsList.isEmpty()) return;
        StringBuilder joined = new StringBuilder();
        for (int i = 0; i < modsList.size(); i++) {
            if (i > 0) joined.append(", ");
            joined.append(echapperValeur((String) modsList.get(i)));
        }
        sb.append("MODS_REQUIRED:").append(joined.toString()).append("\n");
    }

    private static void ecrireEnTeteEtOfficier(FleetMemberAPI member, String buildTag, boolean fImplants, StringBuilder sb, List modsList) {
        String commanderName = "Commander";
        if (Global.getSector() != null && Global.getSector().getPlayerPerson() != null) {
            commanderName = Global.getSector().getPlayerPerson().getNameString();
        }
        float cyc = Global.getSector() != null && Global.getSector().getClock() != null ? Global.getSector().getClock().getCycle() : 206f;
        String dateInGame = "Cycle " + (int) cyc;
        if (Global.getSector() != null && Global.getSector().getClock() != null) {
            dateInGame = "Cycle " + (int) cyc + " - " + Global.getSector().getClock().getMonthString() + " " + Global.getSector().getClock().getDay();
        }

        sb.append("METADATA_COMMANDER:").append(echapperValeur(commanderName)).append("\n");
        sb.append("METADATA_CYCLE:").append((int) cyc).append("\n");
        sb.append("METADATA_REALTIME:").append(echapperValeur(dateInGame)).append("\n");
        if (buildTag != null && !buildTag.trim().isEmpty()) {
            sb.append("METADATA_TAG:").append(echapperValeur(buildTag.trim())).append("\n");
        }

        if (Global.getSector() != null && Global.getSector().getPlayerPerson() != null && Global.getSector().getPlayerPerson().getStats() != null) {
            PersonAPI player = Global.getSector().getPlayerPerson();
            sb.append("COMMANDER_LEVEL:").append(player.getStats().getLevel()).append("\n");
            List cmdSkills = player.getStats().getSkillsCopy();
            if (cmdSkills != null) {
                for (int i = 0; i < cmdSkills.size(); i++) {
                    SkillLevelAPI sk = (SkillLevelAPI) cmdSkills.get(i);
                    if (sk == null || sk.getSkill() == null || (int) sk.getLevel() <= 0) continue;
                    if (sk.getSkill().isAptitudeEffect()) continue;
                    String skId = sk.getSkill().getId();
                    if (!fImplants && X1RefitSkillHelper.estSkillImplantOuAugment(skId)) continue;
                    int lvl = (int) sk.getLevel();
                    String skName = sk.getSkill().getName() != null ? sk.getSkill().getName() : skId;
                    String skMod = X1ModChecker.getNomModOrigineParType(skId, X1ModChecker.TYPE_SKILL);
                    ajouterModUnique(modsList, skMod);
                    sb.append("COMMANDER_SKILL_META:").append(skId).append("|").append(echapperValeur(skName)).append("|")
                      .append(echapperValeur(skMod)).append("|").append(lvl).append("|")
                      .append(sk.getSkill().isCombatOfficerSkill() ? "true" : "false").append("\n");
                }
            }
        }

        PersonAPI officer = member.getCaptain();
        if (officer != null && !officer.isDefault()) {
            if (officer.isPlayer()) {
                sb.append("OFFICER_IS_PLAYER:true\n");
                sb.append("OFFICER_NAME:").append(echapperValeur(officer.getNameString())).append("\n");
                sb.append("OFFICER_LEVEL:").append(officer.getStats().getLevel()).append("\n");
            } else {
                sb.append("OFFICER_ID:").append(officer.getId()).append("\n");
                sb.append("OFFICER_NAME:").append(echapperValeur(officer.getNameString())).append("\n");
sb.append("OFFICER_IS_AI:").append(officer.isAICore() ? "true" : "false").append("\n");
sb.append("OFFICER_LEVEL:").append(officer.getStats().getLevel()).append("\n");
if (officer.getPersonalityAPI() != null) {
sb.append("OFFICER_PERSONALITY:").append(officer.getPersonalityAPI().getId()).append("\n");
}
List skillsCopy = officer.getStats().getSkillsCopy();
if (skillsCopy != null) {
for (int i = 0; i < skillsCopy.size(); i++) {
SkillLevelAPI sk = (SkillLevelAPI) skillsCopy.get(i);
if (sk == null || sk.getSkill() == null || (int) sk.getLevel() <= 0) continue;
String skId = sk.getSkill().getId();
if (!fImplants && X1RefitSkillHelper.estSkillImplantOuAugment(skId)) continue;
int lvl = (int) sk.getLevel();
String skName = sk.getSkill().getName() != null ? sk.getSkill().getName() : skId;
String skMod = X1ModChecker.getNomModOrigineParType(skId, X1ModChecker.TYPE_SKILL);
ajouterModUnique(modsList, skMod);
sb.append("OFFICER_SKILL:").append(skId).append("-").append(lvl).append("\n");
sb.append("OFFICER_SKILL_META:").append(skId).append("|").append(echapperValeur(skName)).append("|")
.append(echapperValeur(skMod)).append("|").append(lvl).append("|")
.append(sk.getSkill().isCombatOfficerSkill() ? "true" : "false").append("\n");
}
}
}
}
}
private static void ecrireCoqueEtFlux(FleetMemberAPI member, ShipVariantAPI v, ShipHullSpecAPI hull, boolean fHullmods, StringBuilder sb, List modsList) {
ShipHullSpecAPI baseHull = (member != null && member.getHullSpec() != null) ? member.getHullSpec() : hull;
String hullId = baseHull.getHullId();
String hullName = baseHull.getHullName() != null ? baseHull.getHullName() : hullId;
String hullModOrigin = X1ModChecker.getNomModOrigineParType(hullId, X1ModChecker.TYPE_HULL);
ajouterModUnique(modsList, hullModOrigin);
String hullSize = baseHull.getHullSize() != null ? baseHull.getHullSize().name() : "CRUISER";
sb.append("HULL_ID:").append(hullId).append("\n");
sb.append("HULL_META:").append(hullId).append("|").append(echapperValeur(hullName)).append("|")
.append(echapperValeur(hullModOrigin)).append("|").append(hullSize).append("|")
.append((int) baseHull.getArmorRating()).append("|").append(baseHull.getOrdnancePoints(null)).append("|")
.append((int) baseHull.getFluxDissipation()).append("|").append((int) baseHull.getFluxCapacity()).append("\n");
sb.append("FLUX_CAPACITORS:").append(fHullmods ? v.getNumFluxCapacitors() : 0).append("\n");
sb.append("FLUX_VENTS:").append(fHullmods ? v.getNumFluxVents() : 0).append("\n");
}
private static void ecrireHullmodsEtArmes(ShipVariantAPI v, ShipHullSpecAPI hull,
boolean fWeapons, boolean fHullmods, boolean fSMods,
boolean fGroups, boolean fAlterations,
StringBuilder sb, List modsList) {
List builtInMods = hull.getBuiltInMods();
Set permaSet = v.getPermaMods();
for (String mId : v.getHullMods()) {
if (mId == null || mId.equals("progsmod_xptracker")) continue;
if (mId.startsWith("aitweaks_") || mId.startsWith("ai_tweaks_")) {
if (fGroups) sb.append("AITWEAKS_MOD:").append(mId).append("\n");
continue;
}
boolean isBuiltIn = builtInMods != null && builtInMods.contains(mId);
boolean isAlt = !isBuiltIn && X1RefitModDetector.estHullmodAlteration(mId);
boolean isSMod = v.getSMods() != null && v.getSMods().contains(mId) && !isBuiltIn && !isAlt;
boolean isPerma = permaSet != null && permaSet.contains(mId) && !isBuiltIn && !isSMod && !isAlt;
if (isAlt && !fAlterations) continue;
if (isSMod && !fSMods) continue;
if (!isAlt && !isSMod && !isBuiltIn && !fHullmods) continue;
if (isAlt) {
sb.append("ALTERATION_ID:").append(mId).append("\n");
} else if (isPerma) {
sb.append("PERMA_MOD:").append(mId).append("\n");
} else {
sb.append(isSMod ? "S_HULLMOD:" : "HULLMOD:").append(mId).append("\n");
}
HullModSpecAPI hmSpec = Global.getSettings().getHullModSpec(mId);
if (hmSpec != null) {
String hmName = hmSpec.getDisplayName() != null ? hmSpec.getDisplayName() : mId;
String hmOrigin = X1ModChecker.getNomModOrigineParType(mId, X1ModChecker.TYPE_HULLMOD);
ajouterModUnique(modsList, hmOrigin);
if (isAlt) {
String desc = nettoyerDescriptionHullmod(hmSpec, v.getHullSize(), "");
sb.append("ALTERATION_META:").append(mId).append("|").append(echapperValeur(hmName)).append("|")
.append(echapperValeur(hmOrigin)).append("|").append(hmSpec.getCostFor(v.getHullSize())).append("|")
.append(echapperValeur(desc)).append("\n");
} else if (isPerma) {
String desc = nettoyerDescriptionHullmod(hmSpec, v.getHullSize(), "");
sb.append("PERMA_MOD_META:").append(mId).append("|").append(echapperValeur(hmName)).append("|")
.append(echapperValeur(hmOrigin)).append("|").append(hmSpec.getCostFor(v.getHullSize())).append("|")
.append(echapperValeur(desc)).append("\n");
} else {
sb.append("HULLMOD_META:").append(mId).append("|").append(echapperValeur(hmName)).append("|")
.append(echapperValeur(hmOrigin)).append("|").append(hmSpec.getCostFor(v.getHullSize())).append("|")
.append(isSMod ? "true" : "false").append("\n");
}
}
}
if (fWeapons) {
for (String sId : v.getFittedWeaponSlots()) {
String wId = v.getWeaponId(sId);
if (wId != null && !wId.isEmpty()) {
sb.append("ARME_SLOT:").append(sId).append("\n").append("ARME_ID:").append(wId).append("\n");
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
if (ws != null) {
String wName = ws.getWeaponName() != null ? ws.getWeaponName() : wId;
String wMod = X1ModChecker.getNomModOrigineParType(wId, X1ModChecker.TYPE_WEAPON);
ajouterModUnique(modsList, wMod);
String wSize = ws.getSize() != null ? ws.getSize().name() : "SMALL";
String wMount = ws.getMountType() != null ? ws.getMountType().name() : "UNIVERSAL";
String wDmg = ws.getDamageType() != null ? ws.getDamageType().name() : "OTHER";
int wDps = ws.getDerivedStats() != null ? (int) ws.getDerivedStats().getDps() : 0;
int wFlux = ws.getDerivedStats() != null ? (int) ws.getDerivedStats().getFluxPerSecond() : 0;
sb.append("ARME_META:").append(sId).append("|").append(wId).append("|").append(echapperValeur(wName)).append("|")
.append(echapperValeur(wMod)).append("|").append(wSize).append("|").append(wMount).append("|")
.append(wDmg).append("|").append((int) ws.getOrdnancePointCost(null)).append("|")
.append((int) ws.getMaxRange()).append("|").append(wDps).append("|").append(wFlux).append("\n");
}
}
}
}
}
private static void ecrireChasseursGroupesEtTags(FleetMemberAPI member, ShipVariantAPI v,
boolean fFighters, boolean fGroups, boolean fSMods, boolean fAlterations,
StringBuilder sb, List modsList) {
if (fFighters) {
List wings = v.getFittedWings();
if (wings != null) {
for (int i = 0; i < wings.size(); i++) {
String wingId = (String) wings.get(i);
if (wingId != null && !wingId.isEmpty()) {
sb.append("FIGHTER_WING:").append(wingId).append("\n");
FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(wingId);
if (fs != null) {
String fName = fs.getWingName() != null ? fs.getWingName() : wingId;
String fMod = X1ModChecker.getNomModOrigineParType(wingId, X1ModChecker.TYPE_FIGHTER);
ajouterModUnique(modsList, fMod);
String fRole = fs.getRole() != null ? fs.getRole().name() : "FIGHTER";
sb.append("WING_META:").append(i).append("|").append(wingId).append("|").append(echapperValeur(fName)).append("|")
.append(echapperValeur(fMod)).append("|").append(fRole).append("|").append(fs.getNumFighters()).append("|")
.append((int) fs.getOpCost(null)).append("|").append((int) fs.getRefitTime()).append("\n");
}
}
}
}
}
if (fGroups) {
List groups = v.getWeaponGroups();
if (groups != null) {
for (int i = 0; i < groups.size(); i++) {
WeaponGroupSpec wg = (WeaponGroupSpec) groups.get(i);
if (wg == null || wg.getSlots() == null || wg.getSlots().isEmpty()) continue;
StringBuilder slotsStr = new StringBuilder();
for (int j = 0; j < wg.getSlots().size(); j++) {
if (j > 0) slotsStr.append(",");
slotsStr.append((String) wg.getSlots().get(j));
}
String modeStr = wg.getType() != null ? wg.getType().name() : "LINKED";
sb.append("WEAPON_GROUP:").append(i).append("|").append(modeStr).append("|")
.append(wg.isAutofireOnByDefault() ? "true" : "false").append("|").append(slotsStr.toString()).append("\n");
}
}
}
if (v.getTags() != null) {
List tags = new ArrayList(v.getTags());
for (int i = 0; i < tags.size(); i++) {
String tag = (String) tags.get(i);
if (tag == null) continue;
String low = tag.toLowerCase();
if (low.startsWith("agc_") || low.contains("gunnery") || low.contains("weaponai")
|| low.startsWith("aitweaks_") || low.contains("ai_tweaks")) {
if (fGroups) sb.append("AGC_TAG:").append(tag).append("\n");
} else if (!tag.startsWith("hull_") && !tag.equals("archetype")) {
if (fAlterations) sb.append("UPGRADE_TAG:").append(tag).append("\n");
}
}
}
if (fGroups) {
ecrireMemoireAGC(member, sb, fGroups, fSMods);
ecrirePersistentDataAGCetProgSMods(member, sb, fGroups, fSMods);
} else if (fSMods) {
ecrireMemoireAGC(member, sb, false, true);
ecrirePersistentDataAGCetProgSMods(member, sb, false, true);
}
}
private static void ecrireMemoireAGC(FleetMemberAPI member, StringBuilder sb, boolean includeAgc, boolean includeProgSMods) {
try {
if (member == null || Global.getSector() == null || Global.getSector().getMemoryWithoutUpdate() == null) return;
String mId = member.getId();
if (mId == null || mId.isEmpty()) return;
MemoryAPI mem = Global.getSector().getMemoryWithoutUpdate();
Iterator it = mem.getKeys().iterator();
while (it.hasNext()) {
String key = (String) it.next();
if (key == null || !key.contains(mId)) continue;
String low = key.toLowerCase();
boolean isProg = low.contains("progsmod");
boolean isAgc = low.contains("agc") || low.contains("gunnery");
if ((isProg && includeProgSMods) || (isAgc && includeAgc)) {
Object val = mem.get(key);
if (val != null) {
String pattern = key.replace(mId, "{{SHIP_ID}}");
if (val instanceof Set) {
sb.append("AGC_MEM:").append(echapperValeur(pattern)).append("|SET|").append(joindreCollection((Set) val)).append("\n");
} else if (val instanceof List) {
sb.append("AGC_MEM:").append(echapperValeur(pattern)).append("|LIST|").append(joindreCollection((List) val)).append("\n");
} else {
String type = (val instanceof Boolean) ? "BOOL" : ((val instanceof Float || val instanceof Double) ? "FLOAT" : ((val instanceof Integer || val instanceof Long) ? "INT" : "STR"));
sb.append("AGC_MEM:").append(echapperValeur(pattern)).append("|").append(type).append("|").append(echapperValeur(String.valueOf(val))).append("\n");
}
}
}
}
} catch (Throwable t) {}
}
private static String joindreCollection(Collection col) {
if (col == null || col.isEmpty()) return "";
StringBuilder joined = new StringBuilder();
Iterator it = col.iterator();
boolean first = true;
while (it.hasNext()) {
Object item = it.next();
if (item == null) continue;
if (!first) joined.append(";");
joined.append(echapperValeur(String.valueOf(item)));
first = false;
}
return joined.toString();
}
private static String encoderCleTypée(Object keyObj) {
if (keyObj instanceof Integer || keyObj instanceof Long) {
return "INT§§" + String.valueOf(keyObj);
}
return "STR§§" + echapperValeur(String.valueOf(keyObj));
}
private static void ecrirePersistentDataAGCetProgSMods(FleetMemberAPI member, StringBuilder sb, boolean includeAgc, boolean includeProgSMods) {
try {
if (member == null || Global.getSector() == null || Global.getSector().getPersistentData() == null) return;
String mId = member.getId();
String vId = (member.getVariant() != null) ? member.getVariant().getHullVariantId() : "";
Map pData = Global.getSector().getPersistentData();
Iterator it = pData.keySet().iterator();
while (it.hasNext()) {
Object kObj = it.next();
if (kObj == null) continue;
String topKey = kObj.toString();
String lowTop = topKey.toLowerCase();
boolean isProg = lowTop.contains("progsmod");
boolean isAgc = lowTop.contains("agc") || lowTop.contains("gunnery");
if (!((isProg && includeProgSMods) || (isAgc && includeAgc))) continue;
Object container = pData.get(kObj);
if (container instanceof Map) {
Map map = (Map) container;
Iterator mIt = map.keySet().iterator();
while (mIt.hasNext()) {
Object mkObj = mIt.next();
if (mkObj == null) continue;
String mkStr = mkObj.toString();
if (mId != null && !mId.isEmpty() && mkStr.contains(mId)) {
String idToken = mkStr.replace(mId, "{{SHIP_ID}}");
serialiserEntreePersistent(sb, topKey, idToken, map.get(mkObj));
} else if (vId != null && !vId.isEmpty() && mkStr.contains(vId)) {
String idToken = mkStr.replace(vId, "{{VARIANT_ID}}");
serialiserEntreePersistent(sb, topKey, idToken, map.get(mkObj));
}
}
}
}
} catch (Throwable t) {}
}
private static void serialiserEntreePersistent(StringBuilder sb, String topKey, String idToken, Object val) {
if (val == null) return;
if (val instanceof Set) {
sb.append("AGC_MEM:PDATA§§").append(echapperValeur(topKey)).append("§§").append(echapperValeur(idToken))
.append("|SET|").append(joindreCollection((Set) val)).append("\n");
} else if (val instanceof List) {
List list = (List) val;
boolean containsSubCollections = false;
for (int i = 0; i < list.size(); i++) {
if (list.get(i) instanceof Set || list.get(i) instanceof List) {
containsSubCollections = true;
break;
}
}
if (containsSubCollections) {
for (int i = 0; i < list.size(); i++) {
Object sub = list.get(i);
if (sub instanceof Set) {
sb.append("AGC_MEM:PDATALISTSET§§").append(echapperValeur(topKey)).append("§§").append(echapperValeur(idToken))
.append("§§").append(i).append("|SET|").append(joindreCollection((Set) sub)).append("\n");
} else if (sub instanceof List) {
sb.append("AGC_MEM:PDATALISTSET§§").append(echapperValeur(topKey)).append("§§").append(echapperValeur(idToken))
.append("§§").append(i).append("|LIST|").append(joindreCollection((List) sub)).append("\n");
}
}
} else {
sb.append("AGC_MEM:PDATA§§").append(echapperValeur(topKey)).append("§§").append(echapperValeur(idToken))
.append("|LIST|").append(joindreCollection(list)).append("\n");
}
} else if (val instanceof Map) {
Map subMap = (Map) val;
Iterator sIt = subMap.keySet().iterator();
while (sIt.hasNext()) {
Object sk = sIt.next();
if (sk == null) continue;
Object sv = subMap.get(sk);
String encodedSubKey = encoderCleTypée(sk);
if (sv instanceof Set) {
sb.append("AGC_MEM:PDATAMAP§§").append(echapperValeur(topKey)).append("§§").append(echapperValeur(idToken))
.append("§§").append(encodedSubKey)
.append("|SET|").append(joindreCollection((Set) sv)).append("\n");
} else if (sv instanceof List) {
sb.append("AGC_MEM:PDATAMAP§§").append(echapperValeur(topKey)).append("§§").append(echapperValeur(idToken))
.append("§§").append(encodedSubKey)
.append("|LIST|").append(joindreCollection((List) sv)).append("\n");
} else if (sv != null) {
String type = (sv instanceof Boolean) ? "BOOL" : ((sv instanceof Float || sv instanceof Double) ? "FLOAT" : ((sv instanceof Integer || sv instanceof Long) ? "INT" : "STR"));
sb.append("AGC_MEM:PDATAMAP§§").append(echapperValeur(topKey)).append("§§").append(echapperValeur(idToken))
.append("§§").append(encodedSubKey)
.append("|").append(type).append("|").append(echapperValeur(String.valueOf(sv))).append("\n");
}
}
} else {
String type = (val instanceof Boolean) ? "BOOL" : ((val instanceof Float || val instanceof Double) ? "FLOAT" : ((val instanceof Integer || val instanceof Long) ? "INT" : "STR"));
sb.append("AGC_MEM:PDATA§§").append(echapperValeur(topKey)).append("§§").append(echapperValeur(idToken))
.append("|").append(type).append("|").append(echapperValeur(String.valueOf(val))).append("\n");
}
}
}