package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.combat.ShieldAPI.ShieldType;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.CutStyle;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

public class X1RefitCompareBuilder {

    public static class ShipCombatMetrics {
        public int totalDps = 0;
        public int kinDps = 0, heDps = 0, enDps = 0, misDps = 0, pdDps = 0;
        public int pdCount = 0;
        public int weightedRange = 0;
        public float totalWeaponFlux = 0f;
        public float fluxDiss = 0f;
        public float fluxCap = 0f;
        public float fluxRatio = 0f;
        public int overloadSec = 999;
        public boolean sustainable = true;
    }

    public static class FleetSummary {
        public String label = "";
        public int count = 0;
        public int excludedCount = 0;
        public int cap = 0, cru = 0, des = 0, fri = 0;
        public int totalDP = 0;
        public int kinDps = 0, heDps = 0, enDps = 0, misDps = 0, pdDps = 0;
        public int totalPdWeapons = 0;
        public int noPdCombatShips = 0;
        public int totalBays = 0, officersCount = 0, dmodShips = 0;
        public int totalArmor = 0;
        public int totalFluxCap = 0;
        public int totalFluxDiss = 0;
        public int totalShieldEffectiveHp = 0;
        public int shieldTankCount = 0;
        public int armorTankCount = 0;
        public int phaseCount = 0;
        public int maxFuel = 0, maxCargo = 0, minBurn = 99;
        public float suppliesMonth = 0f;
        public int totalDps = 0;
        public int avgRange = 0;
        public int avgFluxPct = 0;
        public int avgCrPct = 100;
        public int countLongRange = 0;
        public int countBrawl = 0;
        public int countCarrier = 0;
        public int countTank = 0;
        public int countFluxStable = 0;
        public boolean valid = false;
        public List strengths = new ArrayList();
        public List weaknesses = new ArrayList();
    }

    public static void afficherComparaisonComplete(CustomPanelAPI mainPanel, X1RefitState state, float w, float h) {
        if (mainPanel == null || state == null) return;
        boolean isFleetMode = "FLEET".equals(state.workshopEntityMode);

        X1RefitTacticalPanel.ajouterBoutonRetourPagePrecedente(mainPanel, state);

        float headerW = w - 500f;
        TooltipMakerAPI topTitle = mainPanel.createUIElement(headerW, 44f, false);
        String mainTitle = isFleetMode
                ? X1Localisation.tr("FLEET COMPARATOR", "COMPARATEUR DE FLOTTES")
                : X1Localisation.tr("TACTICAL & LOGISTICS COMPARATOR", "COMPARATEUR TACTIQUE & LOGISTIQUE");
        String subTitle = isFleetMode
                ? X1Localisation.tr("Side-by-side comparison of doctrines, orientations (Range / DPS / Flux) and rosters.", "Confrontation directe des doctrines, orientations (Range / DPS / Flux) et effectifs.")
                : X1Localisation.tr("Side-by-side comparison across states (Bare Hull / Current / Preferred Testbench).", "Confrontation directe par etats (Chassis Nu / Equipe Actuel / Simulation Preferentielle).");
        X1RefitWorkshopBuilder.ajouterTitreTransparent(topTitle, mainTitle, Color.CYAN, 0f);
        topTitle.setParaFont(Fonts.DEFAULT_SMALL);
        topTitle.addPara(subTitle, Color.LIGHT_GRAY, 2f).setAlignment(Alignment.MID);
        topTitle.setParaFontDefault();
        mainPanel.addUIElement(topTitle).inTL(250f, 10f);

        float startY = 62f;
        float bottomMargin = 20f;
        float bodyH = h - startY - bottomMargin;

        float usableW = w - 64f;
        float sideW = usableW * 0.32f;
        float centerW = usableW - (sideW * 2f);

        float leftX = 20f;
        float centerX = leftX + sideW + 12f;
        float rightX = centerX + centerW + 12f;

        if (isFleetMode) {
            afficherComparaisonFlottes3Colonnes(mainPanel, state, leftX, centerX, rightX, startY, sideW, centerW, bodyH);
            return;
        }

        TooltipMakerAPI headLeft = mainPanel.createUIElement(sideW, 28f, false);
        X1RefitWorkshopBuilder.ajouterTitreTransparent(headLeft, X1Localisation.tr("SOURCE", "SOURCE"), Color.CYAN, 0f);
        mainPanel.addUIElement(headLeft).inTL(leftX, startY);

        TooltipMakerAPI headMid = mainPanel.createUIElement(centerW, 28f, false);
        X1RefitWorkshopBuilder.ajouterTitreTransparent(headMid, X1Localisation.tr("AUDIT & CROSS COMPARISON", "AUDIT & ANALYSE COMPARATIVE"), new Color(130, 245, 185), 0f);
        mainPanel.addUIElement(headMid).inTL(centerX, startY);

        TooltipMakerAPI headRight = mainPanel.createUIElement(sideW, 28f, false);
        X1RefitWorkshopBuilder.ajouterTitreTransparent(headRight, X1Localisation.tr("TARGET", "CIBLE"), Color.YELLOW, 0f);
        mainPanel.addUIElement(headRight).inTL(rightX, startY);

        ajouterBarrePasserellesSource(mainPanel, leftX, startY + 30f, sideW);
        ajouterSelecteurEtatComparaison(mainPanel, state, centerX, startY + 30f, centerW);
        ajouterSelecteurArchiveCibleDirect(mainPanel, state, rightX, startY + 30f, sideW);

        construireColonneSourceVaisseau(mainPanel, state, leftX, startY + 62f, sideW, bodyH - 62f);
        construireColonneAnalyseCentrale(mainPanel, state, centerX, startY + 62f, centerW, bodyH - 62f);
        construireColonneCibleVaisseau(mainPanel, state, rightX, startY + 62f, sideW, bodyH - 62f);
    }

    private static void ajouterBarrePasserellesSource(CustomPanelAPI mainPanel, float x, float y, float w) {
        float halfW = (w - 6f) * 0.5f;
        TooltipMakerAPI tp1 = mainPanel.createUIElement(halfW, 24f, false);
        tp1.addButton(X1Localisation.tr("<- Source Audit", "<- Audit Source"), "CMP_GOTO_AUDIT_LEFT", Color.CYAN, new Color(18, 38, 56), Alignment.MID, CutStyle.C2_MENU, halfW, 22f, 0f);
        mainPanel.addUIElement(tp1).inTL(x, y);

        TooltipMakerAPI tp2 = mainPanel.createUIElement(halfW, 24f, false);
        tp2.addButton(X1Localisation.tr("Testbench ->", "Banc d'Essai ->"), "CMP_GOTO_ADVISOR_LEFT", new Color(130, 245, 185), new Color(18, 48, 38), Alignment.MID, CutStyle.C2_MENU, halfW, 22f, 0f);
        mainPanel.addUIElement(tp2).inTL(x + halfW + 6f, y);
    }

    private static void ajouterSelecteurEtatComparaison(CustomPanelAPI mainPanel, X1RefitState state, float x, float y, float w) {
        float btnW = (w - 8f) / 3f;
        String[] keys = new String[]{"BARE", "EQUIPPED", "PREFERRED"};
        String[] labels = new String[]{
                X1Localisation.tr("1. Bare Hull", "1. Chassis Nu"),
                X1Localisation.tr("2. Current", "2. Equipe"),
                X1Localisation.tr("3. Preferred", "3. Preferentiel")
        };
        for (int i = 0; i < 3; i++) {
            boolean act = keys[i].equals(state.compareStateMode);
            TooltipMakerAPI tp = mainPanel.createUIElement(btnW, 24f, false);
            tp.addButton(labels[i], "CMP_STATE_" + keys[i], act ? Color.WHITE : Color.LIGHT_GRAY,
                    act ? new Color(25, 95, 140) : new Color(18, 30, 44), Alignment.MID, CutStyle.C2_MENU, btnW, 22f, 0f);
            mainPanel.addUIElement(tp).inTL(x + (btnW + 4f) * i, y);
        }
    }

