package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.ui.UIPanelAPI;
import java.awt.Color;
import java.util.List;

public class X1RefitUIBuilder {

    public static ButtonAPI addCompactButton(TooltipMakerAPI tp, String text, Object data, Color base, Color bg, float w, float h, float pad) {
        if (tp == null) return null;
        return tp.addButton(text, data, base, bg, Alignment.MID, com.fs.starfarer.api.ui.CutStyle.ALL, w, h, pad);
    }

    public static void construireInterface(X1RefitMasterDialog dialog, CustomPanelAPI panel, X1RefitState state, float width, float height) {
        if (dialog == null || panel == null || state == null) return;

        float margin = 10f;
        float topBarH = 44f;
        float bottomBarH = 42f;
        float bodyH = height - topBarH - bottomBarH - (margin * 3f);

        float leftColW = Math.min(310f, width * 0.24f);
        float rightColW = Math.min(310f, width * 0.24f);
        float centerColW = width - leftColW - rightColW - (margin * 4f);

        CustomPanelAPI topPanel = panel.createCustomPanel(width - (margin * 2f), topBarH, null);
        TooltipMakerAPI tpTop = topPanel.createUIElement(width - (margin * 2f), topBarH, false);
        tpTop.setParaFont(Fonts.ORBITRON_20);
        String title = X1Localisation.tr(
                "X1 REFIT ARCHIVE & TACTICAL INSPECTOR",
                "X1 ARCHIVE DE REFIT & INSPECTEUR TACTIQUE"
        );
        LabelAPI lblTitle = tpTop.addPara(title, Color.CYAN, 4f);
        lblTitle.setAlignment(Alignment.MID);
        tpTop.setParaFontDefault();
        topPanel.addUIElement(tpTop).inTL(0f, 4f);

        float btnLangW = 74f;
        float btnCloseW = 96f;
        TooltipMakerAPI tpTopBtns = topPanel.createUIElement(btnLangW + btnCloseW + 16f, topBarH, false);
        String langLabel = X1Localisation.isFrench() ? "Lang: FR" : "Lang: EN";
        ButtonAPI bLang = addCompactButton(tpTopBtns, langLabel, "TOGGLE_LANG", Color.CYAN, new Color(20, 45, 75), btnLangW, 26f, 0f);
        ButtonAPI bClose = addCompactButton(tpTopBtns, X1Localisation.tr("Close", "Fermer"), "CLOSE_DIALOG", new Color(255, 160, 140), new Color(75, 25, 25), btnCloseW, 26f, 0f);
        if (bLang != null && bClose != null) {
            PositionAPI pLang = bLang.getPosition();
            bClose.getPosition().rightOfMid(bLang, 8f);
        }
        topPanel.addUIElement(tpTopBtns).inTR(4f, 6f);
        panel.addComponent(topPanel).inTL(margin, margin);

        CustomPanelAPI leftPanel = panel.createCustomPanel(leftColW, bodyH, null);
        construireColonneGauche(leftPanel, state, leftColW, bodyH);
        panel.addComponent(leftPanel).inTL(margin, margin + topBarH + margin);

        CustomPanelAPI centerPanel = panel.createCustomPanel(centerColW, bodyH, null);
        construireColonneCentrale(centerPanel, state, centerColW, bodyH);
        panel.addComponent(centerPanel).inTL(margin + leftColW + margin, margin + topBarH + margin);

        CustomPanelAPI rightPanel = panel.createCustomPanel(rightColW, bodyH, null);
        construireColonneDroite(rightPanel, state, rightColW, bodyH);
        panel.addComponent(rightPanel).inTR(margin, margin + topBarH + margin);

        CustomPanelAPI bottomPanel = panel.createCustomPanel(width - (margin * 2f), bottomBarH, null);
        construireBarreActions(bottomPanel, state, width - (margin * 2f), bottomBarH);
        panel.addComponent(bottomPanel).inBL(margin, margin);
    }

