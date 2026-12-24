package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.CutStyle;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import java.awt.Color;
import java.util.List;

public class X1FleetManagerView {

    public static void construireVueFlotte(CustomPanelAPI mainPanel, X1RefitState state, float w, float h) {
        if (mainPanel == null || state == null) return;
        X1RefitTacticalPanel.ajouterBoutonRetourPagePrecedente(mainPanel, state);

        TooltipMakerAPI topTitle = mainPanel.createUIElement(w - 500f, 44f, false);
        X1RefitWorkshopBuilder.ajouterTitreTransparent(topTitle, X1Localisation.tr("FLEET DOCTRINE & LOGISTICS MANAGER", "GESTIONNAIRE DE DOCTRINE & LOGISTIQUE DE FLOTTE"), Color.CYAN, 0f);
        topTitle.setParaFont(Fonts.DEFAULT_SMALL);
        topTitle.addPara(X1Localisation.tr("Configure per-ship protection (Locked / Donor / Included), doctrines and execute cross-ship rebalancing.", "Configurez la protection par vaisseau (Verrouille / Donneur / Inclus), les doctrines et executez le reequilibrage."), Color.LIGHT_GRAY, 2f).setAlignment(Alignment.MID);
        topTitle.setParaFontDefault();
        mainPanel.addUIElement(topTitle).inTL(250f, 10f);

        float startY = 62f;
        float bodyH = h - startY - 18f;
        float usableW = w - 64f;
        float colW = usableW / 3f;

        float x1 = 20f;
        float x2 = x1 + colW + 12f;
        float x3 = x2 + colW + 12f;

        construireColonneRosterPolitiques(mainPanel, state, x1, startY, colW, bodyH);
        construireColonneDoctrineVaisseauSelectionne(mainPanel, state, x2, startY, colW, bodyH);
        construireColonnePlanificationGlobale(mainPanel, state, x3, startY, colW, bodyH);

        if (state.fleetAutoConfirmPending) {
            float boxW = colW - 8f;
            float boxH = 120f;
            float bx = x2 + 4f;
            float by = h - boxH - 52f;
            TooltipMakerAPI warnTp = mainPanel.createUIElement(boxW, boxH, false);
            warnTp.setParaFont(Fonts.ORBITRON_12);
            warnTp.addPara(X1Localisation.tr("CONFIRM FLEET REBALANCING", "CONFIRMER REEQUILIBRAGE FLOTTE"), Color.ORANGE, 4f).setAlignment(Alignment.MID);
            warnTp.setParaFont(Fonts.DEFAULT_SMALL);
            warnTp.addPara(X1Localisation.tr(
                    "An automatic backup of your fleet will be created before swapping weapons across ships and cargo.",
                    "Une sauvegarde automatique de votre flotte sera creee avant d'echanger les armes entre vos vaisseaux et votre soute."
            ), Color.WHITE, 6f).setAlignment(Alignment.MID);
            warnTp.addPara(X1Localisation.tr(
                    "Click CONFIRM (AUTO-BACKUP) on the top right to proceed.",
                    "Cliquez sur CONFIRMER (AUTO-BACKUP) en haut a droite pour lancer."
            ), Color.YELLOW, 6f).setAlignment(Alignment.MID);
            warnTp.setParaFontDefault();
            mainPanel.addUIElement(warnTp).inTL(bx, by);
        }
    }

