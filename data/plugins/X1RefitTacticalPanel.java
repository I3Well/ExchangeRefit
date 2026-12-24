package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI.SkillLevelAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.CutStyle;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class X1RefitTacticalPanel {

    public static void construireInterfaceComplete(CustomPanelAPI mainPanel, X1RefitState state, float w, float h) {
        if (mainPanel == null || state == null) return;

        String view = (state.activeView != null) ? state.activeView : "WORKSHOP";
        if ("FLEET".equals(view)) {
            X1FleetManagerView.construireVueFlotte(mainPanel, state, w, h);
        } else if ("INSPECT".equals(view) || "DETAILS".equals(view)) {
            X1RefitShipInspectView.construireVueInspection(mainPanel, state, w, h);
        } else if ("COMPARE".equals(view)) {
            X1RefitCompareBuilder.afficherComparaisonComplete(mainPanel, state, w, h);
        } else if ("FLEET_ANALYSIS".equals(view)) {
            X1RefitCompareBuilder.afficherAnalyseGlobaleFlotteComplete(mainPanel, state, w, h);
        } else {
            construireBarreSuperieureAtelier(mainPanel, state, w, h);
            X1RefitWorkshopBuilder.construireAtelierPrincipal(mainPanel, state, w, h);
        }
    }

    private static boolean estContexteFlotte(X1RefitState state) {
        if (state == null) return false;
        return "FLEET".equals(state.workshopEntityMode)
                || "FLEET_ARCHIVE".equals(state.leftSourceMode)
                || "ACTIVE_FLEET".equals(state.leftSourceMode);
    }

    private static void construireBarreSuperieureAtelier(CustomPanelAPI mainPanel, X1RefitState state, float w, float h) {
        TooltipMakerAPI langTp = mainPanel.createUIElement(116f, 34f, false);
        langTp.addButton(
                X1Localisation.isFrench() ? "Mod : Fr" : "Mod : Eng",
                "TOGGLE_LANGUAGE",
                Color.LIGHT_GRAY, new Color(20, 30, 44),
                Alignment.MID, CutStyle.C2_MENU, 108f, 24f, 0f
        );
        mainPanel.addUIElement(langTp).inTL((w * 0.5f) - 54f, 8f);

        TooltipMakerAPI exitTp = mainPanel.createUIElement(244f, 36f, false);
        exitTp.addButton(
                X1Localisation.tr("CLOSE  TERMINAL  -  ESC", "FERMER  TERMINAL  -  ESC"),
                "BTN_EXIT",
                new Color(255, 135, 135), new Color(58, 22, 26),
                Alignment.MID, CutStyle.C2_MENU, 236f, 28f, 0f
        );
        mainPanel.addUIElement(exitTp).inTL(w - 252f, h - 36f);
    }

    public static void ajouterBoutonRetourPagePrecedente(CustomPanelAPI mainPanel, X1RefitState state) {
        if (mainPanel == null || state == null) return;
        TooltipMakerAPI navTp = mainPanel.createUIElement(230f, 34f, false);
        navTp.addButton(
                X1Localisation.tr("<- BACK - ESC", "<- RETOUR - ESC"),
                "NAV_BACK",
                Color.CYAN, new Color(18, 44, 66),
                Alignment.MID, CutStyle.C2_MENU, 216f, 26f, 0f
        );
        mainPanel.addUIElement(navTp).inTL(20f, 14f);
    }

    public static String getSmartActionType(X1RefitState state) {
        if (state == null) return "";
        if ("FLEET".equals(state.workshopEntityMode)) {
            if ("FLEET_ARCHIVE".equals(state.leftSourceMode) && "ACTIVE_FLEET".equals(state.rightTargetMode)) {
                return "FLEET_RESTORE";
            }
            if ("FLEET_ARCHIVE".equals(state.leftSourceMode) && ("FLEET_SLOT".equals(state.rightTargetMode) || "FLEET_FREE_SLOT".equals(state.rightTargetMode))) {
                return "FLEET_DUPLICATE";
            }
            return "FLEET_SAVE";
        }
        if ("FLEET".equals(state.rightTargetMode) && state.targetShip != null) {
            return "PASTE";
        }
        if (("SLOT".equals(state.rightTargetMode) || "ARCHIVE".equals(state.rightTargetMode))
                && (("FLEET".equals(state.leftSourceMode) && state.leftShip != null)
                || ("ARCHIVE".equals(state.leftSourceMode) && !state.getSelectedArchiveFile().isEmpty()))) {
            return "COPY";
        }
        return "";
    }

    private static void syncTagField(X1RefitState state) {
        if (state != null && state.tagInputFieldRef != null) {
            try {
                String txt = state.tagInputFieldRef.getText();
                if (txt != null) state.customArchiveTag = txt;
            } catch (Throwable ignored) {}
        }
    }

    private static void changerVue(X1RefitState state, String nextView) {
        if (state == null || nextView == null) return;
        if (!nextView.equals(state.activeView)) {
            state.previousView = state.activeView;
            state.activeView = nextView;
        }
        state.hoveredAction = "";
    }

    private static void basculerVersModeVaisseau(X1RefitState state) {
        state.workshopEntityMode = "SHIP";
        if (!"FLEET".equals(state.leftSourceMode) && !"ARCHIVE".equals(state.leftSourceMode)) {
            state.leftSourceMode = "FLEET";
        }
        if (!"FLEET".equals(state.rightTargetMode) && !"ARCHIVE".equals(state.rightTargetMode) && !"SLOT".equals(state.rightTargetMode)) {
            state.rightTargetMode = "SLOT";
        }
        state.pendingAction = "";
    }

    private static void basculerVersModeFlotte(X1RefitState state) {
        state.workshopEntityMode = "FLEET";
        if (!"ACTIVE_FLEET".equals(state.leftSourceMode) && !"FLEET_ARCHIVE".equals(state.leftSourceMode)) {
            state.leftSourceMode = "ACTIVE_FLEET";
        }
        state.rightTargetMode = "FLEET_FREE_SLOT";
        state.selectedFleetSlot = X1FleetArchiveIO.trouverPremierSlotFlotteLibre();
        state.pendingAction = "";
    }

    public static void traiterClicBouton(String id, X1RefitState state) {
        if (id == null || state == null) return;

        if ("NAV_BACK".equals(id) || "NAV_WORKSHOP".equals(id)) {
            if ("INSPECT".equals(state.activeView) && "ADVISOR".equals(state.inspectTab)
                    && state.previousInspectTab != null && !"ADVISOR".equals(state.previousInspectTab)) {
                state.inspectTab = state.previousInspectTab;
                state.previousInspectTab = "FULL";
                return;
            }
            String target = (state.previousView != null && !state.previousView.equals(state.activeView))
                    ? state.previousView : "WORKSHOP";
            state.activeView = target;
            state.previousView = "WORKSHOP";
            state.pendingAction = "";
            state.hoveredAction = "";
            return;
        }

        if ("TOGGLE_LANGUAGE".equals(id)) {
            X1Localisation.setFrenchOverride(Boolean.valueOf(!X1Localisation.isFrench()));
            return;
        }

        if ("SET_MODE_SHIP".equals(id)) {
            basculerVersModeVaisseau(state);
            return;
        }

        if ("SET_MODE_FLEET".equals(id)) {
            basculerVersModeFlotte(state);
            return;
        }

        if ("TOGGLE_WORKSHOP_ENTITY_MODE".equals(id)) {
            if ("FLEET".equals(state.workshopEntityMode)) {
                basculerVersModeVaisseau(state);
            } else {
                basculerVersModeFlotte(state);
            }
            return;
        }

        if ("NAV_DETAILS".equals(id)) {
            if (estContexteFlotte(state)) {
                state.workshopEntityMode = "FLEET";
                changerVue(state, "FLEET");
            } else {
                state.inspectSide = ("ARCHIVE".equals(state.rightTargetMode) || "FLEET".equals(state.rightTargetMode))
                        && "NONE".equals(state.leftSourceMode) ? "RIGHT" : "LEFT";
                state.inspectTab = "FULL";
                changerVue(state, "INSPECT");
            }
            return;
        }

        if ("NAV_ANALYSIS".equals(id)) {
            if (estContexteFlotte(state)) {
                state.workshopEntityMode = "FLEET";
                changerVue(state, "FLEET_ANALYSIS");
            } else {
                state.inspectSide = "LEFT";
                state.inspectTab = "ANALYSIS";
                changerVue(state, "INSPECT");
            }
            return;
        }

        if ("NAV_FLEET_MANAGER".equals(id)) {
            changerVue(state, "FLEET");
            return;
        }

        if ("NAV_FLEET_ANALYSIS".equals(id)) {
            changerVue(state, "FLEET_ANALYSIS");
            return;
        }

        if ("NAV_ADVISOR_FLEET".equals(id)) {
            state.workshopEntityMode = "FLEET";
            state.inspectTab = "ADVISOR";
            changerVue(state, "INSPECT");
            return;
        }

        if ("BTN_COMPARE".equals(id)) {
            changerVue(state, "COMPARE");
            return;
        }

        if ("CMP_GOTO_AUDIT_LEFT".equals(id)) {
            state.inspectSide = "LEFT";
            state.inspectTab = "ANALYSIS";
            changerVue(state, "INSPECT");
            return;
        }
        if ("CMP_GOTO_AUDIT_RIGHT".equals(id)) {
            state.inspectSide = "RIGHT";
            state.inspectTab = "ANALYSIS";
            changerVue(state, "INSPECT");
            return;
        }
        if ("CMP_GOTO_ADVISOR_LEFT".equals(id)) {
            state.inspectSide = "LEFT";
            state.previousInspectTab = "FULL";
            state.inspectTab = "ADVISOR";
            changerVue(state, "INSPECT");
            return;
        }
        if (id.startsWith("CMP_STATE_")) {
            state.compareStateMode = id.substring("CMP_STATE_".length());
            return;
        }

        if ("INSPECT_TOGGLE_SIDE".equals(id)) {
state.inspectSide = "LEFT".equals(state.inspectSide) ? "RIGHT" : "LEFT";
return;
}
if (id.startsWith("INSPECT_TAB_")) {
String nextTab = id.substring("INSPECT_TAB_".length());
if ("ADVISOR".equals(nextTab) && !"ADVISOR".equals(state.inspectTab)) {
state.previousInspectTab = state.inspectTab;
}
state.inspectTab = nextTab;
return;
}
if (id.startsWith("WSORT_")) {
state.weaponSortMode = id.substring("WSORT_".length());
return;
}
if (id.startsWith("AUDIT_STATE_")) {
state.auditStateMode = id.substring("AUDIT_STATE_".length());
return;
}
if ("TOGGLE_AGC_ADVICE".equals(id)) {
state.showWeaponAgcAdvice = !state.showWeaponAgcAdvice;
return;
}
if ("BTN_SEND_OFFICER_MEMO".equals(id)) {
envoyerPenseBeteOfficierVersIntel(state);
return;
}
if ("ADV_TOGGLE_CHASSIS".equals(id)) { state.advisorShowChassis = !state.advisorShowChassis; return; }
if ("ADV_TOGGLE_FLEET".equals(id)) { state.advisorShowFleet = !state.advisorShowFleet; return; }
if ("ADV_TOGGLE_MANUAL".equals(id)) { state.advisorShowManual = !state.advisorShowManual; return; }
if ("ADV_TOGGLE_RESULTS".equals(id)) { state.advisorShowResults = !state.advisorShowResults; return; }
if ("ADV_TOGGLE_FLEET_CTX".equals(id)) { state.advisorUseFleetContext = !state.advisorUseFleetContext; return; }
if ("ADV_CLEAR_SHOPPING_LIST".equals(id)) {
X1ShoppingListIntel.effacerListeComplete();
state.advisorStatusMsg = X1Localisation.tr("Intel shopping list cleared.", "Liste de courses Intel effacee.");
return;
}
if (id.startsWith("ADV_SET_POS_")) {
state.advisorPosture = id.substring("ADV_SET_POS_".length());
state.advisorShowResults = true;
return;
}
if (id.startsWith("ADV_SET_ROLE_")) {
state.advisorRole = id.substring("ADV_SET_ROLE_".length());
state.advisorShowResults = true;
return;
}
if (id.startsWith("ADV_SET_LOGI_")) {
state.advisorLogiRole = id.substring("ADV_SET_LOGI_".length());
state.advisorShowResults = true;
return;
}
if (id.startsWith("ADV_PICK_DIR_")) {
String raw = id.substring("ADV_PICK_DIR_".length());
int sep = raw.indexOf("|");
if (sep > 0) {
state.advisorPosture = raw.substring(0, sep);
state.advisorRole = raw.substring(sep + 1);
state.advisorShowResults = true;
}
return;
}
if (id.startsWith("ADV_SWITCH_SHIP_")) {
try {
int idx = Integer.parseInt(id.substring("ADV_SWITCH_SHIP_".length()));
selectionnerVaisseauGaucheIndex(state, idx);
state.inspectSide = "LEFT";
} catch (Throwable ignored) {}
return;
}
if ("ADV_SAVE_FREE_SLOT".equals(id)) {
FleetMemberAPI m = ("RIGHT".equals(state.inspectSide) && state.targetShip != null) ? state.targetShip : state.leftShip;
if (m != null && m.getHullSpec() != null) {
int slot = X1FleetAdvisorHelper.trouverProchainSlotLibre(m.getHullSpec().getHullId());
X1MecaniqueExport.executerExportationBruteAvecTag(m, slot, state.customArchiveTag, null);
X1RefitExecutor.rafraichirListeArchives(state);
state.advisorStatusMsg = X1Localisation.trf("Saved into Slot #%d!", "Sauvegarde dans le Slot #%d !", Integer.valueOf(slot));
}
return;
}
if (id.startsWith("ADV_ADD_SHOP_")) {
String payload = id.substring("ADV_ADD_SHOP_".length());
String[] p = payload.split(Pattern.quote("|"), -1);
if (p.length >= 4) {
String wId = p[0];
String shipId = p[1];
String locName = p[2];
String entId = p[3];
String shipName = "";
if (Global.getSector() != null && Global.getSector().getPlayerFleet() != null) {
List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
for (int i = 0; i < members.size(); i++) {
FleetMemberAPI fm = (FleetMemberAPI) members.get(i);
if (fm != null && shipId.equals(fm.getId())) { shipName = fm.getShipName(); break; }
}
}
com.fs.starfarer.api.campaign.SectorEntityToken ent = (!entId.isEmpty() && Global.getSector() != null)
? Global.getSector().getEntityById(entId) : null;
X1ShoppingListIntel.ajouterArticle(wId, "", false, 1, shipId, shipName, locName, ent);
state.advisorStatusMsg = X1Localisation.tr("Added to Intel Shopping List (Press E -> Intel)!", "Ajoute a la Liste de Courses Intel (Touche E -> Intel) !");
}
return;
}
if (id.startsWith("FLEET_SELECT_SHIP_")) {
try {
int idx = Integer.parseInt(id.substring("FLEET_SELECT_SHIP_".length()));
selectionnerVaisseauGaucheIndex(state, idx);
state.inspectSide = "LEFT";
} catch (Throwable ignored) {}
return;
}
if (id.startsWith("FLEET_LOCK_SHIP_") || id.startsWith("FLEET_LOCK_TOGGLE_")) {
String shipId = id.startsWith("FLEET_LOCK_SHIP_")
? id.substring("FLEET_LOCK_SHIP_".length())
: id.substring("FLEET_LOCK_TOGGLE_".length());
state.basculerPolitiqueVaisseau(shipId);
return;
}
if (id.startsWith("FLEET_DOC_POS_")) {
String raw = id.substring("FLEET_DOC_POS_".length());
int sep = raw.indexOf("|");
if (sep > 0 && state.leftShip != null) {
X1RefitState.ShipDoctrineConfig cfg = state.getDoctrinePourVaisseau(state.leftShip.getId());
cfg.posture = raw.substring(0, sep);
cfg.role = raw.substring(sep + 1);
state.cachedHoverBoxes.clear();
}
return;
}
if ("FLEET_EXEC_AUTO_OPT".equals(id)) {
if (!state.fleetAutoConfirmPending) {
state.fleetAutoConfirmPending = true;
} else {
state.fleetAutoConfirmPending = false;
X1RefitUndoManager.enregistrerEtatAvantAction(state);
X1FleetAutoOptimizer.executerReamenagementGlobalFlotte(state);
state.invaliderCaches();
}
return;
}
if ("FLEET_CANCEL_AUTO_OPT".equals(id)) {
state.fleetAutoConfirmPending = false;
return;
}
if ("FLEET_PULL_DOCKED".equals(id)) {
X1FleetAutoOptimizer.preleverStocksAmarresPourFlotte(state);
state.invaliderCaches();
return;
}
if ("FLEET_SEND_SHOPPING_LIST".equals(id)) {
X1FleetAutoOptimizer.envoyerManquantsVersListeCourses(state);
return;
}
if ("FLEET_CLEAR_SHOPPING_LIST".equals(id)) {
X1ShoppingListIntel.effacerListeComplete();
state.fleetStatusMessage = X1Localisation.tr("Intel shopping list cleared.", "Liste de courses Intel effacee.");
return;
}
if ("FLEET_TOGGLE_STORAGES".equals(id)) {
state.includeRemoteStorages = !state.includeRemoteStorages;
state.invaliderCaches();
return;
}
if ("TOGGLE_ARCHIVE_HULL_FILTER".equals(id)) {
state.filterArchivesByTargetHull = !state.filterArchivesByTargetHull;
X1RefitExecutor.rafraichirListeArchives(state);
return;
}
if ("FLEET_UPDATE_ONE_IN_SLOT".equals(id)) {
if (state.leftShip != null) {
String fName = X1FleetArchiveIO.getNomFichierFlotte(state.selectedFleetSlot);
boolean ok = X1FleetArchiveIO.remplacerVaisseauDansArchiveFlotte(fName, state.leftShipIndex, state.leftShip);
state.lastStatusMessage = ok
? X1Localisation.trf("[OK] %s updated in Fleet Slot #%d.", "[OK] %s mis a jour dans le Slot Flotte #%d.", state.leftShip.getShipName(), Integer.valueOf(state.selectedFleetSlot))
: X1Localisation.tr("[ERROR] Entry not found in fleet archive.", "[ERREUR] Entree introuvable dans l'archive flotte.");
state.lastStatusIsError = !ok;
}
state.invaliderCaches();
return;
}
if ("TOGGLE_SHOW_APP_FILTERS".equals(id)) { state.showApplicationFilters = !state.showApplicationFilters; return; }
if ("TOGGLE_STRIP_MODE".equals(id)) { state.stripWipeTotal = !state.stripWipeTotal; return; }
if ("TOGGLE_F_WEAPONS".equals(id)) { state.filterWeapons = !state.filterWeapons; return; }
if ("TOGGLE_F_HULLMODS".equals(id)) { state.filterHullmods = !state.filterHullmods; return; }
if ("TOGGLE_F_SMODS".equals(id)) { state.filterSMods = !state.filterSMods; return; }
if ("TOGGLE_F_TAGS".equals(id)) { state.filterTags = !state.filterTags; return; }
if ("TOGGLE_F_FIGHTERS".equals(id)) { state.filterFighters = !state.filterFighters; return; }
if ("TOGGLE_F_GROUPS".equals(id)) { state.filterGroups = !state.filterGroups; return; }
if ("TOGGLE_F_OFFICER".equals(id)) { state.filterOfficer = !state.filterOfficer; return; }
if ("TOGGLE_F_IMPLANTS".equals(id)) { state.filterImplants = !state.filterImplants; return; }
if ("TOGGLE_F_ALTERATIONS".equals(id)) { state.filterAlterations = !state.filterAlterations; return; }
if ("BTN_IMPORT_CLIPBOARD".equals(id)) {
X1RefitExecutor.executerImportPressePapiers(state);
return;
}
if ("BTN_EXPORT_CLIPBOARD".equals(id)) {
X1RefitExecutor.executerExportPressePapiers(state);
return;
}
if ("LEFT_FLEET_PREV".equals(id)) {
state.leftSourceMode = "FLEET";
naviguerVaisseauGauche(state, -1);
return;
}
if ("LEFT_FLEET_NEXT".equals(id)) {
state.leftSourceMode = "FLEET";
naviguerVaisseauGauche(state, 1);
return;
}
if ("LEFT_FLEET_USE".equals(id)) {
state.leftSourceMode = "FLEET";
state.pendingAction = "";
return;
}
if ("LEFT_ARC_PREV".equals(id)) {
state.leftSourceMode = "ARCHIVE";
naviguerArchiveGauche(state, -1);
return;
}
if ("LEFT_ARC_NEXT".equals(id)) {
state.leftSourceMode = "ARCHIVE";
naviguerArchiveGauche(state, 1);
return;
}
if ("LEFT_ARC_USE".equals(id)) {
state.leftSourceMode = "ARCHIVE";
state.pendingAction = "";
return;
}
if ("LEFT_FLEET_ACTIVE_USE".equals(id)) {
state.leftSourceMode = "ACTIVE_FLEET";
state.pendingAction = "";
return;
}
if ("LEFT_FLEET_ARC_PREV".equals(id)) {
state.leftSourceMode = "FLEET_ARCHIVE";
state.leftFleetArchiveSlot = (state.leftFleetArchiveSlot <= 1) ? 10 : state.leftFleetArchiveSlot - 1;
state.pendingAction = "";
return;
}
if ("LEFT_FLEET_ARC_NEXT".equals(id)) {
state.leftSourceMode = "FLEET_ARCHIVE";
state.leftFleetArchiveSlot = (state.leftFleetArchiveSlot >= 10) ? 1 : state.leftFleetArchiveSlot + 1;
state.pendingAction = "";
return;
}
if ("LEFT_FLEET_ARC_USE".equals(id)) {
state.leftSourceMode = "FLEET_ARCHIVE";
state.pendingAction = "";
return;
}
if ("RIGHT_FLEET_PREV".equals(id)) {
state.rightTargetMode = "FLEET";
naviguerVaisseauCible(state, -1);
return;
}
if ("RIGHT_FLEET_NEXT".equals(id)) {
state.rightTargetMode = "FLEET";
naviguerVaisseauCible(state, 1);
return;
}
if ("RIGHT_FLEET_USE".equals(id)) {
state.rightTargetMode = "FLEET";
if (state.targetShip == null) naviguerVaisseauCible(state, 1);
state.pendingAction = "";
return;
}
if ("RIGHT_ARC_PREV".equals(id)) {
state.rightTargetMode = "ARCHIVE";
naviguerArchiveDroite(state, -1);
return;
}
if ("RIGHT_ARC_NEXT".equals(id)) {
state.rightTargetMode = "ARCHIVE";
naviguerArchiveDroite(state, 1);
return;
}
if ("RIGHT_ARC_USE".equals(id)) {
state.rightTargetMode = "ARCHIVE";
state.pendingAction = "";
return;
}
if ("SLOT_PREV".equals(id)) {
state.rightTargetMode = "SLOT";
state.selectedSlot = (state.selectedSlot <= 1) ? 10 : state.selectedSlot - 1;
state.pendingAction = "";
return;
}
if ("SLOT_NEXT".equals(id)) {
state.rightTargetMode = "SLOT";
state.selectedSlot = (state.selectedSlot >= 10) ? 1 : state.selectedSlot + 1;
state.pendingAction = "";
return;
}
if ("SLOT_USE".equals(id)) {
state.rightTargetMode = "SLOT";
state.pendingAction = "";
return;
}
if ("RIGHT_FLEET_ACTIVE_USE".equals(id)) {
state.rightTargetMode = "ACTIVE_FLEET";
state.pendingAction = "";
return;
}
if ("RIGHT_FLEET_SLOT_PREV".equals(id)) {
state.rightTargetMode = "FLEET_SLOT";
state.rightFleetArchiveSlot = (state.rightFleetArchiveSlot <= 1) ? 10 : state.rightFleetArchiveSlot - 1;
state.pendingAction = "";
return;
}
if ("RIGHT_FLEET_SLOT_NEXT".equals(id)) {
state.rightTargetMode = "FLEET_SLOT";
state.rightFleetArchiveSlot = (state.rightFleetArchiveSlot >= 10) ? 1 : state.rightFleetArchiveSlot + 1;
state.pendingAction = "";
return;
}
if ("RIGHT_FLEET_SLOT_USE".equals(id)) {
state.rightTargetMode = "FLEET_SLOT";
state.pendingAction = "";
return;
}
if ("RIGHT_FLEET_FREE_USE".equals(id)) {
state.rightTargetMode = "FLEET_FREE_SLOT";
state.selectedFleetSlot = X1FleetArchiveIO.trouverPremierSlotFlotteLibre();
state.pendingAction = "";
return;
}
if ("FLEET_SAVE_PREVIEW".equals(id)) {
state.pendingAction = "FLEET_SAVE".equals(state.pendingAction) ? "" : "FLEET_SAVE";
return;
}
if ("FLEET_DUPLICATE_PREVIEW".equals(id)) {
state.pendingAction = "FLEET_DUPLICATE".equals(state.pendingAction) ? "" : "FLEET_DUPLICATE";
return;
}
if ("FLEET_RESTORE_PREVIEW".equals(id)) {
state.pendingAction = "FLEET_RESTORE".equals(state.pendingAction) ? "" : "FLEET_RESTORE";
return;
}
if ("ACTION_PREP_COPY".equals(id)) {
state.pendingAction = "COPY".equals(state.pendingAction) ? "" : "COPY";
return;
}
if ("ACTION_PREP_PASTE".equals(id)) {
state.pendingAction = "PASTE".equals(state.pendingAction) ? "" : "PASTE";
return;
}
if ("ACTION_PREP_STRIP".equals(id)) {
state.stripWipeTotal = true;
state.pendingAction = "STRIP_SMODS".equals(state.pendingAction) ? "" : "STRIP_SMODS";
return;
}
if ("ACTION_PREP_DOWNGRADE".equals(id)) {
state.stripWipeTotal = false;
state.pendingAction = "STRIP_SMODS".equals(state.pendingAction) ? "" : "STRIP_SMODS";
return;
}
if ("BTN_CANCEL_ACTION".equals(id)) {
state.pendingAction = "";
return;
}
if ("BTN_APPLY_ARCHIVE_TAG".equals(id)) {
syncTagField(state);
if (!"COPY".equals(state.pendingAction)) {
X1RefitExecutor.appliquerTagSurArchive(state);
}
state.invaliderCaches();
return;
}
if ("BTN_VALIDATE".equals(id)) {
syncTagField(state);
X1RefitExecutor.executerValidation(state);
state.invaliderCaches();
return;
}
if ("BTN_UNDO".equals(id)) {
X1RefitExecutor.executerUndo(state);
state.invaliderCaches();
}
}
private static void naviguerVaisseauGauche(X1RefitState state, int delta) {
if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return;
List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
if (members == null || members.isEmpty()) return;
int n = members.size();
int next = (state.leftShipIndex + delta + n) % n;
selectionnerVaisseauGaucheIndex(state, next);
}
private static void selectionnerVaisseauGaucheIndex(X1RefitState state, int idx) {
if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return;
List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
if (members == null || members.isEmpty()) return;
int n = members.size();
int safe = Math.max(0, Math.min(idx, n - 1));
state.leftShipIndex = safe;
state.leftShip = (FleetMemberAPI) members.get(safe);
state.pendingAction = "";
if (state.filterArchivesByTargetHull) {
X1RefitExecutor.rafraichirListeArchives(state);
}
}
private static void naviguerVaisseauCible(X1RefitState state, int delta) {
if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return;
List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
if (members == null || members.isEmpty()) return;
int n = members.size();
int base = (state.targetShipIndex < 0) ? 0 : state.targetShipIndex;
int next = (base + delta + n) % n;
state.targetShipIndex = next;
state.targetShip = (FleetMemberAPI) members.get(next);
state.pendingAction = "";
}
private static void naviguerArchiveGauche(X1RefitState state, int delta) {
if (state.archiveFiles == null || state.archiveFiles.isEmpty()) return;
int n = state.archiveFiles.size();
state.selectedArchiveIndex = (state.selectedArchiveIndex + delta + n) % n;
state.pendingAction = "";
}
private static void naviguerArchiveDroite(X1RefitState state, int delta) {
if (state.archiveFiles == null || state.archiveFiles.isEmpty()) return;
int n = state.archiveFiles.size();
state.rightArchiveIndex = (state.rightArchiveIndex + delta + n) % n;
state.pendingAction = "";
}
private static void envoyerPenseBeteOfficierVersIntel(X1RefitState state) {
if (state == null) return;
String shipName = X1Localisation.tr("Ship", "Vaisseau");
String sourceLabel = "";
String officerName = X1Localisation.tr("None", "Aucun");
String personality = "";
boolean isAI = false;
List skills = new ArrayList();
if ("ARCHIVE".equals(state.leftSourceMode) && !state.getSelectedArchiveFile().isEmpty()) {
String fName = state.getSelectedArchiveFile();
X1StructureArchive arc = state.getArchiveChargee(fName);
if (arc != null) {
shipName = (arc.hullName != null && !arc.hullName.isEmpty()) ? arc.hullName : arc.hullId;
sourceLabel = fName;
officerName = (arc.officier != null) ? arc.officier : officerName;
personality = (arc.personality != null) ? arc.personality : "";
isAI = arc.isAI;
if (arc.skillsMeta != null) {
for (int i = 0; i < arc.skillsMeta.size(); i++) {
X1SkillArchiveMeta sm = (X1SkillArchiveMeta) arc.skillsMeta.get(i);
if (sm != null && sm.skillId != null && !sm.skillId.isEmpty()) {
String skName = (sm.displayName != null && !sm.displayName.isEmpty()) ? sm.displayName : sm.skillId;
try {
com.fs.starfarer.api.characters.SkillSpecAPI sp = Global.getSettings().getSkillSpec(sm.skillId);
if (sp != null && sp.getName() != null && !sp.getName().isEmpty()) skName = sp.getName();
} catch (Throwable ignored) {}
String label = skName + (sm.level >= 2 ? " [ELITE]" : "");
skills.add(label);
}
}
}
}
} else if (state.leftShip != null) {
shipName = state.leftShip.getShipName() + " (" + state.leftShip.getHullSpec().getHullName() + ")";
sourceLabel = state.leftShip.getId();
PersonAPI cap = state.leftShip.getCaptain();
if (cap != null && !cap.isDefault()) {
officerName = cap.getNameString();
isAI = cap.isAICore();
if (cap.getPersonalityAPI() != null) personality = cap.getPersonalityAPI().getDisplayName();
if (cap.getStats() != null && cap.getStats().getSkillsCopy() != null) {
for (int i = 0; i < cap.getStats().getSkillsCopy().size(); i++) {
SkillLevelAPI sl = (SkillLevelAPI) cap.getStats().getSkillsCopy().get(i);
if (sl != null && sl.getLevel() > 0 && sl.getSkill() != null && !sl.getSkill().isAptitudeEffect()) {
String label = sl.getSkill().getName() + (Math.round(sl.getLevel()) >= 2 ? " [ELITE]" : "");
skills.add(label);
}
}
}
}
}
if (officerName.isEmpty() || "Aucun".equalsIgnoreCase(officerName) || "No Officer Assigned".equalsIgnoreCase(officerName)) {
state.lastStatusMessage = X1Localisation.tr("No officer on the source build.", "Aucun officier sur le build source.");
state.lastStatusIsError = true;
return;
}
String typeTag = isAI ? X1Localisation.tr("AI Core", "Noyau IA") : X1Localisation.tr("Human", "Humain");
String profileLine = officerName + " (" + typeTag + ")" + (!personality.isEmpty() ? ("  |  " + personality) : "");
X1OfficerMemoIntel.ajouterOuMettreAJourMemo(shipName + " — " + officerName, sourceLabel, profileLine, skills);
state.lastStatusMessage = X1Localisation.tr("Officer memo added to Intel (Press E -> Intel)!", "Pense-bete officier ajoute dans l'Intel (Touche E -> Intel) !");
state.lastStatusIsError = false;
}
}