    private static void construireColonneGauche(CustomPanelAPI panel, X1RefitState state, float w, float h) {
        float headerH = 74f;
        TooltipMakerAPI tpHead = panel.createCustomPanel(w, headerH, null).createUIElement(w, headerH, false);
        tpHead.setParaFont(Fonts.ORBITRON_16);
        LabelAPI lbl = tpHead.addPara(X1Localisation.tr("1. SOURCE BUILD", "1. BUILD SOURCE"), Color.CYAN, 2f);
        lbl.setAlignment(Alignment.MID);
        tpHead.setParaFontDefault();

        boolean isFleet = "FLEET".equals(state.leftSourceMode);
        boolean isArc = "ARCHIVE".equals(state.leftSourceMode);
        boolean isSlot = "SLOT".equals(state.leftSourceMode);

        float bw = (w - 16f) / 3f;
        ButtonAPI bFl = addCompactButton(tpHead, X1Localisation.tr("Fleet", "Flotte"), "LEFT_MODE_FLEET",
                isFleet ? Color.BLACK : Color.CYAN, isFleet ? Color.CYAN : new Color(20, 40, 65), bw, 24f, 4f);
        ButtonAPI bAr = addCompactButton(tpHead, X1Localisation.tr("Archives", "Archives"), "LEFT_MODE_ARCHIVE",
                isArc ? Color.BLACK : Color.CYAN, isArc ? Color.CYAN : new Color(20, 40, 65), bw, 24f, 0f);
        ButtonAPI bSl = addCompactButton(tpHead, X1Localisation.tr("Slots", "Slots"), "LEFT_MODE_SLOT",
                isSlot ? Color.BLACK : Color.CYAN, isSlot ? Color.CYAN : new Color(20, 40, 65), bw, 24f, 0f);
        if (bFl != null && bAr != null) bAr.getPosition().rightOfMid(bFl, 4f);
        if (bAr != null && bSl != null) bSl.getPosition().rightOfMid(bAr, 4f);
        panel.addUIElement(tpHead).inTL(0f, 0f);

        float listH = h - headerH - 4f;
        TooltipMakerAPI tpList = panel.createUIElement(w, listH, true);
        if (isFleet) {
            List fleet = state.getFlotteJoueur();
            for (int i = 0; i < fleet.size(); i++) {
                FleetMemberAPI m = (FleetMemberAPI) fleet.get(i);
                if (m == null) continue;
                boolean sel = (state.leftShip == m);
                String name = m.getShipName() + " (" + m.getHullSpec().getHullName() + ")";
                addCompactButton(tpList, name, "SELECT_LEFT_SHIP:" + i,
                        sel ? Color.BLACK : Color.WHITE, sel ? Color.CYAN : new Color(25, 35, 50), w - 12f, 26f, 3f);
            }
        } else if (isArc) {
            List files = state.getListeFichiersArchives();
            if (files.isEmpty()) {
                tpList.addPara(X1Localisation.tr("No saved archives found.", "Aucune archive sauvegardee."), Color.GRAY, 6f);
            } else {
                String curArc = state.getSelectedArchiveFile();
                for (int i = 0; i < files.size(); i++) {
                    String fName = String.valueOf(files.get(i));
                    boolean sel = fName.equals(curArc);
                    X1StructureArchive arc = state.getArchiveChargee(fName);
                    String label = (arc != null && !arc.hullName.isEmpty())
                            ? (arc.hullName + (arc.buildTag.isEmpty() ? "" : (" [" + arc.buildTag + "]")))
                            : fName;
                    addCompactButton(tpList, label, "SELECT_LEFT_ARCHIVE:" + fName,
                            sel ? Color.BLACK : new Color(180, 230, 255), sel ? Color.CYAN : new Color(25, 35, 50), w - 12f, 26f, 3f);
                }
            }
        } else if (isSlot) {
            FleetMemberAPI ref = (state.leftShip != null) ? state.leftShip : state.targetShip;
            String hullId = (ref != null && ref.getHullSpec() != null) ? ref.getHullSpec().getHullId() : "";
            for (int s = 1; s <= 10; s++) {
                boolean sel = (state.selectedSlot == s);
                String slotFile = !hullId.isEmpty() ? X1MecaniqueIO.assainirNomFichier(hullId, s) : "";
                boolean exists = !slotFile.isEmpty() && Global.getSettings().fileExistsInCommon(slotFile);
                String sLabel = X1Localisation.tr("Slot #", "Slot #") + s
                        + (exists ? X1Localisation.tr(" [SAVED]", " [SAUVE]") : X1Localisation.tr(" [Empty]", " [Vide]"));
                addCompactButton(tpList, sLabel, "SELECT_SLOT:" + s,
                        sel ? Color.BLACK : (exists ? Color.GREEN : Color.GRAY),
                        sel ? Color.CYAN : new Color(25, 35, 50), w - 12f, 26f, 3f);
            }
        }
        panel.addUIElement(tpList).inTL(0f, headerH + 4f);
    }

