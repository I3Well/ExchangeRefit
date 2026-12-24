package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI.SkillLevelAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.characters.SkillSpecAPI;
import com.fs.starfarer.api.combat.HullModEffect;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import java.awt.Color;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import org.lwjgl.opengl.GL11;

public class X1RefitSkillHelper {

    public static class OfficerTransferCheck {
        public boolean canTransfer = false;
        public boolean hasOfficer = false;
        public String officerName = "";
        public String reason = "";
    }

    public static OfficerTransferCheck evaluerTransferabiliteOfficier(FleetMemberAPI source, FleetMemberAPI cible) {
        OfficerTransferCheck res = new OfficerTransferCheck();
        if (source == null || cible == null || source == cible) {
            res.reason = X1Localisation.tr("Invalid source or target ship.", "Vaisseau source ou cible invalide.");
            return res;
        }

        if (source.getVariant() != null && !X1RefitDetailHelper.detecterModulesIAIntegres(source.getVariant()).isEmpty()) {
            PersonAPI cap = source.getCaptain();
            if (cap == null || cap.isDefault()) {
                res.reason = X1Localisation.tr(
                        "Integrated hull AI (Seraph / Dustkeeper) cannot be detached.",
                        "IA integree au chassis (Seraph / Dustkeeper) non detachable."
                );
                return res;
            }
        }

        PersonAPI srcCap = source.getCaptain();
        if (srcCap == null || srcCap.isDefault()) {
            res.reason = X1Localisation.tr("No officer assigned on source ship.", "Aucun officier assigne sur le vaisseau source.");
            return res;
        }

        res.hasOfficer = true;
        res.officerName = srcCap.getNameString();

        if (srcCap.isPlayer()) {
            res.reason = X1Localisation.tr("Commander cannot be transferred via refit.", "Le Commandant ne peut pas etre transfere via refit.");
            return res;
        }

        if (estOfficierUniqueOuProtege(srcCap)) {
            res.reason = X1Localisation.trf(
                    "%s is a unique/soulbound officer or AI (protected).",
                    "%s est un officier ou noyau IA unique/lie (protege).",
                    srcCap.getNameString()
            );
            return res;
        }

        PersonAPI dstCap = cible.getCaptain();
        if (dstCap != null && !dstCap.isDefault()) {
            if (dstCap.isPlayer()) {
                res.reason = X1Localisation.tr("Target ship is piloted by the Commander.", "Le vaisseau cible est pilote par le Commandant.");
                return res;
            }
            if (estOfficierUniqueOuProtege(dstCap)) {
                res.reason = X1Localisation.trf(
                        "Target officer %s is unique/protected and cannot be displaced.",
                        "L'officier cible %s est unique/protege et ne peut etre deplace.",
                        dstCap.getNameString()
                );
                return res;
            }
        }

        if (srcCap.isAICore()) {
            boolean targetIsAutomated = cible.getVariant() != null
                    && (cible.getVariant().hasHullMod("automated")
                        || !X1RefitDetailHelper.detecterModulesIAIntegres(cible.getVariant()).isEmpty());
            if (!targetIsAutomated) {
                res.reason = X1Localisation.tr(
                        "Target hull does not support AI Cores (requires Automated Ship).",
                        "La coque cible ne supporte pas les noyaux d'IA (requiert Automated Ship)."
                );
                return res;
            }
        } else {
            boolean targetIsAutomatedOnly = cible.getVariant() != null
                    && cible.getVariant().hasHullMod("automated");
            if (targetIsAutomatedOnly) {
                res.reason = X1Localisation.tr(
                        "Automated hull cannot be commanded by a human officer.",
                        "Une coque automatisee ne peut pas etre commandee par un officier humain."
                );
                return res;
            }
        }

        res.canTransfer = true;
        res.reason = X1Localisation.trf(
                "Ready to transfer %s to %s.",
                "Pret a transferer %s vers %s.",
                srcCap.getNameString(), cible.getShipName()
        );
        return res;
    }

