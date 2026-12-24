package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.CutStyle;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import java.awt.Color;
import java.util.List;

public class X1RefitWorkshopBuilder {

    public static ButtonAPI btnGroupsFilterRef = null;
    public static ButtonAPI btnOfficerFilterRef = null;
    public static ButtonAPI btnImplantsFilterRef = null;
    public static ButtonAPI btnAlterationsFilterRef = null;
    public static ButtonAPI btnImportClipRef = null;
    public static ButtonAPI btnExportClipRef = null;
    public static ButtonAPI btnDowngradeSModRef = null;
    public static ButtonAPI btnPickTargetHintRef = null;
    public static ButtonAPI btnIncompatibleHullRef = null;
    public static ButtonAPI btnFleetReincludeRef = null;

    public static void construireAtelierPrincipal(CustomPanelAPI mainPanel, X1RefitState state, float w, float h) {
        if (mainPanel == null || state == null) return;
        construireCoucheGaucheAtelier(mainPanel, state, w, h);
        construireCoucheCentreAtelier(mainPanel, state, w, h);
        construireCoucheDroiteAtelier(mainPanel, state, w, h);
    }

    public static void construireCoucheGaucheAtelier(CustomPanelAPI leftPanel, X1RefitState state, float w, float h) {
        if (leftPanel == null || state == null) return;
        float colW = Math.max(360f, (w - 310f) * 0.5f);
        float frameH = h - 44f;
        construireColonneGauche(leftPanel, state, 20f, colW, frameH);
    }

    public static void construireCoucheCentreAtelier(CustomPanelAPI centerPanel, X1RefitState state, float w, float h) {
        if (centerPanel == null || state == null) return;
        btnGroupsFilterRef = null;
        btnOfficerFilterRef = null;
        btnImplantsFilterRef = null;
        btnAlterationsFilterRef = null;
        btnImportClipRef = null;
        btnExportClipRef = null;
        btnDowngradeSModRef = null;
        btnPickTargetHintRef = null;
        btnIncompatibleHullRef = null;
        btnFleetReincludeRef = null;

        TooltipMakerAPI langTp = centerPanel.createUIElement(116f, 34f, false);
        langTp.addButton(
                X1Localisation.isFrench() ? "Mod : Fr" : "Mod : Eng",
                "TOGGLE_LANGUAGE",
                Color.LIGHT_GRAY, new Color(20, 30, 44),
                Alignment.MID, CutStyle.C2_MENU, 108f, 24f, 0f
        );
        centerPanel.addUIElement(langTp).inTL((w * 0.5f) - 54f, 8f);

        float centerW = 248f;
        float centerX = (w * 0.5f) - (centerW * 0.5f);
        float frameH = h - 44f;
        construirePontCentral(centerPanel, state, centerX, centerW, frameH);
    }

    public static void construireCoucheDroiteAtelier(CustomPanelAPI rightPanel, X1RefitState state, float w, float h) {
        if (rightPanel == null || state == null) return;
        if (state.tagInputFieldRef != null) {
            try {
                String liveText = state.tagInputFieldRef.getText();
                if (liveText != null) state.customArchiveTag = liveText;
            } catch (Throwable ignored) {}
        }
        state.tagInputFieldRef = null;

        TooltipMakerAPI exitTp = rightPanel.createUIElement(244f, 36f, false);
        exitTp.addButton(
                X1Localisation.tr("CLOSE  TERMINAL  -  ESC", "FERMER  TERMINAL  -  ESC"),
                "BTN_EXIT",
                new Color(255, 135, 135), new Color(58, 22, 26),
                Alignment.MID, CutStyle.C2_MENU, 236f, 28f, 0f
        );
        rightPanel.addUIElement(exitTp).inTL(w - 252f, h - 36f);

        float colW = Math.max(360f, (w - 310f) * 0.5f);
        float frameH = h - 44f;
        construireColonneDroite(rightPanel, state, w - colW - 20f, colW, frameH);
    }

    private static boolean doitAfficherBarreTag(X1RefitState state) {
        if (state == null || "FLEET".equals(state.workshopEntityMode)) return false;
        return "COPY".equals(state.pendingAction);
    }

    private static boolean doitMasquerApercuDroite(X1RefitState state) {
        if (state == null || state.hoveredAction == null || state.hoveredAction.isEmpty()) return false;
        X1RefitHoverCenterBuilder.HoverBoxData box = X1RefitHoverCenterBuilder.construireEncadreCentral(state);
        return box != null && (!box.lines.isEmpty() || !box.columns.isEmpty()) && X1RefitHoverCenterBuilder.estGrandEncadreDroite(box);
    }

    public static void construireEncadreFlottantBas(CustomPanelAPI targetPanel, X1RefitState state, float w, float h) {
        if (targetPanel == null || state == null) return;

        float colW = Math.max(360f, (w - 310f) * 0.5f);
        float rightX = w - colW - 20f;
        float frameH = h - 44f;
        boolean showTagBar = doitAfficherBarreTag(state);
        float previewY = 128f + (showTagBar ? 28f : 0f);
        float previewH = Math.max(240f, frameH - previewY - 108f);

        X1RefitHoverCenterBuilder.HoverBoxData box = null;
        if (state.hoveredAction != null && !state.hoveredAction.isEmpty()) {
            box = X1RefitHoverCenterBuilder.construireEncadreCentral(state);
        }

        if (box != null && (!box.lines.isEmpty() || !box.columns.isEmpty()) && X1RefitHoverCenterBuilder.estGrandEncadreDroite(box)) {
            construireGrilleHorizontaleDroite(targetPanel, state, box, rightX, previewY, colW, previewH + 62f);
            return;
        }

        if (box != null && !box.lines.isEmpty()) {
            float boxW = 244f;
            float boxH = X1RefitBackdropPlugin.calculerHauteurEncadreFlottant(box);
            Color borderCol = X1RefitBackdropPlugin.getCouleurCelluleSurvol(state, box);
            float bx = (w * 0.5f) - (boxW * 0.5f);
            float topY = h - 86f - boxH;

            TooltipMakerAPI tp = targetPanel.createUIElement(boxW - 10f, boxH - 4f, false);
            tp.setParaFont(Fonts.ORBITRON_12);
            LabelAPI tLbl = tp.addPara(espacerMotsTitre(box.title), borderCol, 2f);
            tLbl.setAlignment(Alignment.MID);
            tp.setParaFont(Fonts.DEFAULT_SMALL);
            int nLines = box.lines.size();
            for (int i = 0; i != nLines; i++) {
                X1RefitHoverCenterBuilder.HoverLine hl = (X1RefitHoverCenterBuilder.HoverLine) box.lines.get(i);
                tp.addPara(hl.text, hl.color, 2f).setAlignment(Alignment.MID);
            }
            tp.setParaFontDefault();
            targetPanel.addUIElement(tp).inTL(bx + 5f, topY + 2f);
        }
    }