    private static void construireColonneCentrale(CustomPanelAPI panel, X1RefitState state, float w, float h) {
        boolean showSortBar = "WEAPONS".equals(state.inspectTab)
                || ("FULL".equals(state.inspectTab) && "ARCHIVE".equals(state.leftSourceMode) && !"RIGHT".equals(state.inspectSide));
        float navH = showSortBar ? 64f : 36f;

        TooltipMakerAPI tpNav = panel.createUIElement(w, navH, false);
        String[] tabKeys = new String[]{"FULL", "ANALYSIS", "ADVISOR", "WEAPONS", "WINGS", "MODS", "OFFICER", "COMMANDER", "MODLIST"};
        String[] tabLabels = new String[]{
                X1Localisation.tr("Overview", "Apercu"),
                X1Localisation.tr("Audit", "Audit"),
                X1Localisation.tr("Advisor", "Conseiller"),
                X1Localisation.tr("Weapons", "Armes"),
                X1Localisation.tr("Wings", "Escadrilles"),
                "Mods",
                X1Localisation.tr("Officer", "Officier"),
                X1Localisation.tr("Admiral", "Amiral"),
                "Modlist"
        };

        float gap = 3f;
        float btnW = (w - (gap * (tabKeys.length - 1)) - 6f) / tabKeys.length;
        ButtonAPI prevBtn = null;
        for (int i = 0; i < tabKeys.length; i++) {
            boolean active = tabKeys[i].equals(state.inspectTab);
Color cText = active ? Color.BLACK : ("ADVISOR".equals(tabKeys[i]) ? new Color(135, 255, 195)
: ("WINGS".equals(tabKeys[i]) ? new Color(150, 225, 255) : Color.WHITE));
Color cBg = active ? ("ADVISOR".equals(tabKeys[i]) ? new Color(135, 255, 195)
: ("WINGS".equals(tabKeys[i]) ? new Color(150, 225, 255) : Color.CYAN))
: new Color(25, 38, 55);
ButtonAPI b = addCompactButton(tpNav, tabLabels[i], "TAB_" + tabKeys[i], cText, cBg, btnW, 26f, i == 0 ? 2f : 0f);
if (b != null && prevBtn != null) {
b.getPosition().rightOfMid(prevBtn, gap);
}
prevBtn = b;
}
if (showSortBar) {
String[] sortKeys = new String[]{"GROUPS", "SIZE", "TYPE", "RANGE", "DPS", "FLUX", "COST", "MOD"};
float sGap = 3f;
float sBtnW = (w - (sGap * (sortKeys.length - 1)) - 6f) / sortKeys.length;
ButtonAPI prevSort = null;
for (int i = 0; i < sortKeys.length; i++) {
boolean activeSort = sortKeys[i].equals(state.weaponSortMode);
Color sc = X1RefitInspectTabsHelper.getCouleurCritereTri(sortKeys[i]);
String sLbl = X1RefitInspectTabsHelper.getLibelleBoutonTriActif(sortKeys[i]);
ButtonAPI sb = addCompactButton(
tpNav,
sLbl,
"SORT_" + sortKeys[i],
activeSort ? Color.BLACK : sc,
activeSort ? sc : new Color(20, 30, 44),
sBtnW,
22f,
i == 0 ? 4f : 0f
);
if (sb != null && prevSort != null) {
sb.getPosition().rightOfMid(prevSort, sGap);
}
prevSort = sb;
}
}
panel.addUIElement(tpNav).inTL(0f, 0f);
float contentH = h - navH - 4f;
TooltipMakerAPI tpBody = panel.createUIElement(w, contentH, true);
boolean inspectRight = "RIGHT".equals(state.inspectSide);
FleetMemberAPI activeMember = inspectRight ? state.targetShip : state.leftShip;
String activeMode = inspectRight ? state.rightTargetMode : state.leftSourceMode;
String activeArcFile = inspectRight ? state.getRightArchiveFile() : state.getSelectedArchiveFile();
X1StructureArchive activeArc = null;
if ("ARCHIVE".equals(activeMode) && !activeArcFile.isEmpty()) {
activeArc = state.getArchiveChargee(activeArcFile);
activeMember = null;
} else if ("SLOT".equals(activeMode)) {
FleetMemberAPI ref = (state.leftShip != null) ? state.leftShip : state.targetShip;
String hId = (ref != null && ref.getHullSpec() != null) ? ref.getHullSpec().getHullId() : "";
String sFile = !hId.isEmpty() ? X1MecaniqueIO.assainirNomFichier(hId, state.selectedSlot) : "";
if (!sFile.isEmpty() && Global.getSettings().fileExistsInCommon(sFile)) {
activeArc = state.getArchiveChargee(sFile);
activeMember = null;
} else {
activeMember = ref;
}
} else if (activeMember == null && !activeArcFile.isEmpty()) {
activeArc = state.getArchiveChargee(activeArcFile);
}
X1RefitInspectTabsHelper.remplirContenuOnglet(tpBody, state, activeMember, activeArc, w - 14f);
panel.addUIElement(tpBody).inTL(0f, navH + 4f);
}
    private static void construireColonneDroite(CustomPanelAPI panel, X1RefitState state, float w, float h) {
        float headerH = 74f;
        TooltipMakerAPI tpHead = panel.createCustomPanel(w, headerH, null).createUIElement(w, headerH, false);
        tpHead.setParaFont(Fonts.ORBITRON_16);
        LabelAPI lbl = tpHead.addPara(X1Localisation.tr("2. TARGET TO APPLY / COMPARE", "2. CIBLE A APPLIQUER / COMPARER"), Color.ORANGE, 2f);
        lbl.setAlignment(Alignment.MID);
        tpHead.setParaFontDefault();

        boolean isFleet = "FLEET".equals(state.rightTargetMode);
        boolean isArc = "ARCHIVE".equals(state.rightTargetMode);

        float bw = (w - 12f) / 2f;
        ButtonAPI bFl = addCompactButton(tpHead, X1Localisation.tr("Fleet Ship", "Vaisseau Flotte"), "RIGHT_MODE_FLEET",
                isFleet ? Color.BLACK : Color.ORANGE, isFleet ? Color.ORANGE : new Color(50, 35, 20), bw, 24f, 4f);
        ButtonAPI bAr = addCompactButton(tpHead, X1Localisation.tr("Archive", "Archive"), "RIGHT_MODE_ARCHIVE",
                isArc ? Color.BLACK : Color.ORANGE, isArc ? Color.ORANGE : new Color(50, 35, 20), bw, 24f, 0f);
        if (bFl != null && bAr != null) bAr.getPosition().rightOfMid(bFl, 4f);
        panel.addUIElement(tpHead).inTL(0f, 0f);

        float listH = h - headerH - 4f;
        TooltipMakerAPI tpList = panel.createUIElement(w, listH, true);
        if (isFleet) {
            List fleet = state.getFlotteJoueur();
            for (int i = 0; i < fleet.size(); i++) {
                FleetMemberAPI m = (FleetMemberAPI) fleet.get(i);
                if (m == null) continue;
                boolean sel = (state.targetShip == m);
                String name = m.getShipName() + " (" + m.getHullSpec().getHullName() + ")";
                addCompactButton(tpList, name, "SELECT_RIGHT_SHIP:" + i,
                        sel ? Color.BLACK : Color.WHITE, sel ? Color.ORANGE : new Color(35, 30, 25), w - 12f, 26f, 3f);
            }
        } else {
            List files = state.getListeFichiersArchives();
            if (files.isEmpty()) {
                tpList.addPara(X1Localisation.tr("No saved archives found.", "Aucune archive sauvegardee."), Color.GRAY, 6f);
            } else {
                String curRightArc = state.getRightArchiveFile();
                for (int i = 0; i < files.size(); i++) {
                    String fName = String.valueOf(files.get(i));
                    boolean sel = fName.equals(curRightArc);
                    X1StructureArchive arc = state.getArchiveChargee(fName);
                    String label = (arc != null && !arc.hullName.isEmpty())
                            ? (arc.hullName + (arc.buildTag.isEmpty() ? "" : (" [" + arc.buildTag + "]")))
                            : fName;
                    addCompactButton(tpList, label, "SELECT_RIGHT_ARCHIVE:" + fName,
                            sel ? Color.BLACK : new Color(255, 210, 150), sel ? Color.ORANGE : new Color(35, 30, 25), w - 12f, 26f, 3f);
                }
            }
        }
        panel.addUIElement(tpList).inTL(0f, headerH + 4f);
    }