    public static boolean estOfficierUniqueOuProtege(PersonAPI cap) {
        if (cap == null) return false;
        String idLow = cap.getId() != null ? cap.getId().toLowerCase() : "";
        String nameLow = cap.getNameString() != null ? cap.getNameString().toLowerCase() : "";

        if (idLow.contains("sierra") || idLow.contains("barrow") || idLow.contains("seraph")
                || idLow.contains("dustkeeper") || idLow.contains("courser") || idLow.contains("alviss")
                || idLow.contains("midnight") || idLow.contains("omega") || idLow.startsWith("sotf_")) {
            return true;
        }
        if (nameLow.contains("sierra") || nameLow.contains("seraph") || nameLow.contains("barrow")) {
            return true;
        }

        try {
            Set tags = cap.getTags();
            if (tags != null) {
                Iterator it = tags.iterator();
                while (it.hasNext()) {
                    Object tObj = it.next();
                    if (tObj == null) continue;
                    String tLow = tObj.toString().toLowerCase();
                    if (tLow.contains("unremovable") || tLow.contains("no_transfer") || tLow.contains("notransfer")
                            || tLow.contains("soulbound") || tLow.contains("unique") || tLow.contains("sotf")
                            || tLow.contains("dustkeeper")) {
                        return true;
                    }
                }
            }
            if (cap.getMemoryWithoutUpdate() != null) {
                if (cap.getMemoryWithoutUpdate().getBoolean("$unremovable")
                        || cap.getMemoryWithoutUpdate().getBoolean("$no_transfer")
                        || cap.getMemoryWithoutUpdate().getBoolean("$sotf_sierra")
                        || cap.getMemoryWithoutUpdate().getBoolean("$sotf_dustkeeper")) {
                    return true;
                }
            }
        } catch (Throwable ignored) {}

        return false;
    }

