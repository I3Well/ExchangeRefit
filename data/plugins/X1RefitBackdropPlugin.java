package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import java.awt.Color;
import java.util.List;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

public class X1RefitBackdropPlugin implements CustomUIPanelPlugin {

    private PositionAPI pos;
    private X1RefitState state;
    private X1RefitTerminalDialog ownerDialog;
    private SpriteAPI bgSprite;
    private boolean lastRightOverlayActive = false;

    public X1RefitBackdropPlugin(X1RefitState state, X1RefitTerminalDialog ownerDialog) {
        this.state = state;
        this.ownerDialog = ownerDialog;
        String[] paths = new String[]{
            "graphics/illustrations/fond_0.png",
            "graphics/illustrations/fond 0.png",
            "graphics/backgrounds/background4.jpg"
        };
        int nPaths = paths.length;
        for (int i = 0; i != nPaths; i++) {
            try {
                Global.getSettings().loadTexture(paths[i]);
                this.bgSprite = Global.getSettings().getSprite(paths[i]);
                if (this.bgSprite != null) break;
            } catch (Throwable t) {}
        }
    }

    @Override
    public void positionChanged(PositionAPI position) {
        this.pos = position;
    }

    public static float calculerHauteurEncadreFlottant(X1RefitHoverCenterBuilder.HoverBoxData box) {
        if (box == null || box.lines.isEmpty()) return 0f;
        int visualLines = 0;
        int nLines = box.lines.size();
        for (int i = 0; i != nLines; i++) {
            X1RefitHoverCenterBuilder.HoverLine hl = (X1RefitHoverCenterBuilder.HoverLine) box.lines.get(i);
            int len = (hl.text != null) ? hl.text.length() : 0;
            visualLines += Math.max(1, (int) Math.ceil(len / 31.0));
        }
        return 38f + (visualLines * 17f) + 12f;
    }

    public static Color getCouleurCelluleSurvol(X1RefitState state, X1RefitHoverCenterBuilder.HoverBoxData box) {
        if (state == null || state.hoveredAction == null) return Color.CYAN;
        String hov = state.hoveredAction;
        if ("BTN_GROUPS_AGC".equals(hov)) {
            return state.filterGroups ? Color.GREEN : new Color(220, 120, 120);
        }
        if ("BTN_OFFICER_SMART".equals(hov)) {
            return new Color(255, 215, 70);
        }
        if ("BTN_FLEET_REINCLUDE".equals(hov)) {
            return new Color(255, 220, 110);
        }
        if ("BTN_CYBER_IMPLANTS".equals(hov)) {
            return state.filterImplants ? Color.GREEN : new Color(220, 120, 120);
        }
        if ("BTN_ALTERATIONS".equals(hov)) {
            return state.filterAlterations ? Color.GREEN : new Color(220, 120, 120);
        }
        if ("BTN_STRIP_MODE".equals(hov)) {
            return new Color(255, 215, 110);
        }
        if ("BTN_COMPARE".equals(hov)) {
            return new Color(120, 225, 255);
        }
        if ("BTN_UNDO".equals(hov)) {
            return Color.ORANGE;
        }
        if ("BTN_DELETE_PREVIEW".equals(hov)) {
            return new Color(255, 130, 130);
        }
        return (box != null && box.borderColor != null) ? box.borderColor : Color.CYAN;
    }

