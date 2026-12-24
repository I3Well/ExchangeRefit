package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.CutStyle;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

public class X1RefitShipInspectView {

    public static void construireVueInspection(CustomPanelAPI mainPanel, X1RefitState state, float w, float h) {
        if (mainPanel == null || state == null) return;
        state.inspectSlotButtons.clear();
        state.inspectSlotIds.clear();

        X1RefitTacticalPanel.ajouterBoutonRetourPagePrecedente(mainPanel, state);

        boolean aUneCible = ("FLEET".equals(state.rightTargetMode) && state.targetShip != null)
                || ("ARCHIVE".equals(state.rightTargetMode) && !state.getRightArchiveFile().isEmpty());
        if (!aUneCible) state.inspectSide = "LEFT";

        float titleX = aUneCible ? 560f : 250f;
        float titleW = aUneCible ? (w - 580f) : (w - 500f);
        TooltipMakerAPI topTitle = mainPanel.createUIElement(titleW, 48f, false);
        String pageTitle = "ANALYSIS".equals(state.inspectTab)
                ? X1Localisation.tr("TACTICAL  &  LOGISTICS  ANALYSIS", "ANALYSE  TACTIQUE  &  LOGISTIQUE")
                : ("ADVISOR".equals(state.inspectTab)
                ? X1Localisation.tr("OPTIMIZATION  ADVISOR", "CONSEILLER  D'OPTIMISATION")
                : ("COMMANDER".equals(state.inspectTab)
                ? X1Localisation.tr("COMMANDER  SKILL  TREE  &  STATS", "ARBRE  COMMANDANT  &  STATS")
                : X1Localisation.tr("DETAILED  SHIP  INSPECTION", "INSPECTION  DETAILLEE  DU  VAISSEAU")));
        String pageSub = "ANALYSIS".equals(state.inspectTab)
                ? X1Localisation.tr("Ballistics, thermal endurance, logistics (supplies, crew, sensors, burn) and officer synergy.", "Balistique, endurance thermique, logistique (supplies, crew, senseurs, burn) et synergie officier.")
                : X1Localisation.tr("Full layout of weapon slots, ordnance, fighter wings, hullmods, crew and commander profile.", "Architecture complete des emplacements, armements, escadrilles, hullmods, equipage et profil commandant.");
        X1RefitWorkshopBuilder.ajouterTitreTransparent(topTitle, pageTitle, Color.CYAN, 0f);
        topTitle.setParaFont(Fonts.DEFAULT_SMALL);
        topTitle.addPara(pageSub, Color.LIGHT_GRAY, 2f).setAlignment(Alignment.MID);
        topTitle.setParaFontDefault();
        mainPanel.addUIElement(topTitle).inTL(titleX, 8f);

        if (aUneCible) {
            TooltipMakerAPI sideSwitch = mainPanel.createUIElement(304f, 32f, false);
            String sideLbl = "LEFT".equals(state.inspectSide)
                    ? X1Localisation.tr("Source  ->  View  Target", "Source  ->  Voir  Cible")
                    : X1Localisation.tr("Target  ->  View  Source", "Cible  ->  Voir  Source");
            sideSwitch.addButton(sideLbl, "INSPECT_TOGGLE_SIDE", new Color(255, 220, 120), new Color(26, 40, 56), Alignment.MID, CutStyle.C2_MENU, 296f, 26f, 0f);
            mainPanel.addUIElement(sideSwitch).inTL(248f, 14f);
        }

        FleetMemberAPI member = getVaisseauInspecte(state);
        X1StructureArchive arc = getArchiveInspectee(state);
        float leftW = (w - 56f) * 0.42f;
        float rightW = (w - 56f) * 0.58f;
        float startY = 60f;
        float bodyH = h - startY - 14f;

        construirePanneauVisuelSlots(mainPanel, state, member, arc, 20f, startY, leftW, bodyH);
        construirePanneauOngletsStats(mainPanel, state, member, arc, 36f + leftW, startY, rightW, bodyH);
    }

