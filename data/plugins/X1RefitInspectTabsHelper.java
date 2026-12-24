package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI.SkillLevelAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.characters.SkillSpecAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.combat.WeaponAPI.WeaponType;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.FighterWingSpecAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.loading.WeaponGroupSpec;
import com.fs.starfarer.api.loading.WeaponSlotAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class X1RefitInspectTabsHelper {

    public static final Color COL_SORT_GROUPS = new Color(100, 230, 255);
    public static final Color COL_SORT_SIZE = new Color(255, 215, 90);
    public static final Color COL_SORT_TYPE = new Color(205, 155, 255);
    public static final Color COL_SORT_RANGE = new Color(120, 245, 180);
    public static final Color COL_SORT_DPS = new Color(255, 150, 85);
    public static final Color COL_SORT_FLUX = new Color(120, 180, 255);
    public static final Color COL_SORT_COST = new Color(255, 235, 105);
    public static final Color COL_SORT_MOD = new Color(255, 150, 220);

    public static final Color COL_MOD_DISPO = Color.GREEN;
    public static final Color COL_MOD_INCONNU = new Color(65, 145, 255);
    public static final Color COL_MOD_ABSENT = new Color(255, 90, 0);

    public static Color getCouleurCritereTri(String sortKey) {
        if ("SIZE".equals(sortKey)) return COL_SORT_SIZE;
        if ("TYPE".equals(sortKey)) return COL_SORT_TYPE;
        if ("RANGE".equals(sortKey)) return COL_SORT_RANGE;
        if ("DPS".equals(sortKey)) return COL_SORT_DPS;
        if ("FLUX".equals(sortKey)) return COL_SORT_FLUX;
        if ("COST".equals(sortKey)) return COL_SORT_COST;
        if ("MOD".equals(sortKey)) return COL_SORT_MOD;
        return COL_SORT_GROUPS;
    }

    public static String getLibelleBoutonTriActif(String sortKey) {
        if ("SIZE".equals(sortKey)) return X1Localisation.tr("Size", "Taille");
        if ("TYPE".equals(sortKey)) return X1Localisation.tr("Type", "Type");
        if ("RANGE".equals(sortKey)) return X1Localisation.tr("Range", "Portee");
        if ("DPS".equals(sortKey)) return "DPS";
        if ("FLUX".equals(sortKey)) return X1Localisation.tr("Flux/s", "Flux/s");
        if ("COST".equals(sortKey)) return X1Localisation.tr("OP Cost", "Cout OP");
        if ("MOD".equals(sortKey)) return "Mod";
        return X1Localisation.tr("Groups", "Groupes");
    }

    private static class WeaponDisplayRow {
        String slotId = "";
        String weaponId = "";
        String displayName = "";
        String modOrigin = "Vanilla";
        String sizeStr = "";
        String typeStr = "";
        String damageTypeStr = "";
        String mountInfo = "";
        String sprite = null;
        int opCost = 0;
        int range = 0;
        float dps = 0f;
        float fluxPerSec = 0f;
        int groupIndex = 99;
        boolean disponible = true;
        WeaponSpecAPI spec = null;
    }

    private static class ModEntryItem {
        String label = "";
        boolean existsInGame = true;
        boolean knownByPlayer = true;

        ModEntryItem(String label, boolean existsInGame, boolean knownByPlayer) {
            this.label = label;
            this.existsInGame = existsInGame;
            this.knownByPlayer = knownByPlayer;
        }
    }

    public static void ajouterTitreSectionAere(TooltipMakerAPI tp, String texte, Color col, float padTop) {
        if (tp == null) return;
        if (padTop > 0f) tp.addSpacer(padTop);
        tp.setParaFont(Fonts.ORBITRON_16);
        String spaced = X1RefitWorkshopBuilder.espacerMotsTitre(texte);
        LabelAPI lbl = tp.addPara(spaced, col, 2f);
        lbl.setAlignment(Alignment.MID);
        tp.setParaFontDefault();
        tp.addSpacer(14f);
    }

    public static void ajouterLexiqueDegatsArmes(TooltipMakerAPI tp) {
        if (tp == null) return;
        tp.setParaFont(Fonts.DEFAULT_SMALL);
        String tMis = X1Localisation.tr("Violet = Missile", "Violet = Missile");
        String lexique = X1Localisation.tr(
                "Legend:  (KIN) = Kinetic  |  (HE) = High Explosive  |  (ENE) = Energy  |  (FRAG) = Fragmentation  |  " + tMis,
                "Lexique :  (KIN) = Cinetique  |  (HE) = Haut Explosif (High Explosive)  |  (ENE) = Energie  |  (FRAG) = Fragmentation  |  " + tMis
        );
        LabelAPI lbl = tp.addPara(lexique, Color.LIGHT_GRAY, 4f);
        lbl.setAlignment(Alignment.MID);
        lbl.setHighlight(new String[]{"(KIN)", "(HE)", "(ENE)", "(FRAG)", tMis});
        lbl.setHighlightColors(new Color[]{
                new Color(245, 245, 220),
                new Color(235, 110, 110),
                new Color(95, 155, 255),
                new Color(220, 205, 80),
                new Color(175, 115, 255)
        });
        tp.setParaFontDefault();
        tp.addSpacer(6f);
    }

    public static void ajouterLexiqueWings(TooltipMakerAPI tp) {
        if (tp == null) return;
        tp.addSpacer(8f);
        tp.setParaFont(Fonts.INSIGNIA_LARGE);
        String tFtr = X1Localisation.tr("Fighter", "Chasseur");
        String tInt = X1Localisation.tr("Interceptor", "Intercepteur");
        String tBmb = X1Localisation.tr("Bomber", "Bombardier");
        String tSup = X1Localisation.tr("Support", "Soutien");
        String lexique = X1Localisation.tr(
                "Legend:  " + tFtr + "  |  " + tInt + "  |  " + tBmb + "  |  " + tSup,
                "Lexique :  " + tFtr + "  |  " + tInt + "  |  " + tBmb + "  |  " + tSup
        );
        LabelAPI lbl = tp.addPara(lexique, Color.LIGHT_GRAY, 2f);
        lbl.setAlignment(Alignment.MID);
        lbl.setHighlight(new String[]{tFtr, tInt, tBmb, tSup});
        lbl.setHighlightColors(new Color[]{
                X1RefitDetailHelper.getCouleurChasseur("FIGHTER"),
                X1RefitDetailHelper.getCouleurChasseur("INTERCEPTOR"),
                X1RefitDetailHelper.getCouleurChasseur("BOMBER"),
                X1RefitDetailHelper.getCouleurChasseur("SUPPORT")
        });
        tp.setParaFontDefault();
        tp.addSpacer(8f);
    }

    public static void ajouterLexiqueModlist(TooltipMakerAPI tp) {
        if (tp == null) return;
        tp.setParaFont(Fonts.DEFAULT_SMALL);
        String tVert = X1Localisation.tr("Green = Active & Known", "Vert = Present & Disponible");
        String tBleu = X1Localisation.tr("Blue = Active & Undiscovered", "Bleu = Present & Non decouvert");
        String tOrange = X1Localisation.tr("Dark Orange = Missing Mod", "Orange fonce = Mod absent");
        String lexique = tVert + "   |   " + tBleu + "   |   " + tOrange;

        LabelAPI lbl = tp.addPara(lexique, Color.LIGHT_GRAY, 4f);
        lbl.setAlignment(Alignment.MID);
        lbl.setHighlight(new String[]{tVert, tBleu, tOrange});
        lbl.setHighlightColors(new Color[]{COL_MOD_DISPO, COL_MOD_INCONNU, COL_MOD_ABSENT});
        tp.setParaFontDefault();
        tp.addSpacer(8f);
    }

    public static String getSpriteArme(WeaponSpecAPI ws) {
        if (ws == null) return "";
        if (ws.getTurretSpriteName() != null && !ws.getTurretSpriteName().isEmpty()) return ws.getTurretSpriteName();
        if (ws.getHardpointSpriteName() != null && !ws.getHardpointSpriteName().isEmpty()) return ws.getHardpointSpriteName();
        return "";
    }

    public static Color getCouleurArme(String weaponId) {
        if (weaponId == null || weaponId.isEmpty()) return Color.WHITE;
        try {
            WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(weaponId);
            if (ws != null) return getCouleurArme(ws);
        } catch (Throwable ignored) {}
        return Color.WHITE;
    }

    public static Color getCouleurArme(WeaponSpecAPI ws) {
        if (ws == null) return Color.WHITE;
        if (ws.getType() == WeaponType.MISSILE) return new Color(175, 115, 255);
        DamageType dt = ws.getDamageType();
        if (dt == DamageType.KINETIC) return new Color(245, 245, 220);
        if (dt == DamageType.HIGH_EXPLOSIVE) return new Color(235, 110, 110);
        if (dt == DamageType.ENERGY) return new Color(95, 155, 255);
        if (dt == DamageType.FRAGMENTATION) return new Color(220, 205, 80);
        return Color.WHITE;
    }

    public static Color getCouleurDegatsArme(WeaponSpecAPI ws) {
        return getCouleurArme(ws);
    }

    public static Color getCouleurDegatsArme(String dtStr) {
        if (dtStr == null) return Color.WHITE;
        String u = dtStr.toUpperCase();
        if (u.contains("MISSILE")) return new Color(175, 115, 255);
        if (u.contains("KINETIC") || u.contains("KIN")) return new Color(245, 245, 220);
        if (u.contains("HIGH_EXPLOSIVE") || u.contains("HE")) return new Color(235, 110, 110);
        if (u.contains("ENERGY") || u.contains("ENE")) return new Color(95, 155, 255);
        if (u.contains("FRAGMENTATION") || u.contains("FRAG")) return new Color(220, 205, 80);
        return Color.WHITE;
    }

    public static String getTokenParenDegats(WeaponSpecAPI ws) {
        if (ws == null) return "";
        if (ws.getType() == WeaponType.MISSILE) return "(MISSILE)";
        DamageType dt = ws.getDamageType();
        if (dt == DamageType.KINETIC) return "(KIN)";
if (dt == DamageType.HIGH_EXPLOSIVE) return "(HE)";
if (dt == DamageType.ENERGY) return "(ENE)";
if (dt == DamageType.FRAGMENTATION) return "(FRAG)";
return "";
}
public static void ajouterFicheArmeDeuxLignes(TooltipMakerAPI tp, String sprite, String ligne1, String ligne2, Color cTitre, Color cStats, String token) {
if (tp == null) return;
Color ct = (cTitre != null) ? cTitre : Color.WHITE;
Color cs = (cStats != null) ? cStats : Color.LIGHT_GRAY;
if (X1RefitDetailHelper.prechargerTexture(sprite)) {
try {
float imgH = (ligne2 != null && !ligne2.trim().isEmpty()) ? 34f : 26f;
TooltipMakerAPI row = tp.beginImageWithText(sprite, imgH);
row.addPara(ligne1, ct, 0f);
if (ligne2 != null && !ligne2.trim().isEmpty()) {
row.setParaFont(Fonts.DEFAULT_SMALL);
LabelAPI l2 = row.addPara(ligne2.trim(), Color.LIGHT_GRAY, 2f);
if (l2 != null && token != null && !token.isEmpty() && ligne2.contains(token)) {
l2.setHighlight(new String[]{token});
l2.setHighlightColors(new Color[]{cs});
}
row.setParaFontDefault();
}
tp.addImageWithText(5f);
return;
} catch (Throwable ignored) {}
}
tp.addPara("• " + ligne1, ct, 3f);
if (ligne2 != null && !ligne2.trim().isEmpty()) {
tp.setParaFont(Fonts.DEFAULT_SMALL);
tp.addPara("   " + ligne2.trim(), Color.LIGHT_GRAY, 2f);
tp.setParaFontDefault();
}
}
public static void afficherLigneAvecIcone(TooltipMakerAPI tp, String sprite, String titre, String stats, Color cTitre, Color cStats, WeaponSpecAPI ws, FighterWingSpecAPI fs) {
String token = (ws != null) ? getTokenParenDegats(ws) : "";
ajouterFicheArmeDeuxLignes(tp, sprite, titre, stats, cTitre, cStats, token);
}
    private static boolean existeDansJeuQuelconque(String itemId) {
        if (itemId == null || itemId.isEmpty()) return false;
        return X1ModChecker.existeDansJeu(itemId, X1ModChecker.TYPE_HULL)
                || X1ModChecker.existeDansJeu(itemId, X1ModChecker.TYPE_WEAPON)
                || X1ModChecker.existeDansJeu(itemId, X1ModChecker.TYPE_FIGHTER)
                || X1ModChecker.existeDansJeu(itemId, X1ModChecker.TYPE_HULLMOD)
                || X1ModChecker.existeDansJeu(itemId, X1ModChecker.TYPE_SKILL);
    }

    public static String resoudreNomModItem(String savedOrigin, String itemId) {
        if (savedOrigin != null && !savedOrigin.trim().isEmpty()
                && !"Unknown".equalsIgnoreCase(savedOrigin.trim())
                && !"Missing Mod".equalsIgnoreCase(savedOrigin.trim())) {
            return savedOrigin.trim();
        }
        if (itemId != null && !itemId.isEmpty()) {
            try {
                String live = X1ModChecker.getNomModOrigine(itemId, false);
                if (live != null && !live.isEmpty() && !"Vanilla".equalsIgnoreCase(live)) return live;
            } catch (Throwable ignored) {}
            String guessed = devinerModParPrefixeId(itemId);
            if (!guessed.isEmpty()) return guessed;
            if (!existeDansJeuQuelconque(itemId)) {
                return X1Localisation.tr("Unknown External Mod", "Mod externe inconnu");
            }
        }
        return "Vanilla";
    }
    private static String devinerModParPrefixeId(String id) {
        if (id == null) return "";
        String low = id.toLowerCase().trim();
        if (low.startsWith("rat_")) return "Random Assortment of Things";
        if (low.startsWith("exotica_") || low.startsWith("et_")) return "Exotica Technologies";
        if (low.startsWith("yunru_")) return "Yunru's Mods";
        if (low.startsWith("hmp_") || low.startsWith("hpmp")) return "HMP / Modded Hullmods";
        if (low.startsWith("vice_") || low.startsWith("cyber_")) return "VICE / Cybernetics";
        if (low.startsWith("mhmods_")) return "More HullMods";
        if (low.startsWith("sun_sl_")) return "Starship Legends";
        if (low.startsWith("nskr_")) return "Tahlan Shipworks";
        if (low.startsWith("swp_")) return "Ship/Weapon Pack";
        if (low.startsWith("lta_")) return "Low Tech Armada";
        if (low.startsWith("acs_")) return "Arsenal Expansion (ACS)";
        if (low.startsWith("mod_pulsar") || low.startsWith("pulsar_")) return "Pulsar";
        if (low.startsWith("indevo_")) return "Industrial Evolution";
        if (low.startsWith("sotf_")) return "Secrets of the Frontier";
        if (low.startsWith("shu_")) return "Special Hullmod Upgrades";
        if (low.startsWith("aitweaks_") || low.startsWith("ai_tweaks_")) return "AI Tweaks";
        if (low.startsWith("progsmod_")) return "Progressive S-Mods";
        if (low.startsWith("diableavionics_")) return "Diable Avionics";
        if (low.startsWith("bultach_")) return "Bultach Coalition";
        if (low.startsWith("uaf_")) return "United Aurora Federation";
        if (low.startsWith("scalartech_")) return "ScalarTech Solutions";
        if (low.startsWith("mayasura_")) return "Mayasuran Navy";
        if (low.startsWith("roider_")) return "Roider Union";
        if (low.startsWith("istl_") || low.startsWith("blade_")) return "Interstellar Imperium";
        if (low.startsWith("vic_")) return "Volkov Industrial Conglomerate";
        if (low.startsWith("prv_")) return "prv Starworks";
        if (low.startsWith("apex_")) return "Apex Design Collective";
        if (low.startsWith("ora_")) return "Outer Rim Alliance";
        if (low.startsWith("ms_")) return "Shadowyards Reconstruction Authority";
        return "";
    }

    private static String nettoyerIdLisible(String id) {
        if (id == null) return "";
        String clean = id.trim();
        String[] prefixes = new String[]{
                "sun_sl_", "mhmods_", "vice_", "rat_", "exotica_", "et_", "shu_", "indevo_", "sotf_", "hmp_", "hpmp_", "nskr_", "swp_", "uaf_"
        };
        for (int i = 0; i < prefixes.length; i++) {
            if (clean.toLowerCase().startsWith(prefixes[i])) {
                clean = clean.substring(prefixes[i].length());
                break;
            }
        }
        clean = clean.replace("_", " ").trim();
        if (clean.isEmpty()) return id;
        return Character.toUpperCase(clean.charAt(0)) + clean.substring(1);
    }

    private static X1HullmodArchiveMeta trouverHullmodMeta(List hullmodsMetaList, String hmId) {
        if (hullmodsMetaList == null || hmId == null) return null;
        for (int i = 0; i < hullmodsMetaList.size(); i++) {
            Object obj = hullmodsMetaList.get(i);
            if (obj instanceof X1HullmodArchiveMeta) {
                X1HullmodArchiveMeta m = (X1HullmodArchiveMeta) obj;
                if (hmId.equals(m.modId)) return m;
            }
        }
        return null;
    }

    public static String resoudreLibelleHullmodArchive(String hmId, List hullmodsMetaList) {
        HullModSpecAPI hm = null;
        try {
            if (X1ModChecker.existeDansJeu(hmId, X1ModChecker.TYPE_HULLMOD)) {
                hm = Global.getSettings().getHullModSpec(hmId);
            }
        } catch (Throwable ignored) {}
        if (hm != null && hm.getDisplayName() != null && !hm.getDisplayName().isEmpty()) {
            String mod = X1ModChecker.getNomModOrigineParType(hmId, X1ModChecker.TYPE_HULLMOD);
            return hm.getDisplayName() + " [" + mod + "]";
        }
        X1HullmodArchiveMeta m = trouverHullmodMeta(hullmodsMetaList, hmId);
        if (m != null && m.displayName != null && !m.displayName.isEmpty()) {
            return m.displayName + " [" + resoudreNomModItem(m.modOrigin, hmId) + "]";
        }
        String guessedMod = devinerModParPrefixeId(hmId);
        if (!guessedMod.isEmpty()) {
            return nettoyerIdLisible(hmId) + " [" + guessedMod + "]";
        }
        return nettoyerIdLisible(hmId);
    }

    public static void remplirContenuOngletArmesWingsModsArchive(TooltipMakerAPI tp, X1StructureArchive arc) {
        if (tp == null || arc == null) return;
        afficherSousOngletArmes(tp, null, arc, null, "GROUPS");
        afficherSousOngletWings(tp, arc, null);
        afficherSousOngletHullmods(tp, arc, null, 460f);
    }

    public static void remplirContenuOnglet(TooltipMakerAPI tp, X1RefitState state, FleetMemberAPI member, X1StructureArchive arc, float width) {
        if (tp == null || state == null) return;
        String tab = (state.inspectTab != null && !state.inspectTab.isEmpty()) ? state.inspectTab : "FULL";
        String sortMode = (state.weaponSortMode != null && !state.weaponSortMode.isEmpty()) ? state.weaponSortMode : "GROUPS";
        if ("FULL".equals(tab)) {
            if (member != null) {
                X1RefitDetailHelper.afficherDetailsVaisseauFlotte(tp, member, width);
                X1WeaponAgcAdvisor.ajouterBoutonBasculeAGC(tp, state, 230f, 8f);
                X1WeaponAgcAdvisor.afficherSyntheseAGC(tp, state, member, null);
            } else if (arc != null) {
                afficherDetailsArchiveComplet(tp, state, arc, width, sortMode);
            }
            return;
        }
        if ("WEAPONS".equals(tab)) {
            afficherSousOngletArmes(tp, state, arc, member, sortMode);
            return;
        }
        if ("WINGS".equals(tab)) {
            afficherSousOngletWings(tp, arc, member);
            return;
        }
        if ("MODS".equals(tab)) {
            afficherSousOngletHullmods(tp, arc, member, width);
            return;
        }
        if ("ALTS_IMPLANTS".equals(tab)) {
            afficherSousOngletAlterationsEtImplants(tp, arc, member, width);
            return;
        }
        if ("OFFICER".equals(tab)) {
            afficherSousOngletOfficier(tp, arc, member, width);
            return;
        }
        if ("COMMANDER".equals(tab)) {
            afficherProfilCommandant(tp, arc, width);
            return;
        }
        if ("ANALYSIS".equals(tab)) {
            afficherSousOngletAnalyseComplete(tp, state, arc, member, width);
            return;
        }
        if ("MODLIST".equals(tab)) {
            afficherModlist(tp, arc, member);
            return;
        }
        if ("ADVISOR".equals(tab)) {
            X1RefitAdvisorView.afficherOngletConseiller(tp, state, member, arc, width);
            return;
        }
        if (member != null) {
            X1RefitDetailHelper.afficherDetailsVaisseauFlotte(tp, member, width);
        } else if (arc != null) {
            afficherDetailsArchiveComplet(tp, state, arc, width, sortMode);
        }
    }

    public static void afficherDetailsArchiveComplet(TooltipMakerAPI tp, X1RefitState state, X1StructureArchive arc, float width, String sortMode) {
        if (tp == null || arc == null) return;
        tp.setParaFont(Fonts.ORBITRON_16);
        String hullModOrigin = resoudreNomModItem(arc.hullModOrigin, arc.hullId);
        String titreBase = (!arc.hullName.isEmpty() ? arc.hullName : arc.hullId) + " [" + hullModOrigin + "]";
        LabelAPI titleLbl = tp.addPara(X1RefitWorkshopBuilder.espacerMotsTitre(titreBase), Color.CYAN, 4f);
        titleLbl.setAlignment(Alignment.MID);
        tp.setParaFontDefault();
        tp.addSpacer(14f);

        String baseSummary = X1Localisation.trf(
                "Vents: %d  |  Caps: %d",
                "Vents : %d  |  Caps : %d",
                Integer.valueOf(arc.fluxVents), Integer.valueOf(arc.fluxCapacitors)
        );
        if (arc.hullOpMax > 0) {
            baseSummary = "OP: " + arc.hullOpMax + "  |  " + baseSummary;
        }
        tp.addPara(baseSummary, Color.WHITE, 4f);

        if (arc.hullArmor > 0 || arc.hullCapacity > 0 || arc.hullDissipation > 0) {
            tp.addPara(X1Localisation.trf(
                    "Armor: %d  |  Flux: %d/s (Cap %d)",
                    "Blindage : %d  |  Flux : %d/s (Cap %d)",
                    Integer.valueOf(arc.hullArmor), Integer.valueOf(arc.hullDissipation), Integer.valueOf(arc.hullCapacity)
            ), Color.LIGHT_GRAY, 2f);
        }

        if (arc.armes == null || arc.armes.isEmpty()) {
            ajouterTitreSectionAere(tp, X1Localisation.tr("EQUIPPED  WEAPONS", "ARMES  INSTALLEES"), Color.CYAN, 14f);
            tp.addPara(X1Localisation.tr("   No weapon fitted.", "   Aucune arme equipee."), Color.GRAY, 2f);
        } else {
            afficherSousOngletArmes(tp, state, arc, null, sortMode);
        }

        X1WeaponAgcAdvisor.ajouterBoutonBasculeAGC(tp, state, 230f, 8f);
        X1WeaponAgcAdvisor.afficherSyntheseAGC(tp, state, null, arc);

        if (arc.wings == null || arc.wings.isEmpty()) {
            ajouterTitreSectionAere(tp, X1Localisation.tr("FIGHTER  WINGS", "ESCADRILLES  (WINGS)"), Color.ORANGE, 14f);
            tp.addPara(X1Localisation.tr("   No fighter wing fitted.", "   Aucune escadrille equipee."), Color.GRAY, 2f);
        } else {
            afficherSousOngletWings(tp, arc, null);
        }

        afficherSousOngletHullmods(tp, arc, null, width);
        afficherSousOngletAlterationsEtImplants(tp, arc, null, width);
        afficherSousOngletOfficier(tp, arc, null, width);
        afficherProfilCommandant(tp, arc, width);
        afficherModlist(tp, arc, null);
    }
public static void afficherSousOngletArmes(TooltipMakerAPI tp, X1RefitState state, X1StructureArchive arc, FleetMemberAPI member, String sortMode) {
if (tp == null) return;
String mode = (sortMode != null && !sortMode.isEmpty()) ? sortMode : "GROUPS";
String critereLbl = getLibelleBoutonTriActif(mode);
Color critereCol = getCouleurCritereTri(mode);
ajouterTitreSectionAere(tp, X1Localisation.tr("EQUIPPED  WEAPONS  (", "ARMES  INSTALLEES  (") + critereLbl + ")", Color.CYAN, 12f);
ajouterLexiqueDegatsArmes(tp);
List rows = new ArrayList();
if (member != null && member.getVariant() != null) {
ShipVariantAPI v = member.getVariant();
ShipHullSpecAPI hs = v.getHullSpec();
Map slotGroupMap = new HashMap();
List groups = v.getWeaponGroups();
if (groups != null) {
for (int g = 0; g < groups.size(); g++) {
WeaponGroupSpec wg = (WeaponGroupSpec) groups.get(g);
if (wg != null && wg.getSlots() != null) {
for (String sId : wg.getSlots()) slotGroupMap.put(sId, Integer.valueOf(g + 1));
}
}
}
for (String sId : v.getFittedWeaponSlots()) {
String wId = v.getWeaponId(sId);
if (wId == null || wId.isEmpty()) continue;
WeaponDisplayRow r = new WeaponDisplayRow();
r.slotId = sId;
r.weaponId = wId;
r.groupIndex = slotGroupMap.containsKey(sId) ? ((Integer) slotGroupMap.get(sId)).intValue() : 99;
if (hs != null && hs.getWeaponSlot(sId) != null) {
WeaponSlotAPI wsSlot = hs.getWeaponSlot(sId);
r.sizeStr = wsSlot.getSlotSize() != null ? wsSlot.getSlotSize().name() : "";
r.typeStr = wsSlot.getWeaponType() != null ? wsSlot.getWeaponType().name() : "";
String mount = wsSlot.isHardpoint() ? X1Localisation.tr("HARDPOINT (Fixed)", "HARDPOINT (Fixe)") : X1Localisation.tr("TURRET", "TOURELLE");
r.mountInfo = mount + " | Arc " + Math.round(wsSlot.getArc()) + " deg";
}
if (X1ModChecker.existeDansJeu(wId, X1ModChecker.TYPE_WEAPON)) {
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
r.spec = ws;
r.displayName = ws.getWeaponName();
r.modOrigin = X1ModChecker.getNomModOrigineParType(wId, X1ModChecker.TYPE_WEAPON);
r.opCost = Math.round(ws.getOrdnancePointCost(null));
r.range = Math.round(ws.getMaxRange());
r.sprite = ws.getTurretSpriteName();
if (ws.getDerivedStats() != null) {
r.dps = ws.getDerivedStats().getDps();
r.fluxPerSec = ws.getDerivedStats().getFluxPerSecond();
}
r.damageTypeStr = (ws.getType() == WeaponType.MISSILE) ? "MISSILE" : (ws.getDamageType() != null ? ws.getDamageType().name() : "OTHER");
} else {
r.disponible = false;
r.displayName = wId;
r.modOrigin = resoudreNomModItem("", wId);
}
rows.add(r);
}
} else if (arc != null && arc.armes != null) {
Map metaMap = new HashMap();
if (arc.armesMeta != null) {
for (int i = 0; i < arc.armesMeta.size(); i++) {
X1ArmeArchiveMeta m = (X1ArmeArchiveMeta) arc.armesMeta.get(i);
if (m != null && m.slotId != null) metaMap.put(m.slotId, m);
}
}
for (Object key : arc.armes.keySet()) {
String sId = String.valueOf(key);
String wId = String.valueOf(arc.armes.get(key));
WeaponDisplayRow r = new WeaponDisplayRow();
r.slotId = sId;
r.weaponId = wId;
X1ArmeArchiveMeta m = (X1ArmeArchiveMeta) metaMap.get(sId);
if (m != null) {
r.groupIndex = 99;
r.sizeStr = m.size;
r.typeStr = m.mountType;
r.opCost = m.opCost;
r.range = m.range;
r.dps = m.dps;
r.fluxPerSec = m.fluxPerSec;
r.damageTypeStr = m.damageType;
r.modOrigin = resoudreNomModItem(m.modOrigin, wId);
if (!m.displayName.isEmpty()) r.displayName = m.displayName;
}
if (X1ModChecker.existeDansJeu(wId, X1ModChecker.TYPE_WEAPON)) {
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
r.spec = ws;
r.displayName = ws.getWeaponName();
r.modOrigin = X1ModChecker.getNomModOrigineParType(wId, X1ModChecker.TYPE_WEAPON);
r.opCost = Math.round(ws.getOrdnancePointCost(null));
r.range = Math.round(ws.getMaxRange());
r.sprite = ws.getTurretSpriteName();
if (ws.getDerivedStats() != null) {
r.dps = ws.getDerivedStats().getDps();
r.fluxPerSec = ws.getDerivedStats().getFluxPerSecond();
}
r.damageTypeStr = (ws.getType() == WeaponType.MISSILE) ? "MISSILE" : (ws.getDamageType() != null ? ws.getDamageType().name() : "OTHER");
} else {
r.disponible = false;
if (r.displayName.isEmpty()) r.displayName = wId;
if ("Vanilla".equals(r.modOrigin)) r.modOrigin = resoudreNomModItem("", wId);
}
rows.add(r);
}
}
if (rows.isEmpty()) {
tp.addPara(X1Localisation.tr("   No weapon fitted.", "   Aucune arme equipee."), Color.GRAY, 4f);
return;
}
final String fMode = mode;
Collections.sort(rows, new Comparator() {
public int compare(Object o1, Object o2) {
WeaponDisplayRow a = (WeaponDisplayRow) o1;
WeaponDisplayRow b = (WeaponDisplayRow) o2;
if ("SIZE".equals(fMode)) {
int c = rangTailleArme(b.sizeStr) - rangTailleArme(a.sizeStr);
return c != 0 ? c : a.displayName.compareToIgnoreCase(b.displayName);
}
if ("TYPE".equals(fMode)) {
int c = a.damageTypeStr.compareToIgnoreCase(b.damageTypeStr);
return c != 0 ? c : a.displayName.compareToIgnoreCase(b.displayName);
}
if ("RANGE".equals(fMode)) {
int c = b.range - a.range;
return c != 0 ? c : a.displayName.compareToIgnoreCase(b.displayName);
}
if ("DPS".equals(fMode)) {
int c = Float.compare(b.dps, a.dps);
return c != 0 ? c : a.displayName.compareToIgnoreCase(b.displayName);
}
if ("FLUX".equals(fMode)) {
int c = Float.compare(b.fluxPerSec, a.fluxPerSec);
return c != 0 ? c : a.displayName.compareToIgnoreCase(b.displayName);
}
if ("COST".equals(fMode)) {
int c = b.opCost - a.opCost;
return c != 0 ? c : a.displayName.compareToIgnoreCase(b.displayName);
}
if ("MOD".equals(fMode)) {
int c = a.modOrigin.compareToIgnoreCase(b.modOrigin);
return c != 0 ? c : a.displayName.compareToIgnoreCase(b.displayName);
}
if (a.groupIndex != b.groupIndex) return a.groupIndex - b.groupIndex;
return a.slotId.compareToIgnoreCase(b.slotId);
}
});
for (int i = 0; i < rows.size(); i++) {
WeaponDisplayRow r = (WeaponDisplayRow) rows.get(i);
String grpTag = (r.groupIndex > 0 && r.groupIndex < 90) ? ("[G" + r.groupIndex + " " + r.slotId + "] ") : ("[" + r.slotId + "] ");
String sizeType = (!r.sizeStr.isEmpty() || !r.typeStr.isEmpty()) ? (" (" + r.sizeStr + " " + r.typeStr + ")") : "";
String mountSuffix = !r.mountInfo.isEmpty() ? (" | " + r.mountInfo) : "";
String titre = grpTag + r.displayName + sizeType + mountSuffix + " [" + r.modOrigin + "]";
String dmgTag = getTagDegats(r.damageTypeStr);
String stats = r.opCost + " OP  |  " + dmgTag + "  |  DPS: " + Math.round(r.dps) + "  |  "
+ X1Localisation.tr("Range: ", "Portee : ") + r.range + "  |  Flux: " + Math.round(r.fluxPerSec) + "/s";
Color cArme = r.disponible ? getCouleurDegatsArme(r.damageTypeStr) : COL_MOD_ABSENT;
afficherLigneAvecIcone(tp, r.sprite, titre, stats, cArme, critereCol, r.spec, null);
}
}
private static int rangTailleArme(String s) {
if ("LARGE".equalsIgnoreCase(s)) return 3;
if ("MEDIUM".equalsIgnoreCase(s)) return 2;
if ("SMALL".equalsIgnoreCase(s)) return 1;
return 0;
}
private static String getTagDegats(String dt) {
if ("KINETIC".equalsIgnoreCase(dt)) return "(KIN)";
if ("HIGH_EXPLOSIVE".equalsIgnoreCase(dt)) return "(HE)";
if ("ENERGY".equalsIgnoreCase(dt)) return "(ENE)";
if ("FRAGMENTATION".equalsIgnoreCase(dt)) return "(FRAG)";
if ("MISSILE".equalsIgnoreCase(dt)) return "(MISSILE)";
return "(" + dt + ")";
}
public static void afficherSousOngletWings(TooltipMakerAPI tp, X1StructureArchive arc, FleetMemberAPI member) {
if (tp == null) return;
ajouterTitreSectionAere(tp, X1Localisation.tr("FIGHTER  WINGS  (BAYS)", "ESCADRILLES  (WINGS)"), Color.ORANGE, 12f);
List wingIds = new ArrayList();
if (member != null && member.getVariant() != null && member.getVariant().getFittedWings() != null) {
for (int i = 0; i < member.getVariant().getFittedWings().size(); i++) {
String w = (String) member.getVariant().getFittedWings().get(i);
if (w != null && !w.isEmpty()) wingIds.add(w);
}
} else if (arc != null && arc.wings != null) {
wingIds.addAll(arc.wings);
}
if (wingIds.isEmpty()) {
tp.addPara(X1Localisation.tr("   No fighter wing fitted.", "   Aucune escadrille equipee."), Color.GRAY, 4f);
return;
}
ajouterLexiqueWings(tp);
Map metaByIdx = new HashMap();
if (arc != null && arc.wingsMeta != null) {
for (int i = 0; i < arc.wingsMeta.size(); i++) {
X1WingArchiveMeta m = (X1WingArchiveMeta) arc.wingsMeta.get(i);
if (m != null) metaByIdx.put(Integer.valueOf(m.bayIndex), m);
}
}
for (int i = 0; i < wingIds.size(); i++) {
String fId = String.valueOf(wingIds.get(i));
if (X1ModChecker.existeDansJeu(fId, X1ModChecker.TYPE_FIGHTER)) {
FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(fId);
String modName = X1ModChecker.getNomModOrigineParType(fId, X1ModChecker.TYPE_FIGHTER);
String roleStr = fs.getRole() != null ? fs.getRole().name() : "FIGHTER";
String titre = "[Bay " + (i + 1) + "] " + fs.getWingName() + " (" + roleStr + " | x" + fs.getNumFighters() + ") [" + modName + "]";
String stats = Math.round(fs.getOpCost(null)) + " OP  |  " + X1Localisation.tr("Refit: ", "Remplacement : ") + Math.round(fs.getRefitTime()) + "s";
String sprite = (fs.getVariant() != null && fs.getVariant().getHullSpec() != null) ? fs.getVariant().getHullSpec().getSpriteName() : null;
afficherLigneAvecIcone(tp, sprite, titre, stats, X1RefitDetailHelper.getCouleurChasseur(roleStr), Color.WHITE, null, fs);
} else {
X1WingArchiveMeta m = (X1WingArchiveMeta) metaByIdx.get(Integer.valueOf(i));
String name = (m != null && !m.displayName.isEmpty()) ? m.displayName : fId;
String modOrigin = (m != null) ? resoudreNomModItem(m.modOrigin, fId) : resoudreNomModItem("", fId);
String roleStr = (m != null && !m.role.isEmpty()) ? m.role : "FIGHTER";
int op = (m != null) ? m.opCost : 0;
afficherLigneAvecIcone(tp, null,
"[Bay " + (i + 1) + "] " + name + " (" + roleStr + ") [" + modOrigin + "]",
op + " OP  |  " + X1Localisation.tr("Mod missing", "Mod absent"),
COL_MOD_ABSENT, Color.GRAY, null, null);
}
}
}
public static void afficherSousOngletHullmods(TooltipMakerAPI tp, X1StructureArchive arc, FleetMemberAPI member, float width) {
if (tp == null) return;
ajouterTitreSectionAere(tp, X1Localisation.tr("HULLMODS,  S-MODS  &  D-MODS", "HULLMODS,  S-MODS  &  D-MODS"), Color.CYAN, 12f);
HullSize hSize = HullSize.CRUISER;
if (member != null && member.getHullSpec() != null) {
hSize = member.getHullSpec().getHullSize();
} else if (arc != null && arc.hullId != null && X1ModChecker.existeDansJeu(arc.hullId, X1ModChecker.TYPE_HULL)) {
ShipHullSpecAPI hs = Global.getSettings().getHullSpec(arc.hullId);
if (hs != null) hSize = hs.getHullSize();
}
Set smodSet = new HashSet();
Set builtInSet = new HashSet();
List allIds = new ArrayList();
if (member != null && member.getVariant() != null) {
ShipVariantAPI v = member.getVariant();
if (v.getSMods() != null) smodSet.addAll(v.getSMods());
if (v.getHullSpec() != null && v.getHullSpec().getBuiltInMods() != null) builtInSet.addAll(v.getHullSpec().getBuiltInMods());
if (v.getHullMods() != null) {
for (String mId : v.getHullMods()) {
if (mId != null && !X1RefitModDetector.estHullmodAlteration(mId) && !allIds.contains(mId)) {
allIds.add(mId);
}
}
}
} else if (arc != null) {
if (arc.smods != null) smodSet.addAll(arc.smods);
if (arc.hullId != null && X1ModChecker.existeDansJeu(arc.hullId, X1ModChecker.TYPE_HULL)) {
ShipHullSpecAPI hs = Global.getSettings().getHullSpec(arc.hullId);
if (hs != null && hs.getBuiltInMods() != null) builtInSet.addAll(hs.getBuiltInMods());
}
if (arc.permaMods != null) {
for (int i = 0; i < arc.permaMods.size(); i++) {
String mId = String.valueOf(arc.permaMods.get(i));
if (!smodSet.contains(mId) && !X1RefitModDetector.estHullmodAlteration(mId) && !allIds.contains(mId)) {
allIds.add(mId);
}
}
}
if (arc.hullmods != null) {
for (int i = 0; i < arc.hullmods.size(); i++) {
String mId = String.valueOf(arc.hullmods.get(i));
if (!X1RefitModDetector.estHullmodAlteration(mId) && !allIds.contains(mId)) {
allIds.add(mId);
}
}
}
}
if (allIds.isEmpty() && smodSet.isEmpty()) {
tp.addPara(X1Localisation.tr("   No hullmod, S-Mod or D-Mod installed.", "   Aucun hullmod, S-Mod ni D-Mod installe."), Color.GRAY, 4f);
return;
}
for (Object sObj : smodSet) {
String sId = String.valueOf(sObj);
if (!allIds.contains(sId)) allIds.add(0, sId);
}
int shown = 0;
for (int i = 0; i < allIds.size(); i++) {
String mId = String.valueOf(allIds.get(i));
boolean isSMod = smodSet.contains(mId);
boolean isBuiltIn = builtInSet.contains(mId);
boolean isDMod = false;
if (X1ModChecker.existeDansJeu(mId, X1ModChecker.TYPE_HULLMOD)) {
HullModSpecAPI hm = Global.getSettings().getHullModSpec(mId);
if (hm != null) {
if (hm.isHiddenEverywhere()) continue;
isDMod = hm.hasTag("dmod");
String modName = X1ModChecker.getNomModOrigineParType(mId, X1ModChecker.TYPE_HULLMOD);
String tag = isSMod ? "S-Mod" : (isDMod ? "D-Mod" : (isBuiltIn ? "Built-In" : (hm.getCostFor(hSize) + " OP")));
Color cTitre = isSMod ? new Color(110, 245, 160) : (isDMod ? new Color(255, 110, 85) : Color.WHITE);
String statsDesc = X1RefitSkillHelper.extraireStatsHullmod(hm, hSize, member);
afficherLigneAvecIcone(tp, hm.getSpriteName(),
hm.getDisplayName() + " [" + modName + "]  -  " + tag,
statsDesc, cTitre, Color.LIGHT_GRAY, null, null);
shown++;
}
} else {
String lbl = resoudreLibelleHullmodArchive(mId, arc != null ? arc.hullmodsMeta : null);
String tag = isSMod ? "S-Mod" : (isBuiltIn ? "Built-In" : X1Localisation.tr("Mod missing", "Mod absent"));
afficherLigneAvecIcone(tp, null,
lbl + "  -  " + tag,
X1Localisation.tr("Hullmod from missing mod", "Hullmod d'un mod absent"),
COL_MOD_ABSENT, Color.GRAY, null, null);
shown++;
}
}
if (shown == 0) {
tp.addPara(X1Localisation.tr("   No visible hullmod, S-Mod or D-Mod.", "   Aucun hullmod, S-Mod ou D-Mod visible."), Color.GRAY, 4f);
}
}
    public static void afficherSousOngletAlterationsEtImplants(TooltipMakerAPI tp, X1StructureArchive arc, FleetMemberAPI member, float width) {
        if (tp == null) return;
        ajouterTitreSectionAere(tp, X1Localisation.tr("HULL  ALTERATIONS  &  CYBERNETIC  IMPLANTS", "ALTERATIONS  DE  COQUE  &  IMPLANTS  CYBERNETIQUES"), new Color(255, 210, 120), 12f);

        HullSize hSize = HullSize.CRUISER;
        if (member != null && member.getHullSpec() != null) {
            hSize = member.getHullSpec().getHullSize();
        }

        int totalCount = 0;

        List altIds = new ArrayList();
        if (member != null) {
            altIds.addAll(X1RefitModDetector.listerAlterationsVaisseau(member));
        } else if (arc != null) {
            if (arc.alterations != null) altIds.addAll(arc.alterations);
            if (arc.permaMods != null) {
                for (int i = 0; i < arc.permaMods.size(); i++) {
                    String m = String.valueOf(arc.permaMods.get(i));
                    if (X1RefitModDetector.estHullmodAlteration(m) && !altIds.contains(m)) altIds.add(m);
                }
            }
            if (arc.hullmods != null) {
                for (int i = 0; i < arc.hullmods.size(); i++) {
                    String m = String.valueOf(arc.hullmods.get(i));
                    if (X1RefitModDetector.estHullmodAlteration(m) && !altIds.contains(m)) altIds.add(m);
                }
            }
        }

        for (int i = 0; i < altIds.size(); i++) {
            String aId = String.valueOf(altIds.get(i));
            if (X1ModChecker.existeDansJeu(aId, X1ModChecker.TYPE_HULLMOD)) {
                HullModSpecAPI hm = Global.getSettings().getHullModSpec(aId);
                if (hm != null) {
                    String modName = X1ModChecker.getNomModOrigineParType(aId, X1ModChecker.TYPE_HULLMOD);
                    String statsDesc = X1RefitSkillHelper.extraireStatsHullmod(hm, hSize, member);
                    afficherLigneAvecIcone(tp, hm.getSpriteName(),
                            hm.getDisplayName() + " [" + modName + "]  -  " + X1Localisation.tr("Alteration", "Alteration"),
                            statsDesc, new Color(255, 210, 120), Color.LIGHT_GRAY, null, null);
                    totalCount++;
                }
            } else {
                String lbl = resoudreLibelleHullmodArchive(aId, arc != null ? arc.alterationsMeta : null);
                afficherLigneAvecIcone(tp, null,
                        lbl + "  -  " + X1Localisation.tr("Alteration (Missing Mod)", "Alteration (Mod absent)"),
                        "", COL_MOD_ABSENT, Color.GRAY, null, null);
                totalCount++;
            }
        }

        if (member != null) {
            PersonAPI cap = member.getCaptain();
            if (cap != null && !cap.isDefault() && !cap.isPlayer()) {
                List capImplants = X1RefitSkillHelper.detecterImplantsEtAugmentations(cap);
                for (int i = 0; i < capImplants.size(); i++) {
                    SkillLevelAPI sl = (SkillLevelAPI) capImplants.get(i);
                    SkillSpecAPI sp = sl.getSkill();
                    boolean isElite = sl.getLevel() >= 2f;
                    String modName = X1ModChecker.getNomModOrigineParType(sp.getId(), X1ModChecker.TYPE_SKILL);
                    String stats = X1RefitSkillHelper.extraireDescriptionTechniqueSkill(sp.getId(), isElite);
                    afficherLigneAvecIcone(tp, sp.getSpriteName(),
                            sp.getName() + " [" + modName + "]  -  " + X1Localisation.tr("Officer Implant", "Implant Officier") + (isElite ? " [ELITE]" : ""),
                            stats, new Color(130, 245, 185), Color.LIGHT_GRAY, null, null);
                    totalCount++;
                }
            }
            if (Global.getSector() != null && Global.getSector().getPlayerPerson() != null) {
                PersonAPI player = Global.getSector().getPlayerPerson();
                List cmdImplants = X1RefitSkillHelper.detecterImplantsEtAugmentations(player);
                for (int i = 0; i < cmdImplants.size(); i++) {
                    SkillLevelAPI sl = (SkillLevelAPI) cmdImplants.get(i);
                    SkillSpecAPI sp = sl.getSkill();
                    boolean isElite = sl.getLevel() >= 2f;
                    String modName = X1ModChecker.getNomModOrigineParType(sp.getId(), X1ModChecker.TYPE_SKILL);
                    String stats = X1RefitSkillHelper.extraireDescriptionTechniqueSkill(sp.getId(), isElite);
                    afficherLigneAvecIcone(tp, sp.getSpriteName(),
                            sp.getName() + " [" + modName + "]  -  " + X1Localisation.tr("Commander Implant", "Implant Commandant") + (isElite ? " [ELITE]" : ""),
                            stats, new Color(210, 175, 255), Color.LIGHT_GRAY, null, null);
                    totalCount++;
                }
            }
        } else if (arc != null) {
            if (arc.skillsMeta != null) {
                for (int i = 0; i < arc.skillsMeta.size(); i++) {
                    X1SkillArchiveMeta sm = (X1SkillArchiveMeta) arc.skillsMeta.get(i);
                    if (sm != null && X1RefitSkillHelper.estSkillImplantOuAugment(sm.skillId)) {
                        SkillSpecAPI sp = X1ModChecker.existeDansJeu(sm.skillId, X1ModChecker.TYPE_SKILL) ? Global.getSettings().getSkillSpec(sm.skillId) : null;
                        String name = sp != null ? sp.getName() : sm.displayName;
                        String modName = resoudreNomModItem(sm.modOrigin, sm.skillId);
                        String stats = X1RefitSkillHelper.extraireDescriptionTechniqueSkill(sm.skillId, sm.level >= 2);
                        afficherLigneAvecIcone(tp, sp != null ? sp.getSpriteName() : null,
                                name + " [" + modName + "]  -  " + X1Localisation.tr("Officer Implant", "Implant Officier"),
                                stats, new Color(130, 245, 185), Color.LIGHT_GRAY, null, null);
                        totalCount++;
                    }
                }
            }
            if (arc.commanderSkillsMeta != null) {
                for (int i = 0; i < arc.commanderSkillsMeta.size(); i++) {
                    X1SkillArchiveMeta sm = (X1SkillArchiveMeta) arc.commanderSkillsMeta.get(i);
                    if (sm != null && X1RefitSkillHelper.estSkillImplantOuAugment(sm.skillId)) {
                        SkillSpecAPI sp = X1ModChecker.existeDansJeu(sm.skillId, X1ModChecker.TYPE_SKILL) ? Global.getSettings().getSkillSpec(sm.skillId) : null;
                        String name = sp != null ? sp.getName() : sm.displayName;
                        String modName = resoudreNomModItem(sm.modOrigin, sm.skillId);
                        String stats = X1RefitSkillHelper.extraireDescriptionTechniqueSkill(sm.skillId, sm.level >= 2);
                        afficherLigneAvecIcone(tp, sp != null ? sp.getSpriteName() : null,
                                name + " [" + modName + "]  -  " + X1Localisation.tr("Commander Implant", "Implant Commandant"),
                                stats, new Color(210, 175, 255), Color.LIGHT_GRAY, null, null);
                        totalCount++;
                    }
                }
            }
        }

        if (totalCount == 0) {
            tp.addPara(X1Localisation.tr("   No hull alteration or cybernetic implant installed.", "   Aucune alteration de coque ni implant cybernetique installe."), Color.GRAY, 4f);
        }
    }

    public static void afficherSousOngletOfficier(TooltipMakerAPI tp, X1StructureArchive arc, FleetMemberAPI member, float width) {
        if (tp == null) return;
        if (member != null) {
            X1RefitSkillHelper.afficherOfficierVaisseau(tp, member.getCaptain());
        } else if (arc != null) {
            X1RefitSkillHelper.afficherOfficierArchive(tp, arc);
        }
    }

    public static void afficherProfilCommandant(TooltipMakerAPI tp, X1StructureArchive arc, float width) {
        if (tp == null) return;
        if (arc != null) {
            X1RefitSkillHelper.afficherCommandantArchive(tp, arc);
        } else {
            X1RefitSkillHelper.afficherCommandantActif(tp);
        }
    }

    public static void afficherSousOngletAnalyseComplete(TooltipMakerAPI tp, X1RefitState state, X1StructureArchive arc, FleetMemberAPI member, float width) {
        if (tp == null || state == null) return;
        X1RefitStatsCalc.TacticalStats st = (member != null)
                ? X1RefitStatsCalc.calculerStatsVaisseau(member)
                : X1RefitStatsCalc.calculerStatsArchive(arc, null);

        ajouterTitreSectionAere(tp, X1Localisation.tr("TACTICAL  &  LOGISTICS  AUDIT", "AUDIT  TACTIQUE  &  LOGISTIQUE"), new Color(120, 225, 255), 12f);

        tp.addPara(X1Localisation.trf(
                "Hull: %d (Base %d)  |  Armor: %d (Base %d)  |  Speed: %d (Base %d)",
                "Coque : %d (Base %d)  |  Blindage : %d (Base %d)  |  Vitesse : %d (Base %d)",
                Integer.valueOf(st.hull), Integer.valueOf(st.baseHull),
                Integer.valueOf(st.armor), Integer.valueOf(st.baseArmor),
                Integer.valueOf(st.topSpeed), Integer.valueOf(st.baseTopSpeed)
        ), Color.WHITE, 4f);

        tp.addPara(X1Localisation.trf(
                "Flux Dissipation: %d/s (Base %d)  |  Flux Capacity: %d (Base %d)  |  Full Vent: %.1fs",
                "Dissipation Flux : %d/s (Base %d)  |  Capacite Flux : %d (Base %d)  |  Vent Complet : %.1fs",
                Integer.valueOf(st.fluxDissipation), Integer.valueOf(st.baseFluxDissipation),
                Integer.valueOf(st.fluxCapacity), Integer.valueOf(st.baseFluxCapacity),
                Float.valueOf(st.fullVentSeconds)
        ), new Color(130, 210, 255), 4f);

        tp.addPara(X1Localisation.trf(
                "Burst DPS: %d (Base %d)  |  Sustained DPS: %d  |  Weapon Flux: %d/s  |  Weighted Range: %d",
"DPS Rafale : %d (Base %d)  |  DPS Soutenu : %d  |  Flux Armes : %d/s  |  Portee Ponderee : %d",
Integer.valueOf(st.totalDps), Integer.valueOf(st.baseTotalDps),
Integer.valueOf(st.sustainedDps), Integer.valueOf(st.weaponFluxPerSec),
Integer.valueOf(st.weightedRange)
), new Color(255, 195, 110), 4f);
tp.addPara(X1Localisation.trf(
"Burn: %d  |  Supplies/mo: %.1f  |  Fuel: %d (%.1f/LY)",
"Burn : %d  |  Supplies/mois : %.1f  |  Carburant : %d (%.1f/AL)",
Integer.valueOf(st.maxBurn), Float.valueOf(st.suppliesPerMonth),
Integer.valueOf(st.fuelCap), Float.valueOf(st.fuelPerLY)
) + X1Localisation.trf(
"  |  Cargo: %d  |  Crew: %d/%d",
"  |  Soute : %d  |  Equipage : %d/%d",
Integer.valueOf(st.cargoCap), Integer.valueOf(st.minCrew), Integer.valueOf(st.maxCrew)
), Color.LIGHT_GRAY, 4f);
if (st.modifierGains != null && !st.modifierGains.isEmpty()) {
ajouterTitreSectionAere(tp, X1Localisation.tr("ACTIVE  HULLMODS  &  SKILLS  BREAKDOWN", "DETAIL  HULLMODS  &  COMPETENCES  ACTIFS"), Color.CYAN, 16f);
for (int i = 0; i < st.modifierGains.size(); i++) {
X1RefitStatsCalc.ModifierSourceGain mg = (X1RefitStatsCalc.ModifierSourceGain) st.modifierGains.get(i);
String line = "[" + mg.sourceCategory + "] " + mg.name + (mg.summary != null && !mg.summary.isEmpty() ? ("  ->  " + mg.summary) : "");
tp.addPara(line, Color.WHITE, 2f);
}
}
}
    private static class ModDetailEntry {
        String id = "";
        String displayName = "";
        String typeTag = "";
        boolean existsInGame = true;
        boolean knownByPlayer = true;
    }

    private static class ModGroupBundle {
        String modName = "";
        List entries = new ArrayList();
        Set seenKeys = new HashSet();
        int countHulls = 0;
        int countWeapons = 0;
        int countWings = 0;
        int countHullmods = 0;
        int countAlts = 0;
        int countSkills = 0;
        boolean hasMissing = false;
        boolean hasUnknown = false;
    }

    public static void afficherModlist(TooltipMakerAPI tp, X1StructureArchive arc, FleetMemberAPI member) {
        if (tp == null) return;
        ajouterTitreSectionAere(tp, X1Localisation.tr("BUILD  MODLIST  &  AVAILABILITY", "MODLIST  DU  BUILD  &  DISPONIBILITE"), Color.CYAN, 12f);
        ajouterLexiqueModlist(tp);

        java.util.LinkedHashMap groups = new java.util.LinkedHashMap();

        if (member != null && member.getVariant() != null) {
            ShipVariantAPI v = member.getVariant();
            ShipHullSpecAPI hs = v.getHullSpec();
            if (hs != null) {
                String hId = hs.getHullId();
                String hMod = X1ModChecker.getNomModOrigineParType(hId, X1ModChecker.TYPE_HULL);
                boolean hKnown = estItemConnuJoueur(hId, X1ModChecker.TYPE_HULL);
                ajouterElementModGroup(groups, hMod, hId, hs.getHullName(), "HULL", X1Localisation.tr("HULL", "COQUE"), true, hKnown);
            }
            for (String sId : v.getFittedWeaponSlots()) {
                String wId = v.getWeaponId(sId);
                if (wId == null || wId.isEmpty()) continue;
                String wMod = X1ModChecker.getNomModOrigineParType(wId, X1ModChecker.TYPE_WEAPON);
                WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
                String wName = ws != null ? ws.getWeaponName() : wId;
                boolean wKnown = estItemConnuJoueur(wId, X1ModChecker.TYPE_WEAPON);
                ajouterElementModGroup(groups, wMod, wId, wName, "WEAPON", X1Localisation.tr("WEAPON", "ARME"), true, wKnown);
            }
            if (v.getFittedWings() != null) {
                for (int i = 0; i < v.getFittedWings().size(); i++) {
                    String fId = (String) v.getFittedWings().get(i);
                    if (fId == null || fId.isEmpty()) continue;
                    String fMod = X1ModChecker.getNomModOrigineParType(fId, X1ModChecker.TYPE_FIGHTER);
                    FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(fId);
                    String fName = fs != null ? fs.getWingName() : fId;
                    boolean fKnown = estItemConnuJoueur(fId, X1ModChecker.TYPE_FIGHTER);
                    ajouterElementModGroup(groups, fMod, fId, fName, "WING", "WING", true, fKnown);
                }
            }
            Set sMods = v.getSMods() != null ? new HashSet(v.getSMods()) : new HashSet();
            for (String hmId : v.getHullMods()) {
                if (hmId == null || hmId.isEmpty()) continue;
                HullModSpecAPI hm = Global.getSettings().getHullModSpec(hmId);
                if (hm != null && hm.isHiddenEverywhere()) continue;
                String hmMod = X1ModChecker.getNomModOrigineParType(hmId, X1ModChecker.TYPE_HULLMOD);
                String hmName = hm != null ? hm.getDisplayName() : hmId;
                boolean isAlt = X1RefitModDetector.estHullmodAlteration(hmId);
                String cat = isAlt ? "ALT" : "HULLMOD";
                String tag = isAlt ? "ALTERATION" : (sMods.contains(hmId) ? "S-MOD" : "HULLMOD");
                boolean hmKnown = estItemConnuJoueur(hmId, X1ModChecker.TYPE_HULLMOD);
                ajouterElementModGroup(groups, hmMod, hmId, hmName, cat, tag, true, hmKnown);
            }
            PersonAPI cap = member.getCaptain();
            if (cap != null && !cap.isDefault() && !cap.isPlayer() && cap.getStats() != null && cap.getStats().getSkillsCopy() != null) {
                for (int i = 0; i < cap.getStats().getSkillsCopy().size(); i++) {
                    SkillLevelAPI sl = (SkillLevelAPI) cap.getStats().getSkillsCopy().get(i);
                    if (sl == null || sl.getLevel() <= 0f || sl.getSkill() == null || sl.getSkill().isAptitudeEffect()) continue;
                    String skId = sl.getSkill().getId();
                    String skMod = X1ModChecker.getNomModOrigineParType(skId, X1ModChecker.TYPE_SKILL);
                    String tag = X1RefitSkillHelper.estSkillImplantOuAugment(skId) ? "IMPLANT" : "SKILL";
                    ajouterElementModGroup(groups, skMod, skId, sl.getSkill().getName(), "SKILL", tag, true, true);
                }
            }
        } else if (arc != null) {
            boolean hEx = X1ModChecker.existeDansJeu(arc.hullId, X1ModChecker.TYPE_HULL);
            String hMod = resoudreNomModItem(arc.hullModOrigin, arc.hullId);
            String hName = !arc.hullName.isEmpty() ? arc.hullName : arc.hullId;
            boolean hKnown = hEx && estItemConnuJoueur(arc.hullId, X1ModChecker.TYPE_HULL);
            ajouterElementModGroup(groups, hMod, arc.hullId, hName, "HULL", X1Localisation.tr("HULL", "COQUE"), hEx, hKnown);

            Map wMetaById = new HashMap();
            if (arc.armesMeta != null) {
                for (int i = 0; i < arc.armesMeta.size(); i++) {
                    X1ArmeArchiveMeta wm = (X1ArmeArchiveMeta) arc.armesMeta.get(i);
                    if (wm != null && wm.weaponId != null) wMetaById.put(wm.weaponId, wm);
                }
            }
            if (arc.armes != null) {
                for (Object val : arc.armes.values()) {
                    String wId = String.valueOf(val);
                    boolean ex = X1ModChecker.existeDansJeu(wId, X1ModChecker.TYPE_WEAPON);
                    X1ArmeArchiveMeta wm = (X1ArmeArchiveMeta) wMetaById.get(wId);
                    String savedWMod = (wm != null) ? wm.modOrigin : "";
                    String wMod = ex ? X1ModChecker.getNomModOrigineParType(wId, X1ModChecker.TYPE_WEAPON) : resoudreNomModItem(savedWMod, wId);
                    if (!ex && "Vanilla".equalsIgnoreCase(wMod)) wMod = X1Localisation.tr("Unknown External Mod", "Mod externe inconnu");
                    String wName = ex ? Global.getSettings().getWeaponSpec(wId).getWeaponName() : ((wm != null && !wm.displayName.isEmpty()) ? wm.displayName : wId);
                    boolean wKnown = ex && estItemConnuJoueur(wId, X1ModChecker.TYPE_WEAPON);
                    ajouterElementModGroup(groups, wMod, wId, wName, "WEAPON", X1Localisation.tr("WEAPON", "ARME"), ex, wKnown);
                }
            }
            Map fMetaById = new HashMap();
            if (arc.wingsMeta != null) {
                for (int i = 0; i < arc.wingsMeta.size(); i++) {
                    X1WingArchiveMeta fm = (X1WingArchiveMeta) arc.wingsMeta.get(i);
                    if (fm != null && fm.wingId != null) fMetaById.put(fm.wingId, fm);
                }
            }
            if (arc.wings != null) {
                for (int i = 0; i < arc.wings.size(); i++) {
                    String fId = String.valueOf(arc.wings.get(i));
                    boolean ex = X1ModChecker.existeDansJeu(fId, X1ModChecker.TYPE_FIGHTER);
                    X1WingArchiveMeta fm = (X1WingArchiveMeta) fMetaById.get(fId);
                    String savedFMod = (fm != null) ? fm.modOrigin : "";
                    String fMod = ex ? X1ModChecker.getNomModOrigineParType(fId, X1ModChecker.TYPE_FIGHTER) : resoudreNomModItem(savedFMod, fId);
                    if (!ex && "Vanilla".equalsIgnoreCase(fMod)) fMod = X1Localisation.tr("Unknown External Mod", "Mod externe inconnu");
                    String fName = ex ? Global.getSettings().getFighterWingSpec(fId).getWingName() : ((fm != null && !fm.displayName.isEmpty()) ? fm.displayName : fId);
                    boolean fKnown = ex && estItemConnuJoueur(fId, X1ModChecker.TYPE_FIGHTER);
                    ajouterElementModGroup(groups, fMod, fId, fName, "WING", "WING", ex, fKnown);
                }
            }
            Set sMods = arc.smods != null ? new HashSet(arc.smods) : new HashSet();
            List allHm = new ArrayList();
            if (arc.smods != null) allHm.addAll(arc.smods);
            if (arc.permaMods != null) {
                for (int i = 0; i < arc.permaMods.size(); i++) {
                    String m = String.valueOf(arc.permaMods.get(i));
                    if (!allHm.contains(m)) allHm.add(m);
                }
            }
            if (arc.hullmods != null) {
                for (int i = 0; i < arc.hullmods.size(); i++) {
                    String m = String.valueOf(arc.hullmods.get(i));
                    if (!allHm.contains(m)) allHm.add(m);
                }
            }
            if (arc.alterations != null) {
                for (int i = 0; i < arc.alterations.size(); i++) {
                    String m = String.valueOf(arc.alterations.get(i));
                    if (!allHm.contains(m)) allHm.add(m);
                }
            }
            for (int i = 0; i < allHm.size(); i++) {
                String hmId = String.valueOf(allHm.get(i));
                boolean ex = X1ModChecker.existeDansJeu(hmId, X1ModChecker.TYPE_HULLMOD);
                if (ex) {
                    HullModSpecAPI hm = Global.getSettings().getHullModSpec(hmId);
                    if (hm != null && hm.isHiddenEverywhere()) continue;
                }
                X1HullmodArchiveMeta hmm = trouverHullmodMeta(arc.hullmodsMeta, hmId);
                if (hmm == null) hmm = trouverHullmodMeta(arc.alterationsMeta, hmId);
                String savedHmMod = (hmm != null) ? hmm.modOrigin : "";
                String hmMod = ex ? X1ModChecker.getNomModOrigineParType(hmId, X1ModChecker.TYPE_HULLMOD) : resoudreNomModItem(savedHmMod, hmId);
                if (!ex && "Vanilla".equalsIgnoreCase(hmMod)) hmMod = X1Localisation.tr("Unknown External Mod", "Mod externe inconnu");
                String hmName = ex ? Global.getSettings().getHullModSpec(hmId).getDisplayName() : ((hmm != null && !hmm.displayName.isEmpty()) ? hmm.displayName : hmId);
                boolean isAlt = X1RefitModDetector.estHullmodAlteration(hmId);
                String cat = isAlt ? "ALT" : "HULLMOD";
                String tag = isAlt ? "ALTERATION" : (sMods.contains(hmId) ? "S-MOD" : "HULLMOD");
                boolean hmKnown = ex && estItemConnuJoueur(hmId, X1ModChecker.TYPE_HULLMOD);
                ajouterElementModGroup(groups, hmMod, hmId, hmName, cat, tag, ex, hmKnown);
            }
        }

        List orderedMods = new ArrayList(groups.values());
        Collections.sort(orderedMods, new Comparator() {
            public int compare(Object o1, Object o2) {
                ModGroupBundle a = (ModGroupBundle) o1;
                ModGroupBundle b = (ModGroupBundle) o2;
                int ra = a.hasMissing ? 0 : (a.hasUnknown ? 1 : ("Vanilla".equalsIgnoreCase(a.modName) ? 3 : 2));
                int rb = b.hasMissing ? 0 : (b.hasUnknown ? 1 : ("Vanilla".equalsIgnoreCase(b.modName) ? 3 : 2));
                if (ra != rb) return ra - rb;
                return a.modName.compareToIgnoreCase(b.modName);
            }
        });

        for (int i = 0; i < orderedMods.size(); i++) {
            ModGroupBundle g = (ModGroupBundle) orderedMods.get(i);
            Color cHeader = g.hasMissing ? COL_MOD_ABSENT : (g.hasUnknown ? COL_MOD_INCONNU : COL_MOD_DISPO);
            String summary = construireResumeModGroup(g);
            String headerLine = "• " + g.modName + (!summary.isEmpty() ? ("  —  " + summary) : "");
            tp.addPara(headerLine, cHeader, i == 0 ? 4f : 8f);
tp.setParaFont(Fonts.DEFAULT_SMALL);
for (int j = 0; j < g.entries.size(); j++) {
ModDetailEntry e = (ModDetailEntry) g.entries.get(j);
Color cItem = !e.existsInGame ? COL_MOD_ABSENT : (e.knownByPlayer ? COL_MOD_DISPO : COL_MOD_INCONNU);
tp.addPara("     -> " + e.displayName + " (" + e.typeTag + ")", cItem, 1f);
}
tp.setParaFontDefault();
}
}
    private static boolean estItemConnuJoueur(String itemId, int itemType) {
        if (itemId == null || itemId.isEmpty()) return true;
        try {
            if (Global.getSector() == null || Global.getSector().getPlayerFaction() == null) return true;
            if (X1ModChecker.TYPE_HULL == itemType) {
                return Global.getSector().getPlayerFaction().knowsShip(itemId);
            }
            if (X1ModChecker.TYPE_WEAPON == itemType) {
                return Global.getSector().getPlayerFaction().knowsWeapon(itemId);
            }
            if (X1ModChecker.TYPE_FIGHTER == itemType) {
                return Global.getSector().getPlayerFaction().knowsFighter(itemId);
            }
            if (X1ModChecker.TYPE_HULLMOD == itemType) {
                HullModSpecAPI hm = Global.getSettings().getHullModSpec(itemId);
                if (hm != null && (hm.isAlwaysUnlocked() || hm.hasTag("dmod"))) return true;
                return Global.getSector().getPlayerFaction().knowsHullMod(itemId);
            }
        } catch (Throwable ignored) {}
        return true;
    }
private static void ajouterElementModGroup(java.util.LinkedHashMap groups, String modName, String id, String displayName, String cat, String typeTag, boolean exists, boolean known) {
String keyMod = (modName != null && !modName.trim().isEmpty()) ? modName.trim() : "Vanilla";
ModGroupBundle g = (ModGroupBundle) groups.get(keyMod);
if (g == null) {
g = new ModGroupBundle();
g.modName = keyMod;
groups.put(keyMod, g);
}
if (!exists) g.hasMissing = true;
else if (!known) g.hasUnknown = true;
String uniq = cat + ":" + id;
if (g.seenKeys.contains(uniq)) return;
g.seenKeys.add(uniq);
if ("HULL".equals(cat)) g.countHulls++;
else if ("WEAPON".equals(cat)) g.countWeapons++;
else if ("WING".equals(cat)) g.countWings++;
else if ("HULLMOD".equals(cat)) g.countHullmods++;
else if ("ALT".equals(cat)) g.countAlts++;
else if ("SKILL".equals(cat)) g.countSkills++;
ModDetailEntry e = new ModDetailEntry();
e.id = id;
e.displayName = (displayName != null && !displayName.isEmpty()) ? displayName : id;
e.typeTag = typeTag;
e.existsInGame = exists;
e.knownByPlayer = known;
g.entries.add(e);
}
private static String construireResumeModGroup(ModGroupBundle g) {
List parts = new ArrayList();
if (g.countHulls > 0) parts.add(g.countHulls + (g.countHulls > 1 ? X1Localisation.tr(" hulls", " coques") : X1Localisation.tr(" hull", " coque")));
if (g.countWeapons > 0) parts.add(g.countWeapons + (g.countWeapons > 1 ? X1Localisation.tr(" weapons", " armes") : X1Localisation.tr(" weapon", " arme")));
if (g.countWings > 0) parts.add(g.countWings + (g.countWings > 1 ? " wings" : " wing"));
if (g.countHullmods > 0) parts.add(g.countHullmods + (g.countHullmods > 1 ? " hullmods" : " hullmod"));
if (g.countAlts > 0) parts.add(g.countAlts + (g.countAlts > 1 ? X1Localisation.tr(" alterations", " alterations") : X1Localisation.tr(" alteration", " alteration")));
if (g.countSkills > 0) parts.add(g.countSkills + (g.countSkills > 1 ? " skills" : " skill"));
StringBuilder sb = new StringBuilder();
for (int i = 0; i < parts.size(); i++) {
if (i > 0) sb.append(", ");
sb.append(parts.get(i));
}
return sb.toString();
}
public static String nettoyerDescriptionHullmod(HullModSpecAPI hm, HullSize hSize) {
return X1RefitSkillHelper.extraireStatsHullmod(hm, hSize, null);
}
public static String nettoyerDescriptionHullmod(HullModSpecAPI hm, HullSize hSize, FleetMemberAPI member) {
return X1RefitSkillHelper.extraireStatsHullmod(hm, hSize, member);
}
    public static String nettoyerDescriptionHullmod(HullModSpecAPI hm, HullSize hSize, String unusedTag) {
        return X1RefitSkillHelper.extraireStatsHullmod(hm, hSize, null);
    }

    public static String formaterLigneStatsArme(WeaponSpecAPI ws, com.fs.starfarer.api.combat.MutableShipStatsAPI stats) {
        if (ws == null) return "";
        int op = Math.round(ws.getOrdnancePointCost(null, stats));
        int rng = Math.round(ws.getMaxRange());
        float dps = ws.getDerivedStats() != null ? ws.getDerivedStats().getDps() : 0f;
        float flux = ws.getDerivedStats() != null ? ws.getDerivedStats().getFluxPerSecond() : 0f;
        String dmgStr = (ws.getType() == WeaponType.MISSILE) ? "MISSILE" : (ws.getDamageType() != null ? ws.getDamageType().name() : "OTHER");
        String tag = getTagDegats(dmgStr);
        return op + " OP  |  " + tag + "  |  DPS: " + Math.round(dps) + "  |  "
                + X1Localisation.tr("Range: ", "Portee : ") + rng + "  |  Flux: " + Math.round(flux) + "/s";
    }

    public static void ajouterFicheArmeAvecBadge(TooltipMakerAPI tp, String sprite, String ligne1, String ligne2, Color cTitre, Color cStats, String badgeText, Color badgeColor, String token) {
        if (tp == null) return;
        Color ct = (cTitre != null) ? cTitre : Color.WHITE;
        Color cs = (cStats != null) ? cStats : Color.LIGHT_GRAY;
        Color bc = (badgeColor != null) ? badgeColor : Color.CYAN;
        if (X1RefitDetailHelper.prechargerTexture(sprite)) {
            try {
                float imgH = (ligne2 != null && !ligne2.trim().isEmpty()) ? 34f : 26f;
                TooltipMakerAPI row = tp.beginImageWithText(sprite, imgH);
                LabelAPI l1 = row.addPara(ligne1, ct, 0f);
                if (l1 != null && badgeText != null && !badgeText.isEmpty() && ligne1.contains(badgeText)) {
                    l1.setHighlight(new String[]{badgeText});
                    l1.setHighlightColors(new Color[]{bc});
                }
                if (ligne2 != null && !ligne2.trim().isEmpty()) {
                    row.setParaFont(Fonts.DEFAULT_SMALL);
                    LabelAPI l2 = row.addPara(ligne2.trim(), Color.LIGHT_GRAY, 2f);
                    if (l2 != null && token != null && !token.isEmpty() && ligne2.contains(token)) {
                        l2.setHighlight(new String[]{token});
                        l2.setHighlightColors(new Color[]{cs});
                    }
                    row.setParaFontDefault();
                }
                tp.addImageWithText(5f);
                return;
            } catch (Throwable ignored) {}
        }
        tp.addPara("• " + ligne1, ct, 3f);
        if (ligne2 != null && !ligne2.trim().isEmpty()) {
            tp.setParaFont(Fonts.DEFAULT_SMALL);
            tp.addPara("   " + ligne2.trim(), Color.LIGHT_GRAY, 2f);
            tp.setParaFontDefault();
        }
    }
}
