package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.PositionAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import java.awt.Color;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.lwjgl.opengl.GL11;

public class X1RefitShipCanvasPlugin implements CustomUIPanelPlugin {

    private static final Map NATIVE_DIMS = new HashMap();
    private static float zoomMult = 1.0f;

    private PositionAPI pos;
    private SpriteAPI sprite;
    private ShipHullSpecAPI hullSpec;
    private float hullW = 1f;
    private float hullH = 1f;

    public X1RefitShipCanvasPlugin(String hullId) {
        try {
            if (hullId != null && !hullId.isEmpty() && X1ModChecker.existeDansJeu(hullId, X1ModChecker.TYPE_HULL)) {
                this.hullSpec = Global.getSettings().getHullSpec(hullId);
                if (this.hullSpec != null && this.hullSpec.getSpriteName() != null) {
                    String spPath = this.hullSpec.getSpriteName();
                    Global.getSettings().loadTexture(spPath);
                    this.sprite = Global.getSettings().getSprite(spPath);
                    float[] d = getNativeDims(spPath, this.sprite);
                    if (d != null) {
                        this.hullW = d[0];
                        this.hullH = d[1];
                    }
                }
            }
        } catch (Throwable t) {}
    }

    private static float[] getNativeDims(String path, SpriteAPI sp) {
        float[] d = (float[]) NATIVE_DIMS.get(path);
        if (d == null && sp != null) {
            d = new float[]{Math.max(1f, sp.getWidth()), Math.max(1f, sp.getHeight())};
            NATIVE_DIMS.put(path, d);
        }
        return d;
    }

    public static void ajouterMessageCoqueAbsente(com.fs.starfarer.api.ui.CustomPanelAPI shipPanel, String hullId, float w, float h) {
        if (shipPanel == null) return;
        if (hullId != null && !hullId.isEmpty() && X1ModChecker.existeDansJeu(hullId, X1ModChecker.TYPE_HULL)) return;
        TooltipMakerAPI tp = shipPanel.createUIElement(w - 24f, 140f, false);
        tp.setParaFont(Fonts.ORBITRON_16);
        tp.addPara(X1Localisation.tr("EXTERNAL HULL NOT INSTALLED", "COQUE EXTERNE NON INSTALLEE"), Color.ORANGE, 6f).setAlignment(Alignment.MID);
        tp.setParaFont(Fonts.DEFAULT_SMALL);
        String idLbl = (hullId != null && !hullId.isEmpty())
                ? ("ID: " + hullId)
                : X1Localisation.tr("No hull selected", "Aucune coque selectionnee");
        tp.addPara(idLbl, Color.WHITE, 8f).setAlignment(Alignment.MID);
        tp.addPara(X1Localisation.tr("The mod containing this ship is not active in your save", "Le mod contenant ce vaisseau n'est pas actif dans votre partie"), Color.LIGHT_GRAY, 6f).setAlignment(Alignment.MID);
        tp.addPara(X1Localisation.tr("(or the archive comes from an older version).", "(ou l'archive provient d'une version anterieure)."), Color.GRAY, 3f).setAlignment(Alignment.MID);
        tp.setParaFontDefault();
        shipPanel.addUIElement(tp).inTL(12f, (h * 0.5f) - 55f);
    }

    public void positionChanged(PositionAPI p) { this.pos = p; }

    public void renderBelow(float alpha) {
        if (pos == null) return;
        float x = pos.getX(), y = pos.getY(), w = pos.getWidth(), h = pos.getHeight();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glColor4f(10f / 255f, 16f / 255f, 26f / 255f, 0.14f * alpha);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x, y); GL11.glVertex2f(x + w, y); GL11.glVertex2f(x + w, y + h); GL11.glVertex2f(x, y + h);
        GL11.glEnd();

        if (sprite == null || hullSpec == null) return;

        float baseScale = Math.min((w * 0.72f) / hullW, ((h - 60f) * 0.84f) / hullH);
        float scale = Math.min(2.60f, Math.max(0.25f, baseScale * zoomMult));
        float cx = x + (w * 0.5f), cy = y + ((h - 46f) * 0.5f);

        float uiScale = Global.getSettings().getScreenScaleMult();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) ((x + 2f) * uiScale), (int) ((y + 2f) * uiScale), (int) ((w - 4f) * uiScale), (int) ((h - 48f) * uiScale));

        sprite.setSize(hullW * scale, hullH * scale);
        sprite.setAlphaMult(0.96f * alpha);
        sprite.renderAtCenter(cx, cy);

        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    public void processInput(List events) {
        if (pos == null || events == null) return;
        for (int i = 0; i < events.size(); i++) {
            InputEventAPI e = (InputEventAPI) events.get(i);
            if (e.isConsumed()) continue;
            if (e.isMouseScrollEvent() && pos.containsEvent(e)) {
                int delta = e.getEventValue() != 0 ? e.getEventValue() : (int) e.getDY();
                if (delta > 0) zoomMult = Math.min(2.60f, zoomMult + 0.15f);
                else if (delta < 0) zoomMult = Math.max(0.45f, zoomMult - 0.15f);
                e.consume();
            } else if (e.isMouseDownEvent() && e.getEventValue() == 1 && pos.containsEvent(e)) {
                zoomMult = 1.0f;
                e.consume();
            }
        }
    }

    public void render(float alpha) {}
    public void advance(float amount) {}
    public void buttonPressed(Object buttonId) {}
}