    private static final java.util.Map TECH_DESC = new java.util.HashMap();
    static {
        TECH_DESC.put("helmsmanship", "+15% top speed, +25% maneuverability, +50% zero-flux boost | Elite: +10% top speed");
        TECH_DESC.put("combat_endurance", "+25% peak operating time, -25% CR loss rate, +15% max CR | Elite: +50% repair rate, +25% hull/armor repair");
        TECH_DESC.put("impact_mitigation", "+50% armor damage reduction cap, -25% kinetic/HE armor damage | Elite: +25% maneuverability, +50% ramming resistance");
        TECH_DESC.put("damage_control", "-25% hull damage taken, -50% crew casualties, -50% weapon/engine disable time | Elite: +15% hull integrity");
        TECH_DESC.put("field_modulation", "-15% hard flux generated by shields, +15% shield raise/turn rate | Elite: -10% shield flux/damage");
        TECH_DESC.put("target_analysis", "+15% damage to hulls/armor/shields/weapons/engines | Elite: +15% damage vs destroyers/cruisers/capitals");
        TECH_DESC.put("systems_expertise", "+1 ship system charge, -33% system cooldown, +50% system range | Elite: +15% peak time, +25% vent speed");
        TECH_DESC.put("point_defense", "+50% point-defense weapon range & damage vs missiles/fighters | Elite: +200 range on non-beam PD weapons");
        TECH_DESC.put("energy_weapon_mastery", "+30% energy weapon damage at close range (scales down with range) | Elite: -10% energy weapon flux cost");
        TECH_DESC.put("ballistic_mastery", "+15% ballistic weapon damage & projectile speed | Elite: +10% ballistic rate of fire");
        String ordDesc = "+15% weapon turn rate & projectile speed, -25% weapon recoil | Elite: -15% flux generated by weapons";
        TECH_DESC.put("ordnance_experts", ordDesc);
        TECH_DESC.put("ordnance_expert", ordDesc);
        TECH_DESC.put("polarized_armor", "+50% effective armor for damage reduction while shields are down/fluxed | Elite: -25% EMP damage taken");
        TECH_DESC.put("missile_specialization", "+50% missile ammo, +20% missile speed & maneuverability | Elite: +25% missile rate of fire & +15% damage");
        TECH_DESC.put("gunnery_implants", "-25% weapon recoil, +15% weapon turn rate, +15% target leading | Elite: +10% ECM rating");
        TECH_DESC.put("electronic_warfare", "+15% ECM rating (reduces enemy weapon range) | Elite: +5% ship top speed");
        TECH_DESC.put("crew_training", "+15% combat readiness for all ships in fleet | Elite: +5% max CR");
        TECH_DESC.put("officer_training", "+1 max officer level | Elite: +10% XP gain");
        TECH_DESC.put("tactical_drills", "+5% weapon damage for all ships in fleet | Elite: +5% damage vs stations");
        TECH_DESC.put("coordinated_maneuvers", "+20% nav rating (fleet speed bonus in combat) | Elite: +10% command point recovery");
TECH_DESC.put("wolfpack_tactics", "+20% damage to larger ships for frigates/destroyers | Elite: +15% peak time on frigates/destroyers");
TECH_DESC.put("carrier_group", "-20% fighter replacement time | Elite: +10% fighter speed & damage");
TECH_DESC.put("fighter_uplink", "+15% fighter top speed & target leading | Elite: +15% fighter damage");
TECH_DESC.put("support_doctrine", "Grants Helmsmanship, Damage Control & Ordnance Experts to unofficered ships");
TECH_DESC.put("bulk_transport", "+20% cargo & fuel capacity, +1 burn level for civilian/logistics ships");
TECH_DESC.put("salvaging", "+50% post-battle & debris salvage yield, -50% survey machinery/supplies cost");
TECH_DESC.put("navigation", "+1 fleet burn level, -25% terrain/storm slowdowns and CR loss");
TECH_DESC.put("sensors", "+25% fleet sensor range, -25% fleet sensor profile");
TECH_DESC.put("industrial_planning", "+10% colony income & production capacity, -20% ship maintenance supply cost");
TECH_DESC.put("makeshift_equipment", "-25% monthly supply consumption for ship maintenance");
TECH_DESC.put("containment_procedures", "-25% fuel consumption, +50% fuel capacity");
TECH_DESC.put("hull_restoration", "Gradually repairs D-mods over time, +15% hull recovery chance after battle");
TECH_DESC.put("phase_corps", "+25% peak time & -25% CR deploy cost for phase ships, +15% phase coil cooldown");
TECH_DESC.put("flux_regulation", "+10% flux capacity & dissipation for all ships in fleet");
TECH_DESC.put("cybernetic_augmentation", "+1 max elite skills for officers, +10% combat readiness & peak time");
TECH_DESC.put("neural_link", "Allows instant neural transfer between two neural-linked ships in combat");
TECH_DESC.put("automated_ships", "Allows recovery and deployment of automated AI ships in player fleet");
}
public static boolean estSkillImplantOuAugment(String skillId) {
if (skillId == null || skillId.trim().isEmpty()) return false;
String idLow = skillId.toLowerCase().trim();
if ("gunnery_implants".equals(idLow) || "cybernetic_augmentation".equals(idLow) || "neural_link".equals(idLow)) {
return false;
}
String modOrigin = X1ModChecker.getNomModOrigineParType(skillId, X1ModChecker.TYPE_SKILL);
if ("Vanilla".equalsIgnoreCase(modOrigin)) return false;
if (idLow.contains("cyber") || idLow.contains("augment") || idLow.contains("implant")
|| idLow.contains("neural") || idLow.contains("bionic") || idLow.contains("aotd_")) {
return true;
}
try {
SkillSpecAPI spec = Global.getSettings().getSkillSpec(skillId);
if (spec != null) {
if (spec.isAptitudeEffect()) return false;
String aptLow = (spec.getGoverningAptitudeId() != null) ? spec.getGoverningAptitudeId().toLowerCase() : "";
if (aptLow.contains("cyber") || aptLow.contains("augment") || !spec.isCombatOfficerSkill()) {
return true;
}
}
} catch (Throwable t) {}
return false;
}
public static java.util.List detecterImplantsEtAugmentations(PersonAPI person) {
java.util.List found = new java.util.ArrayList();
if (person == null || person.getStats() == null) return found;
java.util.List skills = person.getStats().getSkillsCopy();
if (skills == null) return found;
for (int i = 0; i != skills.size(); i++) {
SkillLevelAPI sl = (SkillLevelAPI) skills.get(i);
if (sl == null || sl.getLevel() == 0f || sl.getSkill() == null) continue;
SkillSpecAPI spec = sl.getSkill();
if (spec.isAptitudeEffect()) continue;
if (estSkillImplantOuAugment(spec.getId())) {
found.add(sl);
}
}
return found;
}
public static String extraireDescriptionTechniqueSkill(String sId, boolean isElite) {
if (sId == null || sId.isEmpty()) return "";
String tech = (String) TECH_DESC.get(sId);
if (tech != null) {
if (!isElite && tech.contains("| Elite:")) return tech.substring(0, tech.indexOf("| Elite:")).trim();
return tech;
}
try {
SkillSpecAPI sp = Global.getSettings().getSkillSpec(sId);
if (sp != null) {
String scope = (sp.getScopeStr() != null && !sp.getScopeStr().trim().isEmpty())
? (" [" + sp.getScopeStr().trim() + "]") : "";
if (sp.getDescription() != null && !sp.getDescription().trim().isEmpty()) {
return sp.getDescription().replace("\r", " ").replace("\n", " ").trim() + scope;
}
}
} catch (Throwable t) {}
return X1Localisation.tr("Active mod effect (", "Effet modde actif (") + sId + ")";
}
public static String extraireStatsHullmod(HullModSpecAPI hm, HullSize hSize, FleetMemberAPI member) {
if (hm == null) return "";
try {
String raw = hm.getDescription(hSize);
HullModEffect eff = hm.getEffect();
if (raw != null && !raw.trim().isEmpty() && !raw.toLowerCase().contains("tooltip created in script")) {
String resolved = raw;
if (eff != null && resolved.contains("%s")) {
for (int idx = 0; idx < 10 && resolved.contains("%s"); idx++) {
String param = eff.getDescriptionParam(idx, hSize);
if (param == null) param = "?";
int pos = resolved.indexOf("%s");
resolved = resolved.substring(0, pos) + param + resolved.substring(pos + 2);
}
}
resolved = resolved.replace("%%", "%").replace("\r", " ").replace("\n", " ").trim();
while (resolved.contains("  ")) {
resolved = resolved.replace("  ", " ");
}
return resolved;
}
        } catch (Throwable ignored) {}
        return "";
    }
public static void afficherCommandantActif(TooltipMakerAPI tp) {
if (tp == null) return;
X1RefitWorkshopBuilder.ajouterSousTitreTransparent(tp,
X1Localisation.tr("ACTIVE  COMMANDER  SKILL  TREE  &  STATS  (READ-ONLY)", "ARBRE  DE  COMPETENCES  &  STATS  DU  COMMANDANT  (LECTURE  SEULE)"),
new Color(255, 220, 120), 8f);
tp.addSpacer(14f);
if (Global.getSector() == null || Global.getSector().getPlayerPerson() == null) return;
PersonAPI player = Global.getSector().getPlayerPerson();
afficherDetailPersonnage(tp, player, true);
}
public static void afficherCommandantArchive(TooltipMakerAPI tp, X1StructureArchive arc) {
if (tp == null || arc == null) return;
X1RefitWorkshopBuilder.ajouterSousTitreTransparent(tp,
X1Localisation.tr("ARCHIVED  COMMANDER  PROFILE  &  STATS  (READ-ONLY)", "PROFIL  COMMANDANT  &  STATS  DE  L'ARCHIVE  (LECTURE  SEULE)"),
new Color(255, 220, 120), 8f);
tp.addSpacer(14f);
tp.setParaFont(Fonts.DEFAULT_SMALL);
String lvlTxt = (arc.commanderLevel > 0) ? (" (Level " + arc.commanderLevel + ")") : "";
tp.addPara(X1Localisation.tr("   Archive Author / Commander: ", "   Auteur / Commandant de l'Archive : ") + arc.commander + lvlTxt, Color.CYAN, 4f);
tp.setParaFontDefault();
if (arc.commanderSkillsMeta == null || arc.commanderSkillsMeta.isEmpty()) {
tp.setParaFont(Fonts.DEFAULT_SMALL);
tp.addPara(X1Localisation.tr("   No commander skill tree recorded in this older archive.", "   Aucun arbre de competences commandant enregistre dans cette ancienne archive."), Color.GRAY, 8f);
tp.setParaFontDefault();
return;
}
PersonAPI currentPlayer = (Global.getSector() != null) ? Global.getSector().getPlayerPerson() : null;
java.util.Set mySkills = new java.util.HashSet();
if (currentPlayer != null && currentPlayer.getStats() != null) {
java.util.List list = currentPlayer.getStats().getSkillsCopy();
for (int i = 0; i != list.size(); i++) {
SkillLevelAPI sl = (SkillLevelAPI) list.get(i);
if (sl != null && sl.getLevel() > 0f && sl.getSkill() != null) mySkills.add(sl.getSkill().getId());
}
}
int count = 0;
for (int i = 0; i != arc.commanderSkillsMeta.size(); i++) {
X1SkillArchiveMeta sm = (X1SkillArchiveMeta) arc.commanderSkillsMeta.get(i);
if (sm == null || sm.skillId == null) continue;
count++;
SkillSpecAPI spec = null;
try { spec = Global.getSettings().getSkillSpec(sm.skillId); } catch (Throwable t) {}
String modOrigin = X1ModChecker.getNomModOrigineParType(sm.skillId, X1ModChecker.TYPE_SKILL);
boolean isAug = (spec != null && !spec.isCombatOfficerSkill() && !"Vanilla".equalsIgnoreCase(modOrigin));
boolean playerHasIt = mySkills.contains(sm.skillId);
String statusPrefix = playerHasIt ? "[OK] " : "[MISSING] ";
afficherLigneSkillTechnique(tp, sm.skillId, statusPrefix + ((spec != null) ? spec.getName() : sm.displayName),
(spec != null) ? spec.getSpriteName() : "", sm.level == 2, isAug);
}
if (count == 0) {
tp.setParaFont(Fonts.DEFAULT_SMALL);
tp.addPara(X1Localisation.tr("   No active skill recorded.", "   Aucune competence active enregistree."), Color.GRAY, 6f);
tp.setParaFontDefault();
}
}
    public static void afficherOfficierVaisseau(TooltipMakerAPI tp, PersonAPI cap) {
        if (tp == null) return;
        X1RefitWorkshopBuilder.ajouterSousTitreTransparent(tp, X1Localisation.tr("OFFICER  PROFILE  &  TECHNICAL  SKILLS", "PROFIL  &  COMPETENCES  TECHNIQUES  DE  L'OFFICIER"), Color.YELLOW, 8f);
        tp.addSpacer(14f);
        if (cap == null || cap.isDefault()) {
            tp.setParaFont(Fonts.DEFAULT_SMALL);
            tp.addPara(X1Localisation.tr("   No officer or AI core assigned to this ship.", "   Aucun officier ou noyau IA assigne a ce vaisseau."), Color.GRAY, 6f);
            tp.setParaFontDefault();
            return;
        }
        if (cap.isPlayer()) {
            tp.setParaFont(Fonts.DEFAULT_SMALL);
            tp.addPara(X1Localisation.tr(
                    "   Piloted directly by the Commander (" + cap.getNameString() + "). See Commander section below.",
                    "   Pilote directement par le Commandant (" + cap.getNameString() + "). Voir la section Commandant ci-dessous."
            ), Color.CYAN, 6f);
            tp.setParaFontDefault();
            return;
        }
        afficherDetailPersonnage(tp, cap, false);
    }