    private void dessinerGrandEncadreDroite(float rightX, float by, float colW, float totalH,
                                           X1RefitHoverCenterBuilder.HoverBoxData box, Color borderCol, float alphaMult) {
        dessinerQuad(rightX + 2f, by, colW - 4f, totalH, new Color(8, 15, 28), 0.45f * alphaMult);
        dessinerBordure(rightX + 2f, by, colW - 4f, totalH, borderCol, 0.90f * alphaMult);

        if (box.columns != null && !box.columns.isEmpty()) {
            float headerH = 34f + (box.headerLines.size() * 16f);
            float footerH = box.footerLines.isEmpty() ? 0f : (20f + box.footerLines.size() * 22f);
            float colsTopY = by + totalH - headerH - 8f;
            float colsBottomY = by + 6f + (footerH != 0f ? footerH + 6f : 0f);
            float bodyH = Math.max(60f, colsTopY - colsBottomY);

            int nbCols = box.columns.size();
            float gap = 6f;
            float innerW = colW - 16f;
            float cellW = (innerW - (gap * (nbCols - 1))) / nbCols;

            for (int c = 0; c != nbCols; c++) {
                X1RefitHoverCenterBuilder.HoverColumn col = (X1RefitHoverCenterBuilder.HoverColumn) box.columns.get(c);
                float cx = rightX + 8f + c * (cellW + gap);
                Color cAccent = (col.headerColor != null) ? col.headerColor : borderCol;
                dessinerQuad(cx, colsBottomY, cellW, bodyH, new Color(13, 23, 39), 0.35f * alphaMult);
                dessinerBordure(cx, colsBottomY, cellW, bodyH, cAccent, 0.60f * alphaMult);
            }

            if (footerH != 0f) {
                dessinerQuad(rightX + 8f, by + 6f, innerW, footerH, new Color(11, 30, 44), 0.35f * alphaMult);
                dessinerBordure(rightX + 8f, by + 6f, innerW, footerH, new Color(105, 230, 255), 0.70f * alphaMult);
            }
            return;
        }

        int totalLines = box.lines.size();
        int nbCols = (totalLines >= 25) ? 3 : 2;
        float gap = 6f;
        float innerW = colW - 16f;
        float cellW = (innerW - (gap * (nbCols - 1))) / nbCols;
        float bodyH = totalH - 42f;
        for (int c = 0; c != nbCols; c++) {
            float cx = rightX + 8f + c * (cellW + gap);
            dessinerQuad(cx, by + 6f, cellW, bodyH, new Color(13, 23, 39), 0.35f * alphaMult);
            dessinerBordure(cx, by + 6f, cellW, bodyH, borderCol, 0.55f * alphaMult);
        }
    }