    private static FleetMemberAPI getVaisseauInspecte(X1RefitState state) {
        if ("RIGHT".equals(state.inspectSide) && "FLEET".equals(state.rightTargetMode) && state.targetShip != null) return state.targetShip;
        if ("LEFT".equals(state.inspectSide) && "FLEET".equals(state.leftSourceMode) && state.leftShip != null) return state.leftShip;
        return null;
    }

    private static X1StructureArchive getArchiveInspectee(X1RefitState state) {
        if ("LEFT".equals(state.inspectSide) && "ARCHIVE".equals(state.leftSourceMode)) {
            String fName = state.getSelectedArchiveFile();
            if (!fName.isEmpty()) return X1ArchiveDecoder.chargerDonnéesDepuisArchive(fName);
        }
        if ("RIGHT".equals(state.inspectSide) && "ARCHIVE".equals(state.rightTargetMode)) {
            String fName = state.getRightArchiveFile();
            if (!fName.isEmpty()) return X1ArchiveDecoder.chargerDonnéesDepuisArchive(fName);
        }
        return null;
    }

    private static boolean aDesArmes(FleetMemberAPI member, X1StructureArchive arc) {
        if (member != null && member.getVariant() != null) {
            for (String sId : member.getVariant().getFittedWeaponSlots()) {
                String wId = member.getVariant().getWeaponId(sId);
                if (wId != null && !wId.isEmpty()) return true;
            }
            return false;
        }
        return arc != null && arc.armes != null && !arc.armes.isEmpty();
    }

    private static boolean aDesWingsOuBaies(FleetMemberAPI member, X1StructureArchive arc) {
        if (member != null && member.getVariant() != null) {
            int bays = member.getHullSpec() != null ? member.getHullSpec().getFighterBays() : 0;
            if (bays > 0) return true;
            return member.getVariant().getFittedWings() != null && !member.getVariant().getFittedWings().isEmpty();
        }
        if (arc != null) {
            if (!arc.hullId.isEmpty() && X1ModChecker.existeDansJeu(arc.hullId, X1ModChecker.TYPE_HULL)) {
                if (Global.getSettings().getHullSpec(arc.hullId).getFighterBays() > 0) return true;
            }
            return arc.wings != null && !arc.wings.isEmpty();
        }
        return false;
    }

    private static boolean aDesHullmodsStandardOuSMods(FleetMemberAPI member, X1StructureArchive arc) {
        if (member != null && member.getVariant() != null) {
            ShipVariantAPI v = member.getVariant();
            if (v.getSMods() != null && !v.getSMods().isEmpty()) return true;
            if (v.getHullMods() != null) {
                for (String mId : v.getHullMods()) {
                    if (mId != null && !X1RefitModDetector.estHullmodAlteration(mId)) return true;
                }
            }
            return false;
        }
        if (arc != null) {
            if (arc.smods != null && !arc.smods.isEmpty()) return true;
            if (arc.hullmods != null) {
                for (int i = 0; i < arc.hullmods.size(); i++) {
                    String mId = String.valueOf(arc.hullmods.get(i));
                    if (!X1RefitModDetector.estHullmodAlteration(mId)) return true;
                }
            }
        }
        return false;
    }

    private static boolean aDesAlterationsOuImplants(FleetMemberAPI member, X1StructureArchive arc) {
        if (member != null) {
            if (X1RefitModDetector.aAlterations(member)) return true;
            if (X1RefitModDetector.aImplantsCyber(member)) return true;
            return false;
        }
        if (arc != null) {
            if (X1RefitModDetector.aArchiveAlterations(arc)) return true;
            if (X1RefitModDetector.aArchiveImplantsCyber(arc)) return true;
        }
        return false;
    }