    private static void construireGrilleHorizontaleDroite(CustomPanelAPI targetPanel, X1RefitState state,
                                                          X1RefitHoverCenterBuilder.HoverBoxData box,
                                                          float rightX, float previewY, float colW, float totalH) {
        Color borderCol = X1RefitBackdropPlugin.getCouleurCelluleSurvol(state, box);

        if (box.columns != null && !box.columns.isEmpty()) {
            float headerH = 34f + (box.headerLines.size() * 16f);
            float footerH = box.footerLines.isEmpty() ? 0f : (20f + box.footerLines.size() * 22f);

            TooltipMakerAPI headTp = targetPanel.createUIElement(colW - 14f, headerH, false);
            headTp.setParaFont(Fonts.ORBITRON_16);
            LabelAPI tLbl = headTp.addPara(espacerMotsTitre(box.title), borderCol, 2f);
            tLbl.setAlignment(Alignment.MID);
            headTp.setParaFont(Fonts.DEFAULT_SMALL);
            int nHead = box.headerLines.size();
            for (int i = 0; i != nHead; i++) {
                X1RefitHoverCenterBuilder.HoverLine hl = (X1RefitHoverCenterBuilder.HoverLine) box.headerLines.get(i);
                LabelAPI hLbl = headTp.addPara(hl.text, hl.color, 2f);
                hLbl.setAlignment(Alignment.MID);
                if (hl.highlights != null && hl.highlightColors != null) {
                    hLbl.setHighlight(hl.highlights);
                    hLbl.setHighlightColors(hl.highlightColors);
                }
            }
            headTp.setParaFontDefault();
            targetPanel.addUIElement(headTp).inTL(rightX + 7f, previewY + 4f);

            float bodyY = previewY + headerH + 4f;
            float bodyH = Math.max(60f, totalH - headerH - (footerH != 0f ? footerH + 12f : 6f));
            int nbCols = box.columns.size();
            float gap = 6f;
            float innerW = colW - 16f;
            float cellW = (innerW - (gap * (nbCols - 1))) / nbCols;

            for (int c = 0; c != nbCols; c++) {
                X1RefitHoverCenterBuilder.HoverColumn col = (X1RefitHoverCenterBuilder.HoverColumn) box.columns.get(c);
                float cx = rightX + 8f + c * (cellW + gap);
                Color cAccent = (col.headerColor != null) ? col.headerColor : borderCol;

                TooltipMakerAPI colTp = targetPanel.createUIElement(cellW - 8f, bodyH - 8f, false);
                colTp.setParaFont(Fonts.DEFAULT_SMALL);
                LabelAPI chLbl = colTp.addPara(col.header, cAccent, 2f);
                chLbl.setAlignment(Alignment.MID);
                colTp.addSpacer(3f);
                int nItems = col.lines.size();
                for (int i = 0; i != nItems; i++) {
                    X1RefitHoverCenterBuilder.HoverLine hl = (X1RefitHoverCenterBuilder.HoverLine) col.lines.get(i);
                    colTp.addPara(hl.text, hl.color, 2f);
                }
                colTp.setParaFontDefault();
targetPanel.addUIElement(colTp).inTL(cx + 4f, bodyY + 4f);
}
if (footerH != 0f) {
float footerY = previewY + totalH - footerH - 6f;
TooltipMakerAPI footTp = targetPanel.createUIElement(innerW - 8f, footerH - 4f, false);
footTp.setParaFont(Fonts.DEFAULT_SMALL);
int nFoot = box.footerLines.size();
for (int i = 0; i != nFoot; i++) {
X1RefitHoverCenterBuilder.HoverLine hl = (X1RefitHoverCenterBuilder.HoverLine) box.footerLines.get(i);
LabelAPI fLbl = footTp.addPara(hl.text, hl.color, i == 0 ? 2f : 4f);
if (i == 0) fLbl.setAlignment(Alignment.MID);
}
footTp.setParaFontDefault();
targetPanel.addUIElement(footTp).inTL(rightX + 12f, footerY + 2f);
}
return;
}
TooltipMakerAPI titleTp = targetPanel.createUIElement(colW - 12f, 28f, false);
titleTp.setParaFont(Fonts.ORBITRON_16);
LabelAPI tLbl = titleTp.addPara(espacerMotsTitre(box.title), borderCol, 2f);
tLbl.setAlignment(Alignment.MID);
titleTp.setParaFontDefault();
targetPanel.addUIElement(titleTp).inTL(rightX + 6f, previewY + 6f);
int totalLines = box.lines.size();
int nbCols = (totalLines >= 25) ? 3 : 2;
float gap = 6f;
float innerW = colW - 16f;
float cellW = (innerW - (gap * (nbCols - 1))) / nbCols;
float bodyY = previewY + 36f;
float bodyH = totalH - 42f;
int perCol = (int) Math.ceil((double) totalLines / (double) nbCols);
for (int c = 0; c != nbCols; c++) {
int start = c * perCol;
if (start >= totalLines) break;
int end = Math.min(totalLines, start + perCol);
float cx = rightX + 8f + c * (cellW + gap);
TooltipMakerAPI colTp = targetPanel.createUIElement(cellW - 8f, bodyH - 8f, false);
colTp.setParaFont(Fonts.DEFAULT_SMALL);
for (int i = start; i != end; i++) {
X1RefitHoverCenterBuilder.HoverLine hl = (X1RefitHoverCenterBuilder.HoverLine) box.lines.get(i);
float pad = (hl.isHeader && i != start) ? 6f : 2f;
colTp.addPara(hl.text, hl.color, pad);
}
colTp.setParaFontDefault();
targetPanel.addUIElement(colTp).inTL(cx + 4f, bodyY + 4f);
}
}
private static void afficherZoneApercuDroite(CustomPanelAPI panel, X1RefitState state, float x, float previewY, float w, float previewH) {
boolean isRightShip = "FLEET".equals(state.rightTargetMode);
boolean isRightArc = "ARCHIVE".equals(state.rightTargetMode);
boolean isRightSlot = "SLOT".equals(state.rightTargetMode);
boolean isRightActiveFleet = "ACTIVE_FLEET".equals(state.rightTargetMode);
boolean isRightFleetSlot = "FLEET_SLOT".equals(state.rightTargetMode);
boolean isRightFleetFree = "FLEET_FREE_SLOT".equals(state.rightTargetMode);
if (isRightFleetFree) {
afficherApercuSlotLibreFlotte(panel, state, x, previewY, w);
} else if (isRightActiveFleet) {
ajouterApercuVisuelFlotteActive(panel, state, x, previewY, w, previewH);
} else if (isRightFleetSlot) {
ajouterApercuVisuelArchiveFlotte(panel, state.rightFleetArchiveSlot, x, previewY, w, previewH);
} else if (isRightShip && state.targetShip != null) {
X1RefitArchivePreview.ajouterApercuVaisseauFlotte(panel, state.targetShip, x, previewY, w, previewH);
afficherMetaVaisseau(panel, state.targetShip, x, previewY + previewH + 6f, w);
} else if (isRightArc) {
String rFile = state.getRightArchiveFile();
if (!rFile.isEmpty()) {
X1StructureArchive arc = state.getArchiveChargee(rFile);
X1RefitArchivePreview.ajouterApercuCoqueArchive(panel, state, arc, x, previewY, w, previewH);
afficherMetaArchive(panel, arc, rFile, x, previewY + previewH + 6f, w);
}
} else if (isRightSlot) {
afficherApercuSlotCible(panel, state, x, previewY, w, previewH);
}
}
public static String espacerMotsTitre(String texte) {
if (texte == null || texte.isEmpty()) return "";
return texte.trim().replaceAll("[ \t\n\r]+", "  ");
}
public static void ajouterTitreTransparent(TooltipMakerAPI tp, String texte, Color col, float padTop) {
tp.setParaFont(Fonts.ORBITRON_24AA);
LabelAPI lbl = tp.addPara(espacerMotsTitre(texte), col, padTop);
lbl.setAlignment(Alignment.MID);
tp.addSpacer(8f);
tp.setParaFontDefault();
}
public static void ajouterSousTitreTransparent(TooltipMakerAPI tp, String texte, Color col, float padTop) {
tp.setParaFont(Fonts.ORBITRON_16);
LabelAPI lbl = tp.addPara(espacerMotsTitre(texte), col, padTop);
lbl.setAlignment(Alignment.MID);
tp.addSpacer(8f);
tp.setParaFontDefault();
}
private static void construireColonneGauche(CustomPanelAPI mainPanel, X1RefitState state, float x, float w, float frameH) {
TooltipMakerAPI headTp = mainPanel.createUIElement(w, 36f, false);
ajouterTitreTransparent(headTp, X1Localisation.tr("SOURCE", "SOURCE"), Color.CYAN, 0f);
mainPanel.addUIElement(headTp).inTL(x, 8f);
boolean isFleetMode = "FLEET".equals(state.workshopEntityMode);
float halfModeW = (w - 4f) * 0.5f;
TooltipMakerAPI modeShipTp = mainPanel.createUIElement(halfModeW, 24f, false);
modeShipTp.addButton(
X1Localisation.tr("SHIP  MODE", "MODE  VAISSEAU"),
"SET_MODE_SHIP",
!isFleetMode ? Color.WHITE : Color.LIGHT_GRAY,
!isFleetMode ? new Color(145, 98, 22) : new Color(16, 26, 40),
Alignment.MID, CutStyle.C2_MENU, halfModeW, 22f, 0f
);
mainPanel.addUIElement(modeShipTp).inTL(x, 46f);
TooltipMakerAPI modeFleetTp = mainPanel.createUIElement(halfModeW, 24f, false);
modeFleetTp.addButton(
X1Localisation.tr("FLEET  MODE", "MODE  FLOTTE"),
"SET_MODE_FLEET",
isFleetMode ? Color.WHITE : Color.LIGHT_GRAY,
isFleetMode ? new Color(95, 42, 138) : new Color(16, 26, 40),
Alignment.MID, CutStyle.C2_MENU, halfModeW, 22f, 0f
);
mainPanel.addUIElement(modeFleetTp).inTL(x + halfModeW + 4f, 46f);
float previewY = 136f;
float previewH = Math.max(244f, frameH - previewY - 124f);
if (!isFleetMode) {
boolean isLeftShip = "FLEET".equals(state.leftSourceMode);
String shipLabel = X1Localisation.tr("Ship  :  ", "Vaisseau  :  ") + getNomVaisseauIndex(state.leftShipIndex);
ajouterSelecteurFleches(mainPanel, x, 74f, w, shipLabel, "LEFT_FLEET_PREV", "LEFT_FLEET_USE", "LEFT_FLEET_NEXT", isLeftShip);
boolean isLeftArc = "ARCHIVE".equals(state.leftSourceMode);
String arcLabel = X1Localisation.tr("Ship  Archive  :  ", "Archive  Vaisseau  :  ") + getNomArchiveIndex(state, state.selectedArchiveIndex);
ajouterSelecteurFleches(mainPanel, x, 102f, w, arcLabel, "LEFT_ARC_PREV", "LEFT_ARC_USE", "LEFT_ARC_NEXT", isLeftArc);
if (isLeftArc) {
String curFile = state.getSelectedArchiveFile();
if (!curFile.isEmpty()) {
X1StructureArchive arc = state.getArchiveChargee(curFile);
X1RefitArchivePreview.ajouterApercuCoqueArchive(mainPanel, state, arc, x, previewY, w, previewH);
afficherMetaArchive(mainPanel, arc, curFile, x, previewY + previewH + 6f, w);
}
} else if (state.leftShip != null) {
X1RefitArchivePreview.ajouterApercuVaisseauFlotte(mainPanel, state.leftShip, x, previewY, w, previewH);
afficherMetaVaisseau(mainPanel, state.leftShip, x, previewY + previewH + 6f, w);
}
} else {
boolean isLeftActiveFleet = "ACTIVE_FLEET".equals(state.leftSourceMode);
TooltipMakerAPI flActTp = mainPanel.createUIElement(w, 24f, false);
flActTp.addButton(X1Localisation.trf("Current  Fleet  (%d  ships)", "Flotte  Actuelle  (%d  vaisseaux)", Integer.valueOf(getPlayerFleetCount())), "LEFT_FLEET_ACTIVE_USE",
isLeftActiveFleet ? Color.WHITE : Color.LIGHT_GRAY,
isLeftActiveFleet ? new Color(25, 95, 140) : new Color(16, 26, 40),
Alignment.MID, CutStyle.C2_MENU, w, 22f, 0f);
mainPanel.addUIElement(flActTp).inTL(x, 74f);
boolean isLeftFleetArc = "FLEET_ARCHIVE".equals(state.leftSourceMode);
String flArcLabel = getLibelleSlotFlotte(state.leftFleetArchiveSlot);
ajouterSelecteurFleches(mainPanel, x, 102f, w, flArcLabel, "LEFT_FLEET_ARC_PREV", "LEFT_FLEET_ARC_USE", "LEFT_FLEET_ARC_NEXT", isLeftFleetArc);
if (isLeftFleetArc) {
ajouterApercuVisuelArchiveFlotte(mainPanel, state.leftFleetArchiveSlot, x, previewY, w, previewH);
} else {
ajouterApercuVisuelFlotteActive(mainPanel, state, x, previewY, w, previewH);
}
}
ajouterLabelsRangeeLED(mainPanel, x, frameH - 30f, w);
}
private static void construireColonneDroite(CustomPanelAPI mainPanel, X1RefitState state, float x, float w, float frameH) {
TooltipMakerAPI headTp = mainPanel.createUIElement(w, 36f, false);
ajouterTitreTransparent(headTp, X1Localisation.tr("TARGET", "CIBLE"), Color.YELLOW, 0f);
mainPanel.addUIElement(headTp).inTL(x, 8f);
boolean isFleetMode = "FLEET".equals(state.workshopEntityMode);
if (!isFleetMode) {
boolean isRightShip = "FLEET".equals(state.rightTargetMode);
String targetLabel = isRightShip && state.targetShip != null
? (X1Localisation.tr("Ship  :  ", "Vaisseau  :  ") + getNomVaisseauIndex(state.targetShipIndex))
: X1Localisation.tr("Ship  :  Select", "Vaisseau  :  Selectionner");
ajouterSelecteurFleches(mainPanel, x, 46f, w, targetLabel, "RIGHT_FLEET_PREV", "RIGHT_FLEET_USE", "RIGHT_FLEET_NEXT", isRightShip);
boolean isRightArc = "ARCHIVE".equals(state.rightTargetMode);
String rightArcLabel = isRightArc
? (X1Localisation.tr("Ship  Archive  :  ", "Archive  Vaisseau  :  ") + getNomArchiveIndex(state, state.rightArchiveIndex))
: X1Localisation.tr("Ship  Archive  :  Select", "Archive  Vaisseau  :  Selectionner");
ajouterSelecteurFleches(mainPanel, x, 74f, w, rightArcLabel, "RIGHT_ARC_PREV", "RIGHT_ARC_USE", "RIGHT_ARC_NEXT", isRightArc);
boolean isRightSlot = "SLOT".equals(state.rightTargetMode);
String slotLabel = getLibelleSlotVaisseauCible(state, state.selectedSlot);
ajouterSelecteurFleches(mainPanel, x, 102f, w, slotLabel, "SLOT_PREV", "SLOT_USE", "SLOT_NEXT", isRightSlot);
} else {
boolean isRightActiveFleet = "ACTIVE_FLEET".equals(state.rightTargetMode);
TooltipMakerAPI flActTp = mainPanel.createUIElement(w, 24f, false);
flActTp.addButton(X1Localisation.trf("Target  :  Current  Fleet  (%d  ships)", "Cible  :  Flotte  Actuelle  (%d  vaisseaux)", Integer.valueOf(getPlayerFleetCount())), "RIGHT_FLEET_ACTIVE_USE",
isRightActiveFleet ? Color.WHITE : Color.LIGHT_GRAY,
isRightActiveFleet ? new Color(25, 95, 140) : new Color(16, 26, 40),
Alignment.MID, CutStyle.C2_MENU, w, 22f, 0f);
mainPanel.addUIElement(flActTp).inTL(x, 46f);
boolean isRightFleetSlot = "FLEET_SLOT".equals(state.rightTargetMode);
String flSlotLabel = getLibelleSlotFlotte(state.rightFleetArchiveSlot);
ajouterSelecteurFleches(mainPanel, x, 74f, w, flSlotLabel, "RIGHT_FLEET_SLOT_PREV", "RIGHT_FLEET_SLOT_USE", "RIGHT_FLEET_SLOT_NEXT", isRightFleetSlot);
boolean isRightFleetFree = "FLEET_FREE_SLOT".equals(state.rightTargetMode);
int identSlot = X1FleetArchiveIO.trouverArchiveFlotteIdentique(state);
String freeBtnLabel = (identSlot > 0)
? X1Localisation.trf("Free  slot  (Identical  archive  :  #%d)", "Slot  libre  (Archive  identique  :  #%d)", Integer.valueOf(identSlot))
: X1Localisation.tr("Free  slot  to  archive", "Slot  libre  pour  archiver");
TooltipMakerAPI flFreeTp = mainPanel.createUIElement(w, 24f, false);
flFreeTp.addButton(freeBtnLabel, "RIGHT_FLEET_FREE_USE",
isRightFleetFree ? Color.WHITE : Color.LIGHT_GRAY,
isRightFleetFree ? (identSlot > 0 ? new Color(36, 76, 118) : new Color(25, 95, 140)) : new Color(16, 26, 40),
Alignment.MID, CutStyle.C2_MENU, w, 22f, 0f);
mainPanel.addUIElement(flFreeTp).inTL(x, 102f);
}
boolean showTagBar = doitAfficherBarreTag(state);
if (showTagBar) {
ajouterBarreIntituleArchive(mainPanel, state, x, 136f, w);
}
float previewY = 136f + (showTagBar ? 28f : 0f);
float previewH = Math.max(224f, frameH - previewY - 124f);
if (!doitMasquerApercuDroite(state)) {
afficherZoneApercuDroite(mainPanel, state, x, previewY, w, previewH);
}
if (!state.pendingAction.isEmpty()) {
boolean showOfficerCheck = "PASTE".equals(state.pendingAction)
&& "FLEET".equals(state.leftSourceMode)
&& "FLEET".equals(state.rightTargetMode)
&& state.leftShip != null
&& state.targetShip != null
&& !state.leftShip.getId().equals(state.targetShip.getId())
&& state.filterOfficer;
if (showOfficerCheck) {
X1RefitSkillHelper.OfficerTransferCheck chk =
X1RefitSkillHelper.evaluerTransferabiliteOfficier(state.leftShip, state.targetShip);
TooltipMakerAPI chkTp = mainPanel.createUIElement(w, 22f, false);
chkTp.setParaFont(Fonts.DEFAULT_SMALL);
LabelAPI cLbl = chkTp.addPara(chk.reason, chk.canTransfer ? new Color(130, 245, 185) : new Color(255, 165, 95), 0f);
cLbl.setAlignment(Alignment.MID);
chkTp.setParaFontDefault();
mainPanel.addUIElement(chkTp).inTL(x, frameH - 88f);
}
float cancelW = Math.min(130f, w * 0.34f);
float valW = w - cancelW - 6f;
TooltipMakerAPI valTp = mainPanel.createUIElement(valW, 34f, false);
state.btnValidateRef = valTp.addButton(getLibelleConfirmation(state), "BTN_VALIDATE", new Color(25, 165, 75), new Color(15, 95, 45), Alignment.MID, CutStyle.C2_MENU, valW, 28f, 0f);
mainPanel.addUIElement(valTp).inTL(x, frameH - 66f);
TooltipMakerAPI canTp = mainPanel.createUIElement(cancelW, 34f, false);
canTp.addButton(X1Localisation.tr("CANCEL", "ANNULER"), "BTN_CANCEL_ACTION", new Color(255, 135, 135), new Color(62, 22, 26), Alignment.MID, CutStyle.C2_MENU, cancelW, 28f, 0f);
mainPanel.addUIElement(canTp).inTL(x + valW + 6f, frameH - 66f);
}
ajouterLabelsRangeeLED(mainPanel, x, frameH - 30f, w);
}
private static void afficherApercuSlotLibreFlotte(CustomPanelAPI mainPanel, X1RefitState state, float x, float y, float w) {
int identSlot = X1FleetArchiveIO.trouverArchiveFlotteIdentique(state);
TooltipMakerAPI emptyTp = mainPanel.createUIElement(w, 150f, false);
if (identSlot > 0) {
ajouterSousTitreTransparent(emptyTp, X1Localisation.trf("IDENTICAL  ARCHIVE  :  #%d", "ARCHIVE  IDENTIQUE  :  #%d", Integer.valueOf(identSlot)), new Color(120, 225, 255), 4f);
emptyTp.addPara(
X1Localisation.trf("An exact archive of this source fleet already exists on Fleet Archive #%d.", "Une archive exacte de cette flotte source est deja enregistree sur Archive Flotte #%d.", Integer.valueOf(identSlot)),
Color.LIGHT_GRAY, 4f
).setAlignment(Alignment.MID);
emptyTp.addPara(
X1Localisation.tr("You can still save a new copy in a free slot.", "Vous pouvez tout de meme enregistrer une nouvelle copie sur un slot libre."),
new Color(130, 245, 185), 6f
).setAlignment(Alignment.MID);
} else {
ajouterSousTitreTransparent(emptyTp, X1Localisation.tr("FREE  SLOT  TO  ARCHIVE", "SLOT  LIBRE  POUR  ARCHIVER"), Color.GREEN, 4f);
emptyTp.addPara(
X1Localisation.tr("Ready to record the source fleet into a free slot.", "Pret pour enregistrer la flotte source dans un slot libre."),
Color.LIGHT_GRAY, 4f
).setAlignment(Alignment.MID);
}
mainPanel.addUIElement(emptyTp).inTL(x, y + 60f);
}
private static String getLibelleConfirmation(X1RefitState state) {
if ("COPY".equals(state.pendingAction)) {
boolean overwrite = isCibleVaisseauOccupee(state);
return overwrite
? X1Localisation.tr("CONFIRM  :  OVERWRITE", "VALIDER  :  ECRASER")
: X1Localisation.tr("CONFIRM  :  SAVE  BUILD", "VALIDER  :  ENREGISTRER");
}
if ("PASTE".equals(state.pendingAction)) {
String dst = (state.targetShip != null) ? state.targetShip.getShipName() : X1Localisation.tr("Target", "Cible");
return X1Localisation.tr("CONFIRM  :  APPLY  TO  ", "VALIDER  :  APPLIQUER  SUR  ") + dst;
}
if ("STRIP_SMODS".equals(state.pendingAction)) {
String srcName = (state.leftShip != null) ? ("  (" + state.leftShip.getShipName() + ")") : "";
return state.stripWipeTotal
? X1Localisation.tr("CONFIRM  :  RECYCLE  S-MODS", "VALIDER  :  RECYCLER  S-MODS") + srcName
: X1Localisation.tr("CONFIRM  :  DOWNGRADE  S-MODS", "VALIDER  :  DECLASSER  S-MODS") + srcName;
}
if ("FLEET_SAVE".equals(state.pendingAction)) {
boolean overwrite = "FLEET_SLOT".equals(state.rightTargetMode) && X1FleetArchiveIO.estSlotFlotteOccupe(state.rightFleetArchiveSlot);
return overwrite
? X1Localisation.tr("CONFIRM  :  OVERWRITE  FLEET", "VALIDER  :  ECRASER  FLOTTE")
: X1Localisation.tr("CONFIRM  :  SAVE  FLEET", "VALIDER  :  ENREGISTRER  FLOTTE");
}
if ("FLEET_DUPLICATE".equals(state.pendingAction)) {
boolean overwrite = "FLEET_SLOT".equals(state.rightTargetMode) && X1FleetArchiveIO.estSlotFlotteOccupe(state.rightFleetArchiveSlot);
return overwrite
? X1Localisation.tr("CONFIRM  :  OVERWRITE  FLEET", "VALIDER  :  ECRASER  FLOTTE")
: X1Localisation.tr("CONFIRM  :  DUPLICATE  FLEET", "VALIDER  :  DUPLIQUER  FLOTTE");
}
if ("FLEET_RESTORE".equals(state.pendingAction)) {
return X1Localisation.trf("CONFIRM  :  RESTORE  FLEET  #%d", "VALIDER  :  RESTAURER  FLOTTE  #%d", Integer.valueOf(state.selectedFleetSlot));
}
return X1Localisation.tr("CONFIRM  (", "VALIDER  (") + state.pendingAction + ")";
}
private static void ajouterBarreIntituleArchive(CustomPanelAPI mainPanel, X1RefitState state, float x, float y, float w) {
float btnW = 128f;
float fieldW = w - btnW - 4f;
TooltipMakerAPI tfTp = mainPanel.createUIElement(fieldW, 24f, false);
state.tagInputFieldRef = tfTp.addTextField(fieldW, 22f, Fonts.DEFAULT_SMALL, 0f);
state.tagInputFieldRef.setText(state.customArchiveTag != null ? state.customArchiveTag : "");
mainPanel.addUIElement(tfTp).inTL(x, y);
TooltipMakerAPI btnTp = mainPanel.createUIElement(btnW, 24f, false);
btnTp.addButton(X1Localisation.tr("TAG  /  RENAME", "TAGGER  /  NOMMER"), "BTN_APPLY_ARCHIVE_TAG", new Color(130, 245, 185), new Color(20, 62, 48), Alignment.MID, CutStyle.C2_MENU, btnW, 22f, 0f);
mainPanel.addUIElement(btnTp).inTL(x + fieldW + 4f, y);
}
private static void ajouterApercuVisuelFlotteActive(CustomPanelAPI parent, X1RefitState state, float x, float y, float w, float h) {
CustomPanelAPI canvasPanel = parent.createCustomPanel(w, h, new X1FleetCanvasPlugin(state, null));
parent.addComponent(canvasPanel).inTL(x, y);
int cap = 0, cru = 0, des = 0, fri = 0;
float totalDP = 0f;
int total = 0;
if (Global.getSector() != null && Global.getSector().getPlayerFleet() != null) {
List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
total = members.size();
for (int i = 0; i != total; i++) {
FleetMemberAPI m = (FleetMemberAPI) members.get(i);
if (m == null || m.getHullSpec() == null) continue;
HullSize hs = m.getHullSpec().getHullSize();
if (hs == HullSize.CAPITAL_SHIP) cap++;
else if (hs == HullSize.CRUISER) cru++;
else if (hs == HullSize.DESTROYER) des++;
else fri++;
totalDP += m.getDeploymentPointsCost();
}
}
TooltipMakerAPI metaTp = parent.createUIElement(w, 66f, false);
metaTp.addPara(X1Localisation.trf("Total roster: %d ship(s)  |  DP: %d", "Effectif total : %d vaisseau(x)  |  DP : %d", Integer.valueOf(total), Integer.valueOf((int) totalDP)), Color.CYAN, 2f);
metaTp.addPara(X1Localisation.trf("Capitals: %d | Cruisers: %d | Destroyers: %d | Frigates: %d", "Capitaux : %d | Croiseurs : %d | Destroyers : %d | Fregates : %d", Integer.valueOf(cap), Integer.valueOf(cru), Integer.valueOf(des), Integer.valueOf(fri)), Color.WHITE, 2f);
metaTp.addPara(X1Localisation.tr("FULL DETAILS opens the Fleet Manager.", "DETAILS COMPLETS ouvre le Gestionnaire de Flotte."), Color.LIGHT_GRAY, 2f);
parent.addUIElement(metaTp).inTL(x, y + h + 6f);
}
private static void ajouterApercuVisuelArchiveFlotte(CustomPanelAPI parent, int slot, float x, float y, float w, float h) {
String fName = X1FleetArchiveIO.getNomFichierFlotte(slot);
if (!Global.getSettings().fileExistsInCommon(fName)) {
TooltipMakerAPI emptyTp = parent.createUIElement(w, 125f, false);
ajouterSousTitreTransparent(emptyTp, X1Localisation.tr("FREE  SLOT  TO  ARCHIVE", "SLOT  LIBRE  POUR  ARCHIVER"), Color.GREEN, 4f);
emptyTp.addPara(X1Localisation.tr("Ready to record the active fleet.", "Pret pour enregistrer la flotte actuelle."), Color.LIGHT_GRAY, 4f).setAlignment(Alignment.MID);
parent.addUIElement(emptyTp).inTL(x, y + 55f);
return;
}
String raw = "";
try {
raw = Global.getSettings().readTextFileFromCommon(fName);
} catch (Throwable t) {
return;
}
List blocks = X1FleetArchiveIO.extraireBlocsVaisseaux(raw);
if (blocks.isEmpty()) {
TooltipMakerAPI emptyTp = parent.createUIElement(w, 125f, false);
ajouterSousTitreTransparent(emptyTp, X1Localisation.tr("FREE  SLOT  TO  ARCHIVE", "SLOT  LIBRE  POUR  ARCHIVER"), Color.GREEN, 4f);
emptyTp.addPara(X1Localisation.tr("Ready to record the active fleet.", "Pret pour enregistrer la flotte actuelle."), Color.LIGHT_GRAY, 4f).setAlignment(Alignment.MID);
parent.addUIElement(emptyTp).inTL(x, y + 55f);
return;
}
int cap = 0, cru = 0, des = 0, fri = 0;
int nBlocks = blocks.size();
for (int i = 0; i != nBlocks; i++) {
String blk = (String) blocks.get(i);
String hId = X1FleetArchiveIO.lireCleDansBloc(blk, "HULL_ID:");
if (!hId.isEmpty() && X1ModChecker.existeDansJeu(hId, X1ModChecker.TYPE_HULL)) {
ShipHullSpecAPI spec = Global.getSettings().getHullSpec(hId);
if (spec != null) {
HullSize hs = spec.getHullSize();
if (hs == HullSize.CAPITAL_SHIP) cap++;
else if (hs == HullSize.CRUISER) cru++;
else if (hs == HullSize.DESTROYER) des++;
else fri++;
}
}
}
CustomPanelAPI shipPanel = parent.createCustomPanel(w, h, new X1FleetArchiveCanvasPlugin(slot));
parent.addComponent(shipPanel).inTL(x, y);
TooltipMakerAPI metaTp = parent.createUIElement(w, 66f, false);
metaTp.addPara(X1Localisation.trf("Fleet Archive #%d  |  Roster: %d ship(s)", "Archive Flotte #%d  |  Effectif : %d vaisseau(x)", Integer.valueOf(slot), Integer.valueOf(blocks.size())), Color.YELLOW, 2f);
metaTp.addPara(X1Localisation.trf("Capitals: %d | Cruisers: %d | Destroyers: %d | Frigates: %d", "Capitaux : %d | Croiseurs : %d | Destroyers : %d | Fregates : %d", Integer.valueOf(cap), Integer.valueOf(cru), Integer.valueOf(des), Integer.valueOf(fri)), Color.WHITE, 2f);
metaTp.addPara(X1Localisation.tr("File: saves/common/", "Fichier : saves/common/") + fName, new Color(130, 195, 225), 2f);
parent.addUIElement(metaTp).inTL(x, y + h + 6f);
}
private static void afficherMetaVaisseau(CustomPanelAPI parent, FleetMemberAPI m, float x, float y, float w) {
X1RefitStatsCalc.TacticalStats st = X1RefitStatsCalc.calculerStatsVaisseau(m);
TooltipMakerAPI metaTp = parent.createUIElement(w, 66f, false);
metaTp.addPara("OP : " + st.opUsed + " / " + st.opMax + " | S-Mods : " + st.smodCount, Color.CYAN, 2f);
metaTp.addPara("Flux : " + st.fluxCapacity + " (+" + st.fluxDissipation + "/s)", Color.WHITE, 2f);
metaTp.addPara(X1Localisation.trf("Weapons: %d | Wings: %d", "Armes : %d | Wings : %d", Integer.valueOf(st.weaponCount), Integer.valueOf(st.wingCount)), Color.LIGHT_GRAY, 2f);
parent.addUIElement(metaTp).inTL(x, y);
}
private static void afficherMetaArchive(CustomPanelAPI parent, X1StructureArchive arc, String fileName, float x, float y, float w) {
TooltipMakerAPI metaTp = parent.createUIElement(w, 84f, false);
String tagSuffix = (arc.buildTag != null && !arc.buildTag.trim().isEmpty()) ? (" | '" + arc.buildTag.trim() + "'") : "";
metaTp.addPara("Cycle : " + arc.cycle + " | Cmd : " + arc.commander + tagSuffix, Color.LIGHT_GRAY, 2f);
metaTp.addPara(X1Localisation.tr("Officer: ", "Officier : ") + arc.officier + arc.niveau, arc.isAI ? Color.ORANGE : Color.YELLOW, 2f);
metaTp.addPara(X1Localisation.trf("Weapons: %d | Wings: %d | S-Mods: %d", "Armes : %d | Wings : %d | S-Mods : %d", Integer.valueOf(arc.armes.size()), Integer.valueOf(arc.wings.size()), Integer.valueOf(arc.smods.size())), Color.CYAN, 2f);
if (fileName != null && !fileName.isEmpty()) {
metaTp.addPara(X1Localisation.tr("File: saves/common/", "Fichier : saves/common/") + fileName, new Color(130, 195, 225), 2f);
}
parent.addUIElement(metaTp).inTL(x, y);
}
private static void afficherApercuSlotCible(CustomPanelAPI mainPanel, X1RefitState state, float x, float y, float w, float h) {
String hullId = getHullIdReferencePourSlot(state);
String slotFile = (!hullId.isEmpty()) ? X1MecaniqueIO.assainirNomFichier(hullId, state.selectedSlot) : "";
if (!slotFile.isEmpty() && Global.getSettings().fileExistsInCommon(slotFile)) {
X1StructureArchive arc = state.getArchiveChargee(slotFile);
X1RefitArchivePreview.ajouterApercuCoqueArchive(mainPanel, state, arc, x, y, w, h);
TooltipMakerAPI metaTp = mainPanel.createUIElement(w, 66f, false);
String tagTxt = (arc.buildTag != null && !arc.buildTag.trim().isEmpty()) ? (" - '" + arc.buildTag.trim() + "'") : "";
metaTp.addPara(X1Localisation.trf("Occupied Slot (%s%s)", "Slot Occupe (%s%s)", arc.hullName, tagTxt), Color.YELLOW, 2f);
metaTp.addPara("Cycle : " + arc.cycle + X1Localisation.tr(" | Officer: ", " | Officier : ") + arc.officier, Color.LIGHT_GRAY, 2f);
metaTp.addPara(X1Localisation.tr("File: saves/common/", "Fichier : saves/common/") + slotFile, new Color(130, 195, 225), 2f);
mainPanel.addUIElement(metaTp).inTL(x, y + h + 6f);
} else {
List existingSlots = listerArchivesExistantesCoque(state, hullId);
float boxH = Math.min(h - 20f, 110f + (existingSlots.size() * 20f));
TooltipMakerAPI emptyTp = mainPanel.createUIElement(w, boxH, false);
ajouterSousTitreTransparent(emptyTp, X1Localisation.tr("FREE  SLOT  TO  ARCHIVE", "SLOT  LIBRE  POUR  ARCHIVER"), Color.GREEN, 4f);
emptyTp.addPara(X1Localisation.tr("Ready to record the source configuration.", "Pret pour enregistrer la configuration source."), Color.LIGHT_GRAY, 4f).setAlignment(Alignment.MID);
if (!hullId.isEmpty()) {
emptyTp.addSpacer(12f);
if (!existingSlots.isEmpty()) {
emptyTp.addPara(
X1Localisation.trf("Existing archive(s) for this hull (%d):", "Archive(s) existante(s) pour ce vaisseau (%d) :", Integer.valueOf(existingSlots.size())),
Color.YELLOW, 4f
).setAlignment(Alignment.MID);
String identTag = X1Localisation.tr("[IDENTICAL]", "[IDENTIQUE]");
for (int i = 0; i < existingSlots.size(); i++) {
String lineTxt = "• " + String.valueOf(existingSlots.get(i));
boolean isSame = lineTxt.contains(identTag);
LabelAPI itemLbl = emptyTp.addPara(lineTxt, isSame ? new Color(130, 245, 185) : new Color(255, 220, 110), 3f);
itemLbl.setAlignment(Alignment.MID);
if (isSame) {
itemLbl.setHighlight(identTag);
itemLbl.setHighlightColors(Color.GREEN);
}
}
} else {
emptyTp.addPara(
X1Localisation.tr("No existing archive for this hull.", "Aucune archive existante pour ce vaisseau."),
Color.GRAY, 4f
).setAlignment(Alignment.MID);
}
}
mainPanel.addUIElement(emptyTp).inTL(x, y + 40f);
}
}
private static List listerArchivesExistantesCoque(X1RefitState state, String hullId) {
List found = new java.util.ArrayList();
if (state == null || hullId == null || hullId.isEmpty()) return found;
for (int s = 1; s <= 20; s++) {
String fName = X1MecaniqueIO.assainirNomFichier(hullId, s);
if (!fName.isEmpty() && Global.getSettings().fileExistsInCommon(fName)) {
X1StructureArchive arc = state.getArchiveChargee(fName);
String tag = (arc != null && arc.buildTag != null && !arc.buildTag.trim().isEmpty())
? (" : '" + arc.buildTag.trim() + "'")
: "";
String off = (arc != null && arc.officier != null && !arc.officier.isEmpty()
&& !"Aucun".equalsIgnoreCase(arc.officier)
&& !"No Officer Assigned".equalsIgnoreCase(arc.officier))
? (" (" + arc.officier + ")")
: "";
String sameBadge = estArchiveIdentiqueASource(state, fName, arc)
? ("  " + X1Localisation.tr("[IDENTICAL]", "[IDENTIQUE]"))
: "";
found.add("Slot #" + s + tag + off + sameBadge);
}
}
return found;
}
private static boolean estArchiveIdentiqueASource(X1RefitState state, String targetFileName, X1StructureArchive targetArc) {
if (state == null || targetArc == null) return false;
if ("ARCHIVE".equals(state.leftSourceMode)) {
String srcFile = state.getSelectedArchiveFile();
if (!srcFile.isEmpty() && srcFile.equals(targetFileName)) return true;
if (!srcFile.isEmpty()) {
X1StructureArchive srcArc = state.getArchiveChargee(srcFile);
if (srcArc != null && srcArc.hullId != null && srcArc.hullId.equals(targetArc.hullId)) {
return srcArc.fluxVents == targetArc.fluxVents
&& srcArc.fluxCapacitors == targetArc.fluxCapacitors
&& srcArc.armes.equals(targetArc.armes)
&& srcArc.wings.equals(targetArc.wings)
&& srcArc.smods.equals(targetArc.smods)
&& srcArc.hullmods.equals(targetArc.hullmods);
}
}
return false;
}
if ("FLEET".equals(state.leftSourceMode) && state.leftShip != null && state.leftShip.getVariant() != null) {
ShipVariantAPI v = state.leftShip.getVariant();
if (v.getHullSpec() == null || targetArc.hullId == null || !targetArc.hullId.equals(v.getHullSpec().getHullId())) {
return false;
}
if (v.getNumFluxVents() != targetArc.fluxVents || v.getNumFluxCapacitors() != targetArc.fluxCapacitors) {
return false;
}
java.util.Map shipWeapons = new java.util.HashMap();
if (v.getFittedWeaponSlots() != null) {
for (String slotId : v.getFittedWeaponSlots()) {
String wId = v.getWeaponId(slotId);
if (wId != null && !wId.isEmpty()) shipWeapons.put(slotId, wId);
}
}
if (!shipWeapons.equals(targetArc.armes)) return false;
List shipWings = (v.getFittedWings() != null) ? new java.util.ArrayList(v.getFittedWings()) : new java.util.ArrayList();
java.util.Collections.sort(shipWings);
List arcWings = new java.util.ArrayList(targetArc.wings);
java.util.Collections.sort(arcWings);
if (!shipWings.equals(arcWings)) return false;
List shipSMods = (v.getSMods() != null) ? new java.util.ArrayList(v.getSMods()) : new java.util.ArrayList();
java.util.Collections.sort(shipSMods);
List arcSMods = new java.util.ArrayList(targetArc.smods);
java.util.Collections.sort(arcSMods);
if (!shipSMods.equals(arcSMods)) return false;
List shipHMods = new java.util.ArrayList();
if (v.getHullMods() != null) {
for (String hm : v.getHullMods()) {
if (hm != null && !hm.isEmpty() && !shipSMods.contains(hm)) shipHMods.add(hm);
}
}
java.util.Collections.sort(shipHMods);
List arcHMods = new java.util.ArrayList();
for (int i = 0; i < targetArc.hullmods.size(); i++) {
String hm = String.valueOf(targetArc.hullmods.get(i));
if (!arcSMods.contains(hm)) arcHMods.add(hm);
}
java.util.Collections.sort(arcHMods);
return shipHMods.equals(arcHMods);
}
return false;
}
private static boolean isCibleVaisseauOccupee(X1RefitState state) {
if (state == null) return false;
if ("ARCHIVE".equals(state.rightTargetMode)) {
String f = state.getRightArchiveFile();
return !f.isEmpty() && Global.getSettings().fileExistsInCommon(f);
}
if ("SLOT".equals(state.rightTargetMode)) {
String hullId = getHullIdReferencePourSlot(state);
if (hullId.isEmpty()) return false;
String slotFile = X1MecaniqueIO.assainirNomFichier(hullId, state.selectedSlot);
return !slotFile.isEmpty() && Global.getSettings().fileExistsInCommon(slotFile);
}
return false;
}
private static boolean peutComparerSourceEtCible(X1RefitState state) {
if (state == null) return false;
if ("NONE".equals(state.leftSourceMode) || "NONE".equals(state.rightTargetMode)) return false;
if ("FLEET".equals(state.workshopEntityMode)) {
if ("FLEET_FREE_SLOT".equals(state.rightTargetMode)) return false;
if ("FLEET_SLOT".equals(state.rightTargetMode) && !X1FleetArchiveIO.estSlotFlotteOccupe(state.rightFleetArchiveSlot)) return false;
if ("FLEET_ARCHIVE".equals(state.leftSourceMode) && !X1FleetArchiveIO.estSlotFlotteOccupe(state.leftFleetArchiveSlot)) return false;
if ("ACTIVE_FLEET".equals(state.leftSourceMode) && "ACTIVE_FLEET".equals(state.rightTargetMode)) return false;
if ("FLEET_ARCHIVE".equals(state.leftSourceMode) && "FLEET_SLOT".equals(state.rightTargetMode)
&& state.leftFleetArchiveSlot == state.rightFleetArchiveSlot) return false;
return true;
}
if ("SLOT".equals(state.rightTargetMode) && !isCibleVaisseauOccupee(state)) return false;
if ("ARCHIVE".equals(state.rightTargetMode) && state.getRightArchiveFile().isEmpty()) return false;
if ("FLEET".equals(state.rightTargetMode) && state.targetShip == null) return false;
if ("ARCHIVE".equals(state.leftSourceMode) && state.getSelectedArchiveFile().isEmpty()) return false;
if ("FLEET".equals(state.leftSourceMode) && state.leftShip == null) return false;
if ("FLEET".equals(state.leftSourceMode) && "FLEET".equals(state.rightTargetMode)
&& state.leftShip != null && state.targetShip != null
&& state.leftShip.getId().equals(state.targetShip.getId())) return false;
if ("ARCHIVE".equals(state.leftSourceMode) && "ARCHIVE".equals(state.rightTargetMode)
&& state.getSelectedArchiveFile().equals(state.getRightArchiveFile())) return false;
if ("ARCHIVE".equals(state.leftSourceMode) && "SLOT".equals(state.rightTargetMode)) {
String hullId = getHullIdReferencePourSlot(state);
String slotFile = (!hullId.isEmpty()) ? X1MecaniqueIO.assainirNomFichier(hullId, state.selectedSlot) : "";
if (!slotFile.isEmpty() && slotFile.equals(state.getSelectedArchiveFile())) return false;
}
return true;
}
private static void construirePontCentral(CustomPanelAPI mainPanel, X1RefitState state, float x, float w, float frameH) {
boolean isFleetMode = "FLEET".equals(state.workshopEntityMode);
float startY = Math.max(82f, (frameH * 0.5f) - 305f) + 48f;
TooltipMakerAPI tp = mainPanel.createUIElement(w, frameH - startY - 8f, false);
ajouterSousTitreTransparent(tp, X1Localisation.tr("COMMAND  BRIDGE", "PONT  DE  COMMANDE"), Color.CYAN, 0f);
tp.addButton(X1Localisation.tr("FULL  DETAILS", "DETAILS  COMPLETS"), "NAV_DETAILS", new Color(120, 225, 255), new Color(18, 52, 78), Alignment.MID, CutStyle.C2_MENU, w - 4f, 22f, 5f);
state.btnCompareRef = null;
if (peutComparerSourceEtCible(state)) {
state.btnCompareRef = tp.addButton("", "BTN_COMPARE", new Color(120, 225, 255), new Color(18, 52, 78), Alignment.MID, CutStyle.C2_MENU, w - 4f, 22f, 5f);
String cmpText = X1Localisation.tr("COMPARE  (SOURCE  VS  TARGET)", "COMPARER  (SOURCE  VS  CIBLE)");
LabelAPI cmpLbl = tp.addPara(cmpText, new Color(120, 225, 255), 0f);
cmpLbl.setAlignment(Alignment.MID);
cmpLbl.setHighlight("SOURCE", X1Localisation.tr("TARGET", "CIBLE"));
cmpLbl.setHighlightColors(Color.CYAN, Color.YELLOW);
cmpLbl.getPosition().belowLeft(state.btnCompareRef, -18f);
}
state.btnCopyRef = null;
state.btnPasteRef = null;
state.btnStripRef = null;
state.btnStripModeRef = null;
state.btnDeleteRef = null;
btnDowngradeSModRef = null;
ajouterBoutonActionPrincipaleDynamique(tp, state, w - 4f, isFleetMode);
if (!isFleetMode && "FLEET".equals(state.leftSourceMode) && state.leftShip != null) {
X1RefitStatsCalc.TacticalStats sStats = X1RefitStatsCalc.calculerStatsVaisseau(state.leftShip);
if (sStats != null && sStats.smodCount >= 1) {
state.btnStripRef = tp.addButton(
X1Localisation.tr("RECYCLE  S-MODS", "RECYCLER  S-MODS"),
"ACTION_PREP_STRIP",
new Color(255, 215, 110), new Color(46, 36, 18),
Alignment.MID, CutStyle.C2_MENU, w - 4f, 21f, 5f
);
btnDowngradeSModRef = tp.addButton(
X1Localisation.tr("DOWNGRADE  S-MODS", "DECLASSER  S-MODS"),
"ACTION_PREP_DOWNGRADE",
new Color(255, 190, 95), new Color(36, 30, 20),
Alignment.MID, CutStyle.C2_MENU, w - 4f, 21f, 4f
);
}
}
if (!isFleetMode) {
boolean isCompatibleApply = "FLEET".equals(state.rightTargetMode)
&& state.targetShip != null
&& estCoqueCompatiblePourAppliquer(state);
boolean isValidSave = ("SLOT".equals(state.rightTargetMode) || "ARCHIVE".equals(state.rightTargetMode))
&& (("FLEET".equals(state.leftSourceMode) && state.leftShip != null)
|| ("ARCHIVE".equals(state.leftSourceMode) && !state.getSelectedArchiveFile().isEmpty()));
if (isCompatibleApply || isValidSave) {
String fltToggleLbl = (state.showApplicationFilters ? "v  " : ">  ")
+ X1Localisation.tr("FILTERS", "FILTRES");
tp.addButton(
fltToggleLbl,
"TOGGLE_SHOW_APP_FILTERS",
state.showApplicationFilters ? Color.WHITE : new Color(135, 245, 185),
state.showApplicationFilters ? new Color(26, 78, 56) : new Color(18, 56, 40),
Alignment.MID, CutStyle.C2_MENU, w - 4f, 21f, 8f
);
if (state.showApplicationFilters) {
ajouterFiltresSourceContextuels(tp, state, w - 4f);
}
}
ajouterSousTitreTransparent(tp, X1Localisation.tr("CLIPBOARD", "PRESSE  PAPIERS"), new Color(130, 225, 245), 10f);
if (sourcePossedeOfficier(state)) {
btnOfficerFilterRef = tp.addButton(
X1Localisation.tr("OFFICER  BUILD  MEMO", "PENSE-BETE  OFFICIER"),
"BTN_SEND_OFFICER_MEMO",
new Color(255, 215, 70), new Color(48, 38, 18),
Alignment.MID, CutStyle.C2_MENU, w - 4f, 20f, 2f
);
}
float halfBtnW = (w - 8f) * 0.5f;
btnImportClipRef = tp.addButton(X1Localisation.tr("IMPORT  (V)", "IMPORTER  (V)"), "BTN_IMPORT_CLIPBOARD", new Color(130, 235, 175), new Color(18, 52, 42), Alignment.MID, CutStyle.C2_MENU, halfBtnW, 21f, 4f);
btnExportClipRef = tp.addButton(X1Localisation.tr("EXPORT  (C)", "EXPORTER  (C)"), "BTN_EXPORT_CLIPBOARD", new Color(120, 225, 255), new Color(18, 46, 68), Alignment.MID, CutStyle.C2_MENU, halfBtnW, 21f, 0f);
btnExportClipRef.getPosition().rightOfMid(btnImportClipRef, 4f);
}
if (isFleetMode && state.leftShip != null) {
boolean isExclu = state.lockedShipIds != null && state.lockedShipIds.contains(state.leftShip.getId());
final boolean isFlagshipCmd = (state.leftShip.getCaptain() != null && state.leftShip.getCaptain().isPlayer());
final String shipDisplayName = state.leftShip.getShipName();
String exLabel = X1Localisation.tr("Exclude  ", "Exclure  ") + shipDisplayName + (isFlagshipCmd ? " (Cmd)" : "");
ajouterBoutonFiltre(tp, exLabel, isExclu, "FLEET_LOCK_TOGGLE_" + state.leftShip.getId(), w - 4f);
tp.addTooltipToPrevious(new TooltipMakerAPI.TooltipCreator() {
public boolean isTooltipExpandable(Object tooltipParam) { return false; }
public float getTooltipWidth(Object tooltipParam) { return 360f; }
public void createTooltip(TooltipMakerAPI tooltip, boolean expanded, Object tooltipParam) {
tooltip.addPara(X1Localisation.tr(
"Fleet Ship Exclusion Toggle",
"Option d'exclusion de vaisseau de flotte"
), Color.CYAN, 0f);
tooltip.addPara(X1Localisation.tr(
"By default, this button targets the ship where the Commander is assigned (flagship), or the ship currently selected in Fleet Mode.",
"Par defaut, ce bouton cible uniquement le vaisseau ou est assigne le Commandant (vaisseau amiral), ou le vaisseau selectionne."
), Color.WHITE, 6f);
if (isFlagshipCmd) {
tooltip.addPara(X1Localisation.trf(
"Current target: %s (Commander Flagship)",
"Cible actuelle : %s (Vaisseau du Commandant)",
shipDisplayName
), new Color(255, 215, 110), 6f);
}
tooltip.addPara(X1Localisation.tr(
"• YES : Excludes this ship when saving or applying a fleet.\n• NO : Includes this ship normally in the fleet operation.",
"• OUI : Exclut ce vaisseau lors de la sauvegarde ou de l'application.\n• NON : Inclut normalement ce vaisseau dans l'operation de flotte."
), Color.LIGHT_GRAY, 6f);
}
}, TooltipMakerAPI.TooltipLocation.BELOW);
int slotArchive = "FLEET_ARCHIVE".equals(state.leftSourceMode) ? state.leftFleetArchiveSlot : state.rightFleetArchiveSlot;
String fName = X1FleetArchiveIO.getNomFichierFlotte(slotArchive);
if (Global.getSettings().fileExistsInCommon(fName)) {
state.selectedFleetSlot = slotArchive;
btnFleetReincludeRef = tp.addButton(X1Localisation.tr("Re-include  in  Slot  #", "Reinclure  dans  Slot  #") + slotArchive, "FLEET_UPDATE_ONE_IN_SLOT", new Color(255, 220, 110), new Color(48, 38, 18), Alignment.MID, CutStyle.C2_MENU, w - 4f, 20f, 5f);
}
}
if (!isFleetMode) {
FleetMemberAPI checkUndoShip = (state.leftShip != null && X1MecaniqueIO.hasBackupFor(state.leftShip))
? state.leftShip
: state.targetShip;
if (X1MecaniqueIO.hasBackupFor(checkUndoShip)) {
state.btnUndoRef = tp.addButton(X1Localisation.tr("UNDO", "ANNULER  (UNDO)"), "BTN_UNDO", Color.ORANGE, new Color(55, 32, 14), Alignment.MID, CutStyle.C2_MENU, w - 4f, 22f, 5f);
}
}
if (!state.lastStatusMessage.isEmpty()) {
tp.addPara(state.lastStatusMessage, state.lastStatusIsError ? Color.ORANGE : Color.GREEN, 5f);
}
mainPanel.addUIElement(tp).inTL(x + 2f, startY);
}
private static void ajouterBoutonActionPrincipaleDynamique(TooltipMakerAPI tp, X1RefitState state, float btnW, boolean isFleetMode) {
if ("NONE".equals(state.rightTargetMode)) {
String lbl = X1Localisation.tr("SELECT  A  TARGET  ->", "CHOISIR  UNE  CIBLE  ->");
btnPickTargetHintRef = tp.addButton(lbl, "NOOP_TARGET_HINT", new Color(255, 225, 115), new Color(46, 38, 16), Alignment.MID, CutStyle.C2_MENU, btnW, 22f, 5f);
return;
}
if (isFleetMode) {
if ("FLEET_ARCHIVE".equals(state.leftSourceMode) && "ACTIVE_FLEET".equals(state.rightTargetMode)) {
state.selectedFleetSlot = state.leftFleetArchiveSlot;
String lbl = X1Localisation.trf("RESTORE  FLEET  #%d", "RESTAURER  FLOTTE  #%d", Integer.valueOf(state.leftFleetArchiveSlot));
state.btnPasteRef = tp.addButton(lbl, "FLEET_RESTORE_PREVIEW", new Color(130, 245, 185), new Color(18, 64, 46), Alignment.MID, CutStyle.C2_MENU, btnW, 24f, 5f);
} else if ("FLEET_ARCHIVE".equals(state.leftSourceMode) && ("FLEET_SLOT".equals(state.rightTargetMode) || "FLEET_FREE_SLOT".equals(state.rightTargetMode))) {
boolean isFree = "FLEET_FREE_SLOT".equals(state.rightTargetMode);
int dstSlot = isFree
? X1FleetArchiveIO.trouverPremierSlotFlotteLibre()
: state.rightFleetArchiveSlot;
state.selectedFleetSlot = dstSlot;
boolean overwrite = !isFree && X1FleetArchiveIO.estSlotFlotteOccupe(dstSlot);
String lbl = overwrite
? X1Localisation.tr("OVERWRITE", "ECRASER")
: X1Localisation.tr("SAVE", "ENREGISTRER");
Color fg = overwrite ? new Color(255, 195, 110) : new Color(255, 225, 115);
Color bg = overwrite ? new Color(68, 36, 18) : new Color(58, 46, 18);
state.btnCopyRef = tp.addButton(lbl, "FLEET_DUPLICATE_PREVIEW", fg, bg, Alignment.MID, CutStyle.C2_MENU, btnW, 24f, 5f);
} else {
boolean isFree = "FLEET_FREE_SLOT".equals(state.rightTargetMode);
int slot = isFree
? X1FleetArchiveIO.trouverPremierSlotFlotteLibre()
: ("FLEET_SLOT".equals(state.rightTargetMode) ? state.rightFleetArchiveSlot : X1FleetArchiveIO.trouverPremierSlotFlotteLibre());
state.selectedFleetSlot = slot;
boolean overwrite = !isFree && "FLEET_SLOT".equals(state.rightTargetMode) && X1FleetArchiveIO.estSlotFlotteOccupe(slot);
String lbl = overwrite
? X1Localisation.tr("OVERWRITE", "ECRASER")
: X1Localisation.tr("SAVE", "ENREGISTRER");
Color fg = overwrite ? new Color(255, 195, 110) : new Color(255, 225, 115);
Color bg = overwrite ? new Color(68, 36, 18) : new Color(58, 46, 18);
state.btnCopyRef = tp.addButton(lbl, "FLEET_SAVE_PREVIEW", fg, bg, Alignment.MID, CutStyle.C2_MENU, btnW, 24f, 5f);
}
return;
}
if ("FLEET".equals(state.rightTargetMode) && state.targetShip != null) {
if (estCoqueCompatiblePourAppliquer(state)) {
String lbl = X1Localisation.tr("APPLY", "APPLIQUER");
state.btnPasteRef = tp.addButton(lbl, "ACTION_PREP_PASTE", new Color(130, 245, 185), new Color(18, 64, 46), Alignment.MID, CutStyle.C2_MENU, btnW, 24f, 5f);
} else {
String lbl = X1Localisation.tr("INCOMPATIBLE  HULL", "COQUE  INCOMPATIBLE");
btnIncompatibleHullRef = tp.addButton(lbl, "NOOP_INCOMPATIBLE_HULL", new Color(255, 130, 130), new Color(58, 22, 26), Alignment.MID, CutStyle.C2_MENU, btnW, 24f, 5f);
}
} else if (("SLOT".equals(state.rightTargetMode) || "ARCHIVE".equals(state.rightTargetMode))
&& (("FLEET".equals(state.leftSourceMode) && state.leftShip != null)
|| ("ARCHIVE".equals(state.leftSourceMode) && !state.getSelectedArchiveFile().isEmpty()))) {
boolean overwrite = isCibleVaisseauOccupee(state);
String lbl = overwrite
? X1Localisation.tr("OVERWRITE", "ECRASER")
: X1Localisation.tr("SAVE", "ENREGISTRER");
Color fg = overwrite ? new Color(255, 195, 110) : new Color(255, 225, 115);
Color bg = overwrite ? new Color(68, 36, 18) : new Color(58, 46, 18);
state.btnCopyRef = tp.addButton(lbl, "ACTION_PREP_COPY", fg, bg, Alignment.MID, CutStyle.C2_MENU, btnW, 24f, 5f);
} else {
String lbl = X1Localisation.tr("SELECT  A  TARGET  ->", "CHOISIR  UNE  CIBLE  ->");
btnPickTargetHintRef = tp.addButton(lbl, "NOOP_TARGET_HINT", new Color(255, 225, 115), new Color(46, 38, 16), Alignment.MID, CutStyle.C2_MENU, btnW, 22f, 5f);
}
}
private static ButtonAPI ajouterBoutonFiltre(TooltipMakerAPI tp, String label, boolean active, String id, float w) {
Color txt = active ? Color.GREEN : new Color(220, 120, 120);
Color bg = active ? new Color(18, 42, 32) : new Color(36, 20, 24);
return tp.addButton(label + "  :  " + (active ? X1Localisation.tr("YES", "OUI") : X1Localisation.tr("NO", "NON")), id, txt, bg, Alignment.MID, CutStyle.C2_MENU, w, 18f, 3f);
}
private static boolean estHullmodAiTweaks(String hmId) {
if (hmId == null || hmId.isEmpty()) return false;
String low = hmId.toLowerCase();
if (low.startsWith("aitweaks_") || low.startsWith("ai_tweaks_") || low.contains("aitweak")) return true;
try {
if (X1ModChecker.existeDansJeu(hmId, X1ModChecker.TYPE_HULLMOD)) {
String mod = X1ModChecker.getNomModOrigineParType(hmId, X1ModChecker.TYPE_HULLMOD);
if (mod != null && mod.toLowerCase().contains("ai tweaks")) return true;
}
} catch (Throwable ignored) {}
return false;
}
private static boolean sourcePossedeOfficier(X1RefitState state) {
if (state == null) return false;
if ("FLEET".equals(state.leftSourceMode) && state.leftShip != null) {
PersonAPI cap = state.leftShip.getCaptain();
return cap != null && !cap.isDefault() && !cap.isPlayer();
}
if ("ARCHIVE".equals(state.leftSourceMode) && !state.getSelectedArchiveFile().isEmpty()) {
X1StructureArchive arc = state.getArchiveChargee(state.getSelectedArchiveFile());
return arc != null && arc.officier != null && !arc.officier.isEmpty()
&& !"Aucun".equalsIgnoreCase(arc.officier)
&& !"No Officer Assigned".equalsIgnoreCase(arc.officier);
}
return false;
}
private static void ajouterFiltresSourceContextuels(TooltipMakerAPI tp, X1RefitState state, float btnW) {
boolean hasWeapons = false;
boolean hasHullmodsOrFlux = false;
boolean hasSMods = false;
boolean hasFighters = false;
boolean hasGroupsOrAgcAi = false;
boolean hasImplants = false;
boolean hasAlterations = false;
boolean hasFleetOfficer = false;
if ("FLEET".equals(state.leftSourceMode) && state.leftShip != null && state.leftShip.getVariant() != null) {
ShipVariantAPI v = state.leftShip.getVariant();
hasWeapons = v.getFittedWeaponSlots() != null && !v.getFittedWeaponSlots().isEmpty();
hasFighters = v.getFittedWings() != null && !v.getFittedWings().isEmpty();
hasSMods = v.getSMods() != null && !v.getSMods().isEmpty();
hasAlterations = !X1RefitModDetector.listerAlterationsVaisseau(state.leftShip).isEmpty();
boolean hasAiTweakMod = false;
int standardHmCount = 0;
if (v.getHullMods() != null) {
for (String hmId : v.getHullMods()) {
if (hmId == null || hmId.isEmpty()) continue;
if (estHullmodAiTweaks(hmId)) hasAiTweakMod = true;
if (!X1RefitModDetector.estHullmodAlteration(hmId)) standardHmCount++;
}
}
hasHullmodsOrFlux = standardHmCount > 0 || v.getNumFluxVents() > 0 || v.getNumFluxCapacitors() > 0;
hasGroupsOrAgcAi = (v.getWeaponGroups() != null && !v.getWeaponGroups().isEmpty())
|| X1RefitModDetector.aReglageAGC(state.leftShip)
|| hasAiTweakMod;
PersonAPI cap = state.leftShip.getCaptain();
if (cap != null && !cap.isDefault() && !cap.isPlayer()) {
hasFleetOfficer = true;
hasImplants = !X1RefitSkillHelper.detecterImplantsEtAugmentations(cap).isEmpty();
}
if (!hasImplants && Global.getSector() != null && Global.getSector().getPlayerPerson() != null) {
hasImplants = !X1RefitSkillHelper.detecterImplantsEtAugmentations(Global.getSector().getPlayerPerson()).isEmpty();
}
} else if ("ARCHIVE".equals(state.leftSourceMode) && !state.getSelectedArchiveFile().isEmpty()) {
X1StructureArchive arc = state.getArchiveChargee(state.getSelectedArchiveFile());
if (arc != null) {
hasWeapons = arc.armes != null && !arc.armes.isEmpty();
hasFighters = arc.wings != null && !arc.wings.isEmpty();
hasSMods = arc.smods != null && !arc.smods.isEmpty();
hasAlterations = arc.alterations != null && !arc.alterations.isEmpty();
boolean hasAiTweakMod = false;
if (arc.hullmods != null) {
for (int i = 0; i < arc.hullmods.size(); i++) {
String hmId = String.valueOf(arc.hullmods.get(i));
if (estHullmodAiTweaks(hmId)) hasAiTweakMod = true;
if (X1RefitModDetector.estHullmodAlteration(hmId)) hasAlterations = true;
}
}
hasHullmodsOrFlux = (arc.hullmods != null && !arc.hullmods.isEmpty()) || arc.fluxVents > 0 || arc.fluxCapacitors > 0;
hasGroupsOrAgcAi = (arc.weaponGroups != null && !arc.weaponGroups.isEmpty())
|| (arc.agcMemory != null && !arc.agcMemory.isEmpty())
|| (arc.agcTags != null && !arc.agcTags.isEmpty())
|| hasAiTweakMod;
if (arc.skillsMeta != null) {
for (int i = 0; i < arc.skillsMeta.size(); i++) {
X1SkillArchiveMeta sm = (X1SkillArchiveMeta) arc.skillsMeta.get(i);
if (sm != null && X1RefitSkillHelper.estSkillImplantOuAugment(sm.skillId)) {
hasImplants = true;
break;
}
}
}
}
}
int shown = 0;
if (hasWeapons) {
ajouterBoutonFiltre(tp, X1Localisation.tr("Weapons", "Armes"), state.filterWeapons, "TOGGLE_F_WEAPONS", btnW);
shown++;
}
if (hasHullmodsOrFlux) {
ajouterBoutonFiltre(tp, X1Localisation.tr("Hullmods  &  Flux", "Hullmods  &  Flux"), state.filterHullmods, "TOGGLE_F_HULLMODS", btnW);
shown++;
}
if (hasSMods) {
ajouterBoutonFiltre(tp, X1Localisation.tr("S-Mods", "S-Mods"), state.filterSMods, "TOGGLE_F_SMODS", btnW);
shown++;
}
if (hasFighters) {
ajouterBoutonFiltre(tp, X1Localisation.tr("Fighters", "Chasseurs"), state.filterFighters, "TOGGLE_F_FIGHTERS", btnW);
shown++;
}
if (hasGroupsOrAgcAi) {
btnGroupsFilterRef = ajouterBoutonFiltre(tp, X1Localisation.tr("Groups  &  AGC/AI", "Groupes  &  AGC/AI"), state.filterGroups, "TOGGLE_F_GROUPS", btnW);
shown++;
}
if (hasImplants) {
btnImplantsFilterRef = ajouterBoutonFiltre(tp, X1Localisation.tr("Cyber  Implants", "Implants  Cyber"), state.filterImplants, "TOGGLE_F_IMPLANTS", btnW);
shown++;
}
if (hasAlterations) {
btnAlterationsFilterRef = ajouterBoutonFiltre(tp, X1Localisation.tr("Alterations", "Alterations"), state.filterAlterations, "TOGGLE_F_ALTERATIONS", btnW);
shown++;
}
boolean isShipToShipApply = "FLEET".equals(state.leftSourceMode)
&& "FLEET".equals(state.rightTargetMode)
&& state.leftShip != null
&& state.targetShip != null
&& !state.leftShip.getId().equals(state.targetShip.getId());
if (hasFleetOfficer && isShipToShipApply) {
ajouterBoutonFiltre(tp, X1Localisation.tr("Transfer  Officer", "Transferer  Officier"), state.filterOfficer, "TOGGLE_F_OFFICER", btnW);
shown++;
}
if (shown == 0) {
tp.setParaFont(Fonts.DEFAULT_SMALL);
tp.addPara(X1Localisation.tr("No filterable element on source.", "Aucun element filtrable sur la source."), Color.GRAY, 3f).setAlignment(Alignment.MID);
tp.setParaFontDefault();
}
}
public static boolean estCoqueCompatiblePourAppliquer(X1RefitState state) {
if (state == null || state.targetShip == null || state.targetShip.getHullSpec() == null) return false;
String dstHullId = state.targetShip.getHullSpec().getHullId();
if (dstHullId == null || dstHullId.isEmpty()) return false;
String srcHullId = "";
if ("FLEET".equals(state.leftSourceMode) && state.leftShip != null && state.leftShip.getHullSpec() != null) {
srcHullId = state.leftShip.getHullSpec().getHullId();
} else if ("ARCHIVE".equals(state.leftSourceMode) && !state.getSelectedArchiveFile().isEmpty()) {
X1StructureArchive arc = state.getArchiveChargee(state.getSelectedArchiveFile());
if (arc != null && arc.hullId != null) srcHullId = arc.hullId;
}
return !srcHullId.isEmpty() && srcHullId.equals(dstHullId);
}
private static void ajouterSelecteurFleches(CustomPanelAPI mainPanel, float x, float y, float w, String label, String prevId, String midId, String nextId, boolean highlighted) {
float arrowW = 30f;
float midW = w - (arrowW * 2f) - 4f;
TooltipMakerAPI tpPrev = mainPanel.createUIElement(arrowW, 24f, false);
tpPrev.addButton("<", prevId, Color.CYAN, new Color(18, 34, 52), Alignment.MID, CutStyle.C2_MENU, arrowW, 22f, 0f);
mainPanel.addUIElement(tpPrev).inTL(x, y);
TooltipMakerAPI tpMid = mainPanel.createUIElement(midW, 24f, false);
if (highlighted) {
tpMid.addButton(label, midId, Color.WHITE, new Color(25, 95, 140), Alignment.MID, CutStyle.C2_MENU, midW, 22f, 0f);
} else {
tpMid.addButton(label, midId, Color.LIGHT_GRAY, new Color(16, 26, 40), Alignment.MID, CutStyle.C2_MENU, midW, 22f, 0f);
}
mainPanel.addUIElement(tpMid).inTL(x + arrowW + 2f, y);
TooltipMakerAPI tpNext = mainPanel.createUIElement(arrowW, 24f, false);
tpNext.addButton(">", nextId, Color.CYAN, new Color(18, 34, 52), Alignment.MID, CutStyle.C2_MENU, arrowW, 22f, 0f);
mainPanel.addUIElement(tpNext).inTL(x + arrowW + midW + 4f, y);
}
private static void ajouterLabelsRangeeLED(CustomPanelAPI mainPanel, float startX, float y, float colW) {
float gap = 5f;
float cellW = (colW - (gap * 4f)) / 5f;
String[] noms = new String[] { "AGC", "AI TWEAKS", "IMPLANTS CYBER", "ALTERATIONS", "PROG SMOD" };
for (int i = 0; i != 5; i++) {
TooltipMakerAPI tp = mainPanel.createUIElement(cellW, 20f, false);
tp.addPara(noms[i], Color.WHITE, 2f).setAlignment(Alignment.MID);
mainPanel.addUIElement(tp).inTL(startX + (cellW + gap) * i, y);
}
}
private static String getHullIdReferencePourSlot(X1RefitState state) {
FleetMemberAPI refShip = ("FLEET".equals(state.leftSourceMode) && state.leftShip != null) ? state.leftShip : state.targetShip;
String hullId = (refShip != null && refShip.getHullSpec() != null) ? refShip.getHullSpec().getHullId() : "";
if (hullId.isEmpty() && "ARCHIVE".equals(state.leftSourceMode)) {
String leftArcFile = state.getSelectedArchiveFile();
if (!leftArcFile.isEmpty()) {
X1StructureArchive leftArc = state.getArchiveChargee(leftArcFile);
if (leftArc != null && leftArc.hullId != null) hullId = leftArc.hullId;
}
}
return hullId;
}
private static String getLibelleSlotVaisseauCible(X1RefitState state, int slot) {
String hullId = getHullIdReferencePourSlot(state);
String hullName = "";
if (!hullId.isEmpty()) {
try {
ShipHullSpecAPI spec = Global.getSettings().getHullSpec(hullId);
if (spec != null && spec.getHullName() != null) hullName = spec.getHullName();
} catch (Throwable ignored) {}
}
String prefix = hullName.isEmpty()
? ("Slot  #" + slot + "  :  ")
: ("Slot  #" + slot + "  (" + hullName + ")  :  ");
if (hullId.isEmpty()) {
return prefix + X1Localisation.tr("Free", "Libre");
}
String slotFile = X1MecaniqueIO.assainirNomFichier(hullId, slot);
if (!Global.getSettings().fileExistsInCommon(slotFile)) {
return prefix + X1Localisation.tr("Free", "Libre");
}
X1StructureArchive arc = state.getArchiveChargee(slotFile);
String label = (arc.buildTag != null && !arc.buildTag.trim().isEmpty())
? arc.buildTag.trim()
: X1Localisation.tr("Occupied", "Occupe");
return prefix + label;
}
private static String getLibelleSlotFlotte(int slot) {
if (!X1FleetArchiveIO.estSlotFlotteOccupe(slot)) {
return X1Localisation.tr("Free  slot  to  archive", "Slot  libre  pour  archiver");
}
return X1Localisation.trf("Fleet  Archive  #%d  -  OCCUPIED", "Archive  Flotte  #%d  -  OCCUPE", Integer.valueOf(slot));
}
private static int getPlayerFleetCount() {
if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return 0;
List m = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
return (m != null) ? m.size() : 0;
}
private static String getNomVaisseauIndex(int idx) {
if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return X1Localisation.tr("None", "Aucun");
List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
if (members == null || members.isEmpty()) return X1Localisation.tr("None", "Aucun");
int safeIdx = Math.max(0, Math.min(idx, members.size() - 1));
FleetMemberAPI m = (FleetMemberAPI) members.get(safeIdx);
return m.getShipName() + " (" + m.getHullSpec().getHullName() + ")";
}
private static String getNomArchiveIndex(X1RefitState state, int idx) {
if (state.archiveFiles == null || state.archiveFiles.isEmpty()) return X1Localisation.tr("No  archive", "Aucune  archive");
int safe = Math.max(0, Math.min(idx, state.archiveFiles.size() - 1));
String fName = (String) state.archiveFiles.get(safe);
try {
X1StructureArchive arc = state.getArchiveChargee(fName);
String tag = "IMPORT - ";
int sIdx = fName.toLowerCase().lastIndexOf("_slot");
if (sIdx != -1) tag = "S" + fName.substring(sIdx + 5).replace(".txt", "") + " - ";
String name = (arc.hullName != null && !arc.hullName.isEmpty()) ? arc.hullName : fName;
String custom = (arc.buildTag != null && !arc.buildTag.trim().isEmpty()) ? (" - '" + arc.buildTag.trim() + "'") : "";
String cmd = (arc.commander != null && !arc.commander.isEmpty() && !"Inconnu".equals(arc.commander) && !"Unknown".equals(arc.commander)) ? (" (" + arc.commander + ")") : "";
return tag + name + custom + cmd;
} catch (Throwable t) {
return fName;
}
}
}