    private static void ajouterSelecteurArchiveCibleDirect(CustomPanelAPI mainPanel, X1RefitState state, float x, float y, float w) {
        float arrowW = 30f;
        float auditBtnW = 76f;
        float midW = w - (arrowW * 2f) - auditBtnW - 12f;

        TooltipMakerAPI tpPrev = mainPanel.createUIElement(arrowW, 24f, false);
        tpPrev.addButton("<", "RIGHT_ARC_PREV", Color.CYAN, new Color(18, 34, 52), Alignment.MID, CutStyle.C2_MENU, arrowW, 22f, 0f);
        mainPanel.addUIElement(tpPrev).inTL(x, y);

        boolean isArc = "ARCHIVE".equals(state.rightTargetMode);
        String label = X1Localisation.tr("Target: None", "Cible : Aucune");
        if ("FLEET".equals(state.rightTargetMode) && state.targetShip != null) {
            label = X1Localisation.tr("Target: ", "Cible : ") + state.targetShip.getShipName();
        } else if (isArc && !state.getRightArchiveFile().isEmpty()) {
            String fName = state.getRightArchiveFile();
            X1StructureArchive arc = X1ArchiveDecoder.chargerDonnéesDepuisArchive(fName);
            String tag = "";
            int sIdx = fName.toLowerCase().lastIndexOf("_slot");
            if (sIdx != -1) tag = "[S" + fName.substring(sIdx + 5).replace(".txt", "") + "] ";
            label = tag + (arc.hullName != null && !arc.hullName.isEmpty() ? arc.hullName : fName);
        } else if (state.archiveFiles != null && !state.archiveFiles.isEmpty()) {
            label = X1Localisation.trf("Load Target (%d)", "Charger Cible (%d)", Integer.valueOf(state.archiveFiles.size()));
        }

        TooltipMakerAPI tpMid = mainPanel.createUIElement(midW, 24f, false);
        tpMid.addButton(label, "RIGHT_ARC_USE", isArc ? Color.WHITE : Color.YELLOW,
                isArc ? new Color(25, 95, 140) : new Color(22, 36, 54), Alignment.MID, CutStyle.C2_MENU, midW, 22f, 0f);
        mainPanel.addUIElement(tpMid).inTL(x + arrowW + 4f, y);

        TooltipMakerAPI tpNext = mainPanel.createUIElement(arrowW, 24f, false);
        tpNext.addButton(">", "RIGHT_ARC_NEXT", Color.CYAN, new Color(18, 34, 52), Alignment.MID, CutStyle.C2_MENU, arrowW, 22f, 0f);
        mainPanel.addUIElement(tpNext).inTL(x + arrowW + midW + 8f, y);
TooltipMakerAPI tpAuditR = mainPanel.createUIElement(auditBtnW, 24f, false);
tpAuditR.addButton(X1Localisation.tr("Audit ->", "Audit ->"), "CMP_GOTO_AUDIT_RIGHT", Color.YELLOW, new Color(42, 38, 18), Alignment.MID, CutStyle.C2_MENU, auditBtnW, 22f, 0f);
mainPanel.addUIElement(tpAuditR).inTL(x + (arrowW * 2f) + midW + 12f, y);
}
private static X1TacticalAuditReport getAuditSource(X1RefitState state) {
if ("FLEET".equals(state.leftSourceMode) && state.leftShip != null) {
return X1RefitTacticalAnalyzer.genererAuditCompletVaisseau(state.leftShip, state);
}
String fName = state.getSelectedArchiveFile();
if (!fName.isEmpty()) {
return X1RefitTacticalAnalyzer.genererAuditCompletArchive(X1ArchiveDecoder.chargerDonnéesDepuisArchive(fName), state.targetShip, state);
}
return null;
}
private static X1TacticalAuditReport getAuditCible(X1RefitState state) {
if ("FLEET".equals(state.rightTargetMode) && state.targetShip != null) {
return X1RefitTacticalAnalyzer.genererAuditCompletVaisseau(state.targetShip, state);
}
if ("ARCHIVE".equals(state.rightTargetMode) && !state.getRightArchiveFile().isEmpty()) {
return X1RefitTacticalAnalyzer.genererAuditCompletArchive(X1ArchiveDecoder.chargerDonnéesDepuisArchive(state.getRightArchiveFile()), state.leftShip, state);
}
return null;
}
private static void construireColonneSourceVaisseau(CustomPanelAPI mainPanel, X1RefitState state, float x, float y, float w, float h) {
float visH = 144f;
if ("FLEET".equals(state.leftSourceMode) && state.leftShip != null) {
CustomPanelAPI shipVis = mainPanel.createCustomPanel(w - 8f, visH, new X1RefitShipCanvasPlugin(state.leftShip.getHullSpec().getHullId()));
mainPanel.addComponent(shipVis).inTL(x, y);
CustomPanelAPI listContainer = mainPanel.createCustomPanel(w, h - visH - 6f, null);
TooltipMakerAPI leftTp = listContainer.createUIElement(w, h - visH - 6f, true);
X1RefitDetailHelper.afficherDetailsVaisseauCible(leftTp, state.leftShip, w);
X1RefitSkillHelper.afficherOfficierVaisseau(leftTp, state.leftShip.getCaptain());
listContainer.addUIElement(leftTp).inTL(0f, 0f);
mainPanel.addComponent(listContainer).inTL(x, y + visH + 6f);
} else {
String fName = state.getSelectedArchiveFile();
if (!fName.isEmpty()) {
X1StructureArchive arc = X1ArchiveDecoder.chargerDonnéesDepuisArchive(fName);
float listTop = y;
float listH = h;
if (arc != null && arc.hullId != null && !arc.hullId.isEmpty() && X1ModChecker.existeDansJeu(arc.hullId, X1ModChecker.TYPE_HULL)) {
CustomPanelAPI arcVis = mainPanel.createCustomPanel(w - 8f, visH, new X1RefitShipCanvasPlugin(arc.hullId));
mainPanel.addComponent(arcVis).inTL(x, y);
listTop = y + visH + 6f;
listH = h - visH - 6f;
}
CustomPanelAPI listContainer = mainPanel.createCustomPanel(w, listH, null);
TooltipMakerAPI leftTp = listContainer.createUIElement(w, listH, true);
afficherDetailsArchive(leftTp, fName, state.targetShip);
X1RefitSkillHelper.afficherOfficierArchive(leftTp, arc);
listContainer.addUIElement(leftTp).inTL(0f, 0f);
mainPanel.addComponent(listContainer).inTL(x, listTop);
} else {
CustomPanelAPI listContainer = mainPanel.createCustomPanel(w, h, null);
TooltipMakerAPI leftTp = listContainer.createUIElement(w, h, true);
leftTp.addPara(X1Localisation.tr("No source selected.", "Aucune source selectionnee."), Color.GRAY, 8f);
listContainer.addUIElement(leftTp).inTL(0f, 0f);
mainPanel.addComponent(listContainer).inTL(x, y);
}
}
}
private static void construireColonneAnalyseCentrale(CustomPanelAPI mainPanel, X1RefitState state, float x, float y, float w, float h) {
X1TacticalAuditReport srcAudit = getAuditSource(state);
X1TacticalAuditReport dstAudit = getAuditCible(state);
float duelH = (srcAudit != null && dstAudit != null) ? 255f : 56f;
CustomPanelAPI topMidContainer = mainPanel.createCustomPanel(w, duelH, null);
TooltipMakerAPI topMidTp = topMidContainer.createUIElement(w, duelH, true);
if (srcAudit != null && dstAudit != null) {
X1TacticalAuditReport.StateSnapshot sSnap = srcAudit.getSnapshotPourMode(state.compareStateMode);
X1TacticalAuditReport.StateSnapshot dSnap = dstAudit.getSnapshotPourMode(state.compareStateMode);
afficherDuelCroiseAudit(topMidTp, srcAudit, dstAudit, sSnap, dSnap);
afficherSyntheseComparativeAudit(topMidTp, sSnap, dSnap);
} else {
topMidTp.setParaFont(Fonts.DEFAULT_SMALL);
topMidTp.addPara(X1Localisation.tr("Select a Source and a Target to display the cross-duel.", "Selectionnez une Source et une Cible pour afficher le duel croise."), Color.LIGHT_GRAY, 8f).setAlignment(Alignment.MID);
topMidTp.setParaFontDefault();
}
topMidContainer.addUIElement(topMidTp).inTL(0f, 0f);
mainPanel.addComponent(topMidContainer).inTL(x, y);
float splitY = y + duelH + 4f;
float splitH = h - duelH - 4f;
float halfW = (w - 8f) * 0.5f;
CustomPanelAPI leftMidContainer = mainPanel.createCustomPanel(halfW, splitH, null);
TooltipMakerAPI leftMidTp = leftMidContainer.createUIElement(halfW, splitH, true);
if (srcAudit != null) {
afficherBlocAuditAligne(leftMidTp, X1Localisation.tr("SOURCE AUDIT", "AUDIT SOURCE"), srcAudit, srcAudit.getSnapshotPourMode(state.compareStateMode), Color.CYAN, Alignment.LMID);
}
leftMidContainer.addUIElement(leftMidTp).inTL(0f, 0f);
mainPanel.addComponent(leftMidContainer).inTL(x, splitY);
CustomPanelAPI rightMidContainer = mainPanel.createCustomPanel(halfW, splitH, null);
TooltipMakerAPI rightMidTp = rightMidContainer.createUIElement(halfW, splitH, true);
if (dstAudit != null) {
afficherBlocAuditAligne(rightMidTp, X1Localisation.tr("TARGET AUDIT", "AUDIT CIBLE"), dstAudit, dstAudit.getSnapshotPourMode(state.compareStateMode), Color.YELLOW, Alignment.RMID);
}
rightMidContainer.addUIElement(rightMidTp).inTL(0f, 0f);
mainPanel.addComponent(rightMidContainer).inTL(x + halfW + 8f, splitY);
}
private static String formaterBaseVsReel(int baseVal, int modVal, String suffixe) {
if (baseVal <= 0 || baseVal == modVal) return modVal + suffixe;
int diff = modVal - baseVal;
String sign = diff > 0 ? "+" : "";
return baseVal + " -> " + modVal + suffixe + " (" + sign + diff + ")";
}
private static float getRatioParDp(int valeur, int dp) {
if (dp <= 0 || valeur <= 0) return 0f;
return (float) valeur / (float) dp;
}
private static void afficherBlocAuditAligne(TooltipMakerAPI tp, String titre, X1TacticalAuditReport audit,
X1TacticalAuditReport.StateSnapshot snap, Color titleCol, Alignment align) {
if (tp == null || audit == null || snap == null) return;
tp.setParaFont(Fonts.ORBITRON_12);
LabelAPI hLbl = tp.addPara(titre + " [" + snap.stateLabel + "]", titleCol, 8f);
hLbl.setAlignment(align);
tp.setParaFont(Fonts.DEFAULT_SMALL);
ajouterParaAlignee(tp, audit.primaryRole, Color.YELLOW, 4f, align);
ajouterParaAlignee(tp, X1Localisation.tr("DP: ", "DP : ") + snap.dpEffective + " (Base " + snap.dpBase + ") | CR: " + snap.crCurrentPct + "%/" + snap.crMaxPct + "%", Color.LIGHT_GRAY, 3f, align);
float dpsPerDp = getRatioParDp(snap.totalDps, snap.dpEffective);
float sustPerDp = getRatioParDp(snap.sustainedDps, snap.dpEffective);
ajouterParaAlignee(tp, X1Localisation.tr("Total DPS: ", "DPS Total : ") + formaterBaseVsReel(snap.baseTotalDps, snap.totalDps, "")
+ X1Localisation.tr(" | Sustained: ", " | Soutenu : ") + snap.sustainedDps, Color.WHITE, 4f, align);
ajouterParaAlignee(tp, String.format(X1Localisation.tr("Efficiency: %.1f DPS/DP (Sust. %.1f/DP)", "Rentabilite : %.1f DPS/DP (Sout. %.1f/DP)"),
Float.valueOf(dpsPerDp), Float.valueOf(sustPerDp)), new Color(255, 220, 110), 2f, align);
ajouterParaAlignee(tp, "  • " + X1Localisation.tr("Kinetic: ", "Cinetique : ") + formaterBaseVsReel(snap.baseKinDps, snap.kinDps, " DPS"), new Color(245, 245, 220), 2f, align);
ajouterParaAlignee(tp, "  • " + X1Localisation.tr("High Expl.: ", "Explosif : ") + formaterBaseVsReel(snap.baseHeDps, snap.heDps, " DPS"), new Color(220, 90, 90), 2f, align);
ajouterParaAlignee(tp, "  • " + X1Localisation.tr("Energy: ", "Energie : ") + formaterBaseVsReel(snap.baseEnDps, snap.enDps, " DPS"), new Color(65, 105, 225), 2f, align);
ajouterParaAlignee(tp, "  • " + X1Localisation.tr("Frag.: ", "Fragmentation : ") + formaterBaseVsReel(snap.baseFragDps, snap.fragDps, " DPS"), new Color(215, 200, 65), 2f, align);
ajouterParaAlignee(tp, "  • " + X1Localisation.tr("Missiles: ", "Missiles : ") + formaterBaseVsReel(snap.baseMisDps, snap.misDps, " DPS"), new Color(130, 50, 185), 2f, align);
ajouterParaAlignee(tp, X1Localisation.tr("Range: ", "Portee : ") + formaterBaseVsReel(snap.baseWeightedRange, snap.weightedRange, " su")
+ " | PD: " + snap.pdCount + " (" + formaterBaseVsReel(snap.basePdDps, snap.pdDps, "") + ")", Color.CYAN, 4f, align);
String tenue = snap.fluxSustainable
? X1Localisation.tr("Infinite sustain", "Soutenu infini")
: (X1Localisation.tr("Overload ", "Surcharge ") + snap.overloadSec + "s");
ajouterParaAlignee(tp, "Flux: " + (int) (snap.fluxRatio * 100f) + "% (" + tenue + ") | Diss: " + formaterBaseVsReel(snap.baseFluxDiss, snap.fluxDiss, "/s"),
snap.fluxSustainable ? Color.GREEN : Color.ORANGE, 3f, align);
ajouterParaAlignee(tp, X1Localisation.tr("Hull: ", "Coque : ") + formaterBaseVsReel(snap.baseHull, snap.hull, "")
+ " | Armor: " + formaterBaseVsReel(snap.baseArmor, snap.armor, "")
+ " | Spd: " + formaterBaseVsReel(snap.baseTopSpeed, snap.topSpeed, ""), Color.LIGHT_GRAY, 3f, align);
if (snap.shieldEffectiveHp > 0) {
float shieldPerDp = getRatioParDp(snap.shieldEffectiveHp, snap.dpEffective);
ajouterParaAlignee(tp, X1Localisation.tr("Effective Shield HP: ", "PV Bouclier Effectifs : ") + snap.shieldEffectiveHp
+ String.format(" (%.0f/DP | Eff. %.2f)", Float.valueOf(shieldPerDp), Float.valueOf(snap.shieldEfficiency)), new Color(130, 215, 255), 3f, align);
}
if (snap.modifierGains != null && !snap.modifierGains.isEmpty()) {
ajouterParaAlignee(tp, X1Localisation.tr("[] ACTIVE MODIFIERS & GAINS:", "[] MODIFICATEURS & GAINS ACTIFS :"), new Color(130, 245, 185), 6f, align);
for (int i = 0; i < snap.modifierGains.size(); i++) {
X1RefitStatsCalc.ModifierSourceGain mg = (X1RefitStatsCalc.ModifierSourceGain) snap.modifierGains.get(i);
String line = "  • [" + mg.sourceCategory + "] " + mg.name + (mg.summary != null && !mg.summary.isEmpty() ? (" : " + mg.summary) : "");
ajouterParaAlignee(tp, line, new Color(195, 245, 220), 2f, align);
}
}
if (audit.strengths != null && !audit.strengths.isEmpty()) {
ajouterParaAlignee(tp, X1Localisation.tr("[+] STRENGTHS:", "[+] POINTS FORTS :"), Color.GREEN, 6f, align);
for (int i = 0; i < audit.strengths.size(); i++) {
String txt = (align == Alignment.RMID) ? ((String) audit.strengths.get(i) + " •") : ("• " + (String) audit.strengths.get(i));
ajouterParaAlignee(tp, txt, new Color(180, 245, 195), 2f, align);
}
}
if (audit.weaknesses != null && !audit.weaknesses.isEmpty()) {
ajouterParaAlignee(tp, X1Localisation.tr("[-] WEAKNESSES:", "[-] FAIBLESSES :"), new Color(255, 120, 120), 6f, align);
for (int i = 0; i < audit.weaknesses.size(); i++) {
String txt = (align == Alignment.RMID) ? ((String) audit.weaknesses.get(i) + " •") : ("• " + (String) audit.weaknesses.get(i));
ajouterParaAlignee(tp, txt, new Color(255, 190, 190), 2f, align);
}
}
tp.setParaFontDefault();
}
private static void ajouterParaAlignee(TooltipMakerAPI tp, String text, Color col, float pad, Alignment align) {
LabelAPI lbl = tp.addPara(text, col, pad);
lbl.setAlignment(align);
}
private static void construireColonneCibleVaisseau(CustomPanelAPI mainPanel, X1RefitState state, float x, float y, float w, float h) {
float visH = 144f;
if ("FLEET".equals(state.rightTargetMode) && state.targetShip != null) {
CustomPanelAPI shipVis = mainPanel.createCustomPanel(w - 8f, visH, new X1RefitShipCanvasPlugin(state.targetShip.getHullSpec().getHullId()));
mainPanel.addComponent(shipVis).inTL(x, y);
CustomPanelAPI listContainer = mainPanel.createCustomPanel(w, h - visH - 6f, null);
TooltipMakerAPI rightTp = listContainer.createUIElement(w, h - visH - 6f, true);
X1RefitDetailHelper.afficherDetailsVaisseauCible(rightTp, state.targetShip, w);
X1RefitSkillHelper.afficherOfficierVaisseau(rightTp, state.targetShip.getCaptain());
listContainer.addUIElement(rightTp).inTL(0f, 0f);
mainPanel.addComponent(listContainer).inTL(x, y + visH + 6f);
} else if ("ARCHIVE".equals(state.rightTargetMode) && !state.getRightArchiveFile().isEmpty()) {
String rName = state.getRightArchiveFile();
X1StructureArchive arc = X1ArchiveDecoder.chargerDonnéesDepuisArchive(rName);
float listTop = y;
float listH = h;
if (arc != null && arc.hullId != null && !arc.hullId.isEmpty() && X1ModChecker.existeDansJeu(arc.hullId, X1ModChecker.TYPE_HULL)) {
CustomPanelAPI arcVis = mainPanel.createCustomPanel(w - 8f, visH, new X1RefitShipCanvasPlugin(arc.hullId));
mainPanel.addComponent(arcVis).inTL(x, y);
listTop = y + visH + 6f;
listH = h - visH - 6f;
}
CustomPanelAPI listContainer = mainPanel.createCustomPanel(w, listH, null);
TooltipMakerAPI rightTp = listContainer.createUIElement(w, listH, true);
afficherDetailsArchive(rightTp, rName, state.targetShip);
X1RefitSkillHelper.afficherOfficierArchive(rightTp, arc);
listContainer.addUIElement(rightTp).inTL(0f, 0f);
mainPanel.addComponent(listContainer).inTL(x, listTop);
} else {
CustomPanelAPI listContainer = mainPanel.createCustomPanel(w, h, null);
TooltipMakerAPI rightTp = listContainer.createUIElement(w, h, true);
rightTp.setParaFont(Fonts.DEFAULT_SMALL);
rightTp.addPara(X1Localisation.tr("Click the Target Archive button or < > arrows above to load a ship.", "Cliquez sur le bouton Archive Cible ou les fleches < > ci-dessus pour charger un vaisseau."), Color.LIGHT_GRAY, 10f).setAlignment(Alignment.MID);
rightTp.setParaFontDefault();
listContainer.addUIElement(rightTp).inTL(0f, 0f);
mainPanel.addComponent(listContainer).inTL(x, y);
}
}
    private static void afficherDuelCroiseAudit(TooltipMakerAPI tp, X1TacticalAuditReport src, X1TacticalAuditReport dst,
                                                X1TacticalAuditReport.StateSnapshot sMet, X1TacticalAuditReport.StateSnapshot dMet) {
        X1RefitWorkshopBuilder.ajouterSousTitreTransparent(tp, X1Localisation.tr("CROSS DUEL: HEAD-TO-HEAD", "DUEL CROISE : L'UN ENVERS L'AUTRE"), new Color(255, 215, 90), 2f);
        tp.setParaFont(Fonts.DEFAULT_SMALL);

        int diffDps = sMet.totalDps - dMet.totalDps;
        if (diffDps >= 120) {
            tp.addPara(X1Localisation.trf("  [+] SOURCE Advantage (DPS): Superior firepower (+%d DPS: %d vs %d).", "  [+] Avantage SOURCE (DPS) : Puissance de feu superieure (+%d DPS : %d vs %d).", Integer.valueOf(diffDps), Integer.valueOf(sMet.totalDps), Integer.valueOf(dMet.totalDps)), Color.CYAN, 3f);
        } else if (diffDps <= -120) {
            tp.addPara(X1Localisation.trf("  [+] TARGET Advantage (DPS): Superior firepower (+%d DPS: %d vs %d).", "  [+] Avantage CIBLE (DPS) : Puissance de feu superieure (+%d DPS : %d vs %d).", Integer.valueOf(-diffDps), Integer.valueOf(dMet.totalDps), Integer.valueOf(sMet.totalDps)), Color.YELLOW, 3f);
        } else {
            tp.addPara(X1Localisation.trf("  [=] Comparable DPS: Balanced firepower exchange (%d vs %d DPS).", "  [=] DPS comparable : Echange de feu equilibre (%d vs %d DPS).", Integer.valueOf(sMet.totalDps), Integer.valueOf(dMet.totalDps)), Color.LIGHT_GRAY, 3f);
        }

        float sDpsDp = getRatioParDp(sMet.totalDps, sMet.dpEffective);
        float dDpsDp = getRatioParDp(dMet.totalDps, dMet.dpEffective);
        float diffDpsDp = sDpsDp - dDpsDp;
        if (diffDpsDp >= 4.0f) {
            tp.addPara(String.format(X1Localisation.tr("  [+] SOURCE Efficiency (DPS/DP): Higher output per DP (%.1f vs %.1f).", "  [+] Rentabilite SOURCE (DPS/DP) : Meilleur rendement par DP (%.1f vs %.1f)."), Float.valueOf(sDpsDp), Float.valueOf(dDpsDp)), Color.CYAN, 2f);
        } else if (diffDpsDp <= -4.0f) {
            tp.addPara(String.format(X1Localisation.tr("  [+] TARGET Efficiency (DPS/DP): Higher output per DP (%.1f vs %.1f).", "  [+] Rentabilite CIBLE (DPS/DP) : Meilleur rendement par DP (%.1f vs %.1f)."), Float.valueOf(dDpsDp), Float.valueOf(sDpsDp)), Color.YELLOW, 2f);
        }

        float sShdDp = getRatioParDp(sMet.shieldEffectiveHp, sMet.dpEffective);
        float dShdDp = getRatioParDp(dMet.shieldEffectiveHp, dMet.dpEffective);
        float diffShdDp = sShdDp - dShdDp;
        if (diffShdDp >= 60.0f) {
            tp.addPara(String.format(X1Localisation.tr("  [+] SOURCE Shield Tanking (Shd/DP): Better shield absorption per DP (%.0f vs %.0f).", "  [+] Tank Bouclier SOURCE (Shd/DP) : Meilleure absorption par DP (%.0f vs %.0f)."), Float.valueOf(sShdDp), Float.valueOf(dShdDp)), Color.CYAN, 2f);
        } else if (diffShdDp <= -60.0f) {
            tp.addPara(String.format(X1Localisation.tr("  [+] TARGET Shield Tanking (Shd/DP): Better shield absorption per DP (%.0f vs %.0f).", "  [+] Tank Bouclier CIBLE (Shd/DP) : Meilleure absorption par DP (%.0f vs %.0f)."), Float.valueOf(dShdDp), Float.valueOf(sShdDp)), Color.YELLOW, 2f);
        }

        int diffRange = sMet.weightedRange - dMet.weightedRange;
        if (diffRange >= 150) {
            tp.addPara(X1Localisation.trf("  [+] SOURCE Advantage (Range): Dominates at distance (+%d su) before reply.", "  [+] Avantage SOURCE (Portee) : Domine a distance (+%d su) avant riposte.", Integer.valueOf(diffRange)), Color.CYAN, 2f);
        } else if (diffRange <= -150) {
            tp.addPara(X1Localisation.trf("  [+] TARGET Advantage (Range): Harasses Source outside effective range (+%d su).", "  [+] Avantage CIBLE (Portee) : Harcele la Source hors de sa portee utile (+%d su).", Integer.valueOf(-diffRange)), Color.YELLOW, 2f);
        } else {
            tp.addPara(X1Localisation.trf("  [=] Equivalent Range: Similar engagement distance (~%d su).", "  [=] Portee equivalente : Duel a distance similaire (~%d su).", Integer.valueOf(sMet.weightedRange)), Color.LIGHT_GRAY, 2f);
        }

        float diffFlux = sMet.fluxRatio - dMet.fluxRatio;
        if (diffFlux <= -0.15f) {
            tp.addPara(X1Localisation.trf("  [+] SOURCE Advantage (Flux): Sustains continuous fire longer (%d%% vs %d%%).", "  [+] Avantage SOURCE (Flux) : Tient le feu continu plus longtemps (%d%% vs %d%%).", Integer.valueOf((int) (sMet.fluxRatio * 100f)), Integer.valueOf((int) (dMet.fluxRatio * 100f))), Color.CYAN, 2f);
        } else if (diffFlux >= 0.15f) {
            tp.addPara(X1Localisation.tr("  [+] TARGET Advantage (Flux): Better dissipation; Source will overload first.", "  [+] Avantage CIBLE (Flux) : Meilleure dissipation, la Source surchauffera en premier."), Color.YELLOW, 2f);
        }

        if (sMet.pdCount == 0 && dMet.pdCount >= 2) {
            tp.addPara(X1Localisation.tr("  [!] SOURCE Weakness: No PD defense against Target salvos.", "  [!] Faiblesse SOURCE : Aucune defense PD face aux salves de la Cible."), new Color(255, 120, 120), 2f);
        } else if (dMet.pdCount == 0 && sMet.pdCount >= 2) {
            tp.addPara(X1Localisation.tr("  [!] TARGET Weakness: No PD defense against Source salvos.", "  [!] Faiblesse CIBLE : Aucune defense PD face aux salves de la Source."), new Color(255, 120, 120), 2f);
        }
        tp.setParaFontDefault();
    }

