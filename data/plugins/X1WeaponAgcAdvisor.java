package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.ModSpecAPI;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI.SkillLevelAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.ShieldAPI.ShieldType;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.combat.WeaponAPI.AIHints;
import com.fs.starfarer.api.combat.WeaponAPI.WeaponType;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.WeaponGroupSpec;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.CutStyle;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import java.awt.Color;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class X1WeaponAgcAdvisor {

    private static Boolean cachedAgcInstalled = null;

    public static boolean isAgcModInstalled() {
        if (X1Plugin.HAS_AGC) return true;
        if (cachedAgcInstalled != null && cachedAgcInstalled.booleanValue()) return true;
        try {
            if (Global.getSettings() != null && Global.getSettings().getModManager() != null) {
                List enabled = Global.getSettings().getModManager().getEnabledModsCopy();
                if (enabled != null) {
                    for (int i = 0; i < enabled.size(); i++) {
                        ModSpecAPI ms = (ModSpecAPI) enabled.get(i);
                        if (ms == null) continue;
                        String id = ms.getId() != null ? ms.getId().toLowerCase() : "";
                        String name = ms.getName() != null ? ms.getName().toLowerCase() : "";
                        if (id.contains("gunnery") || id.contains("agc") || id.contains("firecontrol")
                                || name.contains("gunnery") || name.contains("advanced gunnery")) {
                            cachedAgcInstalled = Boolean.TRUE;
                            return true;
                        }
                    }
                }
            }
            Class.forName("com.fs.starfarer.api.impl.campaign.rulecmd.AGC_ShowUI");
            cachedAgcInstalled = Boolean.TRUE;
            return true;
        } catch (Throwable t) {}
        cachedAgcInstalled = Boolean.FALSE;
        return false;
    }

    public static void ajouterBoutonBasculeAGC(TooltipMakerAPI tp, X1RefitState state, float width, float padTop) {
        if (tp == null || state == null) return;
        boolean agcAvailable = isAgcModInstalled()
                || (state.leftShip != null && X1RefitModDetector.aReglageAGC(state.leftShip))
                || (state.targetShip != null && X1RefitModDetector.aReglageAGC(state.targetShip));
        if (!agcAvailable) return;

        boolean on = state.showWeaponAgcAdvice;
        String label = on
                ? X1Localisation.tr("AGC Observer : ON", "Observateur AGC : ON")
                : X1Localisation.tr("AGC Observer : OFF", "Observateur AGC : OFF");
        Color txtCol = on ? new Color(130, 245, 185) : Color.LIGHT_GRAY;
        Color bgCol = on ? new Color(20, 72, 52) : new Color(20, 32, 46);
        tp.addButton(label, "TOGGLE_AGC_ADVICE", txtCol, bgCol, Alignment.MID, CutStyle.C2_MENU, width, 24f, padTop);
    }

    public static void afficherSyntheseAGC(TooltipMakerAPI tp, X1RefitState state, FleetMemberAPI member, X1StructureArchive arc) {
        if (tp == null || state == null || !state.showWeaponAgcAdvice) return;
        if (member == null && arc == null) return;

        AgcSynthesis syn = (member != null) ? analyserPourVaisseau(member) : analyserPourArchive(arc);

        X1RefitWorkshopBuilder.ajouterSousTitreTransparent(
                tp,
                X1Localisation.tr("AGC OBSERVER (SUGGESTED TRACKS)", "OBSERVATEUR AGC (PISTES D'OPTIMISATION)"),
                new Color(130, 245, 185),
                12f
        );
        tp.setParaFont(Fonts.DEFAULT_SMALL);
        tp.addPara("  " + syn.contextLine, Color.CYAN, 3f);

        if (syn.tracks.isEmpty()) {
            tp.addPara(X1Localisation.tr(
                    "  - No weapon group or armed weapon detected to generate AGC tracks.",
                    "  - Aucun groupe d'armes ou armement actif detecte pour generer des pistes AGC."
            ), Color.GRAY, 4f);
            tp.setParaFontDefault();
            return;
        }

        for (int i = 0; i < syn.tracks.size(); i++) {
            AgcTrack trk = (AgcTrack) syn.tracks.get(i);
            tp.addPara("  • " + trk.header, trk.isWarning ? new Color(255, 195, 90) : Color.WHITE, 5f);
            if (!trk.actionLine.isEmpty()) {
                tp.addPara("     -> " + trk.actionLine, new Color(130, 245, 185), 2f);
            }
            if (!trk.reasonLine.isEmpty()) {
                tp.addPara("     " + trk.reasonLine, Color.LIGHT_GRAY, 1f);
            }
        }
        tp.setParaFontDefault();
    }

    public static List genererRappelResumeAGC(X1RefitState state, FleetMemberAPI member, X1StructureArchive arc) {
        List tips = new ArrayList();
        if (state == null || (member == null && arc == null)) return tips;
        boolean agcAvailable = isAgcModInstalled()
                || (member != null && X1RefitModDetector.aReglageAGC(member))
                || (arc != null && X1RefitModDetector.aArchiveAGC(arc));
        if (!agcAvailable) return tips;

        if (!state.showWeaponAgcAdvice) {
            tips.add(X1Localisation.tr(
                    "[AGC Observer: OFF] Toggle 'AGC Observer' ON in '1. FULL' or '3. WEAPONS' to display group-by-group firing tracks here.",
                    "[Observateur AGC : OFF] Active le bouton 'Observateur AGC' dans '1. COMPLET' ou '3. ARMES' pour afficher ici le resume par groupe."
            ));
            return tips;
        }

        AgcSynthesis syn = (member != null) ? analyserPourVaisseau(member) : analyserPourArchive(arc);
        if (syn.tracks.isEmpty()) return tips;

        List groupSummaries = new ArrayList();
        List warningSummaries = new ArrayList();

        for (int i = 0; i < syn.tracks.size(); i++) {
            AgcTrack trk = (AgcTrack) syn.tracks.get(i);
            if (trk.header.startsWith("[!]")) {
                warningSummaries.add(trk.header);
            } else {
                String gPrefix = trk.header.contains("]") ? trk.header.substring(0, trk.header.indexOf(']') + 1) : trk.header;
                String modesOnly = trk.actionLine.replace("AGC Track: ", "").replace("Piste AGC : ", "");
                groupSummaries.add(gPrefix + " " + modesOnly);
                if (trk.isWarning) {
                    warningSummaries.add(gPrefix + X1Localisation.tr(" mixed ranges", " portees melangees"));
                }
            }
        }

        if (!groupSummaries.isEmpty()) {
            tips.add(X1Localisation.tr("[AGC Observer Summary] ", "[Resume Observateur AGC] ") + joindre(groupSummaries, 7));
        }
        if (!warningSummaries.isEmpty()) {
            tips.add(X1Localisation.tr("[AGC Observer Watchout] ", "[Vigilance Observateur AGC] ") + joindre(warningSummaries, 3));
        }
        return tips;
    }

    private static class AnalyzedWeapon {
        String slotId = "";
        String name = "";
        int groupIndex = -1;
        int effectiveRange = 0;
        int dps = 0;
        float fluxPerSec = 0f;
        boolean isPD = false;
        boolean isMissile = false;
        boolean isBeam = false;
        boolean hasLimitedAmmo = false;
        boolean hasEmp = false;
        DamageType dmgType = DamageType.OTHER;
    }

    private static class GroupBucket {
        int groupNum = 0;
        List weapons = new ArrayList();
        int kinDps = 0, heDps = 0, enDps = 0, misDps = 0, pdDps = 0;
        int minRange = 99999, maxRange = 0;
        boolean hasLimitedAmmo = false;
        boolean hasEmp = false;
        boolean hasBeam = false;
        boolean hasHeavyTorpedo = false;
    }

    private static class AgcTrack {
        String header = "";
        String actionLine = "";
        String reasonLine = "";
        boolean isWarning = false;
    }

    private static class AgcSynthesis {
        String contextLine = "";
        List tracks = new ArrayList();
    }

    private static AgcSynthesis analyserPourVaisseau(FleetMemberAPI member) {
        AgcSynthesis syn = new AgcSynthesis();
        if (member == null || member.getVariant() == null) return syn;

        ShipVariantAPI v = member.getVariant();
        ShipHullSpecAPI hs = v.getHullSpec();
        X1TacticalAuditReport.StateSnapshot snap = X1RefitTacticalAnalyzer.calculerEtatVaisseauEquipe(member);
        X1TacticalProfile prof = X1RefitTacticalAnalyzer.analyserVaisseau(member, snap);

        boolean hasSO = v.hasHullMod("safetyoverrides");
        boolean hasHSA = v.hasHullMod("high_scatter_amp");
        boolean hasIPDAI = v.hasHullMod("pointdefenseai");
        boolean hasEMR = v.hasHullMod("missleracks");
        boolean hasECCM = v.hasHullMod("eccm");
        boolean hasITU = v.hasHullMod("targetingunit") || v.hasHullMod("dedicated_targeting_core") || v.hasHullMod("advancedcore");
        boolean hasSpecialPerma = (v.getPermaMods() != null && !v.getPermaMods().isEmpty());

        List modifiers = new ArrayList();
        if (hasSO) modifiers.add("Safety Overrides");
        if (hasHSA) modifiers.add("High Scatter Amp");
        if (hasIPDAI) modifiers.add("IPDAI");
        if (hasEMR) modifiers.add("Expanded Missile Racks");
        if (hasECCM) modifiers.add("ECCM");
        if (hasITU) modifiers.add("ITU/Targeting");
        if (hasSpecialPerma) modifiers.add(X1Localisation.tr("Special/Perma-Mods", "Modules Speciaux"));

        PersonAPI cap = member.getCaptain();
boolean hasImplants = false;
boolean hasTargetAnalysis = false;
boolean hasMissileSpec = false;
boolean hasPdSkill = false;
if (cap != null && !cap.isDefault() && cap.getStats() != null) {
List imps = X1RefitSkillHelper.detecterImplantsEtAugmentations(cap);
if (!imps.isEmpty()) {
hasImplants = true;
modifiers.add(imps.size() + " Implant(s)");
}
List skills = cap.getStats().getSkillsCopy();
for (int i = 0; i < skills.size(); i++) {
SkillLevelAPI sl = (SkillLevelAPI) skills.get(i);
if (sl == null || sl.getLevel() <= 0f || sl.getSkill() == null) continue;
String sId = sl.getSkill().getId();
if ("target_analysis".equals(sId)) hasTargetAnalysis = true;
else if ("missile_specialization".equals(sId)) hasMissileSpec = true;
else if ("point_defense".equals(sId)) hasPdSkill = true;
}
}
String fluxTxt = snap.fluxSustainable
? X1Localisation.tr("Sustainable", "Soutenu")
: (Math.round(snap.fluxRatio * 100f) + "%");
String modTxt = modifiers.isEmpty() ? X1Localisation.tr("Standard", "Standard") : joindre(modifiers, 4);
boolean agcConfigured = X1RefitModDetector.aReglageAGC(member);
syn.contextLine = X1Localisation.trf(
"Profile: %s | Flux: %s | Modifiers: %s | AGC: %s",
"Profil : %s | Flux : %s | Modificateurs : %s | AGC : %s",
prof.primaryRole, fluxTxt, modTxt,
agcConfigured ? X1Localisation.tr("Configured", "Configure") : X1Localisation.tr("Default", "Par defaut")
);
float balMult = 1f + (member.getStats().getBallisticWeaponRangeBonus().getPercentMod() / 100f);
float enMult = 1f + (member.getStats().getEnergyWeaponRangeBonus().getPercentMod() / 100f);
float misMult = 1f + (member.getStats().getMissileWeaponRangeBonus().getPercentMod() / 100f);
List weapons = new ArrayList();
for (String sId : v.getFittedWeaponSlots()) {
String wId = v.getWeaponId(sId);
if (wId == null || wId.isEmpty()) continue;
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
if (ws == null) continue;
AnalyzedWeapon aw = new AnalyzedWeapon();
aw.slotId = sId;
aw.name = ws.getWeaponName();
aw.groupIndex = trouverIndexGroupe(v, sId);
aw.dps = ws.getDerivedStats() != null ? (int) ws.getDerivedStats().getDps() : 0;
aw.fluxPerSec = ws.getDerivedStats() != null ? ws.getDerivedStats().getFluxPerSecond() : 0f;
aw.isPD = ws.getAIHints() != null && ws.getAIHints().contains(AIHints.PD);
aw.isMissile = (ws.getMountType() == WeaponType.MISSILE);
aw.isBeam = ws.isBeam();
aw.hasLimitedAmmo = (ws.getMaxAmmo() > 0 && ws.getAmmoPerSecond() <= 0f);
aw.hasEmp = ws.getDerivedStats() != null && ws.getDerivedStats().getEmpPerSecond() > 0f;
aw.dmgType = ws.getDamageType() != null ? ws.getDamageType() : DamageType.OTHER;
float mult = aw.isMissile ? misMult : (aw.dmgType == DamageType.ENERGY ? enMult : balMult);
aw.effectiveRange = Math.round(ws.getMaxRange() * Math.max(0.4f, mult));
weapons.add(aw);
}
synthetiserGroupesEtAlertes(syn, weapons, snap, prof, hs.getShieldType() == ShieldType.PHASE,
hasSO, hasHSA, hasIPDAI, hasEMR, hasECCM, hasImplants, hasTargetAnalysis, hasMissileSpec, hasPdSkill);
return syn;
}
private static AgcSynthesis analyserPourArchive(X1StructureArchive arc) {
AgcSynthesis syn = new AgcSynthesis();
if (arc == null) return syn;
X1TacticalAuditReport.StateSnapshot snap = X1RefitTacticalAnalyzer.genererAuditCompletArchive(arc, null, null).equippedState;
X1TacticalProfile prof = X1RefitTacticalAnalyzer.analyserArchive(arc, null, snap);
boolean hasSO = arc.hullmods.contains("safetyoverrides") || arc.smods.contains("safetyoverrides");
boolean hasHSA = arc.hullmods.contains("high_scatter_amp") || arc.smods.contains("high_scatter_amp");
boolean hasIPDAI = arc.hullmods.contains("pointdefenseai") || arc.smods.contains("pointdefenseai");
boolean hasEMR = arc.hullmods.contains("missleracks") || arc.smods.contains("missleracks");
boolean hasECCM = arc.hullmods.contains("eccm") || arc.smods.contains("eccm");
boolean hasImplants = X1RefitModDetector.aArchiveImplantsCyber(arc);
String fluxTxt = snap.fluxSustainable ? X1Localisation.tr("Sustainable", "Soutenu") : (Math.round(snap.fluxRatio * 100f) + "%");
syn.contextLine = X1Localisation.trf(
"Archived Profile: %s | Flux: %s | Implants: %s",
"Profil Archive : %s | Flux : %s | Implants : %s",
prof.primaryRole, fluxTxt, hasImplants ? "Yes" : "No"
);
List weapons = new ArrayList();
for (int i = 0; i < arc.armesMeta.size(); i++) {
X1ArmeArchiveMeta am = (X1ArmeArchiveMeta) arc.armesMeta.get(i);
if (am == null || am.slotId == null) continue;
AnalyzedWeapon aw = new AnalyzedWeapon();
aw.slotId = am.slotId;
aw.name = am.displayName;
aw.groupIndex = trouverIndexGroupeArchive(arc, am.slotId);
aw.dps = (int) am.dps;
aw.fluxPerSec = am.fluxPerSec;
aw.effectiveRange = am.range;
if (am.disponibleDansJeu && X1ModChecker.existeDansJeu(am.weaponId, X1ModChecker.TYPE_WEAPON)) {
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(am.weaponId);
if (ws != null) {
aw.isPD = ws.getAIHints() != null && ws.getAIHints().contains(AIHints.PD);
aw.isMissile = (ws.getMountType() == WeaponType.MISSILE);
aw.isBeam = ws.isBeam();
aw.hasLimitedAmmo = (ws.getMaxAmmo() > 0 && ws.getAmmoPerSecond() <= 0f);
aw.hasEmp = ws.getDerivedStats() != null && ws.getDerivedStats().getEmpPerSecond() > 0f;
aw.dmgType = ws.getDamageType() != null ? ws.getDamageType() : DamageType.OTHER;
}
}
weapons.add(aw);
}
synthetiserGroupesEtAlertes(syn, weapons, snap, prof, false,
hasSO, hasHSA, hasIPDAI, hasEMR, hasECCM, hasImplants, false, false, false);
return syn;
}
private static void synthetiserGroupesEtAlertes(AgcSynthesis syn, List weapons,
X1TacticalAuditReport.StateSnapshot snap, X1TacticalProfile prof,
boolean isPhase, boolean hasSO, boolean hasHSA, boolean hasIPDAI,
boolean hasEMR, boolean hasECCM, boolean hasImplants,
boolean hasTargetAnalysis, boolean hasMissileSpec, boolean hasPdSkill) {
Map buckets = new LinkedHashMap();
int ungroupedCount = 0;
for (int i = 0; i < weapons.size(); i++) {
AnalyzedWeapon aw = (AnalyzedWeapon) weapons.get(i);
if (aw.groupIndex < 0) {
ungroupedCount++;
continue;
}
Integer key = Integer.valueOf(aw.groupIndex + 1);
GroupBucket gb = (GroupBucket) buckets.get(key);
if (gb == null) {
gb = new GroupBucket();
gb.groupNum = key.intValue();
buckets.put(key, gb);
}
gb.weapons.add(aw);
if (aw.effectiveRange > 0 && aw.effectiveRange < gb.minRange) gb.minRange = aw.effectiveRange;
if (aw.effectiveRange > gb.maxRange) gb.maxRange = aw.effectiveRange;
if (aw.hasLimitedAmmo) gb.hasLimitedAmmo = true;
if (aw.hasEmp) gb.hasEmp = true;
if (aw.isBeam) gb.hasBeam = true;
if (aw.isPD) {
gb.pdDps += aw.dps;
} else if (aw.isMissile) {
gb.misDps += aw.dps;
if (aw.dmgType == DamageType.HIGH_EXPLOSIVE && aw.dps >= 250) gb.hasHeavyTorpedo = true;
} else if (aw.dmgType == DamageType.KINETIC) {
gb.kinDps += aw.dps;
} else if (aw.dmgType == DamageType.HIGH_EXPLOSIVE) {
gb.heDps += aw.dps;
} else {
gb.enDps += aw.dps;
}
}
List keys = new ArrayList(buckets.keySet());
for (int i = 0; i < keys.size(); i++) {
GroupBucket gb = (GroupBucket) buckets.get(keys.get(i));
AgcTrack trk = construirePistePourGroupe(gb, snap, prof, isPhase, hasSO, hasHSA, hasIPDAI, hasEMR, hasECCM, hasImplants, hasTargetAnalysis, hasMissileSpec, hasPdSkill);
syn.tracks.add(trk);
}
if (ungroupedCount > 0) {
AgcTrack warn = new AgcTrack();
warn.isWarning = true;
warn.header = X1Localisation.trf(
"[!] %d weapon(s) not assigned to any group [G1-G7]",
"[!] %d arme(s) non assignee(s) a un groupe [G1-G7]",
Integer.valueOf(ungroupedCount)
);
warn.actionLine = X1Localisation.tr(
"Assign them to a weapon group so AGC can apply firing rules.",
"Assigne-les a un groupe d'armes pour qu'AGC puisse leur appliquer des regles de tir."
);
syn.tracks.add(warn);
}
}
private static AgcTrack construirePistePourGroupe(GroupBucket gb, X1TacticalAuditReport.StateSnapshot snap,
X1TacticalProfile prof, boolean isPhase, boolean hasSO,
boolean hasHSA, boolean hasIPDAI, boolean hasEMR, boolean hasECCM,
boolean hasImplants, boolean hasTargetAnalysis, boolean hasMissileSpec,
boolean hasPdSkill) {
AgcTrack trk = new AgcTrack();
String wSummary = resumerNomsArmesGroupe(gb.weapons);
String rngTxt = (gb.maxRange > 0)
? ((gb.minRange < gb.maxRange - 120) ? (gb.minRange + "-" + gb.maxRange + " su") : (gb.maxRange + " su"))
: "";
trk.header = "[G" + gb.groupNum + "] " + wSummary + (!rngTxt.isEmpty() ? (" (" + rngTxt + ")") : "");
boolean purePD = (gb.pdDps > 0 && gb.kinDps == 0 && gb.heDps == 0 && gb.enDps == 0 && gb.misDps == 0);
boolean mostlyKin = (gb.kinDps > 0 && gb.kinDps >= (gb.heDps + gb.enDps) * 1.5f);
boolean mostlyHE = (gb.heDps > 0 && gb.heDps >= (gb.kinDps + gb.enDps) * 1.5f);
boolean mostlyMis = (gb.misDps > 0 && gb.misDps >= (gb.kinDps + gb.heDps + gb.enDps));
List modes = new ArrayList();
List reasons = new ArrayList();
if (purePD) {
modes.add("PD Only");
if (hasPdSkill || hasIPDAI) {
reasons.add(X1Localisation.tr(
"PD bonus active (Skill/IPDAI): keeps turrets focused on missiles and fighters.",
"Bonus PD actif (Competence/IPDAI) : garde les tourelles focalisees sur missiles et chasseurs."
));
} else {
reasons.add(X1Localisation.tr(
"Prevents PD turrets from wasting flux on armored hulls.",
"Evite que les tourelles PD ne gaspillent du flux sur les coques blindees."
));
}
} else if (mostlyMis) {
if (gb.hasHeavyTorpedo) {
modes.add("Hold vs Shields");
modes.add("Opportunist");
reasons.add(X1Localisation.tr(
"Heavy torpedoes: fire only when target shields drop or overload.",
"Torpilles lourdes : tirer uniquement quand le bouclier ennemi tombe ou surcharge."
));
} else if (gb.hasLimitedAmmo && !hasEMR && !hasMissileSpec) {
modes.add("Conserve Ammo");
modes.add("Opportunist");
reasons.add(X1Localisation.tr(
"Limited missile capacity without Expanded Racks/Missile Spec.",
"Stock de missiles limite sans Expanded Racks ni Missile Specialization."
));
} else {
modes.add("Opportunist");
if (hasECCM) {
reasons.add(X1Localisation.tr(
"ECCM installed: reliable tracking against fast targets and flares.",
"ECCM installe : guidage fiable contre cibles rapides et leurres."
));
} else {
reasons.add(X1Localisation.tr(
"Synchronizes missile salvos with shield pressure.",
"Synchronise les salves de missiles avec la pression sur les boucliers."
));
}
}
} else if (mostlyKin) {
modes.add("Anti-Shield");
if (!hasSO && gb.maxRange >= 950) modes.add("Strict Range");
reasons.add(X1Localisation.tr(
"Kinetic focus: maximizes shield overload and avoids wasting flux on bare armor.",
"Focus Cinetique : sature les boucliers et evite de gaspiller le flux sur coque nue."
));
} else if (mostlyHE) {
if (!hasSO) {
modes.add("Hold vs Shields");
}
modes.add("Opportunist");
reasons.add(X1Localisation.tr(
"High Explosive focus: preserves flux until enemy shields are weak or down.",
"Focus Explosif (HE) : preserve le flux tant que le bouclier ennemi est haut."
));
} else {
if (hasHSA && gb.hasBeam) {
modes.add("Aggressive / Brawl");
reasons.add(X1Localisation.tr(
"High Scatter Amplifier converts beams into close-range hard-flux shield breakers.",
"High Scatter Amplifier convertit les faisceaux en perce-boucliers courte portee."
));
} else if (isPhase || prof.primaryRole.contains("BRAWLER") || hasSO) {
modes.add("Opportunist");
reasons.add(X1Localisation.tr(
"Burst/Brawl profile: strikes decisively during close-range openings.",
"Profil Assaut/Phase : frappe de maniere decisive lors des ouvertures proches."
));
} else if (gb.maxRange >= 950) {
modes.add("Strict Range");
reasons.add(X1Localisation.tr(
"Long-range profile: prevents firing at extreme range with poor accuracy.",
"Profil Longue Portee : evite les tirs hors de portee optimale."
));
} else {
modes.add("Balanced / Opportunist");
reasons.add(X1Localisation.tr(
"Versatile weapon group suited for standard AI target selection.",
"Groupe polyvalent adapte a la selection de cible standard."
));
}
}
if (gb.hasEmp && !purePD) {
modes.add("Target Subsystems");
reasons.add(X1Localisation.tr(
"EMP capability: disables enemy weapons and engines once shields falter.",
"Capacite EMP : neutralise armes et moteurs ennemis des que le bouclier cede."
));
}
if (!snap.fluxSustainable && !purePD && !mostlyMis) {
modes.add("Hold at High Flux");
reasons.add(X1Localisation.trf(
"Tight flux budget (%d%% load): prevents self-overload during sustained duels.",
"Marge de flux serree (%d%% de charge) : evite l'auto-surcharge en duel prolonge.",
Integer.valueOf(Math.round(snap.fluxRatio * 100f))
));
}
if ((hasTargetAnalysis || hasImplants) && !purePD && reasons.size() < 2) {
reasons.add(X1Localisation.tr(
"Officer/Implants amplify burst damage on vulnerable or overloaded targets.",
"Officier/Implants amplifient les degats critiques sur cibles vulnerables ou surchargees."
));
}
if (gb.minRange < 99999 && (gb.maxRange - gb.minRange) >= 400 && !purePD) {
trk.isWarning = true;
reasons.add(X1Localisation.trf(
"[!] Mixed ranges (%d su vs %d su) in same group: consider splitting or using [Strict Range].",
"[!] Portees melangees (%d su vs %d su) dans ce groupe : separer ou activer [Strict Range].",
Integer.valueOf(gb.minRange), Integer.valueOf(gb.maxRange)
));
}
trk.actionLine = X1Localisation.tr("AGC Track: ", "Piste AGC : ") + "[" + joindre(modes, 4) + "]";
trk.reasonLine = X1Localisation.tr("Why: ", "Pourquoi : ") + joindre(reasons, 2);
return trk;
}
private static int trouverIndexGroupe(ShipVariantAPI v, String slotId) {
if (v == null || v.getWeaponGroups() == null) return -1;
List groups = v.getWeaponGroups();
for (int i = 0; i < groups.size(); i++) {
WeaponGroupSpec wg = (WeaponGroupSpec) groups.get(i);
if (wg != null && wg.getSlots() != null && wg.getSlots().contains(slotId)) return i;
}
return -1;
}
private static int trouverIndexGroupeArchive(X1StructureArchive arc, String slotId) {
if (arc == null || arc.weaponGroups == null) return -1;
for (int i = 0; i < arc.weaponGroups.size(); i++) {
String raw = (String) arc.weaponGroups.get(i);
String[] p = X1ArchiveMetaParser.splitPipe(raw);
if (p.length < 4) continue;
String[] slots = p[3].split(",");
for (int j = 0; j < slots.length; j++) {
if (slotId.equalsIgnoreCase(slots[j].trim())) {
try { return Integer.parseInt(p[0].trim()); } catch (Throwable t) { return i; }
}
}
}
return -1;
}
private static String resumerNomsArmesGroupe(List weapons) {
Map counts = new LinkedHashMap();
for (int i = 0; i < weapons.size(); i++) {
AnalyzedWeapon aw = (AnalyzedWeapon) weapons.get(i);
Integer c = (Integer) counts.get(aw.name);
counts.put(aw.name, Integer.valueOf(c == null ? 1 : (c.intValue() + 1)));
}
List parts = new ArrayList();
List names = new ArrayList(counts.keySet());
for (int i = 0; i < names.size(); i++) {
String n = (String) names.get(i);
int c = ((Integer) counts.get(n)).intValue();
parts.add(c > 1 ? (n + " x" + c) : n);
}
return joindre(parts, 3);
}
private static String joindre(List list, int max) {
StringBuilder sb = new StringBuilder();
int lim = Math.min(max, list.size());
for (int i = 0; i < lim; i++) {
if (i > 0) sb.append(" + ");
sb.append((String) list.get(i));
}
if (list.size() > max) sb.append("...");
return sb.toString();
}
}