    private static void construireColonneRosterPolitiques(CustomPanelAPI mainPanel, X1RefitState state, float x, float y, float w, float h) {
        TooltipMakerAPI head = mainPanel.createUIElement(w, 28f, false);
        X1RefitWorkshopBuilder.ajouterTitreTransparent(head, X1Localisation.tr("1. FLEET ROSTER & PROTECTION", "1. EFFECTIFS & PROTECTION"), Color.CYAN, 0f);
        mainPanel.addUIElement(head).inTL(x, y);

        if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return;
        List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
        if (members == null) return;

        float rowH = 26f;
        int maxVisible = Math.max(1, (int) ((h - 36f) / rowH));
        int limit = Math.min(members.size(), maxVisible);
        float selW = w - 102f;

        for (int i = 0; i < limit; i++) {
            FleetMemberAPI m = (FleetMemberAPI) members.get(i);
            if (m == null) continue;
            boolean isSel = (i == state.leftShipIndex);
            final X1RefitState.ShipDoctrineConfig cfg = state.getDoctrinePourVaisseau(m.getId());
            final String shipName = m.getShipName();
            float rowY = y + 32f + (i * rowH);

            TooltipMakerAPI tpShip = mainPanel.createUIElement(selW, 24f, false);
            String lbl = (isSel ? "> " : "") + shipName + " (" + m.getHullSpec().getHullName() + ")";
            tpShip.addButton(lbl, "FLEET_SELECT_SHIP_" + i, isSel ? Color.WHITE : Color.LIGHT_GRAY,
                    isSel ? new Color(25, 95, 140) : new Color(18, 28, 42), Alignment.LMID, CutStyle.C2_MENU, selW, 22f, 0f);
            mainPanel.addUIElement(tpShip).inTL(x, rowY);

            TooltipMakerAPI tpPol = mainPanel.createUIElement(96f, 24f, false);
            String polLabel = X1Localisation.tr("INCLUDE", "INCLUS");
            Color polTxt = Color.GREEN;
            Color polBg = new Color(18, 52, 36);
            if (X1RefitState.SHIP_POLICY_LOCKED.equals(cfg.policy)) {
                polLabel = X1Localisation.tr("LOCKED", "VERROUILLE");
                polTxt = new Color(255, 115, 115);
                polBg = new Color(58, 20, 20);
            } else if (X1RefitState.SHIP_POLICY_DONOR_ONLY.equals(cfg.policy)) {
                polLabel = X1Localisation.tr("DONOR", "DONNEUR");
                polTxt = Color.YELLOW;
                polBg = new Color(52, 46, 18);
            }
            tpPol.addButton(polLabel, "FLEET_LOCK_SHIP_" + m.getId(), polTxt, polBg, Alignment.MID, CutStyle.C2_MENU, 94f, 22f, 0f);
            tpPol.addTooltipToPrevious(new TooltipMakerAPI.TooltipCreator() {
                public boolean isTooltipExpandable(Object param) { return false; }
                public float getTooltipWidth(Object param) { return 370f; }
                public void createTooltip(TooltipMakerAPI tip, boolean expanded, Object param) {
                    boolean isLocked = X1RefitState.SHIP_POLICY_LOCKED.equals(cfg.policy);
                    boolean isDonor = X1RefitState.SHIP_POLICY_DONOR_ONLY.equals(cfg.policy);
                    Color activeCol = isLocked ? new Color(255, 115, 115) : (isDonor ? Color.YELLOW : Color.GREEN);
                    String activeTitle = isLocked
                            ? X1Localisation.tr("CURRENT STATUS: LOCKED (EXCLUDED)", "ETAT ACTUEL : VERROUILLE (EXCLU)")
                            : (isDonor
                            ? X1Localisation.tr("CURRENT STATUS: DONOR ONLY", "ETAT ACTUEL : DONNEUR UNIQUEMENT")
                            : X1Localisation.tr("CURRENT STATUS: INCLUDED (ACTIVE)", "ETAT ACTUEL : INCLUS (ACTIF)"));

                    tip.setParaFont(Fonts.ORBITRON_12);
                    tip.addPara(shipName + " — " + activeTitle, activeCol, 2f);
                    tip.setParaFont(Fonts.DEFAULT_SMALL);

                    LabelAPI lInc = tip.addPara(X1Localisation.tr(
                            "• [INCLUDE] (Green): Full participation. Gives surplus weapons and receives upgrades matching its doctrine.",
                            "• [INCLUS] (Vert) : Participation complete. Donne ses armes en surplus et recoit des ameliorations selon sa doctrine."
                    ), isLocked || isDonor ? Color.LIGHT_GRAY : Color.GREEN, 6f);
                    lInc.setHighlight("[INCLUDE]", "[INCLUS]");
                    lInc.setHighlightColors(Color.GREEN);

                    LabelAPI lDon = tip.addPara(X1Localisation.tr(
                            "• [DONOR] (Yellow): Reserve pool only. Lends its weapons to other ships, but receives NO new weapons.",
                            "• [DONNEUR] (Jaune) : Reserve uniquement. Prete ses armes aux autres vaisseaux, mais ne recoit AUCUNE nouvelle arme."
                    ), isDonor ? Color.YELLOW : Color.LIGHT_GRAY, 4f);
                    lDon.setHighlight("[DONOR]", "[DONNEUR]");
                    lDon.setHighlightColors(Color.YELLOW);

                    LabelAPI lLoc = tip.addPara(X1Localisation.tr(
                            "• [LOCKED] (Red): Completely excluded from rebalancing, fleet audit and testbench.",
                            "• [VERROUILLE] (Rouge) : Totalement exclu du reequilibrage, de l'audit de flotte et du banc d'essai."
                    ), isLocked ? new Color(255, 115, 115) : Color.LIGHT_GRAY, 4f);
                    lLoc.setHighlight("[LOCKED]", "[VERROUILLE]");
                    lLoc.setHighlightColors(new Color(255, 115, 115));

                    tip.addPara(X1Localisation.tr("Click to cycle: INCLUDE -> DONOR -> LOCKED", "Cliquez pour cycler : INCLUS -> DONNEUR -> VERROUILLE"), Color.CYAN, 6f);
                    tip.setParaFontDefault();
                }
            }, TooltipMakerAPI.TooltipLocation.RIGHT);
            mainPanel.addUIElement(tpPol).inTL(x + selW + 4f, rowY);
        }
    }