    private static void afficherDetailPersonnage(TooltipMakerAPI tp, PersonAPI cap, boolean includeCommanderSkills) {
        tp.setParaFont(Fonts.DEFAULT_SMALL);
        String pers = cap.getPersonalityAPI() != null ? cap.getPersonalityAPI().getDisplayName() : "Standard";
        int lvl = cap.getStats() != null ? cap.getStats().getLevel() : 1;
        String protTag = estOfficierUniqueOuProtege(cap) ? X1Localisation.tr("  |  [PROTECTED / UNIQUE]", "  |  [PROTEGE / UNIQUE]") : "";
        tp.addPara(X1Localisation.tr("   Identity: ", "   Identite : ") + cap.getNameString()
                + X1Localisation.tr("  |  Level: ", "  |  Niveau : ") + lvl
                + X1Localisation.tr("  |  Personality: ", "  |  Personnalite : ") + pers + protTag, cap.isAICore() ? Color.ORANGE : Color.CYAN, 6f);
        tp.setParaFontDefault();
        if (cap.getStats() == null) return;
        java.util.List skills = cap.getStats().getSkillsCopy();
        java.util.Set seen = new java.util.HashSet();
        int count = 0;
        for (int i = 0; i != skills.size(); i++) {
            SkillLevelAPI sl = (SkillLevelAPI) skills.get(i);
            if (sl.getLevel() == 0f || sl.getSkill() == null) continue;
            SkillSpecAPI spec = sl.getSkill();
            if (spec.isAptitudeEffect()) continue;
            if (estSkillImplantOuAugment(spec.getId())) continue;
            if (!includeCommanderSkills && !spec.isCombatOfficerSkill()) continue;
            if (seen.contains(spec.getId())) continue;
            seen.add(spec.getId());
            count++;
            afficherLigneSkillTechnique(tp, spec.getId(), spec.getName(), spec.getSpriteName(), Math.round(sl.getLevel()) == 2, false);
        }
        if (count == 0) {
            tp.setParaFont(Fonts.DEFAULT_SMALL);
            tp.addPara(X1Localisation.tr("   No active combat skill.", "   Aucune competence de combat active."), Color.GRAY, 6f);
            tp.setParaFontDefault();
        }
    }

