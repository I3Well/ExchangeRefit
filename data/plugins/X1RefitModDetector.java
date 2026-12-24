package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class X1RefitModDetector {

    public static boolean estHullmodAlteration(String modId) {
        if (modId == null || modId.trim().isEmpty()) return false;
        String low = modId.toLowerCase().trim();
        if (low.startsWith("exotica_") || low.startsWith("et_") || low.contains("alteration")) {
            return true;
        }
        try {
            HullModSpecAPI spec = Global.getSettings().getHullModSpec(modId);
            if (spec != null) {
                if (spec.hasTag("exotica") || spec.hasTag("alteration") || spec.hasTag("exotica_alteration")) {
                    return true;
                }
                String origin = X1ModChecker.getNomModOrigineParType(modId, X1ModChecker.TYPE_HULLMOD);
                if (origin != null && origin.toLowerCase().contains("exotica")) {
                    return true;
                }
            }
        } catch (Throwable t) {}
        return false;
    }

    public static List listerAlterationsVaisseau(FleetMemberAPI member) {
        List list = new ArrayList();
        if (member == null || member.getVariant() == null) return list;
        ShipVariantAPI v = member.getVariant();
        if (v.getHullMods() != null) {
            for (String m : v.getHullMods()) {
                if (m != null && estHullmodAlteration(m) && !list.contains(m)) list.add(m);
            }
        }
        if (v.getPermaMods() != null) {
            for (String m : v.getPermaMods()) {
                if (m != null && estHullmodAlteration(m) && !list.contains(m)) list.add(m);
            }
        }
        return list;
    }

    public static boolean aAlterations(FleetMemberAPI member) {
        return !listerAlterationsVaisseau(member).isEmpty();
    }

    public static boolean aArchiveAlterations(X1StructureArchive arc) {
        if (arc == null) return false;
        if (arc.alterations != null && !arc.alterations.isEmpty()) return true;
        if (arc.alterationsMeta != null && !arc.alterationsMeta.isEmpty()) return true;
        if (arc.permaMods != null) {
            for (int i = 0; i < arc.permaMods.size(); i++) {
                if (estHullmodAlteration((String) arc.permaMods.get(i))) return true;
            }
        }
        if (arc.hullmods != null) {
            for (int i = 0; i < arc.hullmods.size(); i++) {
                if (estHullmodAlteration((String) arc.hullmods.get(i))) return true;
            }
        }
        return false;
    }

    private static boolean contientDonneeAGCNonVide(Object entry) {
        if (entry == null) return false;
        if (entry instanceof Collection) {
            return !((Collection) entry).isEmpty();
        }
        if (entry instanceof Map) {
            Map sub = (Map) entry;
            if (sub.isEmpty()) return false;
            Iterator it = sub.keySet().iterator();
            while (it.hasNext()) {
                Object k = it.next();
                if (!(k instanceof Integer)) continue;
                Object val = sub.get(k);
                if (val instanceof Collection && !((Collection) val).isEmpty()) return true;
                if (val != null && !(val instanceof Collection) && !String.valueOf(val).trim().isEmpty()) return true;
            }
            return false;
        }
        return !String.valueOf(entry).trim().isEmpty();
    }

    public static boolean aReglageAGC(FleetMemberAPI member) {
        if (member == null) return false;
        ShipVariantAPI v = member.getVariant();
        String mId = member.getId();
        String vId = (v != null) ? v.getHullVariantId() : "";

        if (v != null && v.getTags() != null) {
            for (String t : v.getTags()) {
                if (t != null) {
                    String low = t.toLowerCase();
                    if (low.startsWith("agc_") || low.contains("gunnery") || low.contains("weaponai")) return true;
                }
            }
        }
        try {
            if (Global.getSector() != null) {
                if (Global.getSector().getMemoryWithoutUpdate() != null) {
                    Iterator it = Global.getSector().getMemoryWithoutUpdate().getKeys().iterator();
                    while (it.hasNext()) {
                        String key = (String) it.next();
                        if (key == null) continue;
                        String lowKey = key.toLowerCase();
                        if (lowKey.contains("agc") || lowKey.contains("gunnery")) {
                            if ((mId != null && !mId.isEmpty() && key.contains(mId))
                                    || (vId != null && !vId.isEmpty() && key.contains(vId))) {
                                return true;
                            }
                            Object val = Global.getSector().getMemoryWithoutUpdate().get(key);
                            if (val instanceof Map) {
                                Map map = (Map) val;
                                if (mId != null && map.containsKey(mId) && contientDonneeAGCNonVide(map.get(mId))) return true;
                                if (vId != null && map.containsKey(vId) && contientDonneeAGCNonVide(map.get(vId))) return true;
                            }
                        }
                    }
                }
                Map pData = Global.getSector().getPersistentData();
                if (pData != null) {
                    Iterator pIt = pData.keySet().iterator();
                    while (pIt.hasNext()) {
                        Object kObj = pIt.next();
                        if (kObj == null) continue;
                        String lowKey = kObj.toString().toLowerCase();
                        if (lowKey.contains("agc") || lowKey.contains("gunnery")) {
                            Object val = pData.get(kObj);
                            if (val instanceof Map) {
                                Map map = (Map) val;
                                if (mId != null && map.containsKey(mId) && contientDonneeAGCNonVide(map.get(mId))) return true;
                                if (vId != null && map.containsKey(vId) && contientDonneeAGCNonVide(map.get(vId))) return true;
                            }
                        }
                    }
                }
            }
        } catch (Throwable t) {}
        return false;
    }

    public static boolean aReglageAITweaks(FleetMemberAPI member) {
        if (member == null || member.getVariant() == null) return false;
        ShipVariantAPI v = member.getVariant();
        if (v.getHullMods() != null) {
            for (String m : v.getHullMods()) {
                if (m != null) {
                    String low = m.toLowerCase();
                    if (low.startsWith("aitweaks") || low.contains("ai_tweaks")) return true;
                }
            }
        }
        if (v.getPermaMods() != null) {
            for (String m : v.getPermaMods()) {
                if (m != null) {
                    String low = m.toLowerCase();
                    if (low.startsWith("aitweaks") || low.contains("ai_tweaks")) return true;
                }
            }
        }
        if (v.getTags() != null) {
            for (String t : v.getTags()) {
                if (t != null) {
                    String low = t.toLowerCase();
                    if (low.contains("aitweaks") || low.contains("ai_tweaks")) return true;
                }
            }
        }
        return false;
    }

    public static boolean aImplantsCyber(FleetMemberAPI member) {
        if (member == null) return false;
        PersonAPI cap = member.getCaptain();
        if (cap != null && !cap.isDefault()) {
            if (!X1RefitSkillHelper.detecterImplantsEtAugmentations(cap).isEmpty()) return true;
        }
        if (Global.getSector() != null && Global.getSector().getPlayerPerson() != null) {
            if (!X1RefitSkillHelper.detecterImplantsEtAugmentations(Global.getSector().getPlayerPerson()).isEmpty()) return true;
        }
        return false;
    }

    public static boolean aProgressiveSMods(FleetMemberAPI member) {
        if (!X1Plugin.HAS_PROG_SMODS || member == null || member.getVariant() == null) return false;
        ShipVariantAPI v = member.getVariant();
        if (v.getHullMods() != null) {
            for (String m : v.getHullMods()) {
                if (m != null && m.toLowerCase().contains("progsmod")) return true;
            }
        }
        if (v.getSMods() != null && !v.getSMods().isEmpty()) return true;
        return false;
    }

    public static boolean aArchiveAGC(X1StructureArchive arc) {
        if (arc == null) return false;
        if (arc.agcMemory != null && !arc.agcMemory.isEmpty()) return true;
        for (int i = 0; i < arc.agcTags.size(); i++) {
            String t = (String) arc.agcTags.get(i);
            if (t != null) {
                String low = t.toLowerCase();
                if (low.contains("agc") || low.contains("gunnery") || low.contains("weaponai")) return true;
            }
        }
        for (int i = 0; i < arc.upgradeTags.size(); i++) {
            String t = (String) arc.upgradeTags.get(i);
            if (t != null) {
                String low = t.toLowerCase();
                if (low.contains("agc") || low.contains("gunnery")) return true;
            }
        }
        return false;
    }

    public static boolean aArchiveAITweaks(X1StructureArchive arc) {
        if (arc == null) return false;
        for (int i = 0; i < arc.hullmods.size(); i++) {
            String m = (String) arc.hullmods.get(i);
if (m != null && (m.toLowerCase().contains("aitweaks") || m.toLowerCase().contains("ai_tweaks"))) return true;
}
if (arc.hullmodsMeta != null) {
for (int i = 0; i < arc.hullmodsMeta.size(); i++) {
X1HullmodArchiveMeta hm = (X1HullmodArchiveMeta) arc.hullmodsMeta.get(i);
if (hm != null) {
String idLow = hm.modId != null ? hm.modId.toLowerCase() : "";
String nameLow = hm.displayName != null ? hm.displayName.toLowerCase() : "";
if (idLow.contains("aitweaks") || idLow.contains("ai_tweaks") || nameLow.contains("ai tweaks")) return true;
}
}
}
if (arc.permaModsMeta != null) {
for (int i = 0; i < arc.permaModsMeta.size(); i++) {
X1HullmodArchiveMeta pm = (X1HullmodArchiveMeta) arc.permaModsMeta.get(i);
if (pm != null) {
String idLow = pm.modId != null ? pm.modId.toLowerCase() : "";
if (idLow.contains("aitweaks") || idLow.contains("ai_tweaks")) return true;
}
}
}
for (int i = 0; i < arc.agcTags.size(); i++) {
String t = (String) arc.agcTags.get(i);
if (t != null && (t.toLowerCase().contains("aitweaks") || t.toLowerCase().contains("ai_tweaks"))) return true;
}
for (int i = 0; i < arc.upgradeTags.size(); i++) {
String t = (String) arc.upgradeTags.get(i);
if (t != null && (t.toLowerCase().contains("aitweaks") || t.toLowerCase().contains("ai_tweaks"))) return true;
}
return false;
}
public static boolean aArchiveImplantsCyber(X1StructureArchive arc) {
if (arc == null) return false;
if (arc.skillsMeta != null) {
for (int i = 0; i < arc.skillsMeta.size(); i++) {
X1SkillArchiveMeta sm = (X1SkillArchiveMeta) arc.skillsMeta.get(i);
if (sm != null && X1RefitSkillHelper.estSkillImplantOuAugment(sm.skillId)) return true;
}
}
if (arc.commanderSkillsMeta != null) {
for (int i = 0; i < arc.commanderSkillsMeta.size(); i++) {
X1SkillArchiveMeta sm = (X1SkillArchiveMeta) arc.commanderSkillsMeta.get(i);
if (sm != null && X1RefitSkillHelper.estSkillImplantOuAugment(sm.skillId)) return true;
}
}
return false;
}
}