    private static void construireColonneDoctrineVaisseauSelectionne(CustomPanelAPI mainPanel, X1RefitState state, float x, float y, float w, float h) {
        TooltipMakerAPI head = mainPanel.createUIElement(w, 28f, false);
        X1RefitWorkshopBuilder.ajouterTitreTransparent(head, X1Localisation.tr("2. SELECTED SHIP DOCTRINE", "2. DOCTRINE VAISSEAU SELECTIONNE"), Color.YELLOW, 0f);
        mainPanel.addUIElement(head).inTL(x, y);

        TooltipMakerAPI tp = mainPanel.createUIElement(w, h - 32f, false);

        FleetMemberAPI m = state.leftShip;
        if (m == null) {
            tp.addPara(X1Localisation.tr("Select a ship on the left.", "Selectionnez un vaisseau a gauche."), Color.GRAY, 10f);
        } else {
X1RefitState.ShipDoctrineConfig cfg = state.getDoctrinePourVaisseau(m.getId());
X1RefitWorkshopBuilder.ajouterSousTitreTransparent(tp, m.getShipName() + " (" + m.getHullSpec().getHullName() + ")", Color.CYAN, 6f);
tp.setParaFont(Fonts.DEFAULT_SMALL);
tp.addPara(X1Localisation.tr("  • Assigned Posture / Role: ", "  • Posture / Role Assigne : ") + cfg.posture + " / " + cfg.role, Color.YELLOW, 4f);
tp.setParaFontDefault();
float btnW = w - 12f;
String[][] presets = new String[][]{
{"AUTO|AUTO", X1Localisation.tr("AUTO (Best Chassis Synergy)", "AUTO (Meilleure Synergie Chassis)")},
{"LONGRANGE|SHIELD_BREAKER", X1Localisation.tr("Long Range — Shield Breaker", "Longue Portee — Brise-Bouclier")},
{"LINE|BALANCED", X1Localisation.tr("Line — Balanced Assault", "Ligne — Assaut Equilibre")},
{"BRAWL|ARMOR_BREAKER", X1Localisation.tr("Close Brawl — Armor Breaker", "Assaut Rapproche — Brise-Blindage")},
{"LONGRANGE|MISSILE_SAT", X1Localisation.tr("Support — Missile Saturation", "Soutien — Saturation Missiles")},
{"LINE|CARRIER", X1Localisation.tr("Carrier — Strike & PD Escort", "Porte-Nefs — Frappe & Escorte PD")}
};
for (int i = 0; i < presets.length; i++) {
String val = presets[i][0];
boolean isCur = val.equals(cfg.posture + "|" + cfg.role);
tp.addButton(presets[i][1], "FLEET_DOC_POS_" + val, isCur ? Color.WHITE : Color.LIGHT_GRAY,
isCur ? new Color(25, 95, 140) : new Color(18, 28, 42), Alignment.MID, CutStyle.C2_MENU, btnW, 24f, 4f);
}
tp.addSpacer(12f);
tp.addButton(X1Localisation.tr("FLEET (INCLUDED) -> TESTBENCH", "FLOTTE (INCLUS) -> BANC D'ESSAI"),
"NAV_ADVISOR_FLEET", new Color(255, 220, 110), new Color(48, 38, 18), Alignment.MID, CutStyle.C2_MENU, btnW, 26f, 4f);
tp.addButton(X1Localisation.tr("FLEET (INCLUDED) -> GLOBAL AUDIT", "FLOTTE (INCLUS) -> AUDIT GLOBAL"),
"NAV_FLEET_ANALYSIS", new Color(120, 225, 255), new Color(18, 52, 78), Alignment.MID, CutStyle.C2_MENU, btnW, 26f, 4f);
}
mainPanel.addUIElement(tp).inTL(x, y + 32f);
}
private static void construireColonnePlanificationGlobale(CustomPanelAPI mainPanel, X1RefitState state, float x, float y, float w, float h) {
TooltipMakerAPI head = mainPanel.createUIElement(w, 28f, false);
X1RefitWorkshopBuilder.ajouterTitreTransparent(head, X1Localisation.tr("3. GLOBAL REBALANCING PLAN", "3. PLAN DE REEQUILIBRAGE GLOBAL"), new Color(130, 245, 185), 0f);
mainPanel.addUIElement(head).inTL(x, y);
float actionsH = state.fleetAutoConfirmPending ? 150f : 124f;
TooltipMakerAPI actionsTp = mainPanel.createUIElement(w, actionsH, false);
float btnW = w - 12f;
if (!state.fleetAutoConfirmPending) {
actionsTp.addButton(X1Localisation.tr("EXECUTE FLEET REBALANCING", "EXECUTER LE REEQUILIBRAGE FLOTTE"),
"FLEET_EXEC_AUTO_OPT", new Color(130, 245, 185), new Color(20, 62, 46), Alignment.MID, CutStyle.C2_MENU, btnW, 28f, 2f);
} else {
actionsTp.addButton(X1Localisation.tr("CONFIRM (AUTO-BACKUP)", "CONFIRMER (AUTO-BACKUP)"),
"FLEET_EXEC_AUTO_OPT", Color.WHITE, new Color(150, 45, 35), Alignment.MID, CutStyle.C2_MENU, btnW, 28f, 2f);
actionsTp.addButton(X1Localisation.tr("CANCEL", "ANNULER"),
"FLEET_CANCEL_AUTO_OPT", Color.LIGHT_GRAY, new Color(35, 35, 45), Alignment.MID, CutStyle.C2_MENU, btnW, 24f, 3f);
}
actionsTp.addButton(X1Localisation.tr("PULL DOCKED STORAGE ITEMS", "PRELEVER STOCKS AMARRES"),
"FLEET_PULL_DOCKED", Color.CYAN, new Color(18, 42, 62), Alignment.MID, CutStyle.C2_MENU, btnW, 24f, 3f);
actionsTp.addButton(X1Localisation.tr("SEND MISSING TO INTEL LIST", "ENVOYER MANQUANTS LISTE INTEL"),
"FLEET_SEND_SHOPPING_LIST", Color.YELLOW, new Color(46, 42, 18), Alignment.MID, CutStyle.C2_MENU, btnW, 24f, 3f);
actionsTp.addButton(X1Localisation.tr("CLEAR INTEL SHOPPING LIST", "EFFACER LISTE COURSES INTEL"),
"FLEET_CLEAR_SHOPPING_LIST", new Color(255, 140, 140), new Color(48, 22, 22), Alignment.MID, CutStyle.C2_MENU, btnW, 24f, 3f);
mainPanel.addUIElement(actionsTp).inTL(x, y + 32f);
float scrollY = y + 32f + actionsH + 4f;
float scrollH = Math.max(120f, h - 32f - actionsH - 6f);
TooltipMakerAPI tp = mainPanel.createUIElement(w, scrollH, true);
if (state.fleetStatusMessage != null && !state.fleetStatusMessage.isEmpty()) {
tp.setParaFont(Fonts.DEFAULT_SMALL);
tp.addPara(state.fleetStatusMessage, Color.GREEN, 4f);
tp.setParaFontDefault();
}
X1RefitWorkshopBuilder.ajouterSousTitreTransparent(tp, X1Localisation.tr("PLANNED SWAPS PREVIEW", "APERCU DES ECHANGES PREVUS"), Color.CYAN, 6f);
List lines = X1FleetAutoOptimizer.simulerApercuReamenagement(state);
tp.setParaFont(Fonts.DEFAULT_SMALL);
for (int i = 0; i < lines.size(); i++) {
String ln = (String) lines.get(i);
Color col = ln.contains("[INTEL") ? Color.YELLOW : (ln.startsWith("•") ? Color.WHITE : Color.LIGHT_GRAY);
tp.addPara(ln, col, 2f);
}
tp.setParaFontDefault();
mainPanel.addUIElement(tp).inTL(x, scrollY);
}
}