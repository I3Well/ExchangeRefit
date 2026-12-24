package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import java.awt.Color;
import java.util.List;

public class X1RefitArchivePreview {

    public static void ajouterApercuVaisseauFlotte(CustomPanelAPI parent, FleetMemberAPI member, float x, float y, float w, float h) {
        if (parent == null || member == null || member.getHullSpec() == null) return;
        String hullId = member.getHullSpec().getHullId();
        String hullName = member.getHullSpec().getHullName();
        String title = member.getShipName() + " (" + hullName + ")";
        String origin = X1ModChecker.getNomModOrigineParType(hullId, X1ModChecker.TYPE_HULL);
        int opMax = member.getHullSpec().getOrdnancePoints(null);
        String sub = "Origine : " + origin + " | OP Max : " + opMax;

        CustomPanelAPI shipPanel = parent.createCustomPanel(w, h, new ShipSpritePlugin(hullId));
        parent.addComponent(shipPanel).inTL(x, y);

        TooltipMakerAPI info = shipPanel.createUIElement(w - 16f, 44f, false);
        info.addPara(title, Color.CYAN, 2f);
        info.addPara(sub, Color.LIGHT_GRAY, 1f);
        shipPanel.addUIElement(info).inTL(8f, h - 46f);
    }

    public static void ajouterApercuCoqueArchive(CustomPanelAPI parent, X1RefitState state, X1StructureArchive arc, float x, float y, float w, float h) {
        if (parent == null || arc == null) return;
        String hullId = arc.hullId != null ? arc.hullId : "";
        boolean exists = !hullId.isEmpty() && X1ModChecker.existeDansJeu(hullId, X1ModChecker.TYPE_HULL);
        String title = arc.hullName + (exists ? "" : " [MOD MANQUANT]");
        int opMax = exists ? Global.getSettings().getHullSpec(hullId).getOrdnancePoints(null) : 0;
        String opInfo = exists ? (" | OP Max : " + opMax) : "";
        String sub = "Origine : " + arc.hullModOrigin + opInfo;

        CustomPanelAPI shipPanel = parent.createCustomPanel(w, h, new ShipSpritePlugin(hullId));
        parent.addComponent(shipPanel).inTL(x, y);

        TooltipMakerAPI info = shipPanel.createUIElement(w - 16f, 44f, false);
        info.addPara(title, exists ? Color.CYAN : Color.RED, 2f);
        info.addPara(sub, Color.LIGHT_GRAY, 1f);
        shipPanel.addUIElement(info).inTL(8f, h - 46f);
    }

    private static class ShipSpritePlugin implements CustomUIPanelPlugin {
        private PositionAPI pos;
        private SpriteAPI sprite;
        private String hullId;

        public ShipSpritePlugin(String hullId) {
            this.hullId = hullId;
            chargerSprite();
        }

        private void chargerSprite() {
            if (this.sprite != null) return;
            try {
                if (hullId != null && !hullId.isEmpty() && X1ModChecker.existeDansJeu(hullId, X1ModChecker.TYPE_HULL)) {
                    ShipHullSpecAPI spec = Global.getSettings().getHullSpec(hullId);
                    if (spec != null && spec.getSpriteName() != null && !spec.getSpriteName().isEmpty()) {
                        String sName = spec.getSpriteName();
                        Global.getSettings().loadTexture(sName);
                        this.sprite = Global.getSettings().getSprite(sName);
                    }
                }
            } catch (Throwable t) {}
        }

        @Override
        public void positionChanged(PositionAPI p) {
            this.pos = p;
        }

        @Override
        public void renderBelow(float alpha) {
            if (pos == null) return;
            if (sprite == null) {
                chargerSprite();
                if (sprite == null) return;
            }
            float x = pos.getX();
            float y = pos.getY();
            float w = pos.getWidth();
            float h = pos.getHeight();
            float maxW = w * 0.72f;
            float maxH = (h - 54f) * 0.88f;
            float scale = Math.min(maxW / Math.max(1f, sprite.getWidth()), maxH / Math.max(1f, sprite.getHeight()));
            scale = Math.min(1.25f, scale);
            sprite.setSize(sprite.getWidth() * scale, sprite.getHeight() * scale);
            sprite.setAlphaMult(0.95f * alpha);
            sprite.renderAtCenter(x + (w * 0.5f), y + ((h + 44f) * 0.5f));
        }

        @Override
        public void render(float alpha) {}

        @Override
        public void advance(float amount) {}

        @Override
        public void processInput(List<InputEventAPI> events) {}

        @Override
        public void buttonPressed(Object buttonId) {}
    }
}