    public static void afficherOfficierArchive(TooltipMakerAPI tp, X1StructureArchive arc) {
        if (tp == null || arc == null) return;
        X1RefitWorkshopBuilder.ajouterSousTitreTransparent(tp, X1Localisation.tr("ARCHIVED  OFFICER  PROFILE  &  SKILLS", "PROFIL  &  COMPETENCES  TECHNIQUES  ARCHIVEES"), Color.YELLOW, 8f);
        tp.addSpacer(14f);
        tp.setParaFont(Fonts.DEFAULT_SMALL);
        if (arc.officier == null || arc.officier.isEmpty() || "Aucun".equals(arc.officier) || "No Officer Assigned".equals(arc.officier)) {
            tp.addPara(X1Localisation.tr("   No officer recorded in this archive.", "   Aucun officier enregistre dans cette archive."), Color.GRAY, 6f);
            tp.setParaFontDefault();
            return;
        }
        tp.addPara(X1Localisation.tr("   Identity: ", "   Identite : ") + arc.officier + arc.niveau + X1Localisation.tr("  |  Personality: ", "  |  Personnalite : ") + arc.personality, arc.isAI ? Color.ORANGE : Color.CYAN, 6f);
        tp.setParaFontDefault();
        java.util.Set seen = new java.util.HashSet();
        int count = 0;
        if (arc.skillsMeta != null && !arc.skillsMeta.isEmpty()) {
            for (int i = 0; i != arc.skillsMeta.size(); i++) {
                X1SkillArchiveMeta sm = (X1SkillArchiveMeta) arc.skillsMeta.get(i);
                if (sm == null || sm.skillId == null || seen.contains(sm.skillId)) continue;
                seen.add(sm.skillId);
                count++;
                SkillSpecAPI spec = null;
                try { spec = Global.getSettings().getSkillSpec(sm.skillId); } catch (Throwable t) {}
                boolean isAug = estSkillImplantOuAugment(sm.skillId);
                afficherLigneSkillTechnique(tp, sm.skillId, (spec != null) ? spec.getName() : sm.displayName, (spec != null) ? spec.getSpriteName() : "", sm.level == 2, isAug);
            }
        } else if (arc.competences != null) {
            for (int i = 0; i != arc.competences.size(); i++) {
                String raw = (String) arc.competences.get(i);
                String sId = raw;
                float lvl = 1f;
                int sep = raw.lastIndexOf("-") != -1 ? raw.lastIndexOf("-") : raw.lastIndexOf(":");
                if (sep != -1) { sId = raw.substring(0, sep).trim(); lvl = parseFloatSafe(raw.substring(sep + 1)); }
                if (seen.contains(sId)) continue;
                seen.add(sId);
                count++;
                SkillSpecAPI spec = null;
                try { spec = Global.getSettings().getSkillSpec(sId); } catch (Throwable t) {}
                afficherLigneSkillTechnique(tp, sId, (spec != null) ? spec.getName() : sId, (spec != null) ? spec.getSpriteName() : "", Math.round(lvl) == 2, false);
            }
        }
        if (count == 0) {
            tp.setParaFont(Fonts.DEFAULT_SMALL);
            tp.addPara(X1Localisation.tr("   No detailed skill in archive.", "   Aucune competence detaillee dans l'archive."), Color.GRAY, 6f);
            tp.setParaFontDefault();
        }
    }

