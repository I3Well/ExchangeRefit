package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.campaign.CustomVisualDialogDelegate;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.InteractionDialogPlugin;
import com.fs.starfarer.api.combat.EngagementResultAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import java.util.List;
import java.util.Map;

public class X1RefitTerminalDialog implements InteractionDialogPlugin, CustomVisualDialogDelegate {

    private InteractionDialogAPI dialog;
    private X1RefitState state = new X1RefitState();
    private X1RefitBackdropPlugin backdrop;
    private CustomPanelAPI outerPanel;
    private CustomPanelAPI contentLayer;
    private CustomPanelAPI leftLayer;
    private CustomPanelAPI centerLayer;
    private CustomPanelAPI rightLayer;
    private CustomPanelAPI hoverLayer;
    private float dialogW = 1280f;
    private float dialogH = 760f;

    @Override
    public void init(InteractionDialogAPI dialog) {
        this.dialog = dialog;
        this.backdrop = new X1RefitBackdropPlugin(state, this);

        float sw = Global.getSettings().getScreenWidth();
        float sh = Global.getSettings().getScreenHeight();
        this.dialogW = Math.max(1024f, sw - 24f);
        this.dialogH = Math.max(660f, sh - 24f);

        state.leftSourceMode = "FLEET";
        state.rightTargetMode = "NONE";
        state.targetShipIndex = -1;
        state.targetShip = null;

        if (Global.getSector() != null && Global.getSector().getPlayerFleet() != null) {
            List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
            if (members != null && !members.isEmpty()) {
                state.leftShipIndex = 0;
                state.leftShip = (FleetMemberAPI) members.get(0);
            }
        }
        X1RefitExecutor.rafraichirListeArchives(state);
        dialog.showCustomVisualDialog(dialogW, dialogH, this);
    }

    @Override
    public void init(CustomPanelAPI panel, DialogCallbacks callbacks) {
        this.outerPanel = panel;
        rafraichirInterface();
    }

    private void nettoyerCouchesAtelier() {
        if (outerPanel == null) return;
        if (leftLayer != null) { outerPanel.removeComponent(leftLayer); leftLayer = null; }
        if (centerLayer != null) { outerPanel.removeComponent(centerLayer); centerLayer = null; }
        if (rightLayer != null) { outerPanel.removeComponent(rightLayer); rightLayer = null; }
    }

    public void rafraichirInterface() {
        rafraichirInterfaceSelective(true, true, true);
    }

    public void rafraichirInterfaceSelective(boolean rebuildLeft, boolean rebuildCenter, boolean rebuildRight) {
        if (outerPanel == null) return;
        String view = (state.activeView != null) ? state.activeView : "WORKSHOP";

        if (!"WORKSHOP".equals(view)) {
            nettoyerCouchesAtelier();
            if (contentLayer != null) {
                outerPanel.removeComponent(contentLayer);
                contentLayer = null;
            }
            if (hoverLayer != null) {
                outerPanel.removeComponent(hoverLayer);
                hoverLayer = null;
            }
            contentLayer = outerPanel.createCustomPanel(dialogW, dialogH, new ContentClickForwarder(backdrop));
            X1RefitTacticalPanel.construireInterfaceComplete(contentLayer, state, dialogW, dialogH);
            outerPanel.addComponent(contentLayer).inTL(0f, 0f);
            return;
        }

        if (contentLayer != null) {
            outerPanel.removeComponent(contentLayer);
            contentLayer = null;
        }
        if (hoverLayer != null) {
            outerPanel.removeComponent(hoverLayer);
            hoverLayer = null;
        }

        if (rebuildLeft || leftLayer == null) {
            if (leftLayer != null) outerPanel.removeComponent(leftLayer);
            leftLayer = outerPanel.createCustomPanel(dialogW, dialogH, new ContentClickForwarder(backdrop));
            X1RefitWorkshopBuilder.construireCoucheGaucheAtelier(leftLayer, state, dialogW, dialogH);
            outerPanel.addComponent(leftLayer).inTL(0f, 0f);
        }

        if (rebuildCenter || centerLayer == null) {
            if (centerLayer != null) outerPanel.removeComponent(centerLayer);
            state.btnValidateRef = null;
            state.btnCompareRef = null;
            state.btnUndoRef = null;
            state.btnStripModeRef = null;
            state.btnFleetAutoOptRef = null;
            centerLayer = outerPanel.createCustomPanel(dialogW, dialogH, new ContentClickForwarder(backdrop));
            X1RefitWorkshopBuilder.construireCoucheCentreAtelier(centerLayer, state, dialogW, dialogH);
            outerPanel.addComponent(centerLayer).inTL(0f, 0f);
        }

        if (rebuildRight || rightLayer == null) {
            if (rightLayer != null) outerPanel.removeComponent(rightLayer);
            state.btnValidateRef = null;
            rightLayer = outerPanel.createCustomPanel(dialogW, dialogH, new ContentClickForwarder(backdrop));
            X1RefitWorkshopBuilder.construireCoucheDroiteAtelier(rightLayer, state, dialogW, dialogH);
            outerPanel.addComponent(rightLayer).inTL(0f, 0f);
        }

        rafraichirSurvol();
    }

    public void rafraichirSurvol() {
        if (outerPanel == null) return;
        if (hoverLayer != null) {
            outerPanel.removeComponent(hoverLayer);
            hoverLayer = null;
        }
        if (!"WORKSHOP".equals(state.activeView)) return;

        hoverLayer = outerPanel.createCustomPanel(dialogW, dialogH, new ContentClickForwarder(backdrop));
        X1RefitWorkshopBuilder.construireEncadreFlottantBas(hoverLayer, state, dialogW, dialogH);
        outerPanel.addComponent(hoverLayer).inTL(0f, 0f);
    }

    public void fermerTerminal() {
        if (dialog != null) dialog.dismiss();
    }

    @Override
    public CustomUIPanelPlugin getCustomPanelPlugin() {
        return backdrop;
    }

    @Override
    public float getNoiseAlpha() { return 0f; }
    @Override
    public void advance(float amount) {}
    @Override
    public void reportDismissed(int option) {}
    @Override
    public void optionSelected(String text, Object optionData) {}
    @Override
    public void optionMousedOver(String text, Object optionData) {}
    @Override
    public void backFromEngagement(EngagementResultAPI result) {}
    @Override
    public Object getContext() { return null; }
    @Override
    public Map getMemoryMap() { return null; }

    private static class ContentClickForwarder implements CustomUIPanelPlugin {
        private X1RefitBackdropPlugin target;
        public ContentClickForwarder(X1RefitBackdropPlugin target) { this.target = target; }
        public void positionChanged(PositionAPI position) {}
        public void renderBelow(float alphaMult) {}
        public void render(float alphaMult) {}
        public void advance(float amount) {}
        public void processInput(List<InputEventAPI> events) {}
        public void buttonPressed(Object buttonId) {
            if (target != null) target.buttonPressed(buttonId);
        }
    }
}