    private static void construireBarreActions(CustomPanelAPI panel, X1RefitState state, float w, float h) {
        TooltipMakerAPI tpAct = panel.createUIElement(w, h, false);
        float gap = 8f;
        float btnW = (w - (gap * 4f) - 8f) / 5f;

        String inspectToggleLbl = "RIGHT".equals(state.inspectSide)
                ? X1Localisation.tr("Inspecting: TARGET (Switch)", "Inspection : CIBLE (Basculer)")
                : X1Localisation.tr("Inspecting: SOURCE (Switch)", "Inspection : SOURCE (Basculer)");

        ButtonAPI b1 = addCompactButton(tpAct, inspectToggleLbl, "TOGGLE_INSPECT_SIDE",
                Color.CYAN, new Color(20, 45, 70), btnW, 30f, 4f);

        ButtonAPI b2 = addCompactButton(tpAct, X1Localisation.tr("Save Source to Archive", "Sauver Source en Archive"), "ACTION_SAVE_ARCHIVE",
                Color.GREEN, new Color(20, 60, 35), btnW, 30f, 0f);

        ButtonAPI b3 = addCompactButton(tpAct, X1Localisation.tr("Save Source to Slot #" + state.selectedSlot, "Sauver Source au Slot #" + state.selectedSlot), "ACTION_SAVE_SLOT",
                new Color(160, 240, 255), new Color(25, 50, 75), btnW, 30f, 0f);

        ButtonAPI b4 = addCompactButton(tpAct, X1Localisation.tr("Apply Source -> Target", "Appliquer Source -> Cible"), "ACTION_APPLY_BUILD",
                Color.BLACK, Color.ORANGE, btnW, 30f, 0f);

        ButtonAPI b5 = addCompactButton(tpAct, X1Localisation.tr("Delete Selected Archive", "Supprimer Archive"), "ACTION_DELETE_ARCHIVE",
                new Color(255, 130, 130), new Color(70, 20, 20), btnW, 30f, 0f);

        if (b1 != null && b2 != null) b2.getPosition().rightOfMid(b1, gap);
        if (b2 != null && b3 != null) b3.getPosition().rightOfMid(b2, gap);
        if (b3 != null && b4 != null) b4.getPosition().rightOfMid(b3, gap);
        if (b4 != null && b5 != null) b5.getPosition().rightOfMid(b4, gap);

        panel.addUIElement(tpAct).inTL(0f, 2f);
    }
}
