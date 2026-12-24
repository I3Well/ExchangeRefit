package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class X1AlterationMeta {

    public String alterationId = "";
    public String displayName = "";
    public String modOrigin = "Vanilla / Inconnu";
    public int opCost = 0;
    public int level = 0;
    public String description = "";
    public boolean disponibleDansJeu = true;

    public static List extraireAlterationsVaisseau(FleetMemberAPI member) {
        List results = new ArrayList();
        if (member == null || member.getVariant() == null) return results;

        ShipVariantAPI v = member.getVariant();
        HullSize hSize = v.getHullSpec() != null ? v.getHullSpec().getHullSize() : HullSize.CRUISER;
        List builtIn = v.getHullSpec() != null ? v.getHullSpec().getBuiltInMods() : new ArrayList();
        Set sMods = v.getSMods() != null ? v.getSMods() : new HashSet();
        Set permaMods = v.getPermaMods() != null ? v.getPermaMods() : new HashSet();
        Set seenIds = new HashSet();

        for (String mId : v.getHullMods()) {
            if (mId == null || seenIds.contains(mId)) continue;
            if (mId.equals("progsmod_xptracker") || mId.startsWith("aitweaks_") || mId.startsWith("ai_tweaks_")) continue;
            HullModSpecAPI spec = Global.getSettings().getHullModSpec(mId);
            if (spec == null || spec.hasTag("dmod")) continue;
            if (builtIn != null && builtIn.contains(mId)) continue;
            if (sMods.contains(mId)) continue;

            boolean isPerma = permaMods.contains(mId);
            boolean isHidden = spec.isHidden() || spec.isHiddenEverywhere();
            boolean isSpecial = X1RefitModDetector.estHullmodAlteration(mId)
                    || spec.hasTag("alteration") || spec.hasTag("exotic") || spec.hasTag("upgrade")
                    || mId.startsWith("rat_") || mId.startsWith("exotica_") || mId.startsWith("shu_")
                    || mId.startsWith("indevo_") || mId.startsWith("sun_sl_") || mId.startsWith("sotf_");

            if (isPerma || isHidden || isSpecial) {
                seenIds.add(mId);
                X1AlterationMeta am = new X1AlterationMeta();
                am.alterationId = mId;
                am.displayName = spec.getDisplayName() != null ? spec.getDisplayName() : mId;
                am.modOrigin = X1ModChecker.getNomModOrigineParType(mId, X1ModChecker.TYPE_HULLMOD);
                am.opCost = spec.getCostFor(hSize);
                am.description = X1MecaniqueExport.nettoyerDescriptionHullmod(spec, hSize, "");
                am.disponibleDansJeu = true;
                results.add(am);
            }
        }

        if (v.getTags() != null) {
            for (String tag : v.getTags()) {
                if (tag == null || seenIds.contains("TAG:" + tag)) continue;
                String low = tag.toLowerCase();
                if (low.startsWith("hull_") || low.equals("archetype") || low.startsWith("agc_")
                        || low.contains("gunnery") || low.contains("weaponai") || low.contains("aitweaks")) continue;
                seenIds.add("TAG:" + tag);
                X1AlterationMeta am = new X1AlterationMeta();
                am.alterationId = "TAG:" + tag;
                am.displayName = formaterNomTag(tag);
                am.modOrigin = devinerModDepuisPrefixe(low);
                am.description = X1Localisation.tr("Special variant marker / structural alteration.", "Marqueur special / alteration structurelle de variante.");
                am.disponibleDansJeu = true;
                results.add(am);
            }
        }

        scannerPersistentDataPourMembre(member, results, seenIds);
        return results;
    }

    private static void scannerPersistentDataPourMembre(FleetMemberAPI member, List results, Set seenIds) {
        try {
            if (Global.getSector() == null || Global.getSector().getPersistentData() == null) return;
            String mId = member.getId();
            if (mId == null || mId.isEmpty()) return;
            Map pData = Global.getSector().getPersistentData();
            Iterator it = pData.keySet().iterator();
            while (it.hasNext()) {
                Object kObj = it.next();
                if (kObj == null) continue;
                String topKey = kObj.toString();
                String low = topKey.toLowerCase();
                if (low.contains("agc") || low.contains("gunnery") || low.contains("progsmod") || low.contains("exchangerefit")) continue;
                Object val = pData.get(kObj);
                if (val instanceof Map) {
                    Map map = (Map) val;
                    if (map.containsKey(mId) && !seenIds.contains("PDATA:" + topKey)) {
                        seenIds.add("PDATA:" + topKey);
                        X1AlterationMeta am = new X1AlterationMeta();
                        am.alterationId = "PDATA:" + topKey;
                        am.displayName = formaterNomTag(topKey);
                        am.modOrigin = devinerModDepuisPrefixe(low);
                        am.description = X1Localisation.tr("Persistent ship alteration data linked to hull ID.", "Donnees persistantes d'alteration liees a ce vaisseau.");
                        am.disponibleDansJeu = true;
                        results.add(am);
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    public static void copierAlterationsEnMemoire(FleetMemberAPI source, FleetMemberAPI cible) {
        if (source == null || cible == null || source.getVariant() == null || cible.getVariant() == null) return;
        ShipVariantAPI srcV = source.getVariant();
        ShipVariantAPI dstV = cible.getVariant();
        List srcBuiltIn = srcV.getHullSpec() != null ? srcV.getHullSpec().getBuiltInMods() : new ArrayList();
        List dstBuiltIn = dstV.getHullSpec() != null ? dstV.getHullSpec().getBuiltInMods() : new ArrayList();
        Set srcSMods = srcV.getSMods() != null ? srcV.getSMods() : new HashSet();

        for (String mId : srcV.getHullMods()) {
            if (mId == null) continue;
            if (mId.equals("progsmod_xptracker") || mId.startsWith("aitweaks_") || mId.startsWith("ai_tweaks_")) continue;
            HullModSpecAPI spec = Global.getSettings().getHullModSpec(mId);
            if (spec == null || spec.hasTag("dmod")) continue;
            if (srcBuiltIn != null && srcBuiltIn.contains(mId)) continue;
            if (srcSMods.contains(mId)) continue;

            boolean isPerma = srcV.getPermaMods() != null && srcV.getPermaMods().contains(mId);
            boolean isHidden = spec.isHidden() || spec.isHiddenEverywhere();
            boolean isSpecial = X1RefitModDetector.estHullmodAlteration(mId)
                    || spec.hasTag("alteration") || spec.hasTag("exotic") || spec.hasTag("upgrade")
                    || mId.startsWith("rat_") || mId.startsWith("exotica_") || mId.startsWith("shu_")
                    || mId.startsWith("indevo_") || mId.startsWith("sun_sl_") || mId.startsWith("sotf_");

            if (isPerma || isHidden || isSpecial) {
                if (dstBuiltIn != null && dstBuiltIn.contains(mId)) continue;
                if (isPerma) {
                    dstV.addPermaMod(mId, false);
                } else if (!dstV.hasHullMod(mId)) {
                    dstV.addMod(mId);
                }
            }
        }

        if (srcV.getTags() != null) {
            for (String tag : srcV.getTags()) {
                if (tag == null) continue;
                String low = tag.toLowerCase();
                if (low.startsWith("hull_") || low.equals("archetype") || low.startsWith("agc_")
                        || low.contains("gunnery") || low.contains("weaponai") || low.contains("aitweaks")) continue;
                dstV.addTag(tag);
            }
        }

        clonerDonneesPersistantesAlterations(source.getId(), cible.getId());
    }

    private static void clonerDonneesPersistantesAlterations(String srcId, String dstId) {
        if (srcId == null || dstId == null || srcId.equals(dstId) || Global.getSector() == null) return;
        try {
            Map pData = Global.getSector().getPersistentData();
            if (pData != null) {
                Iterator it = pData.keySet().iterator();
                while (it.hasNext()) {
                    Object kObj = it.next();
                    if (kObj == null) continue;
                    String low = kObj.toString().toLowerCase();
                    if (low.contains("agc") || low.contains("gunnery") || low.contains("progsmod") || low.contains("exchangerefit")) continue;
                    Object val = pData.get(kObj);
                    if (val instanceof Map) {
                        Map map = (Map) val;
                        if (map.containsKey(srcId)) {
                            Object entry = map.get(srcId);
                            if (entry instanceof Map) map.put(dstId, new LinkedHashMap((Map) entry));
                            else if (entry instanceof List) map.put(dstId, new ArrayList((List) entry));
                            else map.put(dstId, entry);
                        }
                    }
                }
            }
            MemoryAPI mem = Global.getSector().getMemoryWithoutUpdate();
            if (mem != null) {
                List keys = new ArrayList(mem.getKeys());
                for (int i = 0; i < keys.size(); i++) {
                    String k = (String) keys.get(i);
if (k == null || !k.contains(srcId)) continue;
String low = k.toLowerCase();
if (low.contains("agc") || low.contains("gunnery") || low.contains("progsmod") || low.contains("exchangerefit")) continue;
mem.set(k.replace(srcId, dstId), mem.get(k));
}
}
} catch (Throwable ignored) {}
}
private static String formaterNomTag(String raw) {
if (raw == null) return "";
String clean = raw.replace("$", "").replace("_", " ").trim();
if (clean.isEmpty()) return raw;
return Character.toUpperCase(clean.charAt(0)) + clean.substring(1);
}
private static String devinerModDepuisPrefixe(String low) {
if (low.contains("exotica")) return "Exotica Technologies";
if (low.startsWith("rat_") || low.contains("assortment")) return "Random Assortment of Things";
if (low.startsWith("indevo")) return "Industrial Evolution";
if (low.startsWith("shu_")) return "Special Hullmod Upgrades";
if (low.startsWith("sun_sl")) return "Starship Legends";
if (low.startsWith("sotf")) return "Secrets of the Frontier";
return "Modded Alteration";
}
}