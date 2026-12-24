package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

public class X1FleetCanvasPlugin implements CustomUIPanelPlugin {

    private static final Map DIMS_CACHE = new HashMap();
    private static float fleetZoom = 1.0f;
    private static float panX = 0f;
    private static float panY = 0f;

    private PositionAPI pos;
    private X1RefitState state;
    private X1RefitTerminalDialog ownerDialog;
    private List entries = new ArrayList();
    private boolean dragging = false;
    private float dragStartX = 0f, dragStartY = 0f;
    private float panStartX = 0f, panStartY = 0f;

    private float lastLayoutW = -1f;
    private float lastLayoutH = -1f;
    private float currentCellSize = 90f;

    private static class ShipNode {
        int fleetIndex;
        FleetMemberAPI member;
        SpriteAPI sprite;
        float w, h, relX, relY;
        String label;
    }

    public X1FleetCanvasPlugin(X1RefitState state, X1RefitTerminalDialog ownerDialog) {
        this.state = state;
        this.ownerDialog = ownerDialog;
        chargerVaisseaux();
    }

    private void chargerVaisseaux() {
        entries.clear();
        if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return;
        List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
        if (members == null || members.isEmpty()) return;

        if (state != null && "FLEET".equals(state.activeView) && (state.leftShip == null || !members.contains(state.leftShip))) {
            state.leftSourceMode = "FLEET";
            state.leftShipIndex = 0;
            state.leftShip = (FleetMemberAPI) members.get(0);
        }

        for (int i = 0; i < members.size(); i++) {
            FleetMemberAPI m = (FleetMemberAPI) members.get(i);
            if (m == null || m.getHullSpec() == null) continue;
            ShipHullSpecAPI hs = m.getHullSpec();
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

            ShipNode node = new ShipNode();
            node.fleetIndex = i;
            node.member = m;
            node.sprite = sp;
            node.w = sw;
            node.h = sh;
            node.label = m.getShipName() + " (" + hs.getHullName() + ")";
            entries.add(node);
        }

        Collections.sort(entries, new Comparator() {
            public int compare(Object o1, Object o2) {
                HullSize s1 = ((ShipNode) o1).member.getHullSpec().getHullSize();
                HullSize s2 = ((ShipNode) o2).member.getHullSpec().getHullSize();
                return s2.ordinal() - s1.ordinal();
            }
        });
    }

    private void recalculerGrilleAdaptative(float availW, float availH) {
        int total = entries.size();
        if (total == 0) return;

        float usableW = Math.max(120f, availW - 16f);
        float usableH = Math.max(100f, availH - 16f);

        int bestCols = 1;
        float bestCell = 0f;
        for (int cols = 1; cols <= total; cols++) {
            int rows = (int) Math.ceil((double) total / (double) cols);
            float cw = usableW / (float) cols;
            float ch = usableH / (float) rows;
            float cell = Math.min(cw, ch);
            if (cell > bestCell) {
                bestCell = cell;
                bestCols = cols;
            }
        }

        int totalRows = (int) Math.ceil((double) total / (double) bestCols);
        float cellW = usableW / (float) bestCols;
        float cellH = usableH / (float) totalRows;
        currentCellSize = Math.min(cellW, cellH);

        for (int i = 0; i < total; i++) {
            ShipNode n = (ShipNode) entries.get(i);
            int row = i / bestCols;
            int col = i % bestCols;
            int inRow = Math.min(bestCols, total - (row * bestCols));
            float rowOffsetX = -((inRow - 1) * cellW * 0.5f);
            float colOffsetY = ((totalRows - 1) * cellH * 0.5f) - (row * cellH);
            n.relX = rowOffsetX + (col * cellW);
            n.relY = colOffsetY;
        }
        lastLayoutW = availW;
        lastLayoutH = availH;
    }

    public void positionChanged(PositionAPI p) {
        this.pos = p;
        if (p != null) {
            boolean isPreviewMode = (state != null && "WORKSHOP".equals(state.activeView));
            float topMargin = isPreviewMode ? 4f : 46f;
            recalculerGrilleAdaptative(p.getWidth(), Math.max(80f, p.getHeight() - topMargin));
        }
    }

    public void renderBelow(float alpha) {
        if (pos == null) return;
        float x = pos.getX(), y = pos.getY(), w = pos.getWidth(), h = pos.getHeight();
        boolean isPreviewMode = (state != null && "WORKSHOP".equals(state.activeView));
        float topMargin = isPreviewMode ? 4f : 46f;
        float areaH = Math.max(80f, h - topMargin);

        if (Math.abs(w - lastLayoutW) > 1f || Math.abs(areaH - lastLayoutH) > 1f) {
            recalculerGrilleAdaptative(w, areaH);
        }

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glColor4f(8f / 255f, 15f / 255f, 25f / 255f, (isPreviewMode ? 0.04f : 0.14f) * alpha);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x, y); GL11.glVertex2f(x + w, y); GL11.glVertex2f(x + w, y + h); GL11.glVertex2f(x, y + h);
        GL11.glEnd();

