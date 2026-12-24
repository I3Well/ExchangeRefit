package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.lwjgl.opengl.GL11;

public class X1FleetArchiveCanvasPlugin implements CustomUIPanelPlugin {

    private static final Map DIMS_CACHE = new HashMap();
    private PositionAPI pos;
    private List entries = new ArrayList();

    private static class ArcShipNode {
        SpriteAPI sprite;
        HullSize hullSize;
        float w, h, relX, relY;
    }

    public X1FleetArchiveCanvasPlugin(int slot) {
        chargerArchive(slot);
    }

    private void chargerArchive(int slot) {
        entries.clear();
        String fName = X1FleetArchiveIO.getNomFichierFlotte(slot);
        if (!Global.getSettings().fileExistsInCommon(fName)) return;

        String raw = "";
        try {
            raw = Global.getSettings().readTextFileFromCommon(fName);
        } catch (Throwable t) {
            return;
        }

        List blocks = X1FleetArchiveIO.extraireBlocsVaisseaux(raw);
        List sorted = new ArrayList();

        for (int i = 0; i < blocks.size(); i++) {
            String blk = (String) blocks.get(i);
            String hId = X1FleetArchiveIO.lireCleDansBloc(blk, "HULL_ID:");
            if (hId.isEmpty() || !X1ModChecker.existeDansJeu(hId, X1ModChecker.TYPE_HULL)) continue;

            ShipHullSpecAPI hs = Global.getSettings().getHullSpec(hId);
            if (hs == null) continue;

            SpriteAPI sp = null;
            float sw = 60f, sh = 60f;
            try {
                String path = hs.getSpriteName();
                if (path != null && !path.isEmpty()) {
                    Global.getSettings().loadTexture(path);
                    sp = Global.getSettings().getSprite(path);
                    float[] d = (float[]) DIMS_CACHE.get(path);
                    if (d == null && sp != null) {
                        d = new float[]{Math.max(16f, sp.getWidth()), Math.max(16f, sp.getHeight())};
                        DIMS_CACHE.put(path, d);
                    }
                    if (d != null) { sw = d[0]; sh = d[1]; }
                }
            } catch (Throwable t) {}

            ArcShipNode node = new ArcShipNode();
            node.sprite = sp;
            node.hullSize = hs.getHullSize();
            node.w = sw;
            node.h = sh;
            sorted.add(node);
        }

        Collections.sort(sorted, new Comparator() {
            public int compare(Object o1, Object o2) {
                HullSize s1 = ((ArcShipNode) o1).hullSize;
                HullSize s2 = ((ArcShipNode) o2).hullSize;
                return s2.ordinal() - s1.ordinal();
            }
        });

        int rows = (sorted.size() > 14) ? 2 : 1;
        int cols = (int) Math.ceil((double) sorted.size() / (double) rows);
        float cellW = 135f;

        for (int i = 0; i < sorted.size(); i++) {
            ArcShipNode n = (ArcShipNode) sorted.get(i);
            int row = i / cols;
            int col = i % cols;
            int inRow = Math.min(cols, sorted.size() - (row * cols));
            float rowOffsetX = -((inRow - 1) * cellW * 0.5f);
            float rowOffsetY = (rows == 2) ? (row == 0 ? 48f : -62f) : 0f;
            n.relX = rowOffsetX + (col * cellW);
            n.relY = rowOffsetY;
            entries.add(n);
        }
    }

    public void positionChanged(PositionAPI p) { this.pos = p; }

    public void renderBelow(float alpha) {
        if (pos == null || entries.isEmpty()) return;
        float x = pos.getX(), y = pos.getY(), w = pos.getWidth(), h = pos.getHeight();
        float uiScale = Global.getSettings().getScreenScaleMult();

        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) ((x + 2f) * uiScale), (int) ((y + 2f) * uiScale), (int) ((w - 4f) * uiScale), (int) ((h - 4f) * uiScale));

        float cx = x + (w * 0.5f);
        float cy = y + (h * 0.5f);
        float zoom = 0.62f;

        for (int i = 0; i < entries.size(); i++) {
            ArcShipNode n = (ArcShipNode) entries.get(i);
            if (n.sprite == null) continue;
            float sx = cx + (n.relX * zoom);
            float sy = cy + (n.relY * zoom);
            float drawScale = Math.min(1.10f, Math.max(0.20f, (105f / Math.max(n.w, n.h)) * zoom));
            n.sprite.setSize(n.w * drawScale, n.h * drawScale);
            n.sprite.setAlphaMult(0.96f * alpha);
            n.sprite.renderAtCenter(sx, sy);
        }

        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    public void render(float alpha) {}
    public void advance(float amount) {}
    public void processInput(List events) {}
    public void buttonPressed(Object buttonId) {}
}