    private static void afficherLigneSkillTechnique(TooltipMakerAPI tp, String sId, String sName, String spriteName, boolean isElite, boolean isAugment) {
        String icon = (spriteName != null && !spriteName.isEmpty()) ? spriteName : "graphics/icons/skills/helmsmanship.png";
        try { Global.getSettings().loadTexture(icon); } catch (Throwable t) {}
        String scopeInfo = "";
        try {
            SkillSpecAPI sp = Global.getSettings().getSkillSpec(sId);
            if (sp != null && sp.getScopeStr() != null && !sp.getScopeStr().trim().isEmpty()) scopeInfo = " (" + sp.getScopeStr().trim() + ")";
        } catch (Throwable t) {}
        String finalDesc = extraireDescriptionTechniqueSkill(sId, isElite);
        float cardW = 685f;
        float cardH = (isElite || finalDesc.length() != 0) ? 46f : 38f;
        CustomPanelAPI card = Global.getSettings().createCustom(cardW, cardH, null);
        CustomPanelAPI iconBox = card.createCustomPanel(34f, 34f, new SkillIconPlugin(icon, isElite));
        card.addComponent(iconBox).inTL(2f, 2f);
        TooltipMakerAPI txtTp = card.createUIElement(cardW - 46f, cardH, false);
        txtTp.setParaFont(Fonts.DEFAULT_SMALL);
        String modName = X1ModChecker.getNomModOrigineParType(sId, X1ModChecker.TYPE_SKILL);
        String originTag = (isAugment || !"Vanilla".equals(modName)) ? (" [" + modName + "]") : "";
        if (isElite) {
            LabelAPI lbl = txtTp.addPara(sName + originTag + scopeInfo + "  [ELITE]", new Color(255, 215, 0), 1f);
            lbl.setHighlight("[ELITE]");
            lbl.setHighlightColors(new Color(95, 245, 145));
        } else {
            txtTp.addPara(sName + originTag + scopeInfo + (isAugment ? "  [IMPLANT / AUGMENT]" : "  [STANDARD]"), isAugment ? new Color(130, 245, 185) : Color.WHITE, 1f);
        }
        LabelAPI dLbl = txtTp.addPara(finalDesc, isAugment ? new Color(180, 235, 255) : new Color(150, 230, 185), 2f);
        if (isElite && finalDesc.contains("Elite:")) {
            dLbl.setHighlight("Elite:");
            dLbl.setHighlightColors(new Color(255, 215, 0));
        }
        txtTp.setParaFontDefault();
        card.addUIElement(txtTp).inTL(42f, 1f);
        tp.addCustom(card, 6f);
    }