    private static void afficherSyntheseComparativeAudit(TooltipMakerAPI tp, X1TacticalAuditReport.StateSnapshot sMet, X1TacticalAuditReport.StateSnapshot dMet) {
        tp.setParaFont(Fonts.DEFAULT_SMALL);
        int diffDps = sMet.totalDps - dMet.totalDps;
        int diffRange = sMet.weightedRange - dMet.weightedRange;
        int diffFlux = (int) ((sMet.fluxRatio - dMet.fluxRatio) * 100f);
        int diffDp = sMet.dpEffective - dMet.dpEffective;
        float diffDpsDp = getRatioParDp(sMet.totalDps, sMet.dpEffective) - getRatioParDp(dMet.totalDps, dMet.dpEffective);
        float diffShdDp = getRatioParDp(sMet.shieldEffectiveHp, sMet.dpEffective) - getRatioParDp(dMet.shieldEffectiveHp, dMet.dpEffective);

        String sDps = (diffDps >= 0 ? "+" : "") + diffDps + " DPS";
        String sRange = (diffRange >= 0 ? "+" : "") + diffRange + " su";
        String sFlux = (diffFlux >= 0 ? "+" : "") + diffFlux + "%";
        String sDp = (diffDp >= 0 ? "+" : "") + diffDp + " DP";
        String sDpsDp = String.format("%+.1f DPS/DP", Float.valueOf(diffDpsDp));
        String sShdDp = String.format("%+.0f Shd/DP", Float.valueOf(diffShdDp));

        tp.addPara(X1Localisation.tr("  Deltas: ", "  Ecarts : ") + sDps + X1Localisation.tr(" | Range ", " | Portee ") + sRange + " | Flux " + sFlux + " | " + sDp, Color.WHITE, 4f).setAlignment(Alignment.MID);
        tp.addPara(X1Localisation.tr("  Efficiency Deltas: ", "  Ecarts Rentabilite : ") + sDpsDp + " | " + sShdDp, new Color(255, 220, 110), 2f).setAlignment(Alignment.MID);
        tp.setParaFontDefault();
    }