    private static boolean aUnOfficierOuIA(FleetMemberAPI member, X1StructureArchive arc) {
        if (member != null) {
            PersonAPI cap = member.getCaptain();
            if (cap != null && !cap.isDefault()) return true;
            return member.getVariant() != null && !X1RefitDetailHelper.detecterModulesIAIntegres(member.getVariant()).isEmpty();
        }
        if (arc != null && arc.officier != null && !arc.officier.isEmpty()) {
            return !"Aucun".equalsIgnoreCase(arc.officier)
                    && !"None".equalsIgnoreCase(arc.officier)
                    && !"No Officer Assigned".equalsIgnoreCase(arc.officier);
        }
        return false;
    }

    private static boolean estDansArborescenceComplet(String tab) {
        return "FULL".equals(tab)
                || "WEAPONS".equals(tab)
                || "WINGS".equals(tab)
                || "MODS".equals(tab)
                || "ALTS_IMPLANTS".equals(tab)
                || "OFFICER".equals(tab)
                || "COMMANDER".equals(tab)
                || "MODLIST".equals(tab);
    }

    private static void construirePanneauVisuelSlots(CustomPanelAPI mainPanel, X1RefitState state, FleetMemberAPI member, X1StructureArchive arc, float x, float y, float w, float h) {
        boolean showFleetStrip = "FLEET".equals(state.workshopEntityMode)
                && Global.getSector() != null
                && Global.getSector().getPlayerFleet() != null;
        float stripH = showFleetStrip ? 148f : 0f;
        float canvasH = showFleetStrip ? (h - stripH - 6f) : h;

        String hullId = (member != null) ? member.getHullSpec().getHullId() : (arc != null ? arc.hullId : "");
        CustomPanelAPI shipPanel = mainPanel.createCustomPanel(w, canvasH, new X1RefitShipCanvasPlugin(hullId));
        mainPanel.addComponent(shipPanel).inTL(x, y);

        TooltipMakerAPI titleTp = shipPanel.createUIElement(w - 16f, 64f, false);
        String baseTitle = (member != null)
                ? (member.getShipName() + " (" + member.getHullSpec().getHullName() + ")")
                : (arc != null && !arc.hullName.isEmpty() ? arc.hullName : hullId);
        String title = showFleetStrip
? (X1Localisation.tr("FLEET  TARGET  :  ", "CIBLE  FLOTTE  :  ") + baseTitle)
: X1RefitWorkshopBuilder.espacerMotsTitre(baseTitle);
X1RefitWorkshopBuilder.ajouterSousTitreTransparent(titleTp, title, Color.CYAN, 0f);
titleTp.addSpacer(14f);
boolean coqueExiste = (member != null) || (hullId != null && !hullId.isEmpty() && X1ModChecker.existeDansJeu(hullId, X1ModChecker.TYPE_HULL));
if (coqueExiste) {
titleTp.addPara(X1Localisation.tr("Wheel: Zoom In/Out  |  Right-Click: Reset (100%)", "Molette : Zoomer / Dezoomer  |  Clic droit : Reinitialiser (100%)"), Color.LIGHT_GRAY, 2f).setAlignment(Alignment.MID);
}
shipPanel.addUIElement(titleTp).inTL(8f, 4f);
X1RefitShipCanvasPlugin.ajouterMessageCoqueAbsente(shipPanel, hullId, w, canvasH);
if (showFleetStrip) {
construireBandeVignettesFlotte(mainPanel, state, member, x, y + canvasH + 6f, w, stripH);
}
}
private static void construireBandeVignettesFlotte(CustomPanelAPI mainPanel, X1RefitState state, FleetMemberAPI activeMember, float x, float y, float w, float h) {
List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
if (members == null || members.isEmpty()) return;
int includedCount = 0;
for (int i = 0; i < members.size(); i++) {
FleetMemberAPI fm = (FleetMemberAPI) members.get(i);
if (fm != null && X1RefitState.SHIP_POLICY_INCLUDE.equals(state.getDoctrinePourVaisseau(fm.getId()).policy)) {
includedCount++;
}
}
TooltipMakerAPI headerTp = mainPanel.createUIElement(w, 20f, false);
headerTp.setParaFont(Fonts.DEFAULT_SMALL);
headerTp.addPara(X1Localisation.trf(
"ACTIVE FLEET ROSTER (%d/%d INCLUDED) - Scroll & click a ship to target:",
"EFFECTIF DE FLOTTE (%d/%d INCLUS) - Defilez et cliquez sur un vaisseau :",
Integer.valueOf(includedCount), Integer.valueOf(members.size())
), Color.CYAN, 0f).setAlignment(Alignment.MID);
headerTp.setParaFontDefault();
mainPanel.addUIElement(headerTp).inTL(x, y);
float scrollH = Math.max(60f, h - 22f);
TooltipMakerAPI gridTp = mainPanel.createUIElement(w, scrollH, true);
int cols = 4;
float gap = 5f;
float usableW = w - 18f;
float cardW = (usableW - (gap * (cols - 1))) / cols;
float cardH = 38f;
ButtonAPI rowFirstBtn = null;
ButtonAPI prevBtn = null;
for (int i = 0; i < members.size(); i++) {
FleetMemberAPI fm = (FleetMemberAPI) members.get(i);
if (fm == null) continue;
int col = i % cols;
boolean isSelected = (activeMember != null && activeMember.getId().equals(fm.getId()));
X1RefitState.ShipDoctrineConfig cfg = state.getDoctrinePourVaisseau(fm.getId());
boolean isLocked = X1RefitState.SHIP_POLICY_LOCKED.equals(cfg.policy);
boolean isDonor = X1RefitState.SHIP_POLICY_DONOR_ONLY.equals(cfg.policy);
Color borderCol = isSelected ? new Color(110, 235, 255)
: (isLocked ? new Color(180, 65, 65) : (isDonor ? new Color(220, 195, 75) : new Color(65, 195, 125)));
Color bgCol = isSelected ? new Color(24, 82, 118)
: (isLocked ? new Color(36, 18, 22) : new Color(16, 30, 42));
String shortName = fm.getHullSpec().getHullName();
if (shortName.length() > 11) shortName = shortName.substring(0, 11);
String tag = isSelected ? ("[" + shortName + "]") : shortName;
ButtonAPI btn = gridTp.addButton(tag, "FLEET_SELECT_SHIP_" + i, isSelected ? Color.WHITE : borderCol, bgCol, Alignment.MID, CutStyle.C2_MENU, cardW, cardH - 2f, col == 0 ? (i == 0 ? 2f : 4f) : 0f);
if (col == 0) {
rowFirstBtn = btn;
} else if (prevBtn != null) {
btn.getPosition().rightOfMid(prevBtn, gap);
}
prevBtn = btn;
ShipHullSpecAPI spec = fm.getHullSpec();
if (spec != null && spec.getSpriteName() != null && !spec.getSpriteName().isEmpty()) {
gridTp.addImage(spec.getSpriteName(), 20f, 20f, 0f);
gridTp.getPrev().getPosition().inTL(btn.getPosition().getX() + 3f, btn.getPosition().getY() + 8f);
}
}
mainPanel.addUIElement(gridTp).inTL(x, y + 22f);
}
private static void construirePanneauOngletsStats(CustomPanelAPI mainPanel, X1RefitState state, FleetMemberAPI member, X1StructureArchive arc, float x, float y, float w, float h) {
String activeTab = (state.inspectTab != null && !state.inspectTab.isEmpty()) ? state.inspectTab : "FULL";
if ("SETTINGS".equals(activeTab)) {
activeTab = "FULL";
state.inspectTab = "FULL";
}
boolean showWeapons = aDesArmes(member, arc);
boolean showWings = aDesWingsOuBaies(member, arc);
boolean showMods = aDesHullmodsStandardOuSMods(member, arc);
boolean showAltsImplants = aDesAlterationsOuImplants(member, arc);
boolean showOfficer = aUnOfficierOuIA(member, arc);
if (("WEAPONS".equals(activeTab) && !showWeapons)
|| ("WINGS".equals(activeTab) && !showWings)
|| ("MODS".equals(activeTab) && !showMods)
|| ("ALTS_IMPLANTS".equals(activeTab) && !showAltsImplants)
|| ("OFFICER".equals(activeTab) && !showOfficer)) {
activeTab = "FULL";
state.inspectTab = "FULL";
}
boolean inCompletTree = estDansArborescenceComplet(activeTab);
String[] lvl1Labels = new String[]{
X1Localisation.tr("COMPLETE", "COMPLET"),
X1Localisation.tr("ANALYSIS", "ANALYSE"),
X1Localisation.tr("ADVISOR", "CONSEILLER")
};
String[] lvl1Ids = new String[]{
"INSPECT_TAB_FULL", "INSPECT_TAB_ANALYSIS", "INSPECT_TAB_ADVISOR"
};
boolean[] lvl1Active = new boolean[]{
inCompletTree, "ANALYSIS".equals(activeTab), "ADVISOR".equals(activeTab)
};
float gap = 5f;
float lvl1W = (w - (gap * 2f)) / 3f;
for (int i = 0; i != 3; i++) {
ajouterOngletNiveau1(mainPanel, x + (lvl1W + gap) * i, y, lvl1W, lvl1Labels[i], lvl1Ids[i], lvl1Active[i]);
}
float topOffset = 32f;
if (inCompletTree) {
List subLabels = new ArrayList();
List subIds = new ArrayList();
List subKeys = new ArrayList();
if (showWeapons) {
subLabels.add(X1Localisation.tr("WEAPONS", "ARMES"));
subIds.add("INSPECT_TAB_WEAPONS");
subKeys.add("WEAPONS");
}
if (showWings) {
subLabels.add(X1Localisation.tr("WINGS", "WINGS"));
subIds.add("INSPECT_TAB_WINGS");
subKeys.add("WINGS");
}
if (showMods) {
subLabels.add("Hull.S-Mods");
subIds.add("INSPECT_TAB_MODS");
subKeys.add("MODS");
}
if (showAltsImplants) {
subLabels.add(X1Localisation.tr("ALT.  &  IMPLANTS", "ALT.  &  IMPLANTS"));
subIds.add("INSPECT_TAB_ALTS_IMPLANTS");
subKeys.add("ALTS_IMPLANTS");
}
if (showOfficer) {
subLabels.add(X1Localisation.tr("OFFICER", "OFFICIER"));
subIds.add("INSPECT_TAB_OFFICER");
subKeys.add("OFFICER");
}
subLabels.add(X1Localisation.tr("COMMANDER", "COMMANDANT"));
subIds.add("INSPECT_TAB_COMMANDER");
subKeys.add("COMMANDER");
subLabels.add(X1Localisation.tr("MODLIST", "MODLIST"));
subIds.add("INSPECT_TAB_MODLIST");
subKeys.add("MODLIST");
int nSub = subLabels.size();
float subW = (w - (gap * (nSub - 1))) / nSub;
for (int i = 0; i != nSub; i++) {
String k = (String) subKeys.get(i);
ajouterSousOngletComplet(mainPanel, x + (subW + gap) * i, y + 30f, subW, (String) subLabels.get(i), (String) subIds.get(i), k.equals(activeTab));
}
topOffset = 58f;
}
if ("WEAPONS".equals(activeTab) && (member != null || arc != null)) {
float sortGap = 4f;
float sortW = (w - (sortGap * 7f)) / 8f;
String[] sortLabels = new String[]{
X1Localisation.tr("Groups", "Groupes"),
X1Localisation.tr("Size", "Taille"),
X1Localisation.tr("Type", "Type"),
X1Localisation.tr("Range", "Portee"),
X1Localisation.tr("DPS", "DPS"),
X1Localisation.tr("Flux/s", "Flux/s"),
X1Localisation.tr("OP Cost", "Cout OP"),
X1Localisation.tr("Mod", "Mod")
};
String[] sortKeys = new String[]{"GROUPS", "SIZE", "TYPE", "RANGE", "DPS", "FLUX", "COST", "MOD"};
String activeMode = (state.weaponSortMode != null && !state.weaponSortMode.isEmpty()) ? state.weaponSortMode : "GROUPS";
for (int i = 0; i != sortLabels.length; i++) {
boolean act = sortKeys[i].equals(activeMode);
ajouterBoutonTri(mainPanel, x + (sortW + sortGap) * i, y + topOffset, sortW, sortLabels[i], "WSORT_" + sortKeys[i], act);
}
topOffset += 28f;
} else if ("ANALYSIS".equals(activeTab) && (member != null || arc != null)) {
float halfW = (w - 6f) * 0.5f;
ajouterBoutonActionAnalyse(mainPanel, x, y + topOffset, halfW,
X1Localisation.tr("OPEN  TESTBENCH  &  ADVISOR  ->", "OUVRIR  BANC  D'ESSAI  &  CONSEILLER  ->"),
"INSPECT_TAB_ADVISOR", new Color(130, 245, 185), new Color(18, 52, 42));
ajouterBoutonActionAnalyse(mainPanel, x + halfW + 6f, y + topOffset, halfW,
X1Localisation.tr("COMPARE  IN  COMPARATOR  ->", "CONFRONTER  DANS  COMPARATEUR  ->"),
"BTN_COMPARE", new Color(120, 225, 255), new Color(18, 48, 72));
topOffset += 28f;
float stateW = (w - 12f) / 3f;
String[] stKeys = new String[]{"BARE", "EQUIPPED", "PREFERRED"};
String[] stLabels = new String[]{
X1Localisation.tr("Bare  Hull", "Chassis  Nu"),
X1Localisation.tr("Equipped", "Equipe  Actuel"),
X1Localisation.tr("Preferred  Sim", "Preferentiel")
};
for (int i = 0; i != 3; i++) {
boolean act = stKeys[i].equals(state.auditStateMode);
ajouterBoutonTri(mainPanel, x + (stateW + 6f) * i, y + topOffset, stateW, (act ? "[X]  " : "") + stLabels[i], "AUDIT_STATE_" + stKeys[i], act);
}
topOffset += 28f;
}
TooltipMakerAPI tp = mainPanel.createUIElement(w, h - topOffset - 4f, true);
if (member == null && arc == null) {
tp.addPara(X1Localisation.tr("Select a ship or archive in the workshop.", "Selectionnez un vaisseau ou une archive dans l'atelier."), Color.YELLOW, 10f);
mainPanel.addUIElement(tp).inTL(x, y + topOffset);
return;
}
X1RefitInspectTabsHelper.remplirContenuOnglet(tp, state, member, arc, w);
mainPanel.addUIElement(tp).inTL(x, y + topOffset);
}
private static void ajouterBoutonActionAnalyse(CustomPanelAPI parent, float x, float y, float w, String label, String btnId, Color txt, Color bg) {
TooltipMakerAPI tp = parent.createUIElement(w, 26f, false);
tp.addButton(label, btnId, txt, bg, Alignment.MID, CutStyle.C2_MENU, w, 23f, 0f);
parent.addUIElement(tp).inTL(x, y);
}
private static void ajouterOngletNiveau1(CustomPanelAPI parent, float x, float y, float w, String label, final String btnId, boolean active) {
TooltipMakerAPI tp = parent.createUIElement(w, 28f, false);
Color txt = active ? Color.WHITE
: ("INSPECT_TAB_ADVISOR".equals(btnId) ? new Color(130, 245, 185)
: ("INSPECT_TAB_ANALYSIS".equals(btnId) ? new Color(120, 225, 255) : Color.CYAN));
Color bg = active ? new Color(25, 95, 140) : new Color(16, 26, 40);
tp.addButton(label, btnId, txt, bg, Alignment.MID, CutStyle.C2_MENU, w, 24f, 0f);
tp.addTooltipToPrevious(new TooltipMakerAPI.TooltipCreator() {
public boolean isTooltipExpandable(Object param) { return false; }
public float getTooltipWidth(Object param) { return 360f; }
public void createTooltip(TooltipMakerAPI tip, boolean expanded, Object param) {
if ("INSPECT_TAB_FULL".equals(btnId)) {
tip.addPara(X1Localisation.tr("Complete Build Summary", "Resume Complet du Build"), Color.CYAN, 2f);
tip.addPara(X1Localisation.tr(
"Displays the full build summary and unlocks sub-tabs for Weapons, Wings, Hull.S-Mods, Alt. & Implants, Officer, Commander and Modlist.",
"Affiche le resume complet du build et deploie les sous-onglets Armes, Wings, Hull.S-Mods, Alt. & Implants, Officier, Commandant et Modlist."
), Color.LIGHT_GRAY, 4f);
} else if ("INSPECT_TAB_ANALYSIS".equals(btnId)) {
tip.addPara(X1Localisation.tr("Tactical & Logistics Audit", "Audit Tactique & Logistique"), new Color(120, 225, 255), 2f);
tip.addPara(X1Localisation.tr(
"Evaluates bare hull vs actual stats, real DPS, thermal endurance, campaign logistics and delta vs reference.",
"Evalue la coque nue vs l'etat reel, le DPS effectif, l'endurance thermique, la logistique et le comparatif."
), Color.LIGHT_GRAY, 4f);
} else if ("INSPECT_TAB_ADVISOR".equals(btnId)) {
tip.addPara(X1Localisation.tr("Tactical & Logistics Advisor", "Conseiller Tactique & Logistique"), new Color(130, 245, 185), 2f);
tip.addPara(X1Localisation.tr(
"Decision-support tool: never replaces your own choices and simulation tests. At best, it provides a solid starting baseline before tuning your ship.",
"Outil d'aide a la decision : ne remplace jamais tes propres choix et tests en simulation. Au mieux, ca peut faire une bonne base avant d'obtenir ce que tu veux vraiment."
), Color.LIGHT_GRAY, 4f);
}
}
}, TooltipMakerAPI.TooltipLocation.BELOW);
parent.addUIElement(tp).inTL(x, y);
}
private static void ajouterSousOngletComplet(CustomPanelAPI parent, float x, float y, float w, String label, String btnId, boolean active) {
TooltipMakerAPI tp = parent.createUIElement(w, 25f, false);
Color txt = active ? Color.WHITE
: ("INSPECT_TAB_COMMANDER".equals(btnId) ? new Color(235, 185, 255)
: ("INSPECT_TAB_ALTS_IMPLANTS".equals(btnId) ? new Color(255, 210, 120) : new Color(180, 210, 230)));
Color bg = active ? new Color(28, 82, 118) : new Color(13, 22, 34);
tp.addButton(label, btnId, txt, bg, Alignment.MID, CutStyle.C2_MENU, w, 21f, 0f);
parent.addUIElement(tp).inTL(x, y);
}
private static void ajouterBoutonTri(CustomPanelAPI parent, float x, float y, float w, String label, String btnId, boolean active) {
TooltipMakerAPI tp = parent.createUIElement(w, 26f, false);
Color txt = active ? Color.WHITE : Color.CYAN;
Color bg = active ? new Color(25, 95, 140) : new Color(18, 32, 48);
tp.addButton(label, btnId, txt, bg, Alignment.MID, CutStyle.C2_MENU, w, 22f, 0f);
parent.addUIElement(tp).inTL(x, y);
}
}