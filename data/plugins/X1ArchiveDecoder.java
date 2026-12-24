package data.plugins;

import com.fs.starfarer.api.Global;

public class X1ArchiveDecoder {

    public static class StructureArchive extends X1StructureArchive {}

    public static StructureArchive chargerDonnéesDepuisArchive(String fName) {
        if (fName == null || fName.isEmpty()) return new StructureArchive();
        try {
            if (!Global.getSettings().fileExistsInCommon(fName)) return new StructureArchive();
            String contenu = Global.getSettings().readTextFileFromCommon(fName);
            return decoderBlocTexte(contenu);
        } catch (Throwable t) {
            return new StructureArchive();
        }
    }

    public static StructureArchive decoderBlocTexte(String contenu) {
        StructureArchive sa = new StructureArchive();
        if (contenu == null || contenu.isEmpty()) return sa;

        try {
            String[] lignes = contenu.replace("\r", "").split("\n");
            String dernierSlotId = "";
            int wingCounter = 0;

            for (int i = 0; i < lignes.length; i++) {
                String l = lignes[i].trim();
                if (l.isEmpty() || l.startsWith("#") || l.startsWith("---")) continue;

                if (l.startsWith("METADATA_COMMANDER:")) sa.commander = X1ArchiveMetaParser.unescape(l.substring(19));
                else if (l.startsWith("METADATA_CYCLE:")) sa.cycle = X1ArchiveMetaParser.unescape(l.substring(15));
                else if (l.startsWith("METADATA_REALTIME:")) sa.realtime = X1ArchiveMetaParser.unescape(l.substring(18));
                else if (l.startsWith("METADATA_TAG:")) sa.buildTag = X1ArchiveMetaParser.unescape(l.substring(13));
                else if (l.startsWith("CURRENT_CR_PCT:")) sa.crPct = X1ArchiveMetaParser.parseIntSafe(l.substring(15), -1);
                else if (l.startsWith("MODS_REQUIRED:")) decoderModsRequis(sa, l.substring(14));
                else if (l.startsWith("FLUX_CAPACITORS:")) sa.fluxCapacitors = X1ArchiveMetaParser.parseIntSafe(l.substring(16), 0);
                else if (l.startsWith("FLUX_CAPS:")) sa.fluxCapacitors = X1ArchiveMetaParser.parseIntSafe(l.substring(10), 0);
                else if (l.startsWith("FLUX_VENTS:")) sa.fluxVents = X1ArchiveMetaParser.parseIntSafe(l.substring(11), 0);
                else if (l.startsWith("OFFICER_ID:")) sa.officerId = l.substring(11).trim();
                else if (l.startsWith("OFFICER_IS_AI:")) sa.isAI = "true".equalsIgnoreCase(l.substring(14).trim());
                else if (l.startsWith("OFFICER_IS_PLAYER:")) sa.officerIsPlayer = "true".equalsIgnoreCase(l.substring(18).trim());
                else if (l.startsWith("OFFICER_PERSONALITY:")) sa.personality = l.substring(20).trim();
                else if (l.startsWith("WEAPON_GROUP:")) sa.weaponGroups.add(l.substring(13).trim());
                else if (l.startsWith("AGC_TAG:")) {
                    String tag = l.substring(8).trim();
                    if (!tag.isEmpty() && !sa.agcTags.contains(tag)) sa.agcTags.add(tag);
                } else if (l.startsWith("AGC_MEM:")) {
                    String memRow = l.substring(8).trim();
                    if (!memRow.isEmpty() && !sa.agcMemory.contains(memRow)) sa.agcMemory.add(memRow);
                } else if (l.startsWith("AITWEAKS_MOD:")) {
                    String aiModId = l.substring(13).trim();
                    if (!aiModId.isEmpty() && !sa.hullmods.contains(aiModId)) sa.hullmods.add(aiModId);
                } else if (l.startsWith("UPGRADE_TAG:")) {
                    String tag = l.substring(12).trim();
                    if (!tag.isEmpty() && !sa.upgradeTags.contains(tag)) sa.upgradeTags.add(tag);
                } else if (l.startsWith("ALTERATION_ID:")) {
                    String altId = l.substring(14).trim();
                    if (!altId.isEmpty() && !sa.alterations.contains(altId)) sa.alterations.add(altId);
                } else if (l.startsWith("ARME_SLOT:")) {
                    dernierSlotId = l.substring(10).trim();
                } else if (l.startsWith("ARME_ID:") && !dernierSlotId.isEmpty()) {
                    X1ArchiveMetaParser.decoderArmeIdBrut(sa, dernierSlotId, l.substring(8).trim());
                    dernierSlotId = "";
                } else if (l.startsWith("FIGHTER_WING:") || l.startsWith("WING:")) {
                    String wId = l.contains("FIGHTER_WING:") ? l.substring(13).trim() : l.substring(5).trim();
                    X1ArchiveMetaParser.decoderWingBrut(sa, wingCounter++, wId);
                } else {
                    decoderLigneComplexe(sa, l, wingCounter);
                    if (l.startsWith("WING_META:")) wingCounter++;
                }
            }
            if (!sa.coqueDisponibleDansJeu && ("Vanilla".equalsIgnoreCase(sa.hullModOrigin) || "Missing Mod".equalsIgnoreCase(sa.hullModOrigin))) {
                sa.hullModOrigin = "Mod externe absent (Archive anterieure)";
            }
        } catch (Throwable t) {}
        return sa;
    }

