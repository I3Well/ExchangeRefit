package data.plugins;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignUIAPI;
import org.lwjgl.input.Keyboard;

public class X1ClavierScript implements EveryFrameScript {

    private boolean isPressed = false;

    @Override
    public boolean isDone() { return false; }

    @Override
    public boolean runWhilePaused() { return true; }

    @Override
    public void advance(float amount) {
        if (Global.getSector() == null) return;
        CampaignUIAPI ui = Global.getSector().getCampaignUI();
        if (ui == null) return;

        if (ui.getCurrentInteractionDialog() == null) {
            if (Keyboard.isKeyDown(Keyboard.KEY_K)) {
                if (!isPressed) {
                    isPressed = true;
                    X1RefitTerminalDialog dialogPlugin = new X1RefitTerminalDialog();
                    ui.showInteractionDialog(dialogPlugin, Global.getSector().getPlayerFleet());
                }
            } else {
                isPressed = false;
            }
        }
    }
}