    @Override
    public void renderBelow(float alphaMult) {
        if (pos == null) return;
        boolean isWorkshop = (state != null && "WORKSHOP".equals(state.activeView));
        float x = pos.getX() + 6f;
        float y = pos.getY() + (isWorkshop ? 38f : 10f);
        float w = pos.getWidth() - 12f;
        float h = pos.getHeight() - (isWorkshop ? 44f : 16f);

        dessinerQuad(x, y, w, h, new Color(8, 14, 24), 0.94f * alphaMult);
        if (bgSprite != null) {
            bgSprite.setAlphaMult(0.24f * alphaMult);
            bgSprite.setSize(w, h);
            bgSprite.render(x, y);
        }
        dessinerBordure(x, y, w, h, new Color(50, 160, 210), 0.78f * alphaMult);

        if ("FLEET".equals(state.activeView) && state.fleetAutoConfirmPending) {
            float usableW = pos.getWidth() - 64f;
            float colW = usableW / 3f;
            float x2 = pos.getX() + 20f + colW + 12f;
            float boxW = colW - 8f;
            float boxH = 120f;
            float bx = x2 + 4f;
            float by = pos.getY() + 52f;
            dessinerQuad(bx, by, boxW, boxH, new Color(46, 30, 10), 0.97f * alphaMult);
            dessinerBordure(bx, by, boxW, boxH, new Color(255, 165, 45), 0.96f * alphaMult);
        }

        if (isWorkshop) {
            float colW = Math.max(360f, (pos.getWidth() - 310f) * 0.5f);
            float ledY = y + 12f;
            dessinerCellulesVaisseauGauche(pos.getX() + 20f, ledY, colW, alphaMult);
            dessinerCellulesVaisseauDroite(pos.getX() + pos.getWidth() - colW - 20f, ledY, colW, alphaMult);

            float fixedArrowBaseY = Math.max(150f, (h * 0.5f) - 225f);
            float pontTopGL = pos.getY() + pos.getHeight() - fixedArrowBaseY;
            float frameTopGL = y + h - 8f;
            float midArrowsY = (pontTopGL + frameTopGL) * 0.5f;
            dessinerFlechesFluxDegrade(pos.getX() + (pos.getWidth() * 0.5f), midArrowsY, alphaMult);

            if ("NONE".equals(state.rightTargetMode) && X1RefitWorkshopBuilder.btnPickTargetHintRef != null
                    && X1RefitWorkshopBuilder.btnPickTargetHintRef.getPosition() != null) {
                PositionAPI bp = X1RefitWorkshopBuilder.btnPickTargetHintRef.getPosition();
                float pulse = 0.5f + 0.5f * (float) Math.sin((System.currentTimeMillis() % 1200L) / 1200.0 * Math.PI * 2.0);
                Color yellowGlow = new Color(255, 215, 65);
                dessinerQuad(bp.getX() - 2f, bp.getY() - 2f, bp.getWidth() + 4f, bp.getHeight() + 4f, yellowGlow, (0.08f + 0.18f * pulse) * alphaMult);
                dessinerBordure(bp.getX() - 2f, bp.getY() - 2f, bp.getWidth() + 4f, bp.getHeight() + 4f, yellowGlow, (0.35f + 0.65f * pulse) * alphaMult);
            }

            if (state.hoveredAction != null && !state.hoveredAction.isEmpty()) {
                X1RefitHoverCenterBuilder.HoverBoxData box = X1RefitHoverCenterBuilder.construireEncadreCentral(state);
                if (box != null && (!box.lines.isEmpty() || !box.columns.isEmpty())) {
                    Color borderCol = getCouleurCelluleSurvol(state, box);
                    if (X1RefitHoverCenterBuilder.estGrandEncadreDroite(box)) {
                        float rightX = pos.getX() + pos.getWidth() - colW - 20f;
                        boolean showTagBar = !"FLEET".equals(state.workshopEntityMode) && "COPY".equals(state.pendingAction);
                        float previewY = 128f + (showTagBar ? 28f : 0f);
                        float totalH = Math.max(240f, h - previewY - 108f) + 62f;
                        float glTopY = pos.getY() + pos.getHeight() - previewY;
                        float by = glTopY - totalH;
                        dessinerGrandEncadreDroite(rightX, by, colW, totalH, box, borderCol, alphaMult);
                    } else {
                        float boxW = 244f;
                        float boxH = calculerHauteurEncadreFlottant(box);
                        float bx = pos.getX() + (pos.getWidth() * 0.5f) - (boxW * 0.5f);
                        float by = y + 48f;
dessinerQuad(bx, by, boxW, boxH, new Color(10, 18, 32), 0.65f * alphaMult);
dessinerBordure(bx, by, boxW, boxH, borderCol, 0.90f * alphaMult);
}
}
}
}
}
private void dessinerCellulesVaisseauGauche(float startX, float ledY, float colW, float alpha) {
boolean agc = false, ai = false, cyber = false, alt = false, prog = false;
if ("ACTIVE_FLEET".equals(state.leftSourceMode)) {
boolean[] fl = evaluerLEDFlotteActive();
agc = fl[0]; ai = fl[1]; cyber = fl[2]; alt = fl[3]; prog = fl[4];
} else if ("FLEET_ARCHIVE".equals(state.leftSourceMode)) {
boolean[] fl = evaluerLEDArchiveFlotte(state.leftFleetArchiveSlot);
agc = fl[0]; ai = fl[1]; cyber = fl[2]; alt = fl[3]; prog = fl[4];
} else if ("FLEET".equals(state.leftSourceMode) && state.leftShip != null) {
agc = X1RefitModDetector.aReglageAGC(state.leftShip);
ai = X1RefitModDetector.aReglageAITweaks(state.leftShip);
cyber = X1RefitModDetector.aImplantsCyber(state.leftShip);
alt = X1RefitModDetector.aAlterations(state.leftShip);
prog = X1RefitModDetector.aProgressiveSMods(state.leftShip);
} else {
String fName = state.getSelectedArchiveFile();
if (!fName.isEmpty()) {
X1StructureArchive arc = state.getArchiveChargee(fName);
agc = X1RefitModDetector.aArchiveAGC(arc);
ai = X1RefitModDetector.aArchiveAITweaks(arc);
cyber = X1RefitModDetector.aArchiveImplantsCyber(arc);
alt = X1RefitModDetector.aArchiveAlterations(arc);
prog = X1Plugin.HAS_PROG_SMODS;
}
}
dessinerRangeeLED(startX, ledY, colW, agc, ai, cyber, alt, prog, alpha);
}
private void dessinerCellulesVaisseauDroite(float startX, float ledY, float colW, float alpha) {
boolean agc = false, ai = false, cyber = false, alt = false, prog = false;
if ("ACTIVE_FLEET".equals(state.rightTargetMode)) {
boolean[] fl = evaluerLEDFlotteActive();
agc = fl[0]; ai = fl[1]; cyber = fl[2]; alt = fl[3]; prog = fl[4];
} else if ("FLEET_SLOT".equals(state.rightTargetMode)) {
boolean[] fl = evaluerLEDArchiveFlotte(state.rightFleetArchiveSlot);
agc = fl[0]; ai = fl[1]; cyber = fl[2]; alt = fl[3]; prog = fl[4];
} else if ("FLEET".equals(state.rightTargetMode) && state.targetShip != null) {
agc = X1RefitModDetector.aReglageAGC(state.targetShip);
ai = X1RefitModDetector.aReglageAITweaks(state.targetShip);
cyber = X1RefitModDetector.aImplantsCyber(state.targetShip);
alt = X1RefitModDetector.aAlterations(state.targetShip);
prog = X1RefitModDetector.aProgressiveSMods(state.targetShip);
} else if ("ARCHIVE".equals(state.rightTargetMode)) {
String fName = state.getRightArchiveFile();
if (!fName.isEmpty()) {
X1StructureArchive arc = state.getArchiveChargee(fName);
agc = X1RefitModDetector.aArchiveAGC(arc);
ai = X1RefitModDetector.aArchiveAITweaks(arc);
cyber = X1RefitModDetector.aArchiveImplantsCyber(arc);
alt = X1RefitModDetector.aArchiveAlterations(arc);
prog = X1Plugin.HAS_PROG_SMODS;
}
} else if ("SLOT".equals(state.rightTargetMode)) {
FleetMemberAPI refShip = ("FLEET".equals(state.leftSourceMode) && state.leftShip != null) ? state.leftShip : state.targetShip;
String hullId = (refShip != null && refShip.getHullSpec() != null) ? refShip.getHullSpec().getHullId() : "";
if (hullId.isEmpty() && "ARCHIVE".equals(state.leftSourceMode)) {
String leftArcFile = state.getSelectedArchiveFile();
if (!leftArcFile.isEmpty()) {
X1StructureArchive leftArc = state.getArchiveChargee(leftArcFile);
if (leftArc != null && leftArc.hullId != null) hullId = leftArc.hullId;
}
}
String slotFile = (!hullId.isEmpty()) ? X1MecaniqueIO.assainirNomFichier(hullId, state.selectedSlot) : "";
if (!slotFile.isEmpty() && Global.getSettings().fileExistsInCommon(slotFile)) {
X1StructureArchive arc = state.getArchiveChargee(slotFile);
agc = X1RefitModDetector.aArchiveAGC(arc);
ai = X1RefitModDetector.aArchiveAITweaks(arc);
cyber = X1RefitModDetector.aArchiveImplantsCyber(arc);
alt = X1RefitModDetector.aArchiveAlterations(arc);
prog = X1Plugin.HAS_PROG_SMODS;
}
}
dessinerRangeeLED(startX, ledY, colW, agc, ai, cyber, alt, prog, alpha);
}
private boolean[] evaluerLEDFlotteActive() {
boolean agc = false, ai = false, cyber = false, alt = false, prog = X1Plugin.HAS_PROG_SMODS;
if (Global.getSector() != null && Global.getSector().getPlayerFleet() != null) {
List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
int n = members.size();
for (int i = 0; i != n; i++) {
FleetMemberAPI m = (FleetMemberAPI) members.get(i);
if (m == null) continue;
if (X1RefitModDetector.aReglageAGC(m)) agc = true;
if (X1RefitModDetector.aReglageAITweaks(m)) ai = true;
if (X1RefitModDetector.aImplantsCyber(m)) cyber = true;
if (X1RefitModDetector.aAlterations(m)) alt = true;
if (X1RefitModDetector.aProgressiveSMods(m)) prog = true;
}
}
return new boolean[]{agc, ai, cyber, alt, prog};
}
private boolean[] evaluerLEDArchiveFlotte(int slot) {
String fName = X1FleetArchiveIO.getNomFichierFlotte(slot);
if (!Global.getSettings().fileExistsInCommon(fName)) return new boolean[]{false, false, false, false, false};
try {
String raw = Global.getSettings().readTextFileFromCommon(fName);
boolean agc = false, ai = false, cyber = false, alt = false;
String[] lines = raw.replace("\r", "").split("\n");
for (int i = 0; i < lines.length; i++) {
String l = lines[i].trim();
if (l.startsWith("AGC_")) {
String val = l.substring(l.indexOf(':') + 1).trim();
if (!val.isEmpty() && !"NONE".equalsIgnoreCase(val) && !"DEFAULT".equalsIgnoreCase(val)) agc = true;
} else if (l.startsWith("AITWEAKS_")) {
String val = l.substring(l.indexOf(':') + 1).trim();
if (!val.isEmpty() && !"NONE".equalsIgnoreCase(val)) ai = true;
} else if (l.startsWith("CYBER_IMPLANTS:") || l.startsWith("IMPLANTS:")) {
String val = l.substring(l.indexOf(':') + 1).trim();
if (!val.isEmpty() && !"NONE".equalsIgnoreCase(val) && !"AUCUN".equalsIgnoreCase(val)) cyber = true;
} else if (l.contains("cybernetic") || l.contains("transpoff")) {
cyber = true;
} else if (l.startsWith("ALTERATION_ID:")) {
String val = l.substring("ALTERATION_ID:".length()).trim();
if (!val.isEmpty() && !"NONE".equalsIgnoreCase(val) && !"AUCUNE".equalsIgnoreCase(val)) alt = true;
} else if (l.contains("exotica_")) {
alt = true;
}
}
boolean prog = raw.contains("SMODS:") && X1Plugin.HAS_PROG_SMODS;
return new boolean[]{agc, ai, cyber, alt, prog};
} catch (Throwable t) {
return new boolean[]{false, false, false, false, false};
}
}
private void dessinerRangeeLED(float startX, float y, float colW, boolean agc, boolean ai, boolean cyber, boolean alt, boolean prog, float alpha) {
float gap = 5f;
float cellW = (colW - (gap * 4f)) / 5f;
dessinerCelluleStarsector(startX, y, cellW, 22f, agc, alpha);
dessinerCelluleStarsector(startX + (cellW + gap), y, cellW, 22f, ai, alpha);
dessinerCelluleStarsector(startX + (cellW + gap) * 2f, y, cellW, 22f, cyber, alpha);
dessinerCelluleStarsector(startX + (cellW + gap) * 3f, y, cellW, 22f, alt, alpha);
dessinerCelluleStarsector(startX + (cellW + gap) * 4f, y, cellW, 22f, prog, alpha);
}
private void dessinerCelluleStarsector(float bx, float by, float bw, float bh, boolean active, float alpha) {
float cut = 7f, barW = 4.5f;
Color fill = active ? new Color(18, 66, 40) : new Color(48, 18, 22);
Color accent = active ? new Color(75, 235, 130) : new Color(185, 65, 70);
GL11.glDisable(GL11.GL_TEXTURE_2D);
GL11.glEnable(GL11.GL_BLEND);
GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
GL11.glColor4f(fill.getRed() / 255f, fill.getGreen() / 255f, fill.getBlue() / 255f, 0.90f * alpha);
GL11.glBegin(GL11.GL_POLYGON);
GL11.glVertex2f(bx + cut, by);
GL11.glVertex2f(bx + bw, by);
GL11.glVertex2f(bx + bw, by + bh - cut);
GL11.glVertex2f(bx + bw - cut, by + bh);
GL11.glVertex2f(bx, by + bh);
GL11.glVertex2f(bx, by + cut);
GL11.glEnd();
GL11.glColor4f(accent.getRed() / 255f, accent.getGreen() / 255f, accent.getBlue() / 255f, 0.95f * alpha);
GL11.glBegin(GL11.GL_POLYGON);
GL11.glVertex2f(bx + cut, by);
GL11.glVertex2f(bx + cut + barW, by);
GL11.glVertex2f(bx + barW, by + cut);
GL11.glVertex2f(bx + barW, by + bh);
GL11.glVertex2f(bx, by + bh);
GL11.glVertex2f(bx, by + cut);
GL11.glEnd();
GL11.glColor4f(accent.getRed() / 255f, accent.getGreen() / 255f, accent.getBlue() / 255f, 0.72f * alpha);
GL11.glLineWidth(1.2f);
GL11.glBegin(GL11.GL_LINE_LOOP);
GL11.glVertex2f(bx + cut, by);
GL11.glVertex2f(bx + bw, by);
GL11.glVertex2f(bx + bw, by + bh - cut);
GL11.glVertex2f(bx + bw - cut, by + bh);
GL11.glVertex2f(bx, by + bh);
GL11.glVertex2f(bx, by + cut);
GL11.glEnd();
}
private void dessinerFlechesFluxDegrade(float cx, float cy, float alphaMult) {
String act = (state != null) ? state.pendingAction : "";
if (act.isEmpty() && state != null) act = X1RefitTacticalPanel.getSmartActionType(state);
boolean versGauche = false;
Color col = new Color(60, 210, 255);
if ("PASTE".equals(act) || "FLEET_RESTORE".equals(act)) col = new Color(80, 255, 145);
else if ("COPY".equals(act) || "FLEET_SAVE".equals(act)) col = new Color(255, 215, 70);
else if ("FLEET_DUPLICATE".equals(act)) col = new Color(120, 225, 255);
else if ("STRIP_SMODS".equals(act)) col = new Color(255, 165, 50);
else if ("DELETE".equals(act) || "FLEET_DELETE".equals(act)) col = new Color(255, 75, 75);
float cr = col.getRed() / 255f, cg = col.getGreen() / 255f, cb = col.getBlue() / 255f;
int nbFleches = 7;
float espacement = 30f, demiH = 20f, pointe = 14f;
float cycle = (System.currentTimeMillis() % 1300L) / 1300f;
GL11.glDisable(GL11.GL_TEXTURE_2D);
GL11.glEnable(GL11.GL_BLEND);
GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
for (int i = 0; i != nbFleches; i++) {
float ratioPos = (float) i / (float) (nbFleches - 1);
float baseDegrade = versGauche ? (1.0f - ratioPos) : ratioPos;
float phase = versGauche ? ((cycle + ratioPos) % 1.0f) : ((cycle - ratioPos + 1.0f) % 1.0f);
float vague = (float) Math.pow(Math.sin(phase * Math.PI), 2.0);
float intensite = (0.18f + 0.52f * baseDegrade + 0.30f * vague) * alphaMult;
float lum = 0.45f + 0.55f * baseDegrade;
float ox = cx - ((nbFleches - 1) * espacement * 0.5f) + (i * espacement);
float dir = versGauche ? -pointe : pointe;
GL11.glLineWidth(2.2f + 1.8f * baseDegrade);
GL11.glColor4f(cr * lum, cg * lum, cb * lum, Math.min(1.0f, intensite));
GL11.glBegin(GL11.GL_LINE_STRIP);
GL11.glVertex2f(ox - dir * 0.5f, cy + demiH);
GL11.glVertex2f(ox + dir * 0.5f, cy);
GL11.glVertex2f(ox - dir * 0.5f, cy - demiH);
GL11.glEnd();
}
}
@Override
public void render(float alphaMult) {}
@Override
public void advance(float amount) {
if (state == null || ownerDialog == null) return;
float scale = Global.getSettings().getScreenScaleMult();
float mx = Mouse.getX() / scale;
float my = Mouse.getY() / scale;
if ("WORKSHOP".equals(state.activeView)) {
state.hoveredFleetAutoOpt = false;
String newHover = detecterSurvolBoutons(mx, my);
if (!newHover.equals(state.hoveredAction)) {
state.hoveredAction = newHover;
X1RefitHoverCenterBuilder.HoverBoxData box = X1RefitHoverCenterBuilder.construireEncadreCentral(state);
boolean isRightOverlayNow = X1RefitHoverCenterBuilder.estGrandEncadreDroite(box);
if (isRightOverlayNow != lastRightOverlayActive) {
lastRightOverlayActive = isRightOverlayNow;
ownerDialog.rafraichirInterfaceSelective(false, false, true);
} else {
ownerDialog.rafraichirSurvol();
}
}
} else if ("FLEET".equals(state.activeView)) {
state.hoveredAction = "";
lastRightOverlayActive = false;
boolean hovFleetBtn = estSurBouton(state.btnFleetAutoOptRef, mx, my);
if (hovFleetBtn != state.hoveredFleetAutoOpt) {
state.hoveredFleetAutoOpt = hovFleetBtn;
ownerDialog.rafraichirInterface();
}
} else {
state.hoveredAction = "";
lastRightOverlayActive = false;
state.hoveredFleetAutoOpt = false;
}
if (("INSPECT".equals(state.activeView) || "DETAILS".equals(state.activeView))
&& ("WEAPONS".equals(state.inspectTab) || "FULL".equals(state.inspectTab))) {
int nSlots = state.inspectSlotButtons.size();
for (int i = 0; i != nSlots; i++) {
ButtonAPI b = (ButtonAPI) state.inspectSlotButtons.get(i);
if (estSurBouton(b, mx, my)) {
state.hoveredWeaponSlotId = (String) state.inspectSlotIds.get(i);
break;
}
}
}
}
private String detecterSurvolBoutons(float mx, float my) {
if (estSurBouton(state.btnValidateRef, mx, my)) return "BTN_VALIDATE";
if (estSurBouton(state.btnPasteRef, mx, my)) return "BTN_PASTE_PREVIEW";
if (estSurBouton(state.btnCopyRef, mx, my)) return "BTN_COPY_PREVIEW";
if (estSurBouton(X1RefitWorkshopBuilder.btnPickTargetHintRef, mx, my)) return "BTN_PICK_TARGET_HINT";
if (estSurBouton(X1RefitWorkshopBuilder.btnIncompatibleHullRef, mx, my)) return "BTN_INCOMPATIBLE_HULL";
if (estSurBouton(X1RefitWorkshopBuilder.btnImportClipRef, mx, my)) return "BTN_IMPORT_CLIPBOARD";
if (estSurBouton(X1RefitWorkshopBuilder.btnExportClipRef, mx, my)) return "BTN_EXPORT_CLIPBOARD";
if (estSurBouton(state.btnStripRef, mx, my)) return "BTN_STRIP_PREVIEW";
if (estSurBouton(X1RefitWorkshopBuilder.btnDowngradeSModRef, mx, my)) return "BTN_DOWNGRADE_PREVIEW";
if (estSurBouton(state.btnCompareRef, mx, my)) return "BTN_COMPARE";
if (estSurBouton(state.btnUndoRef, mx, my)) return "BTN_UNDO";
if (estSurBouton(X1RefitWorkshopBuilder.btnGroupsFilterRef, mx, my)) return "BTN_GROUPS_AGC";
if (estSurBouton(X1RefitWorkshopBuilder.btnOfficerFilterRef, mx, my)) return "BTN_OFFICER_SMART";
if (estSurBouton(X1RefitWorkshopBuilder.btnImplantsFilterRef, mx, my)) return "BTN_CYBER_IMPLANTS";
if (estSurBouton(X1RefitWorkshopBuilder.btnAlterationsFilterRef, mx, my)) return "BTN_ALTERATIONS";
if (estSurBouton(X1RefitWorkshopBuilder.btnFleetReincludeRef, mx, my)) return "BTN_FLEET_REINCLUDE";
return "";
}
private boolean estSurBouton(ButtonAPI btn, float mx, float my) {
if (btn == null || btn.getPosition() == null) return false;
PositionAPI p = btn.getPosition();
float bx = p.getX(), by = p.getY(), bw = p.getWidth(), bh = p.getHeight();
if (bw == 0f || bh == 0f) return false;
return mx >= bx && bx + bw >= mx && my >= by && by + bh >= my;
}
@Override
public void processInput(List events) {
if (events == null || state == null || ownerDialog == null) return;
int nEv = events.size();
for (int i = 0; i != nEv; i++) {
InputEventAPI ev = (InputEventAPI) events.get(i);
if (ev.isConsumed()) continue;
if (ev.isKeyDownEvent() && ev.getEventValue() == Keyboard.KEY_ESCAPE) {
ev.consume();
if (!"WORKSHOP".equals(state.activeView)) {
X1RefitTacticalPanel.traiterClicBouton("NAV_BACK", state);
ownerDialog.rafraichirInterface();
} else {
ownerDialog.fermerTerminal();
}
return;
}
}
}
@Override
public void buttonPressed(Object buttonId) {
if (!(buttonId instanceof String) || state == null || ownerDialog == null) return;
String id = (String) buttonId;
if ("BTN_EXIT".equals(id)) {
ownerDialog.fermerTerminal();
return;
}
String prevView = state.activeView;
X1RefitTacticalPanel.traiterClicBouton(id, state);
if ("WORKSHOP".equals(prevView) && "WORKSHOP".equals(state.activeView)) {
if (id.startsWith("LEFT_") || id.startsWith("RIGHT_") || id.startsWith("SLOT_")) {
ownerDialog.rafraichirInterfaceSelective(true, true, true);
return;
}
if (id.startsWith("ACTION_PREP_") || id.startsWith("FLEET_") || "BTN_CANCEL_ACTION".equals(id)) {
ownerDialog.rafraichirInterfaceSelective(false, true, true);
return;
}
if (id.startsWith("TOGGLE_F_") || "TOGGLE_SHOW_APP_FILTERS".equals(id) || "TOGGLE_STRIP_MODE".equals(id) || "BTN_SEND_OFFICER_MEMO".equals(id)) {
ownerDialog.rafraichirInterfaceSelective(false, true, false);
return;
}
}
ownerDialog.rafraichirInterface();
}
private void dessinerQuad(float x, float y, float w, float h, Color c, float alpha) {
GL11.glDisable(GL11.GL_TEXTURE_2D);
GL11.glEnable(GL11.GL_BLEND);
GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
GL11.glColor4f(c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f, alpha);
GL11.glBegin(GL11.GL_QUADS);
GL11.glVertex2f(x, y);
GL11.glVertex2f(x + w, y);
GL11.glVertex2f(x + w, y + h);
GL11.glVertex2f(x, y + h);
GL11.glEnd();
}
private void dessinerBordure(float x, float y, float w, float h, Color c, float alpha) {
GL11.glDisable(GL11.GL_TEXTURE_2D);
GL11.glEnable(GL11.GL_BLEND);
GL11.glColor4f(c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f, alpha);
GL11.glLineWidth(1.5f);
GL11.glBegin(GL11.GL_LINE_LOOP);
GL11.glVertex2f(x, y);
GL11.glVertex2f(x + w, y);
GL11.glVertex2f(x + w, y + h);
GL11.glVertex2f(x, y + h);
GL11.glEnd();
}
}