    private static void decoderModsRequis(StructureArchive sa, String raw) {
        if (raw == null || raw.trim().isEmpty()) return;
        String[] parts = raw.split(",");
        for (int i = 0; i < parts.length; i++) {
            String m = X1ArchiveMetaParser.unescape(parts[i]).trim();
            if (!m.isEmpty() && !sa.requiredMods.contains(m)) sa.requiredMods.add(m);
        }
    }

    private static void decoderLigneComplexe(StructureArchive sa, String l, int wingCounter) {
        if (l.startsWith("HULL_ID:")) {
            sa.hullId = l.substring(8).trim();
            sa.coqueDisponibleDansJeu = X1ModChecker.existeDansJeu(sa.hullId, X1ModChecker.TYPE_HULL);
            if (sa.coqueDisponibleDansJeu) {
                sa.hullName = Global.getSettings().getHullSpec(sa.hullId).getHullName();
                sa.hullModOrigin = X1ModChecker.getNomModOrigineParType(sa.hullId, X1ModChecker.TYPE_HULL);
            } else {
                sa.hullModOrigin = "Mod externe absent (Archive anterieure)";
            }
        } else if (l.startsWith("HULL_META:")) {
            String[] p = X1ArchiveMetaParser.splitPipe(l.substring(10));
            if (p.length >= 3) {
                if (sa.hullId.isEmpty()) sa.hullId = p[0].trim();
                if (sa.hullName.isEmpty()) sa.hullName = X1ArchiveMetaParser.unescape(p[1]);
                String metaOrigin = X1ArchiveMetaParser.unescape(p[2]);
                if (!metaOrigin.isEmpty() && !"Missing Mod".equalsIgnoreCase(metaOrigin)) sa.hullModOrigin = metaOrigin;
                if (p.length >= 4) sa.hullSize = p[3].trim();
                if (p.length >= 5) sa.hullArmor = X1ArchiveMetaParser.parseIntSafe(p[4], 0);
                if (p.length >= 6) sa.hullOpMax = X1ArchiveMetaParser.parseIntSafe(p[5], 0);
                if (p.length >= 7) sa.hullDissipation = X1ArchiveMetaParser.parseIntSafe(p[6], 0);
                if (p.length >= 8) sa.hullCapacity = X1ArchiveMetaParser.parseIntSafe(p[7], 0);
            }
        } else if (l.startsWith("COMMANDER_LEVEL:")) {
            sa.commanderLevel = X1ArchiveMetaParser.parseIntSafe(l.substring(16).trim(), 0);
        } else if (l.startsWith("COMMANDER_SKILL_META:")) {
            String[] p = X1ArchiveMetaParser.splitPipe(l.substring(21));
            if (p.length >= 4) {
                X1SkillArchiveMeta sm = new X1SkillArchiveMeta();
                sm.skillId = p[0].trim();
                sm.displayName = X1ArchiveMetaParser.unescape(p[1]);
                sm.modOrigin = X1ArchiveMetaParser.unescape(p[2]);
                sm.level = X1ArchiveMetaParser.parseIntSafe(p[3], 1);
                sm.isCombat = (p.length >= 5) ? "true".equalsIgnoreCase(p[4].trim()) : true;
                sm.disponibleDansJeu = X1ModChecker.existeDansJeu(sm.skillId, X1ModChecker.TYPE_SKILL);
                sa.commanderSkillsMeta.add(sm);
            }
        } else if (l.startsWith("OFFICER_NAME:")) {
            sa.officier = X1ArchiveMetaParser.unescape(l.substring(13));
            String low = sa.officier.toLowerCase();
            if (low.contains("core") || low.contains("ia") || low.contains("alpha") || low.contains("beta") || low.contains("gamma") || low.contains("omega")) sa.isAI = true;
        } else if (l.startsWith("OFFICER_LEVEL:")) {
            String lvlStr = l.substring(14).trim();
            sa.officerLevelInt = X1ArchiveMetaParser.parseIntSafe(lvlStr, 0);
            sa.niveau = " (Level " + lvlStr + ")";
        } else if (l.startsWith("OFFICER_SKILL_META:")) {
            String[] p = X1ArchiveMetaParser.splitPipe(l.substring(19));
            if (p.length >= 4) {
                X1SkillArchiveMeta sm = new X1SkillArchiveMeta();
                sm.skillId = p[0].trim(); sm.displayName = X1ArchiveMetaParser.unescape(p[1]);
                sm.modOrigin = X1ArchiveMetaParser.unescape(p[2]); sm.level = X1ArchiveMetaParser.parseIntSafe(p[3], 1);
                sm.isCombat = (p.length >= 5) ? "true".equalsIgnoreCase(p[4].trim()) : true;
                sm.disponibleDansJeu = X1ModChecker.existeDansJeu(sm.skillId, X1ModChecker.TYPE_SKILL);
                sa.skillsMeta.add(sm); sa.competences.add(sm.skillId + "-" + sm.level);
            }
        } else if (l.startsWith("OFFICER_SKILL:")) {
            String data = l.substring(14).trim();
            if (!data.isEmpty() && !sa.competences.contains(data)) sa.competences.add(data);
        } else if (l.startsWith("ARME_META:")) {
            X1ArchiveMetaParser.decoderArmeMeta(sa, l.substring(10));
        } else if (l.startsWith("HULLMOD_META:")) {
            X1ArchiveMetaParser.decoderHullmodMeta(sa, l.substring(13));
        } else if (l.startsWith("ALTERATION_META:")) {
            String[] p = X1ArchiveMetaParser.splitPipe(l.substring(16));
            if (p.length >= 3) {
                X1HullmodArchiveMeta am = new X1HullmodArchiveMeta();
                am.modId = p[0].trim();
                am.displayName = X1ArchiveMetaParser.unescape(p[1]);
am.modOrigin = X1ArchiveMetaParser.unescape(p[2]);
am.opCost = (p.length >= 4) ? X1ArchiveMetaParser.parseIntSafe(p[3], 0) : 0;
am.description = (p.length >= 5) ? X1ArchiveMetaParser.unescape(p[4]) : "";
am.isSMod = false;
am.isSpecial = true;
am.disponibleDansJeu = X1ModChecker.existeDansJeu(am.modId, X1ModChecker.TYPE_HULLMOD);
if (!am.disponibleDansJeu) sa.hasMissingModContent = true;
sa.alterationsMeta.add(am);
if (!sa.alterations.contains(am.modId)) sa.alterations.add(am.modId);
}
} else if (l.startsWith("PERMA_MOD_META:")) {
String[] p = X1ArchiveMetaParser.splitPipe(l.substring(15));
if (p.length >= 3) {
X1HullmodArchiveMeta pm = new X1HullmodArchiveMeta();
pm.modId = p[0].trim();
pm.displayName = X1ArchiveMetaParser.unescape(p[1]);
pm.modOrigin = X1ArchiveMetaParser.unescape(p[2]);
pm.opCost = (p.length >= 4) ? X1ArchiveMetaParser.parseIntSafe(p[3], 0) : 0;
pm.description = (p.length >= 5) ? X1ArchiveMetaParser.unescape(p[4]) : "";
pm.isSMod = false;
pm.isSpecial = true;
pm.disponibleDansJeu = X1ModChecker.existeDansJeu(pm.modId, X1ModChecker.TYPE_HULLMOD);
if (!pm.disponibleDansJeu) sa.hasMissingModContent = true;
sa.permaModsMeta.add(pm);
}
} else if (l.startsWith("PERMA_MOD:")) {
String mId = l.substring(10).trim();
if (!mId.isEmpty() && !sa.permaMods.contains(mId)) sa.permaMods.add(mId);
} else if (l.startsWith("HULLMOD:")) {
String mId = l.substring(8).trim();
if (!mId.isEmpty() && !sa.hullmods.contains(mId)) {
sa.hullmods.add(mId);
X1ArchiveMetaParser.ajouterHullmodMetaFallback(sa, mId, false);
}
} else if (l.startsWith("S_HULLMOD:")) {
String mId = l.substring(10).trim();
if (!mId.isEmpty() && !sa.smods.contains(mId)) {
sa.smods.add(mId);
X1ArchiveMetaParser.ajouterHullmodMetaFallback(sa, mId, true);
}
} else if (l.startsWith("WING_META:")) {
X1ArchiveMetaParser.decoderWingMeta(sa, l.substring(10), wingCounter);
}
}
}