    private static float parseFloatSafe(String s) {
        try { return Float.parseFloat(s.trim()); } catch (Throwable t) { return 1f; }
    }

    private static class SkillIconPlugin implements CustomUIPanelPlugin {
        private PositionAPI pos;
        private SpriteAPI sprite;
        private boolean isElite;
        public SkillIconPlugin(String iconPath, boolean isElite) {
            this.isElite = isElite;
            try { this.sprite = Global.getSettings().getSprite(iconPath); } catch (Throwable t) {}
        }
        public void positionChanged(PositionAPI p) { this.pos = p; }
        public void renderBelow(float alpha) {
            if (pos == null) return;
            float x = pos.getX(), y = pos.getY(), w = pos.getWidth(), h = pos.getHeight();
            if (sprite != null) {
                sprite.setSize(w - 4f, h - 4f);
                sprite.setAlphaMult(alpha);
                sprite.render(x + 2f, y + 2f);
            }
            if (isElite) {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glColor4f(85f / 255f, 245f / 255f, 140f / 255f, 0.95f * alpha);
                GL11.glLineWidth(2.0f);
                GL11.glBegin(GL11.GL_LINE_LOOP);
                GL11.glVertex2f(x, y); GL11.glVertex2f(x + w, y); GL11.glVertex2f(x + w, y + h); GL11.glVertex2f(x, y + h);
                GL11.glEnd();
                GL11.glColor4f(255f / 255f, 215f / 255f, 65f / 255f, 0.85f * alpha);
                GL11.glLineWidth(1.2f);
GL11.glBegin(GL11.GL_LINE_LOOP);
GL11.glVertex2f(x + 2f, y + 2f); GL11.glVertex2f(x + w - 2f, y + 2f); GL11.glVertex2f(x + w - 2f, y + h - 2f); GL11.glVertex2f(x + 2f, y + h - 2f);
GL11.glEnd();
}
}
public void render(float alpha) {}
public void advance(float amount) {}
public void processInput(java.util.List events) {}
public void buttonPressed(Object buttonId) {}
}
}