    public static void afficherDetailsArchive(TooltipMakerAPI tp, String fileName, FleetMemberAPI cibleFallback) {
        if (tp == null || fileName == null || fileName.isEmpty()) return;
        X1StructureArchive arc = X1ArchiveDecoder.chargerDonnéesDepuisArchive(fileName);
        if (arc == null) return;
        String hullOrigin = X1RefitInspectTabsHelper.resoudreNomModItem(arc.hullModOrigin, arc.hullId);
        String title = (arc.hullName != null && !arc.hullName.isEmpty()) ? arc.hullName : arc.hullId;
        X1RefitWorkshopBuilder.ajouterSousTitreTransparent(tp, "ARCHIVE: " + title + " (" + hullOrigin + ")", arc.coqueDisponibleDansJeu ? Color.CYAN : Color.ORANGE, 8f);
        tp.setParaFont(Fonts.DEFAULT_SMALL);
        X1RefitStatsCalc.TacticalStats st = X1RefitStatsCalc.calculerStatsArchive(arc, cibleFallback);
        tp.addPara(X1Localisation.tr("  Est. OP: ", "  OP Estimes : ") + st.opUsed + " / " + st.opMax
                + "  |  Flux: " + arc.fluxVents + " Vents / " + arc.fluxCapacitors + " Caps", Color.WHITE, 4f);
        tp.addPara("  Cycle: " + arc.cycle + "  |  Cmd: " + arc.commander + X1Localisation.tr("  |  Officer: ", "  |  Officier : ") + arc.officier, Color.LIGHT_GRAY, 3f);
        tp.setParaFontDefault();
        X1RefitInspectTabsHelper.remplirContenuOngletArmesWingsModsArchive(tp, arc);
    }

