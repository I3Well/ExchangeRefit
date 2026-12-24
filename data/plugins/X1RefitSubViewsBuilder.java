package data.plugins;

import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.CutStyle;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import java.awt.Color;

public class X1RefitSubViewsBuilder {

    public static void construireVueSecondaire(CustomPanelAPI mainPanel, X1RefitState state, float w, float h) {
        if (mainPanel == null || state == null) return;

        TooltipMakerAPI topNav = mainPanel.createUIElement(w - 40f, 34f, false);
        topNav.addButton("<- RETOUR ATELIER [ESC]", "NAV_WORKSHOP", new Color(40, 145, 200), new Color(20, 75, 110), Alignment.MID, CutStyle.C2_MENU, 220f, 26f, 0f);
        mainPanel.addUIElement(topNav).inTL(20f, 14f);

        X1RefitCompareBuilder.afficherComparaisonComplete(mainPanel, state, w, h);
    }
}