        float uiScale = Global.getSettings().getScreenScaleMult();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) ((x + 2f) * uiScale), (int) ((y + 2f) * uiScale), (int) ((w - 4f) * uiScale), (int) (Math.max(10f, areaH) * uiScale));

        float cx = x + (w * 0.5f) + (isPreviewMode ? 0f : panX);
        float cy = y + (areaH * 0.5f) + (isPreviewMode ? 0f : panY);
        float effectiveZoom = isPreviewMode ? 1.0f : fleetZoom;
        float maxSpriteBox = Math.max(24f, (currentCellSize * 0.84f) * effectiveZoom);

        for (int i = 0; i < entries.size(); i++) {
            ShipNode n = (ShipNode) entries.get(i);
            float sx = cx + (n.relX * effectiveZoom);
            float sy = cy + (n.relY * effectiveZoom);
            float drawScale = Math.min(1.15f, maxSpriteBox / Math.max(n.w, n.h));
            float dw = n.w * drawScale;
            float dh = n.h * drawScale;

            boolean isSelected = (!isPreviewMode && state != null && state.leftShip == n.member);
            boolean isLocked = (state != null && state.lockedShipIds != null && state.lockedShipIds.contains(n.member.getId()));

            if (isSelected || isLocked) {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                Color ringCol = isSelected ? Color.CYAN : Color.ORANGE;
                GL11.glColor4f(ringCol.getRed() / 255f, ringCol.getGreen() / 255f, ringCol.getBlue() / 255f, 0.88f * alpha);
                GL11.glLineWidth(isSelected ? 2.0f : 1.5f);
                GL11.glBegin(GL11.GL_LINE_LOOP);
                GL11.glVertex2f(sx - dw * 0.56f, sy - dh * 0.56f);
                GL11.glVertex2f(sx + dw * 0.56f, sy - dh * 0.56f);
                GL11.glVertex2f(sx + dw * 0.56f, sy + dh * 0.56f);
                GL11.glVertex2f(sx - dw * 0.56f, sy + dh * 0.56f);
                GL11.glEnd();
            }

            if (n.sprite != null) {
                n.sprite.setSize(dw, dh);
                n.sprite.setAlphaMult((isLocked ? 0.42f : 0.96f) * alpha);
                n.sprite.renderAtCenter(sx, sy);
            }
        }

        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    public void processInput(List events) {
        if (pos == null || events == null) return;
        if (state != null && "WORKSHOP".equals(state.activeView)) return;

        float scale = Global.getSettings().getScreenScaleMult();
        float mx = Mouse.getX() / scale;
        float my = Mouse.getY() / scale;

        for (int i = 0; i < events.size(); i++) {
            InputEventAPI e = (InputEventAPI) events.get(i);
            if (e.isConsumed()) continue;

            if (e.isMouseScrollEvent() && pos.containsEvent(e)) {
                int delta = e.getEventValue() != 0 ? e.getEventValue() : (int) e.getDY();
                if (delta > 0) fleetZoom = Math.min(2.80f, fleetZoom + 0.15f);
                else if (delta < 0) fleetZoom = Math.max(0.35f, fleetZoom - 0.15f);
                e.consume();
            } else if (e.isMouseDownEvent() && pos.containsEvent(e)) {
                if (e.getEventValue() == 1) {
                    fleetZoom = 1.0f;
                    panX = 0f;
                    panY = 0f;
                    e.consume();
                } else if (e.getEventValue() == 0) {
                    dragging = true;
                    dragStartX = mx;
                    dragStartY = my;
panStartX = panX;
panStartY = panY;
detecterClicVaisseau(mx, my);
e.consume();
}
} else if (e.isMouseUpEvent() && e.getEventValue() == 0) {
dragging = false;
}
}
if (dragging && Mouse.isButtonDown(0)) {
panX = panStartX + (mx - dragStartX);
panY = panStartY + (my - dragStartY);
} else {
dragging = false;
}
}
private void detecterClicVaisseau(float mx, float my) {
if (pos == null || state == null || !"FLEET".equals(state.activeView)) return;
float areaH = Math.max(80f, pos.getHeight() - 46f);
float cx = pos.getX() + (pos.getWidth() * 0.5f) + panX;
float cy = pos.getY() + (areaH * 0.5f) + panY;
float half = (currentCellSize * 0.48f) * fleetZoom;
for (int i = 0; i < entries.size(); i++) {
ShipNode n = (ShipNode) entries.get(i);
float sx = cx + (n.relX * fleetZoom);
float sy = cy + (n.relY * fleetZoom);
if (mx >= sx - half && mx <= sx + half && my >= sy - half && my <= sy + half) {
state.leftSourceMode = "FLEET";
state.leftShipIndex = n.fleetIndex;
state.leftShip = n.member;
state.inspectSide = "LEFT";
state.fleetStatusMessage = "Selection : " + n.label;
if (ownerDialog != null) ownerDialog.rafraichirInterface();
return;
}
}
}
public void render(float alpha) {}
public void advance(float amount) {}
public void buttonPressed(Object buttonId) {}
}