    public static void afficherBlocProfilTactique(TooltipMakerAPI tp, String titre, X1TacticalProfile prof) {
        if (tp == null || prof == null) return;
        X1RefitWorkshopBuilder.ajouterSousTitreTransparent(tp, titre, Color.CYAN, 8f);
        tp.setParaFont(Fonts.DEFAULT_SMALL);
        tp.addPara(X1Localisation.tr("  • Tactical Role: ", "  • Role Tactique : ") + prof.primaryRole, Color.YELLOW, 4f);
        tp.addPara(X1Localisation.tr("  • Damage Focus: ", "  • Focus Degats : ") + prof.damageFocus, Color.WHITE, 3f);
        tp.addPara(X1Localisation.trf("  • Defense: %s  |  Avg. Range: %d su  |  PD: %d", "  • Defense : %s  |  Portee Moy. : %d su  |  PD : %d", prof.defenseStyle, Integer.valueOf(prof.weightedRange), Integer.valueOf(prof.pdCount)), Color.LIGHT_GRAY, 3f);
        tp.addPara(X1Localisation.tr("  • Officer Synergy: ", "  • Synergie Officier : ") + prof.officerSynergy + X1Localisation.tr("  |  Flux Load: ", "  |  Charge Flux : ") + Math.round(prof.fluxRatio * 100f) + "%", Color.CYAN, 3f);
        if (prof.strengths != null && !prof.strengths.isEmpty()) {
            tp.addPara(X1Localisation.tr("  [+] STRENGTHS:", "  [+] POINTS FORTS :"), Color.GREEN, 6f);
            for (int i = 0; i < prof.strengths.size(); i++) {
                tp.addPara("     • " + (String) prof.strengths.get(i), new Color(180, 245, 195), 2f);
            }
        }
        if (prof.weaknesses != null && !prof.weaknesses.isEmpty()) {
            tp.addPara(X1Localisation.tr("  [-] WEAKNESSES & WATCHOUTS:", "  [-] FAIBLESSES & VIGILANCE :"), new Color(255, 120, 120), 6f);
            for (int i = 0; i < prof.weaknesses.size(); i++) {
tp.addPara("     • " + (String) prof.weaknesses.get(i), new Color(255, 190, 190), 2f);
}
}
tp.setParaFontDefault();
}
private static void ajouterSousTitreGauche(TooltipMakerAPI tp, String titre, Color col, float padTop) {
tp.addSpacer(padTop);
tp.setParaFont(Fonts.ORBITRON_12);
LabelAPI lbl = tp.addPara(titre, col, 2f);
lbl.setAlignment(Alignment.LMID);
tp.setParaFontDefault();
}
public static void afficherAnalyseGlobaleFlotteComplete(CustomPanelAPI mainPanel, X1RefitState state, float w, float h) {
if (mainPanel == null || state == null) return;
X1RefitTacticalPanel.ajouterBoutonRetourPagePrecedente(mainPanel, state);
boolean isFleetArchive = "FLEET_ARCHIVE".equals(state.leftSourceMode);
int arcSlot = state.leftFleetArchiveSlot;
TooltipMakerAPI topTitle = mainPanel.createUIElement(w - 500f, 44f, false);
String headerTitle = isFleetArchive
? X1Localisation.trf("ARCHIVED FLEET TACTICAL ANALYSIS (#%d)", "ANALYSE TACTIQUE ARCHIVE FLOTTE (#%d)", Integer.valueOf(arcSlot))
: X1Localisation.tr("FLEET & COMMANDER TACTICAL ANALYSIS", "ANALYSE TACTIQUE FLOTTE & COMMANDANT");
String headerSub = isFleetArchive
? X1Localisation.tr("Full diagnostic of archived fleet roster, firepower breakdown, resilience and logistics.", "Diagnostic complet de la flotte archivee, repartition des degats, resilience et logistique.")
: X1Localisation.tr("Full diagnostic of included roster, firepower, resilience, commander skills and discovery tracks.", "Diagnostic complet des effectifs inclus, puissance de feu, resilience, competences commandant et pistes de decouverte.");
X1RefitWorkshopBuilder.ajouterTitreTransparent(topTitle, headerTitle, isFleetArchive ? Color.YELLOW : Color.CYAN, 0f);
topTitle.setParaFont(Fonts.DEFAULT_SMALL);
topTitle.addPara(headerSub, Color.LIGHT_GRAY, 2f).setAlignment(Alignment.MID);
topTitle.setParaFontDefault();
mainPanel.addUIElement(topTitle).inTL(250f, 10f);
float startY = 60f;
float bodyH = h - startY - 16f;
float leftW = (w - 56f) * 0.44f;
float rightW = (w - 56f) * 0.56f;
FleetSummary fs = isFleetArchive ? resumerArchiveFlotte(arcSlot) : resumerFlotteActiveFiltree(state);
float stripH = (fs.count > 24) ? 205f : ((fs.count > 12) ? 162f : 118f);
CustomUIPanelPlugin visPlugin = isFleetArchive
? (CustomUIPanelPlugin) new X1FleetArchiveCanvasPlugin(arcSlot)
: (CustomUIPanelPlugin) new X1FleetCanvasPlugin(state, null);
CustomPanelAPI visPanel = mainPanel.createCustomPanel(leftW, stripH, visPlugin);
mainPanel.addComponent(visPanel).inTL(20f, startY);
CustomPanelAPI leftListContainer = mainPanel.createCustomPanel(leftW, bodyH - stripH - 8f, null);
TooltipMakerAPI leftTp = leftListContainer.createUIElement(leftW, bodyH - stripH - 8f, true);
if (isFleetArchive) {
analyserArchiveFlotteDansColonne(leftTp, arcSlot);
} else {
analyserFlotteActiveDetailleeDansColonne(leftTp, state);
}
leftListContainer.addUIElement(leftTp).inTL(0f, 0f);
mainPanel.addComponent(leftListContainer).inTL(20f, startY + stripH + 8f);
CustomPanelAPI rightContainer = mainPanel.createCustomPanel(rightW, bodyH, null);
TooltipMakerAPI rightTp = rightContainer.createUIElement(rightW, bodyH, true);
if (isFleetArchive) {
ajouterSousTitreGauche(rightTp, X1Localisation.tr("1. ARCHIVE RECORD & COMMAND", "1. ENREGISTREMENT D'ARCHIVE & COMMANDEMENT"), new Color(130, 245, 185), 4f);
rightTp.setParaFont(Fonts.DEFAULT_SMALL);
String fName = X1FleetArchiveIO.getNomFichierFlotte(arcSlot);
String arcCmd = X1Localisation.tr("Unknown", "Inconnu");
String arcCycle = "";
if (Global.getSettings().fileExistsInCommon(fName)) {
try {
String raw = Global.getSettings().readTextFileFromCommon(fName);
String c = X1FleetArchiveIO.lireCleDansBloc(raw, "COMMANDER:");
if (!c.isEmpty()) arcCmd = c;
arcCycle = X1FleetArchiveIO.lireCleDansBloc(raw, "CYCLE:");
} catch (Throwable ignored) {}
}
rightTp.addPara(X1Localisation.trf("  • Archive Slot: #%d (%s)", "  • Slot d'Archive : #%d (%s)", Integer.valueOf(arcSlot), fName), Color.YELLOW, 4f);
rightTp.addPara(X1Localisation.tr("  • Recorded Commander: ", "  • Commandant Enregistre : ") + arcCmd
+ (!arcCycle.isEmpty() ? ("  |  Cycle: " + arcCycle) : ""), Color.CYAN, 3f);
rightTp.setParaFontDefault();
} else {
X1TacticalAuditReport.PlayerSkillAudit cmdAudit = X1RefitTacticalAnalyzer.auditerCompetencesJoueur(state);
ajouterSousTitreGauche(rightTp, X1Localisation.tr("1. COMMANDER SKILLS & DISCOVERY COHERENCE", "1. COMPETENCES DU COMMANDANT & COHERENCE DE DECOUVERTE"), new Color(130, 245, 185), 4f);
rightTp.setParaFont(Fonts.DEFAULT_SMALL);
rightTp.addPara(X1Localisation.trf("  • Level %d | Aptitude Points — Combat: %d | Leadership: %d | Tech: %d | Industry: %d",
"  • Niveau %d | Points par Branche — Combat : %d | Leadership : %d | Tech : %d | Industrie : %d",
Integer.valueOf(cmdAudit.playerLevel), Integer.valueOf(cmdAudit.combatPts), Integer.valueOf(cmdAudit.leadershipPts),
Integer.valueOf(cmdAudit.technologyPts), Integer.valueOf(cmdAudit.industryPts)), Color.WHITE, 4f);
rightTp.addPara(X1Localisation.tr("  • Natural Tendency: ", "  • Tendance Naturelle : ") + cmdAudit.detectedPlaystyle, Color.CYAN, 3f);
for (int i = 0; i < cmdAudit.synergiesWithFleet.size(); i++) {
rightTp.addPara("  [+] " + (String) cmdAudit.synergiesWithFleet.get(i), Color.GREEN, 2f);
}
for (int i = 0; i < cmdAudit.discoveryOpportunities.size(); i++) {
rightTp.addPara("  -> " + (String) cmdAudit.discoveryOpportunities.get(i), new Color(185, 235, 255), 2f);
}
rightTp.setParaFontDefault();
}
String sec2Title = isFleetArchive
? X1Localisation.tr("2. ARCHIVED FLEET DOCTRINAL SUMMARY", "2. SYNTHESE DOCTRINALE DE LA FLOTTE ARCHIVEE")
: X1Localisation.tr("2. ACTIVE FLEET DOCTRINAL SUMMARY", "2. SYNTHESE DOCTRINALE DE LA FLOTTE ACTIVE");
ajouterSousTitreGauche(rightTp, sec2Title, Color.CYAN, 10f);
rightTp.setParaFont(Fonts.DEFAULT_SMALL);
String exclInfo = (!isFleetArchive && fs.excludedCount > 0)
? X1Localisation.trf(" (%d excluded)", " (%d exclu(s))", Integer.valueOf(fs.excludedCount))
: "";
rightTp.addPara(X1Localisation.tr("  • Roster: ", "  • Effectif : ") + fs.count + " (" + fs.totalDP + " DP)" + exclInfo
+ " — Cap:" + fs.cap + " | Cru:" + fs.cru + " | Des:" + fs.des + " | Fri:" + fs.fri, Color.YELLOW, 4f);
rightTp.addPara(X1Localisation.tr("  • Tactical Roles: Long Range (", "  • Orientations Tactiques : Longue Portee (") + fs.countLongRange
+ X1Localisation.tr(") | Close Brawl (", ") | Assaut Rapproche (") + fs.countBrawl
+ X1Localisation.tr(") | Carriers (", ") | Porte-Nefs (") + fs.countCarrier + ")", new Color(165, 245, 195), 3f);
rightTp.addPara(X1Localisation.tr("  • Command & Condition: ", "  • Commandement & Etat : ") + fs.officersCount + "/" + fs.count
+ X1Localisation.tr(" officers | Avg. CR: ", " officiers | CR Moyen : ") + fs.avgCrPct
+ X1Localisation.tr("% | Ships with D-Mods: ", "% | Vaisseaux avec D-Mods : ") + fs.dmodShips, Color.LIGHT_GRAY, 3f);
for (int i = 0; i < fs.strengths.size(); i++) {
rightTp.addPara("  [+] " + (String) fs.strengths.get(i), Color.GREEN, 3f);
}
for (int i = 0; i < fs.weaknesses.size(); i++) {
rightTp.addPara("  [-] " + (String) fs.weaknesses.get(i), new Color(255, 130, 130), 3f);
}
rightTp.setParaFontDefault();
ajouterSousTitreGauche(rightTp, X1Localisation.tr("3. FIREPOWER & DAMAGE BREAKDOWN", "3. PUISSANCE DE FEU & REPARTITION DES DEGATS"), new Color(255, 215, 90), 10f);
rightTp.setParaFont(Fonts.DEFAULT_SMALL);
int sumTypeDps = Math.max(1, fs.kinDps + fs.heDps + fs.enDps + fs.misDps);
int pKin = (fs.kinDps * 100) / sumTypeDps;
int pHe = (fs.heDps * 100) / sumTypeDps;
int pEn = (fs.enDps * 100) / sumTypeDps;
int pMis = (fs.misDps * 100) / sumTypeDps;
float fleetDpsPerDp = getRatioParDp(fs.totalDps, fs.totalDP);
rightTp.addPara(X1Localisation.tr("  • Total DPS: ", "  • DPS Total : ") + fs.totalDps
+ String.format(" (%.1f DPS/DP)", Float.valueOf(fleetDpsPerDp))
+ X1Localisation.tr("  |  Weighted Avg. Range: ", "  |  Portee Moyenne Ponderee : ") + fs.avgRange + " su", Color.WHITE, 4f);
rightTp.addPara(X1Localisation.tr("  • Breakdown: Kinetic ", "  • Repartition : Cinetique ") + fs.kinDps + " (" + pKin + "%) | HE " + fs.heDps + " (" + pHe + "%) | Energy " + fs.enDps + " (" + pEn + "%) | Missiles " + fs.misDps + " (" + pMis + "%)", Color.CYAN, 3f);
rightTp.setParaFontDefault();
if (!isFleetArchive) {
X1FleetAdvisorHelper.FleetSummary adv = X1FleetAdvisorHelper.analyserFlotteJoueur(null);
CampaignFleetAPI playerFleet = (Global.getSector() != null) ? Global.getSector().getPlayerFleet() : null;
ajouterSousTitreGauche(rightTp, X1Localisation.tr("4. CAMPAIGN LOGISTICS & AUTONOMY", "4. LOGISTIQUE & AUTONOMIE DE CAMPAGNE"), new Color(165, 245, 195), 10f);
rightTp.setParaFont(Fonts.DEFAULT_SMALL);
float curSupplies = (playerFleet != null && playerFleet.getCargo() != null) ? playerFleet.getCargo().getSupplies() : 0f;
float curFuel = (playerFleet != null && playerFleet.getCargo() != null) ? playerFleet.getCargo().getFuel() : 0f;
int daysAutonomy = (adv.supplyPerDay > 0.05f) ? (int) (curSupplies / adv.supplyPerDay) : 999;
int lyAutonomy = (adv.fuelPerLY > 0.05f) ? (int) (curFuel / adv.fuelPerLY) : 999;
String slowTxt = !adv.slowestShipName.isEmpty() ? (X1Localisation.tr(" (Slowest: ", " (Frein : ") + adv.slowestShipName + ")") : "";
rightTp.addPara(X1Localisation.tr("  • Fleet Speed: Max Burn ", "  • Vitesse Flotte : Burn Max ") + adv.minBurn + slowTxt, Color.WHITE, 4f);
rightTp.addPara(X1Localisation.trf("  • Consumption: %.1f Supplies/d  |  %.1f Fuel/LY", "  • Consommation : %.1f Supplies/j  |  %.1f Fuel/AL", Float.valueOf(adv.supplyPerDay), Float.valueOf(adv.fuelPerLY)), Color.CYAN, 3f);
rightTp.addPara(X1Localisation.tr("  • Estimated Autonomy: ~", "  • Autonomie Estimee : ~") + daysAutonomy + X1Localisation.tr(" days (", " jours (") + (int) curSupplies
+ X1Localisation.tr(" sup.) | ~", " sup.) | ~") + lyAutonomy + X1Localisation.tr(" LY (", " AL (") + (int) curFuel + " fuel)", (daysAutonomy < 15 || lyAutonomy < 15) ? Color.ORANGE : Color.GREEN, 3f);
rightTp.setParaFontDefault();
} else {
ajouterSousTitreGauche(rightTp, X1Localisation.tr("4. ARCHIVED FLEET SIMULATED LOGISTICS", "4. LOGISTIQUE SIMULEE DE LA FLOTTE ARCHIVEE"), new Color(165, 245, 195), 10f);
rightTp.setParaFont(Fonts.DEFAULT_SMALL);
rightTp.addPara(X1Localisation.trf("  • Simulated Maintenance: ~%.1f Supplies/day  |  Fuel: ~%.1f Fuel/LY",
"  • Entretien Simule : ~%.1f Supplies/jour  |  Carburant : ~%.1f Fuel/AL",
Float.valueOf(fs.suppliesMonth / 30f), Float.valueOf((float) fs.maxFuel)), Color.CYAN, 4f);
rightTp.addPara(X1Localisation.tr("  • Total Cargo Capacity: ", "  • Capacite Soute Totale : ") + fs.maxCargo + " | Fighter Bays: " + fs.totalBays, Color.LIGHT_GRAY, 3f);
rightTp.setParaFontDefault();
}
rightContainer.addUIElement(rightTp).inTL(0f, 0f);
mainPanel.addComponent(rightContainer).inTL(36f + leftW, startY);
}
private static void analyserFlotteActiveDetailleeDansColonne(TooltipMakerAPI tp, X1RefitState state) {
if (tp == null || Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return;
ajouterSousTitreGauche(tp, X1Localisation.tr("DETAILED ACTIVE FLEET ROSTER", "COMPOSITION DETAILLEE DE LA FLOTTE ACTIVE"), Color.CYAN, 4f);
List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
tp.setParaFont(Fonts.DEFAULT_SMALL);
for (int i = 0; i < members.size(); i++) {
FleetMemberAPI m = (FleetMemberAPI) members.get(i);
if (m == null) continue;
X1TacticalProfile prof = X1RefitTacticalAnalyzer.analyserVaisseau(m);
X1RefitState.ShipDoctrineConfig cfg = (state != null) ? state.getDoctrinePourVaisseau(m.getId()) : new X1RefitState.ShipDoctrineConfig();
String cap = (m.getCaptain() != null && !m.getCaptain().isDefault()) ? ("Cmd: " + m.getCaptain().getNameString()) : X1Localisation.tr("No officer", "Sans officier");
String polTag = X1RefitState.SHIP_POLICY_LOCKED.equals(cfg.policy)
? X1Localisation.tr(" [LOCKED - EXCLUDED]", " [VERROUILLE - EXCLU]")
: (X1RefitState.SHIP_POLICY_DONOR_ONLY.equals(cfg.policy) ? X1Localisation.tr(" [DONOR]", " [DONNEUR]") : "");
tp.addPara("  • " + m.getShipName() + " (" + m.getHullSpec().getHullName() + ") - " + (int) m.getDeploymentPointsCost() + " DP" + polTag,
X1RefitState.SHIP_POLICY_LOCKED.equals(cfg.policy) ? new Color(255, 130, 130) : Color.WHITE, 5f);
tp.addPara("     " + prof.primaryRole + " | Rng: " + prof.weightedRange + " su | CR: " + Math.round(m.getRepairTracker().getCR() * 100f) + "% | " + cap, Color.LIGHT_GRAY, 1f);
}
tp.setParaFontDefault();
}
private static void afficherComparaisonFlottes3Colonnes(CustomPanelAPI mainPanel, X1RefitState state, float leftX, float centerX, float rightX, float startY, float sideW, float centerW, float bodyH) {
TooltipMakerAPI headLeft = mainPanel.createUIElement(sideW, 28f, false);
X1RefitWorkshopBuilder.ajouterTitreTransparent(headLeft, X1Localisation.tr("SOURCE FLEET", "FLOTTE SOURCE"), Color.CYAN, 0f);
mainPanel.addUIElement(headLeft).inTL(leftX, startY);
TooltipMakerAPI headMid = mainPanel.createUIElement(centerW, 28f, false);
X1RefitWorkshopBuilder.ajouterTitreTransparent(headMid, X1Localisation.tr("COMPARATIVE ANALYSIS", "ANALYSE COMPARATIVE"), new Color(130, 245, 185), 0f);
mainPanel.addUIElement(headMid).inTL(centerX, startY);
TooltipMakerAPI headRight = mainPanel.createUIElement(sideW, 28f, false);
X1RefitWorkshopBuilder.ajouterTitreTransparent(headRight, X1Localisation.tr("TARGET FLEET", "FLOTTE CIBLE"), Color.YELLOW, 0f);
mainPanel.addUIElement(headRight).inTL(rightX, startY);
ajouterSelecteurFlotteCibleDirect(mainPanel, state, rightX, startY + 30f, sideW);
boolean srcIsArchive = "FLEET_ARCHIVE".equals(state.leftSourceMode);
FleetSummary srcSum = srcIsArchive ? resumerArchiveFlotte(state.leftFleetArchiveSlot) : resumerFlotteActiveFiltree(state);
boolean dstIsActive = "ACTIVE_FLEET".equals(state.rightTargetMode);
FleetSummary dstSum = dstIsActive ? resumerFlotteActiveFiltree(state) : resumerArchiveFlotte(state.rightFleetArchiveSlot);
float leftScrollY = startY + 34f;
float leftScrollH = bodyH - 34f;
int maxShips = Math.max(srcSum.count, dstSum.count);
float visH = (maxShips > 24) ? 215f : ((maxShips > 12) ? 175f : 148f);
if (srcSum.valid) {
CustomUIPanelPlugin srcPlugin = srcIsArchive
? (CustomUIPanelPlugin) new X1FleetArchiveCanvasPlugin(state.leftFleetArchiveSlot)
: (CustomUIPanelPlugin) new X1FleetCanvasPlugin(state, null);
CustomPanelAPI srcVis = mainPanel.createCustomPanel(sideW - 8f, visH, srcPlugin);
mainPanel.addComponent(srcVis).inTL(leftX, leftScrollY);
CustomPanelAPI leftContainer = mainPanel.createCustomPanel(sideW, leftScrollH - visH - 6f, null);
TooltipMakerAPI leftTp = leftContainer.createUIElement(sideW, leftScrollH - visH - 6f, true);
if (srcIsArchive) analyserArchiveFlotteDansColonne(leftTp, state.leftFleetArchiveSlot);
else analyserFlotteActiveDansColonne(leftTp);
leftContainer.addUIElement(leftTp).inTL(0f, 0f);
mainPanel.addComponent(leftContainer).inTL(leftX, leftScrollY + visH + 6f);
} else {
CustomPanelAPI leftContainer = mainPanel.createCustomPanel(sideW, leftScrollH, null);
TooltipMakerAPI leftTp = leftContainer.createUIElement(sideW, leftScrollH, true);
leftTp.addPara(X1Localisation.trf("Fleet Archive Slot #%d is empty.", "Slot Archive Flotte #%d est vide.", Integer.valueOf(state.leftFleetArchiveSlot)), Color.GRAY, 10f).setAlignment(Alignment.MID);
leftContainer.addUIElement(leftTp).inTL(0f, 0f);
mainPanel.addComponent(leftContainer).inTL(leftX, leftScrollY);
}
construireColonneAnalyseCentraleFlottes(mainPanel, srcSum, dstSum, centerX, leftScrollY, centerW, leftScrollH);
float rightScrollY = startY + 62f;
float rightScrollH = bodyH - 62f;
if (dstSum.valid) {
CustomUIPanelPlugin dstPlugin = dstIsActive
? (CustomUIPanelPlugin) new X1FleetCanvasPlugin(state, null)
: (CustomUIPanelPlugin) new X1FleetArchiveCanvasPlugin(state.rightFleetArchiveSlot);
CustomPanelAPI dstVis = mainPanel.createCustomPanel(sideW - 8f, visH, dstPlugin);
mainPanel.addComponent(dstVis).inTL(rightX, rightScrollY);
CustomPanelAPI rightContainer = mainPanel.createCustomPanel(sideW, rightScrollH - visH - 6f, null);
TooltipMakerAPI rightTp = rightContainer.createUIElement(sideW, rightScrollH - visH - 6f, true);
if (dstIsActive) analyserFlotteActiveDansColonne(rightTp);
else analyserArchiveFlotteDansColonne(rightTp, state.rightFleetArchiveSlot);
rightContainer.addUIElement(rightTp).inTL(0f, 0f);
mainPanel.addComponent(rightContainer).inTL(rightX, rightScrollY + visH + 6f);
} else {
CustomPanelAPI rightContainer = mainPanel.createCustomPanel(sideW, rightScrollH, null);
TooltipMakerAPI rightTp = rightContainer.createUIElement(sideW, rightScrollH, true);
rightTp.setParaFont(Fonts.DEFAULT_SMALL);
rightTp.addPara(X1Localisation.trf("Fleet Archive Slot #%d is empty. Use < > arrows above to pick a saved slot.", "Slot Archive Flotte #%d vide. Utilisez les fleches < > ci-dessus pour choisir une archive occupee.", Integer.valueOf(state.rightFleetArchiveSlot)), Color.LIGHT_GRAY, 10f).setAlignment(Alignment.MID);
rightTp.setParaFontDefault();
rightContainer.addUIElement(rightTp).inTL(0f, 0f);
mainPanel.addComponent(rightContainer).inTL(rightX, rightScrollY);
}
}
private static void ajouterSelecteurFlotteCibleDirect(CustomPanelAPI mainPanel, X1RefitState state, float x, float y, float w) {
float arrowW = 32f;
float midW = w - (arrowW * 2f) - 8f;
TooltipMakerAPI tpPrev = mainPanel.createUIElement(arrowW, 24f, false);
tpPrev.addButton("<", "RIGHT_FLEET_SLOT_PREV", Color.CYAN, new Color(18, 34, 52), Alignment.MID, CutStyle.C2_MENU, arrowW, 22f, 0f);
mainPanel.addUIElement(tpPrev).inTL(x, y);
boolean isActive = "ACTIVE_FLEET".equals(state.rightTargetMode);
String fName = X1FleetArchiveIO.getNomFichierFlotte(state.rightFleetArchiveSlot);
boolean exists = Global.getSettings().fileExistsInCommon(fName);
String label = isActive
? X1Localisation.tr("Target: Active Fleet", "Cible : Flotte Active")
: X1Localisation.tr("Fleet Archive #", "Archive Flotte #") + state.rightFleetArchiveSlot + (exists ? " [OK]" : X1Localisation.tr(" [EMPTY]", " [VIDE]"));
TooltipMakerAPI tpMid = mainPanel.createUIElement(midW, 24f, false);
tpMid.addButton(label, "RIGHT_FLEET_SLOT_USE", !isActive ? Color.WHITE : Color.YELLOW,
!isActive ? new Color(25, 95, 140) : new Color(22, 36, 54), Alignment.MID, CutStyle.C2_MENU, midW, 22f, 0f);
mainPanel.addUIElement(tpMid).inTL(x + arrowW + 4f, y);
TooltipMakerAPI tpNext = mainPanel.createUIElement(arrowW, 24f, false);
tpNext.addButton(">", "RIGHT_FLEET_SLOT_NEXT", Color.CYAN, new Color(18, 34, 52), Alignment.MID, CutStyle.C2_MENU, arrowW, 22f, 0f);
mainPanel.addUIElement(tpNext).inTL(x + arrowW + midW + 8f, y);
}
private static void construireColonneAnalyseCentraleFlottes(CustomPanelAPI mainPanel, FleetSummary src, FleetSummary dst, float x, float y, float w, float h) {
float duelH = (src.valid && dst.valid) ? 225f : 56f;
CustomPanelAPI topMidContainer = mainPanel.createCustomPanel(w, duelH, null);
TooltipMakerAPI topMidTp = topMidContainer.createUIElement(w, duelH, true);
if (src.valid && dst.valid) {
afficherDuelCroiseFlottes(topMidTp, src, dst);
} else {
topMidTp.setParaFont(Fonts.DEFAULT_SMALL);
topMidTp.addPara(X1Localisation.tr("Select a Source Fleet and an occupied Target Fleet to display comparison.", "Selectionnez une Flotte Source et une Flotte Cible occupee pour afficher la confrontation."), Color.LIGHT_GRAY, 8f).setAlignment(Alignment.MID);
topMidTp.setParaFontDefault();
}
topMidContainer.addUIElement(topMidTp).inTL(0f, 0f);
mainPanel.addComponent(topMidContainer).inTL(x, y);
float splitY = y + duelH + 4f;
float splitH = h - duelH - 4f;
float halfW = (w - 8f) * 0.5f;
CustomPanelAPI leftMidContainer = mainPanel.createCustomPanel(halfW, splitH, null);
TooltipMakerAPI leftMidTp = leftMidContainer.createUIElement(halfW, splitH, true);
if (src.valid) {
afficherBlocProfilFlotteAligne(leftMidTp, X1Localisation.tr("SOURCE PROFILE", "PROFIL SOURCE"), src, Color.CYAN, Alignment.LMID);
}
leftMidContainer.addUIElement(leftMidTp).inTL(0f, 0f);
mainPanel.addComponent(leftMidContainer).inTL(x, splitY);
CustomPanelAPI rightMidContainer = mainPanel.createCustomPanel(halfW, splitH, null);
TooltipMakerAPI rightMidTp = rightMidContainer.createUIElement(halfW, splitH, true);
if (dst.valid) {
afficherBlocProfilFlotteAligne(rightMidTp, X1Localisation.tr("TARGET PROFILE", "PROFIL CIBLE"), dst, Color.YELLOW, Alignment.RMID);
}
rightMidContainer.addUIElement(rightMidTp).inTL(0f, 0f);
mainPanel.addComponent(rightMidContainer).inTL(x + halfW + 8f, splitY);
}
private static void afficherDuelCroiseFlottes(TooltipMakerAPI tp, FleetSummary src, FleetSummary dst) {
X1RefitWorkshopBuilder.ajouterSousTitreTransparent(tp, X1Localisation.tr("CROSS DUEL: HEAD-TO-HEAD", "DUEL CROISE : L'UN ENVERS L'AUTRE"), new Color(255, 215, 90), 2f);
tp.setParaFont(Fonts.DEFAULT_SMALL);
int dDps = src.totalDps - dst.totalDps;
if (dDps >= 400) {
tp.addPara(X1Localisation.trf("  [+] SOURCE Advantage (Fleet DPS): Superior overall firepower (+%d DPS).", "  [+] Avantage SOURCE (DPS Flotte) : Puissance de feu globale superieure (+%d DPS).", Integer.valueOf(dDps)), Color.CYAN, 3f);
} else if (dDps <= -400) {
tp.addPara(X1Localisation.trf("  [+] TARGET Advantage (Fleet DPS): Superior overall firepower (+%d DPS).", "  [+] Avantage CIBLE (DPS Flotte) : Puissance de feu globale superieure (+%d DPS).", Integer.valueOf(-dDps)), Color.YELLOW, 3f);
} else {
tp.addPara(X1Localisation.trf("  [=] Comparable overall firepower (%d vs %d DPS).", "  [=] Puissance de feu globale comparable (%d vs %d DPS).", Integer.valueOf(src.totalDps), Integer.valueOf(dst.totalDps)), Color.LIGHT_GRAY, 3f);
}
float sShdDp = getRatioParDp(src.totalShieldEffectiveHp, src.totalDP);
float dShdDp = getRatioParDp(dst.totalShieldEffectiveHp, dst.totalDP);
float diffShdDp = sShdDp - dShdDp;
if (diffShdDp >= 50.0f) {
tp.addPara(String.format(X1Localisation.tr("  [+] SOURCE Shield Pool (Shd/DP): Stronger fleet shield endurance (%.0f vs %.0f).", "  [+] Boucliers SOURCE (Shd/DP) : Meilleure endurance bouclier par DP (%.0f vs %.0f)."), Float.valueOf(sShdDp), Float.valueOf(dShdDp)), Color.CYAN, 2f);
} else if (diffShdDp <= -50.0f) {
tp.addPara(String.format(X1Localisation.tr("  [+] TARGET Shield Pool (Shd/DP): Stronger fleet shield endurance (%.0f vs %.0f).", "  [+] Boucliers CIBLE (Shd/DP) : Meilleure endurance bouclier par DP (%.0f vs %.0f)."), Float.valueOf(dShdDp), Float.valueOf(sShdDp)), Color.YELLOW, 2f);
}
int dRange = src.avgRange - dst.avgRange;
if (dRange >= 120) {
tp.addPara(X1Localisation.trf("  [+] SOURCE Advantage (Range): Long-range dominance (+%d su avg., %d Range units).", "  [+] Avantage SOURCE (Portee) : Engagements a longue distance (+%d su moy., %d unites Range).", Integer.valueOf(dRange), Integer.valueOf(src.countLongRange)), Color.CYAN, 2f);
} else if (dRange <= -120) {
tp.addPara(X1Localisation.trf("  [+] TARGET Advantage (Range): Long-range dominance (+%d su avg., %d Range units).", "  [+] Avantage CIBLE (Portee) : Engagements a longue distance (+%d su moy., %d unites Range).", Integer.valueOf(-dRange), Integer.valueOf(dst.countLongRange)), Color.YELLOW, 2f);
}
if (src.countFluxStable > dst.countFluxStable + 1) {
tp.addPara(X1Localisation.trf("  [+] SOURCE Advantage (Flux): %d sustained-fire units (vs %d).", "  [+] Avantage SOURCE (Flux) : %d unites a tir soutenu (vs %d).", Integer.valueOf(src.countFluxStable), Integer.valueOf(dst.countFluxStable)), Color.CYAN, 2f);
} else if (dst.countFluxStable > src.countFluxStable + 1) {
tp.addPara(X1Localisation.trf("  [+] TARGET Advantage (Flux): %d sustained-fire units (vs %d).", "  [+] Avantage CIBLE (Flux) : %d unites a tir soutenu (vs %d).", Integer.valueOf(dst.countFluxStable), Integer.valueOf(src.countFluxStable)), Color.YELLOW, 2f);
}
int dHeavy = (src.cap + src.cru) - (dst.cap + dst.cru);
if (dHeavy >= 2) {
tp.addPara(X1Localisation.trf("  [+] SOURCE Advantage (Heavy Line): Dominates frontline brawl (+%d Capitals/Cruisers).", "  [+] Avantage SOURCE (Ligne lourde) : Domine le choc frontal (+%d Capitaux/Croiseurs).", Integer.valueOf(dHeavy)), Color.CYAN, 2f);
} else if (dHeavy <= -2) {
tp.addPara(X1Localisation.trf("  [+] TARGET Advantage (Heavy Line): Heavier battleline (%d more Capitals/Cruisers).", "  [+] Avantage CIBLE (Ligne lourde) : Ligne de bataille plus lourde (%d Capitaux/Croiseurs).", Integer.valueOf(-dHeavy)), Color.YELLOW, 2f);
}
String sDps = (dDps >= 0 ? "+" : "") + dDps + " DPS";
String sRng = (dRange >= 0 ? "+" : "") + dRange + " su";
String sDP = (src.totalDP - dst.totalDP >= 0 ? "+" : "") + (src.totalDP - dst.totalDP) + " DP";
float diffFleetDpsDp = getRatioParDp(src.totalDps, src.totalDP) - getRatioParDp(dst.totalDps, dst.totalDP);
String sDpsDp = String.format("%+.1f DPS/DP", Float.valueOf(diffFleetDpsDp));
String sShdDpStr = String.format("%+.0f Shd/DP", Float.valueOf(diffShdDp));
tp.addPara(X1Localisation.tr("  Deltas: ", "  Ecarts : ") + sDps + X1Localisation.tr(" | Range ", " | Portee ") + sRng + " | " + sDP + " | " + sDpsDp + " | " + sShdDpStr, Color.WHITE, 4f).setAlignment(Alignment.MID);
tp.setParaFontDefault();
}
private static void afficherBlocProfilFlotteAligne(TooltipMakerAPI tp, String titre, FleetSummary fs, Color titleCol, Alignment align) {
if (tp == null || fs == null) return;
tp.setParaFont(Fonts.ORBITRON_12);
LabelAPI hLbl = tp.addPara(titre, titleCol, 10f);
hLbl.setAlignment(align);
tp.setParaFont(Fonts.DEFAULT_SMALL);
float fleetDpsPerDp = getRatioParDp(fs.totalDps, fs.totalDP);
float fleetShdPerDp = getRatioParDp(fs.totalShieldEffectiveHp, fs.totalDP);
ajouterParaAlignee(tp, fs.count + X1Localisation.tr(" ships | ", " vaisseaux | ") + fs.totalDP + " DP", Color.YELLOW, 4f, align);
ajouterParaAlignee(tp, X1Localisation.trf("Fleet DPS: %d (%.1f/DP) | Range: %d su", "DPS Flotte : %d (%.1f/DP) | Portee : %d su", Integer.valueOf(fs.totalDps), Float.valueOf(fleetDpsPerDp), Integer.valueOf(fs.avgRange)), Color.WHITE, 3f, align);
if (fs.totalShieldEffectiveHp > 0) {
ajouterParaAlignee(tp, X1Localisation.trf("Shield Pool: %d (%.0f Shd/DP)", "Boucliers : %d PV (%.0f Shd/DP)", Integer.valueOf(fs.totalShieldEffectiveHp), Float.valueOf(fleetShdPerDp)), new Color(130, 215, 255), 3f, align);
}
ajouterParaAlignee(tp, X1Localisation.trf("Avg. Flux: %d%% (%d stable)", "Flux Moy. : %d%% (%d stables)", Integer.valueOf(fs.avgFluxPct), Integer.valueOf(fs.countFluxStable)), Color.CYAN, 3f, align);
ajouterParaAlignee(tp, "Orientations: Range:" + fs.countLongRange + " Brawl:" + fs.countBrawl + " Carrier:" + fs.countCarrier, new Color(165, 245, 195), 3f, align);
ajouterParaAlignee(tp, "Cap:" + fs.cap + " Cru:" + fs.cru + " Des:" + fs.des + " Fri:" + fs.fri, Color.LIGHT_GRAY, 3f, align);
if (fs.strengths != null && !fs.strengths.isEmpty()) {
ajouterParaAlignee(tp, X1Localisation.tr("[+] STRENGTHS:", "[+] POINTS FORTS :"), Color.GREEN, 8f, align);
for (int i = 0; i < fs.strengths.size(); i++) {
String txt = (align == Alignment.RMID) ? ((String) fs.strengths.get(i) + " •") : ("• " + (String) fs.strengths.get(i));
ajouterParaAlignee(tp, txt, new Color(180, 245, 195), 3f, align);
}
}
if (fs.weaknesses != null && !fs.weaknesses.isEmpty()) {
ajouterParaAlignee(tp, X1Localisation.tr("[-] WATCHOUTS:", "[-] VIGILANCE :"), new Color(255, 120, 120), 8f, align);
for (int i = 0; i < fs.weaknesses.size(); i++) {
String txt = (align == Alignment.RMID) ? ((String) fs.weaknesses.get(i) + " •") : ("• " + (String) fs.weaknesses.get(i));
ajouterParaAlignee(tp, txt, new Color(255, 190, 190), 3f, align);
}
}
tp.setParaFontDefault();
}
private static FleetSummary resumerFlotteActive() {
return resumerFlotteActiveFiltree(null);
}
private static FleetSummary resumerFlotteActiveFiltree(X1RefitState state) {
FleetSummary fs = new FleetSummary();
fs.label = X1Localisation.tr("Active Fleet", "Flotte Active");
if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return fs;
List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
if (members == null || members.isEmpty()) return fs;
fs.valid = true;
long rangeSum = 0L;
int armedCount = 0;
int fluxPctSum = 0;
int crPctSum = 0;
for (int i = 0; i < members.size(); i++) {
FleetMemberAPI m = (FleetMemberAPI) members.get(i);
if (m == null || m.getHullSpec() == null) continue;
if (state != null && state.estVaisseauVerrouille(m.getId())) {
fs.excludedCount++;
continue;
}
fs.count++;
HullSize hs = m.getHullSpec().getHullSize();
if (hs == HullSize.CAPITAL_SHIP) fs.cap++;
else if (hs == HullSize.CRUISER) fs.cru++;
else if (hs == HullSize.DESTROYER) fs.des++;
else fs.fri++;
fs.totalDP += (int) m.getDeploymentPointsCost();
fs.totalBays += m.getHullSpec().getFighterBays();
fs.totalArmor += (int) m.getHullSpec().getArmorRating();
fs.totalFluxCap += (int) m.getStats().getFluxCapacity().getModifiedValue();
fs.totalFluxDiss += (int) m.getStats().getFluxDissipation().getModifiedValue();
crPctSum += (int) (m.getRepairTracker().getCR() * 100f);
if (m.getCaptain() != null && !m.getCaptain().isDefault() && !m.getCaptain().isPlayer()) fs.officersCount++;
if (m.getVariant() != null) {
boolean hasDmod = false;
for (String hmId : m.getVariant().getHullMods()) {
HullModSpecAPI spec = Global.getSettings().getHullModSpec(hmId);
if (spec != null && spec.hasTag("dmod")) {
hasDmod = true;
break;
}
}
if (hasDmod) fs.dmodShips++;
}
X1TacticalAuditReport.StateSnapshot sm = X1RefitTacticalAnalyzer.calculerEtatVaisseauEquipe(m);
X1TacticalProfile prof = X1RefitTacticalAnalyzer.analyserVaisseau(m);
fs.totalDps += sm.totalDps;
fs.totalShieldEffectiveHp += sm.shieldEffectiveHp;
fs.kinDps += sm.kinDps;
fs.heDps += sm.heDps;
fs.enDps += sm.enDps;
fs.misDps += sm.misDps;
fs.pdDps += sm.pdDps;
fs.totalPdWeapons += sm.pdCount;
if (!m.isCivilian() && sm.pdCount == 0 && m.getHullSpec().getShieldType() != ShieldType.PHASE) {
fs.noPdCombatShips++;
}
if (m.getHullSpec().getShieldType() == ShieldType.PHASE) fs.phaseCount++;
else if (prof.defenseStyle.contains("BOUCLIER") || prof.defenseStyle.contains("SHIELD")) fs.shieldTankCount++;
else if (prof.defenseStyle.contains("BLINDAGE") || prof.defenseStyle.contains("ARMOR")) fs.armorTankCount++;
if (sm.weightedRange > 0) {
rangeSum += sm.weightedRange;
armedCount++;
}
fluxPctSum += (int) (sm.fluxRatio * 100f);
if (sm.fluxSustainable) fs.countFluxStable++;
if (m.getHullSpec().getFighterBays() >= 2 || prof.primaryRole.contains("CARRIER") || prof.primaryRole.contains("PORTE-NEFS")) fs.countCarrier++;
else if (sm.weightedRange >= 900) fs.countLongRange++;
else if (sm.weightedRange > 0 && sm.weightedRange <= 620) fs.countBrawl++;
if (prof.defenseStyle.contains("BOUCLIER") || prof.defenseStyle.contains("BLINDAGE") || prof.defenseStyle.contains("SHIELD") || prof.defenseStyle.contains("ARMOR")) fs.countTank++;
}
if (fs.count > 0) {
fs.avgRange = armedCount > 0 ? (int) (rangeSum / armedCount) : 0;
fs.avgFluxPct = fluxPctSum / fs.count;
fs.avgCrPct = crPctSum / fs.count;
}
finaliserForcesFaiblessesFlotte(fs);
return fs;
}
private static FleetSummary resumerArchiveFlotte(int slot) {
FleetSummary fs = new FleetSummary();
fs.label = X1Localisation.tr("Fleet Archive #", "Archive Flotte #") + slot;
String fName = X1FleetArchiveIO.getNomFichierFlotte(slot);
if (!Global.getSettings().fileExistsInCommon(fName)) return fs;
String raw = "";
try {
raw = Global.getSettings().readTextFileFromCommon(fName);
} catch (Throwable t) {
return fs;
}
List blocks = X1FleetArchiveIO.extraireBlocsVaisseaux(raw);
if (blocks.isEmpty()) return fs;
fs.valid = true;
long rangeSum = 0L;
int armedCount = 0;
int fluxPctSum = 0;
for (int i = 0; i < blocks.size(); i++) {
String blk = (String) blocks.get(i);
X1StructureArchive arc = X1ArchiveDecoder.decoderBlocTexte(blk);
if (arc == null || arc.hullId == null || arc.hullId.isEmpty() || !X1ModChecker.existeDansJeu(arc.hullId, X1ModChecker.TYPE_HULL)) continue;
ShipHullSpecAPI hs = Global.getSettings().getHullSpec(arc.hullId);
if (hs == null) continue;
fs.count++;
HullSize size = hs.getHullSize();
if (size == HullSize.CAPITAL_SHIP) fs.cap++;
else if (size == HullSize.CRUISER) fs.cru++;
else if (size == HullSize.DESTROYER) fs.des++;
else fs.fri++;
fs.totalBays += hs.getFighterBays();
boolean isPlayerCap = arc.officerIsPlayer || (arc.officier != null && !arc.officier.isEmpty() && arc.officier.equalsIgnoreCase(arc.commander));
if (!isPlayerCap && arc.officier != null && !arc.officier.isEmpty() && !"Aucun".equalsIgnoreCase(arc.officier) && !"None".equalsIgnoreCase(arc.officier) && !"No Officer Assigned".equalsIgnoreCase(arc.officier)) {
fs.officersCount++;
}
if (arc.hullmods != null) {
for (int m = 0; m < arc.hullmods.size(); m++) {
String hmId = (String) arc.hullmods.get(m);
if (X1ModChecker.existeDansJeu(hmId, X1ModChecker.TYPE_HULLMOD)) {
HullModSpecAPI spec = Global.getSettings().getHullModSpec(hmId);
if (spec != null && spec.hasTag("dmod")) {
fs.dmodShips++;
break;
}
}
}
}
X1RefitTacticalAnalyzer.TacticalState st = X1RefitTacticalAnalyzer.calculerEtatArchive(arc, null);
fs.totalDP += (st.dpEffective > 0) ? st.dpEffective : (int) hs.getSuppliesToRecover();
fs.totalArmor += (st.modArmor > 0) ? st.modArmor : (int) hs.getArmorRating();
fs.totalFluxCap += st.modFluxCap;
fs.totalFluxDiss += st.modFluxDiss;
fs.totalShieldEffectiveHp += st.shieldEffHp;
fs.suppliesMonth += (st.suppliesPerMonth > 0f) ? st.suppliesPerMonth : hs.getSuppliesPerMonth();
fs.maxFuel += Math.round((st.fuelPerLY > 0f) ? st.fuelPerLY : hs.getFuelPerLY());
fs.maxCargo += (st.cargoCap > 0) ? st.cargoCap : (int) hs.getCargo();
fs.totalDps += st.modTotalDps;
fs.kinDps += st.modKinDps;
fs.heDps += st.modHeDps;
fs.enDps += st.modEnDps;
fs.misDps += st.modMisDps;
fs.pdDps += st.modPdDps;
fs.totalPdWeapons += st.pdCount;
if (hs.getShieldType() != ShieldType.PHASE && st.pdCount == 0 && !hs.getHints().contains(ShipHullSpecAPI.ShipTypeHints.CIVILIAN)) {
fs.noPdCombatShips++;
}
if (hs.getShieldType() == ShieldType.PHASE) fs.phaseCount++;
else if (st.shieldTypeLabel.contains("BOUCLIER") || st.shieldTypeLabel.contains("SHIELD")) fs.shieldTankCount++;
else if (st.shieldTypeLabel.contains("BLINDAGE") || st.shieldTypeLabel.contains("ARMOR")) fs.armorTankCount++;
float ratio = (st.modFluxDiss > 0) ? ((float) st.modWeaponFlux / (float) st.modFluxDiss) : 0f;
if (st.weightedRange > 0) {
rangeSum += st.weightedRange;
armedCount++;
}
fluxPctSum += (int) (ratio * 100f);
if (ratio <= 1.0f) fs.countFluxStable++;
if (st.roleTag.contains("CARRIER") || st.roleTag.contains("PORTE-NEFS") || hs.getFighterBays() >= 2) fs.countCarrier++;
else if (st.weightedRange >= 900) fs.countLongRange++;
else if (st.weightedRange > 0 && st.weightedRange <= 620) fs.countBrawl++;
if (st.shieldTypeLabel.contains("BOUCLIER") || st.shieldTypeLabel.contains("BLINDAGE") || st.shieldTypeLabel.contains("SHIELD") || st.shieldTypeLabel.contains("ARMOR")) fs.countTank++;
}
if (fs.count > 0) {
fs.avgRange = armedCount > 0 ? (int) (rangeSum / armedCount) : 0;
fs.avgFluxPct = fluxPctSum / fs.count;
}
finaliserForcesFaiblessesFlotte(fs);
return fs;
}
private static void finaliserForcesFaiblessesFlotte(FleetSummary fs) {
if (fs.countFluxStable >= Math.max(1, fs.count / 2)) {
fs.strengths.add(X1Localisation.trf("Good overall thermal endurance (%d/%d stable)", "Bonne endurance thermique globale (%d/%d stables)", Integer.valueOf(fs.countFluxStable), Integer.valueOf(fs.count)));
}
if (fs.totalBays >= 4) {
fs.strengths.add(X1Localisation.trf("Strong carrier coverage (%d bays)", "Couverture aeronavale solide (%d baies)", Integer.valueOf(fs.totalBays)));
}
if ((fs.cap + fs.cru) >= 3) {
fs.strengths.add(X1Localisation.trf("Heavy battleline (%d Capitals/Cruisers)", "Ligne de bataille lourde (%d Capitaux/Croiseurs)", Integer.valueOf(fs.cap + fs.cru)));
}
if (fs.officersCount < Math.min(fs.count, 4)) {
fs.weaknesses.add(X1Localisation.trf("Limited command staff (%d officers across %d units)", "Encadrement limite (%d officiers sur %d unites)", Integer.valueOf(fs.officersCount), Integer.valueOf(fs.count)));
}
if (fs.avgFluxPct > 125) {
fs.weaknesses.add(X1Localisation.trf("High average flux load (%d%%)", "Charge flux moyenne elevee (%d%%)", Integer.valueOf(fs.avgFluxPct)));
}
}
private static void analyserFlotteActiveDansColonne(TooltipMakerAPI tp) {
if (tp == null || Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return;
X1RefitWorkshopBuilder.ajouterSousTitreTransparent(tp, X1Localisation.tr("ACTIVE FLEET ROSTER", "COMPOSITION DE LA FLOTTE ACTIVE"), Color.CYAN, 6f);
List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
tp.setParaFont(Fonts.DEFAULT_SMALL);
for (int i = 0; i < members.size(); i++) {
FleetMemberAPI m = (FleetMemberAPI) members.get(i);
if (m == null) continue;
X1TacticalProfile prof = X1RefitTacticalAnalyzer.analyserVaisseau(m);
String cap = (m.getCaptain() != null && !m.getCaptain().isDefault()) ? (" | Cmd: " + m.getCaptain().getNameString()) : "";
tp.addPara("  • " + m.getShipName() + " (" + m.getHullSpec().getHullName() + ") - " + (int) m.getDeploymentPointsCost() + " DP", Color.WHITE, 4f);
tp.addPara("     " + prof.primaryRole + " | Rng: " + prof.weightedRange + " su" + cap, Color.LIGHT_GRAY, 1f);
}
tp.setParaFontDefault();
}
private static void analyserArchiveFlotteDansColonne(TooltipMakerAPI tp, int slot) {
if (tp == null) return;
String fName = X1FleetArchiveIO.getNomFichierFlotte(slot);
if (!Global.getSettings().fileExistsInCommon(fName)) return;
String raw = "";
try {
raw = Global.getSettings().readTextFileFromCommon(fName);
} catch (Throwable t) {
return;
}
X1RefitWorkshopBuilder.ajouterSousTitreTransparent(tp, X1Localisation.tr("FLEET ARCHIVE ROSTER #", "COMPOSITION ARCHIVE FLOTTE #") + slot, Color.YELLOW, 6f);
List blocks = X1FleetArchiveIO.extraireBlocsVaisseaux(raw);
tp.setParaFont(Fonts.DEFAULT_SMALL);
for (int i = 0; i < blocks.size(); i++) {
String blk = (String) blocks.get(i);
String sName = X1FleetArchiveIO.lireCleDansBloc(blk, "SHIP_NAME:");
String hId = X1FleetArchiveIO.lireCleDansBloc(blk, "HULL_ID:");
String hullLabel = hId;
if (!hId.isEmpty() && X1ModChecker.existeDansJeu(hId, X1ModChecker.TYPE_HULL)) {
hullLabel = Global.getSettings().getHullSpec(hId).getHullName();
}
String off = X1FleetArchiveIO.lireCleDansBloc(blk, "OFFICER_NAME:");
String offTxt = !off.isEmpty() ? (" | Cmd: " + off) : "";
tp.addPara("  • " + (!sName.isEmpty() ? sName : X1Localisation.tr("Ship #", "Vaisseau #") + (i + 1)) + " (" + hullLabel + ")", Color.WHITE, 4f);
tp.addPara("     Hull ID: " + hId + offTxt, Color.LIGHT_GRAY, 1f);
}
tp.setParaFontDefault();
}
}
