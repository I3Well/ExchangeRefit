package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

public class X1RefitHoverCenterBuilder {

    public static class HoverLine {
        public String text;
        public Color color;
        public boolean isHeader;
        public String[] highlights;
        public Color[] highlightColors;

        public HoverLine(String text, Color color) {
            this(text, color, false);
        }

        public HoverLine(String text, Color color, boolean isHeader) {
            this.text = text;
            this.color = color;
            this.isHeader = isHeader;
        }
    }

    public static class HoverColumn {
        public String header;
        public Color headerColor;
        public List lines = new ArrayList();

        public HoverColumn(String header, Color headerColor) {
            this.header = header;
            this.headerColor = headerColor;
        }
    }

    public static class HoverBoxData {
        public String title = "";
        public Color borderColor = Color.CYAN;
        public List lines = new ArrayList();
        public List headerLines = new ArrayList();
        public List columns = new ArrayList();
        public List footerLines = new ArrayList();
    }

    public static boolean estGrandEncadreDroite(HoverBoxData box) {
        if (box == null) return false;
        if (box.columns != null && !box.columns.isEmpty()) return true;
        return box.lines.size() >= 10;
    }

    private static String calculerCleCacheHover(X1RefitState state) {
        StringBuilder sb = new StringBuilder();
        sb.append(state.hoveredAction).append('|')
          .append(state.pendingAction).append('|')
          .append(state.workshopEntityMode).append('|')
          .append(state.leftSourceMode).append('|')
          .append(state.rightTargetMode).append('|')
          .append(state.leftShip != null ? state.leftShip.getId() : "none").append('|')
          .append(state.targetShip != null ? state.targetShip.getId() : "none").append('|')
          .append(state.selectedArchiveIndex).append('|')
          .append(state.rightArchiveIndex).append('|')
          .append(state.selectedSlot).append('|')
          .append(state.selectedFleetSlot).append('|')
          .append(state.leftFleetArchiveSlot).append('|')
          .append(state.filterWeapons).append(':')
          .append(state.filterHullmods).append(':')
          .append(state.filterSMods).append(':')
          .append(state.filterFighters).append(':')
          .append(state.filterGroups).append(':')
          .append(state.filterImplants).append(':')
          .append(state.filterAlterations).append(':')
          .append(state.filterOfficer).append(':')
          .append(state.stripWipeTotal).append('|')
          .append(state.includeRemoteStorages).append('|')
          .append(X1Localisation.isFrench());
        return sb.toString();
    }

    public static HoverBoxData construireEncadreCentral(X1RefitState state) {
        if (state == null || state.hoveredAction == null || state.hoveredAction.isEmpty()) return null;

        String cacheKey = calculerCleCacheHover(state);
        if (state.cachedHoverBoxes.containsKey(cacheKey)) {
            return (HoverBoxData) state.cachedHoverBoxes.get(cacheKey);
        }

        HoverBoxData res = construireEncadreCentralInterne(state);
        if (res != null) {
            if (state.cachedHoverBoxes.size() > 64) {
                state.cachedHoverBoxes.clear();
            }
            state.cachedHoverBoxes.put(cacheKey, res);
        }
        return res;
    }

    private static HoverBoxData construireEncadreCentralInterne(X1RefitState state) {
        String hov = state.hoveredAction;

        if ("BTN_GROUPS_AGC".equals(hov)) {
            return buildFilterHover(
                    X1Localisation.tr("GROUPS & AGC / AI", "GROUPES & AGC / AI"),
                    state.filterGroups,
                    X1Localisation.tr(
                            "Copies weapon groups (1-7) and AdvancedGunneryControl / AI Tweaks settings.",
                            "Copie les groupes d'armes (1-7) et les reglages AdvancedGunneryControl / AI Tweaks."
                    )
            );
        }
        if ("BTN_OFFICER_SMART".equals(hov)) {
            return buildOfficerHover(state);
        }
        if ("BTN_FLEET_REINCLUDE".equals(hov)) {
            return buildFleetReincludeHover(state);
        }
        if ("BTN_CYBER_IMPLANTS".equals(hov)) {
            return buildFilterHover(
                    X1Localisation.tr("CYBERNETIC IMPLANTS", "IMPLANTS CYBERNETIQUES"),
                    state.filterImplants,
                    X1Localisation.tr(
                            "Transfers Neural / Cybernetic Augmentation skills when applying.",
                            "Transfere les competences Neural / Cybernetic Augmentation lors de l'application."
                    )
            );
        }
        if ("BTN_ALTERATIONS".equals(hov)) {
            return buildFilterHover(
                    X1Localisation.tr("SHIP ALTERATIONS", "ALTERATIONS COQUE"),
                    state.filterAlterations,
                    X1Localisation.tr(
                            "Copies Exotica / Hull Alterations if installed in cargo or compatible.",
                            "Copie les Alterations Exotica / Coque si disponibles et compatibles."
                    )
            );
        }
        if ("BTN_STRIP_MODE".equals(hov)) {
            HoverBoxData box = new HoverBoxData();
            box.title = X1Localisation.tr("S-MOD RECYCLE MODE", "MODE RECYCLAGE S-MODS");
            box.borderColor = new Color(255, 215, 110);
            if (state.stripWipeTotal) {
                box.lines.add(new HoverLine(X1Localisation.tr("Current: COMPLETE REMOVAL", "Actuel : SUPPRESSION TOTALE"), Color.ORANGE));
                box.lines.add(new HoverLine(X1Localisation.tr("Refunds Story Points and frees slots without spending OP.", "Rembourse les Story Points et libere les slots sans depenser d'OP."), Color.WHITE));
            } else {
                box.lines.add(new HoverLine(X1Localisation.tr("Current: DOWNGRADE TO NORMAL MOD", "Actuel : DECLASSEMENT EN MOD NORMAL"), Color.CYAN));
                box.lines.add(new HoverLine(X1Localisation.tr("Refunds Story Points; mod stays fitted using OP.", "Rembourse les Story Points ; le mod reste installe en OP."), Color.WHITE));
            }
            return box;
        }
        if ("BTN_IMPORT_CLIPBOARD".equals(hov)) {
            HoverBoxData box = new HoverBoxData();
            box.title = X1Localisation.tr("CLIPBOARD IMPORT", "IMPORT PRESSE-PAPIERS");
            box.borderColor = new Color(130, 235, 175);
            box.lines.add(new HoverLine(X1Localisation.tr("Reads a build code from your OS clipboard (Ctrl+C).", "Lit un code de build depuis le presse-papiers (Ctrl+C)."), Color.WHITE));
            box.lines.add(new HoverLine(X1Localisation.tr("Saves it as a new archive and selects it.", "L'enregistre en archive et le selectionne."), Color.LIGHT_GRAY));
            return box;
        }
        if ("BTN_EXPORT_CLIPBOARD".equals(hov)) {
            HoverBoxData box = new HoverBoxData();
            box.title = X1Localisation.tr("CLIPBOARD EXPORT", "EXPORT PRESSE-PAPIERS");
            box.borderColor = new Color(120, 225, 255);
            box.lines.add(new HoverLine(X1Localisation.tr("Copies the selected ship or archive code to clipboard.", "Copie le code du vaisseau ou de l'archive dans le presse-papiers."), Color.WHITE));
            box.lines.add(new HoverLine(X1Localisation.tr("Ready to paste on Discord or forums (Ctrl+V).", "Pret a coller sur Discord ou forum (Ctrl+V)."), Color.LIGHT_GRAY));
            return box;
        }
        if ("BTN_PICK_TARGET_HINT".equals(hov)) {
            HoverBoxData box = new HoverBoxData();
            box.title = X1Localisation.tr("TARGET SELECTION", "SELECTION DE CIBLE");
            box.borderColor = Color.YELLOW;
            box.lines.add(new HoverLine(X1Localisation.tr("No target active in the right column.", "Aucune cible active dans la colonne de droite."), Color.YELLOW));
            if ("FLEET".equals(state.workshopEntityMode)) {
                box.lines.add(new HoverLine(
                        X1Localisation.tr(
                                "Choose Current Fleet, a Fleet Archive, or a Free Slot on the right in TARGET to restore a fleet or archive your active fleet.",
                                "Choisissez Flotte Actuelle, une Archive Flotte ou un Slot libre a droite dans CIBLE pour restaurer une flotte ou archiver votre flotte sur un slot libre."
                        ),
                        Color.WHITE
                ));
            } else {
                box.lines.add(new HoverLine(
                        X1Localisation.tr(
                                "Choose a Ship, an Archive, or a Free Slot on the right in TARGET to apply a build onto a matching hull or archive your ship into a free slot.",
                                "Choisissez un Vaisseau, une Archive ou un Slot libre a droite dans CIBLE pour appliquer un build a un meme vaisseau ou archiver votre vaisseau sur un slot libre pour l'enregistrer."
                        ),
                        Color.WHITE
                ));
            }
            return box;
        }
        if ("BTN_INCOMPATIBLE_HULL".equals(hov)) {
            HoverBoxData box = new HoverBoxData();
            box.title = X1Localisation.tr("INCOMPATIBLE HULL", "COQUE INCOMPATIBLE");
            box.borderColor = new Color(255, 110, 110);
            String srcHull = "";
if ("FLEET".equals(state.leftSourceMode) && state.leftShip != null && state.leftShip.getHullSpec() != null) {
srcHull = state.leftShip.getHullSpec().getHullName();
} else if ("ARCHIVE".equals(state.leftSourceMode) && !state.getSelectedArchiveFile().isEmpty()) {
X1StructureArchive arc = state.getArchiveChargee(state.getSelectedArchiveFile());
if (arc != null) srcHull = (arc.hullName != null && !arc.hullName.isEmpty()) ? arc.hullName : arc.hullId;
}
String dstHull = (state.targetShip != null && state.targetShip.getHullSpec() != null) ? state.targetShip.getHullSpec().getHullName() : "";
box.lines.add(new HoverLine(X1Localisation.tr("Source hull: ", "Coque source : ") + srcHull, Color.CYAN));
box.lines.add(new HoverLine(X1Localisation.tr("Target hull: ", "Coque cible : ") + dstHull, Color.YELLOW));
box.lines.add(new HoverLine(X1Localisation.tr("A build can only be applied onto the exact same hull model.", "Un build ne peut etre applique que sur exactement le meme modele de coque."), Color.WHITE));
return box;
}
if ("BTN_PASTE_PREVIEW".equals(hov)) return buildPasteHover(state);
if ("BTN_COPY_PREVIEW".equals(hov)) return buildCopyHover(state);
if ("BTN_STRIP_PREVIEW".equals(hov)) return buildStripHover(state, true);
if ("BTN_DOWNGRADE_PREVIEW".equals(hov)) return buildStripHover(state, false);
if ("BTN_DELETE_PREVIEW".equals(hov)) return buildDeleteHover(state);
if ("BTN_COMPARE".equals(hov)) return buildQuickCompareHover(state);
if ("BTN_UNDO".equals(hov)) return buildUndoHover(state);
if ("BTN_VALIDATE".equals(hov)) {
if ("PASTE".equals(state.pendingAction)) return buildPasteHover(state);
if ("COPY".equals(state.pendingAction)) return buildCopyHover(state);
if ("STRIP_SMODS".equals(state.pendingAction)) return buildStripHover(state, state.stripWipeTotal);
if ("DELETE".equals(state.pendingAction)) return buildDeleteHover(state);
}
return null;
}
private static HoverBoxData buildFleetReincludeHover(X1RefitState state) {
HoverBoxData box = new HoverBoxData();
box.title = X1Localisation.tr("RE-INCLUDE SHIP IN ARCHIVE", "REINCLURE DANS L'ARCHIVE");
box.borderColor = new Color(255, 220, 110);
int slot = "FLEET_ARCHIVE".equals(state.leftSourceMode) ? state.leftFleetArchiveSlot : state.rightFleetArchiveSlot;
String shipName = (state.leftShip != null) ? state.leftShip.getShipName() : X1Localisation.tr("Selected ship", "Vaisseau selectionne");
box.lines.add(new HoverLine(
X1Localisation.trf("Updates only %s inside Fleet Archive #%d.", "Met a jour uniquement %s dans l'Archive Flotte #%d.", shipName, Integer.valueOf(slot)),
Color.WHITE
));
box.lines.add(new HoverLine(
X1Localisation.tr("Replaces its saved build without overwriting the rest of the fleet.", "Remplace son build enregistre sans ecraser le reste de la flotte."),
Color.LIGHT_GRAY
));
return box;
}
private static HoverBoxData buildFilterHover(String title, boolean enabled, String desc) {
HoverBoxData box = new HoverBoxData();
box.title = title;
box.borderColor = enabled ? Color.GREEN : new Color(220, 120, 120);
box.lines.add(new HoverLine(
enabled ? X1Localisation.tr("Status: ENABLED (YES)", "Statut : ACTIVE (OUI)") : X1Localisation.tr("Status: DISABLED (NO)", "Statut : DESACTIVE (NON)"),
enabled ? Color.GREEN : new Color(220, 120, 120)
));
box.lines.add(new HoverLine(desc, Color.WHITE));
return box;
}
private static HoverBoxData buildOfficerHover(X1RefitState state) {
HoverBoxData box = new HoverBoxData();
box.title = X1Localisation.tr("OFFICER BUILD MEMO", "PENSE-BETE OFFICIER");
box.borderColor = new Color(255, 215, 70);
String fileName = state.getSelectedArchiveFile();
if (!fileName.isEmpty()) {
X1StructureArchive arc = state.getArchiveChargee(fileName);
if (arc != null && arc.officier != null && !arc.officier.isEmpty() && !"No Officer Assigned".equals(arc.officier)) {
box.lines.add(new HoverLine(X1Localisation.tr("Archive Officer: ", "Officier Archive : ") + arc.officier + arc.niveau, Color.WHITE));
}
}
box.lines.add(new HoverLine(
X1Localisation.tr(
"Click to send the officer's exact skill & personality list to your Intel Log.",
"Cliquez pour envoyer la liste exacte des competences et personnalite dans votre journal Intel."
),
Color.LIGHT_GRAY
));
return box;
}
private static HoverBoxData buildPasteHover(X1RefitState state) {
HoverBoxData box = new HoverBoxData();
box.title = X1Localisation.tr("CARGO & OP LOGISTICS REPORT", "BILAN LOGISTIQUE DE SOUTE & OP");
box.borderColor = new Color(80, 255, 145);
if ("FLEET".equals(state.workshopEntityMode)) {
box.lines.add(new HoverLine(X1Localisation.trf("Restores Fleet Archive #%d onto your active fleet.", "Restaure l'Archive Flotte #%d sur votre flotte active.", Integer.valueOf(state.leftFleetArchiveSlot)), Color.WHITE));
box.lines.add(new HoverLine(X1Localisation.tr("Matches hulls automatically and skips locked ships.", "Associe les coques automatiquement et ignore les vaisseaux exclus."), Color.LIGHT_GRAY));
return box;
}
if (state.targetShip == null) {
box.lines.add(new HoverLine(X1Localisation.tr("Select a Target Ship on the right first.", "Selectionnez d'abord un vaisseau cible a droite."), Color.ORANGE));
return box;
}
boolean isLeftDirectShip = "FLEET".equals(state.leftSourceMode) && state.leftShip != null;
String fileName = isLeftDirectShip ? "" : state.getSelectedArchiveFile();
if (!isLeftDirectShip && fileName.isEmpty()) {
box.lines.add(new HoverLine(X1Localisation.tr("No source archive selected.", "Aucune archive source selectionnee."), Color.ORANGE));
return box;
}
X1BilanLogistique bilan = X1RefitStockpileAnalyzer.analyserImpactPasteComplet(
state,
state.targetShip,
fileName,
isLeftDirectShip ? state.leftShip : null,
state.filterWeapons,
state.filterHullmods,
state.filterSMods,
state.filterFighters,
true
);
boolean hasMissingMods = (bilan.contenuModAbsent != null && !bilan.contenuModAbsent.isEmpty());
String opStr = "OP : " + bilan.opUtilisesEstimes + " / " + bilan.opMaxVaisseau;
if (bilan.depassementOP) {
opStr += X1Localisation.tr(" [OVERFLOW]", " [DEPASSEMENT]");
box.borderColor = Color.ORANGE;
}
if (bilan.storyPointsRequis >= 1) {
opStr += "  |  SP : " + bilan.storyPointsRequis;
}
if (hasMissingMods) {
opStr += X1Localisation.tr("  |  [PARTIAL: MISSING MODS]", "  |  [PARTIEL : MODS ABSENTS]");
box.borderColor = new Color(255, 165, 50);
}
box.headerLines.add(new HoverLine(opStr, (bilan.depassementOP || hasMissingMods) ? Color.ORANGE : Color.CYAN, true));
if (hasMissingMods) {
box.headerLines.add(new HoverLine(
X1Localisation.trf(
"[!] INCOMPLETE SIMULATION: %d missing mod item(s) ignored in OP & stats.",
"[!] SIMULATION INCOMPLETE : %d element(s) de mod(s) absent(s) non comptabilise(s).",
Integer.valueOf(bilan.contenuModAbsent.size())
),
new Color(255, 140, 80), true
));
}
String statL1 = "DPS : " + bilan.dpsAvant + " -> " + bilan.dpsApres + formatDelta(bilan.dpsApres - bilan.dpsAvant, "")
+ "  |  " + X1Localisation.tr("Wpn Flux : ", "Flux Armes : ") + bilan.weaponFluxAvant + " -> " + bilan.weaponFluxApres + "/s" + formatDelta(bilan.weaponFluxApres - bilan.weaponFluxAvant, "");
box.headerLines.add(new HoverLine(statL1, Color.WHITE, false));
String statL2 = X1Localisation.tr("Flux Diss : ", "Diss. Flux : ") + bilan.fluxDissAvant + " -> " + bilan.fluxDissApres + "/s" + formatDelta(bilan.fluxDissApres - bilan.fluxDissAvant, "")
+ "  |  " + X1Localisation.tr("Flux Cap : ", "Cap. Flux : ") + bilan.fluxCapAvant + " -> " + bilan.fluxCapApres + formatDelta(bilan.fluxCapApres - bilan.fluxCapAvant, "")
+ " (V:" + bilan.ventsAvant + "->" + bilan.ventsApres + " C:" + bilan.capsAvant + "->" + bilan.capsApres + ")";
box.headerLines.add(new HoverLine(statL2, new Color(185, 225, 255), false));
String statL3 = X1Localisation.tr("Armor : ", "Armure : ") + bilan.armureAvant + " -> " + bilan.armureApres + formatDelta(bilan.armureApres - bilan.armureAvant, "")
+ "  |  " + X1Localisation.tr("Hull : ", "Coque : ") + bilan.coqueAvant + " -> " + bilan.coqueApres + formatDelta(bilan.coqueApres - bilan.coqueAvant, " HP");
box.headerLines.add(new HoverLine(statL3, Color.LIGHT_GRAY, false));
HoverLine legendLine = new HoverLine(
X1Localisation.tr(
"Green: Cargo | Blue: Storages | Yellow: Donors | Red: Missing | Cyan: Returned",
"Vert: Soute | Bleu: Reserves | Jaune: Donneurs | Rouge: Manquants | Cyan: Sorties"
),
Color.LIGHT_GRAY, false
);
legendLine.highlights = X1Localisation.isFrench()
? new String[]{"Vert:", "Bleu:", "Jaune:", "Rouge:", "Cyan:"}
: new String[]{"Green:", "Blue:", "Yellow:", "Red:", "Cyan:"};
legendLine.highlightColors = new Color[]{
Color.GREEN,
new Color(100, 195, 255),
new Color(255, 215, 85),
new Color(255, 110, 110),
Color.CYAN
};
box.headerLines.add(legendLine);
HoverColumn colSoute = new HoverColumn(X1Localisation.tr("FLEET CARGO", "SOUTE FLOTTE"), Color.GREEN);
ajouterLignesColonne(colSoute, bilan.armesPrelevees, Color.GREEN);
ajouterLignesColonne(colSoute, bilan.wingsPreleves, Color.GREEN);
HoverColumn colStockage = new HoverColumn(X1Localisation.tr("STORAGES", "COLONIES / RESERVES"), new Color(100, 195, 255));
ajouterLignesColonne(colStockage, bilan.armesStockages, new Color(100, 195, 255));
ajouterLignesColonne(colStockage, bilan.wingsStockages, new Color(100, 195, 255));
HoverColumn colDonneur = new HoverColumn(X1Localisation.tr("DONOR SHIPS", "VAISSEAUX DONNEURS"), new Color(255, 215, 85));
ajouterLignesColonne(colDonneur, bilan.armesDonneurs, new Color(255, 215, 85));
ajouterLignesColonne(colDonneur, bilan.wingsDonneurs, new Color(255, 215, 85));
HoverColumn colAlerte = new HoverColumn(X1Localisation.tr("MISSING & ALERTS", "MANQUANTS & ALERTES"), new Color(255, 110, 110));
ajouterLignesColonne(colAlerte, bilan.armesManquantes, new Color(255, 110, 110));
ajouterLignesColonne(colAlerte, bilan.wingsManquants, new Color(255, 110, 110));
ajouterLignesColonne(colAlerte, bilan.hullmodsInconnus, Color.ORANGE);
ajouterLignesColonne(colAlerte, bilan.contenuModAbsent, new Color(255, 80, 80));
if (!colSoute.lines.isEmpty()) box.columns.add(colSoute);
if (!colStockage.lines.isEmpty()) box.columns.add(colStockage);
if (!colDonneur.lines.isEmpty()) box.columns.add(colDonneur);
if (!colAlerte.lines.isEmpty()) box.columns.add(colAlerte);
if (isLeftDirectShip && state.filterOfficer) {
X1RefitSkillHelper.OfficerTransferCheck chk =
X1RefitSkillHelper.evaluerTransferabiliteOfficier(state.leftShip, state.targetShip);
HoverColumn colOfficer = new HoverColumn(X1Localisation.tr("OFFICER / AI", "OFFICIER / IA"), new Color(135, 225, 255));
colOfficer.lines.add(new HoverLine(chk.reason, chk.canTransfer ? new Color(130, 245, 185) : new Color(255, 165, 95)));
box.columns.add(colOfficer);
}
if (box.columns.isEmpty()) {
HoverColumn colOk = new HoverColumn(X1Localisation.tr("EQUIPMENT READY", "EQUIPEMENT DEJA A BORD"), Color.GREEN);
colOk.lines.add(new HoverLine(X1Localisation.tr("Everything is already fitted or ready.", "Tout est deja equipe ou pret."), Color.GREEN));
box.columns.add(colOk);
}
List sorties = new ArrayList();
sorties.addAll(bilan.armesRestituees);
sorties.addAll(bilan.wingsRestitues);
if (!sorties.isEmpty()) {
box.footerLines.add(new HoverLine(
X1Localisation.tr("REMOVED FROM SHIP (RETURNED TO CARGO):", "SORTIES DU VAISSEAU (REMIS EN SOUTE) :"),
new Color(120, 235, 255), true
));
StringBuilder sb = new StringBuilder();
int nSorties = sorties.size();
for (int i = 0; i != nSorties; i++) {
if (i != 0) sb.append("  |  ");
sb.append((String) sorties.get(i));
}
box.footerLines.add(new HoverLine(sb.toString(), Color.CYAN, false));
} else {
box.footerLines.add(new HoverLine(
X1Localisation.tr("REMOVED FROM SHIP: None", "SORTIES DU VAISSEAU : Aucun equipement retire"),
Color.LIGHT_GRAY, false
));
}
return box;
}
private static void ajouterLignesColonne(HoverColumn col, List items, Color c) {
if (items == null) return;
int n = items.size();
for (int i = 0; i != n; i++) {
col.lines.add(new HoverLine((String) items.get(i), c));
}
}
private static String formatDelta(int diff, String unit) {
if (diff == 0) return " (+0)";
return (diff >= 1 ? " (+" : " (") + diff + unit + ")";
}
private static HoverBoxData buildCopyHover(X1RefitState state) {
HoverBoxData box = new HoverBoxData();
box.title = X1Localisation.tr("ARCHIVE SUMMARY", "RESUME D'ARCHIVAGE");
box.borderColor = new Color(255, 215, 70);
if ("FLEET".equals(state.workshopEntityMode)) {
box.lines.add(new HoverLine(X1Localisation.trf("Saves active fleet into Fleet Slot #%d.", "Sauvegarde la flotte active dans le Slot Flotte #%d.", Integer.valueOf(state.selectedFleetSlot)), Color.WHITE));
return box;
}
if (state.leftShip == null) return box;
X1RefitStatsCalc.TacticalStats st = X1RefitStatsCalc.calculerStatsVaisseau(state.leftShip);
box.lines.add(new HoverLine(X1Localisation.trf("Target: Slot #%d", "Cible : Slot #%d", Integer.valueOf(state.selectedSlot)), Color.YELLOW));
box.lines.add(new HoverLine("OP : " + st.opUsed + " / " + st.opMax + " | S-Mods : " + st.smodCount, Color.CYAN));
box.lines.add(new HoverLine(X1Localisation.trf("Weapons: %d | Wings: %d", "Armes : %d | Wings : %d", Integer.valueOf(st.weaponCount), Integer.valueOf(st.wingCount)), Color.WHITE));
return box;
}
private static HoverBoxData buildStripHover(X1RefitState state, boolean wipeTotal) {
HoverBoxData box = new HoverBoxData();
box.title = wipeTotal
? X1Localisation.tr("S-MOD RECYCLING", "RECYCLAGE DES S-MODS")
: X1Localisation.tr("S-MOD DOWNGRADE", "DECLASSEMENT DES S-MODS");
box.borderColor = wipeTotal ? new Color(255, 215, 110) : new Color(255, 185, 85);
if (state.leftShip == null) return box;
ShipVariantAPI v = state.leftShip.getVariant();
List builtIn = (v.getHullSpec() != null && v.getHullSpec().getBuiltInMods() != null)
? v.getHullSpec().getBuiltInMods() : new ArrayList();
List sModsList = (v.getSMods() != null) ? new ArrayList(v.getSMods()) : new ArrayList();
List removable = new ArrayList();
int totalOpNeeded = 0;
for (int i = 0; i < sModsList.size(); i++) {
String id = (String) sModsList.get(i);
if (id != null && !builtIn.contains(id)) {
removable.add(id);
totalOpNeeded += X1SpecExtractor.getHullmodOpCost(id, state.leftShip);
}
}
int count = removable.size();
for (int i = 0; i != count; i++) {
String id = (String) removable.get(i);
HullModSpecAPI spec = Global.getSettings().getHullModSpec(id);
int opCost = X1SpecExtractor.getHullmodOpCost(id, state.leftShip);
String name = (spec != null ? spec.getDisplayName() : id);
String opSuffix = wipeTotal ? "" : (" (" + opCost + " OP)");
box.lines.add(new HoverLine(" - " + name + opSuffix, Color.WHITE));
}
if (X1Plugin.HAS_PROG_SMODS) {
box.lines.add(new HoverLine(
X1Localisation.tr(
"Blocked: Progressive S-Mods mod is active.",
"Bloque : le mod Progressive S-Mods est actif."
),
new Color(255, 110, 110)
));
return box;
}
if (wipeTotal) {
box.lines.add(new HoverLine(
X1Localisation.trf(
"Completely removes these %d S-Mod(s), frees the slots without using OP, and refunds +%d Story Point(s).",
"Supprime completement ces %d S-Mod(s), libere les emplacements sans consommer d'OP et rembourse +%d Story Point(s).",
Integer.valueOf(count), Integer.valueOf(count)
),
new Color(130, 245, 185)
));
} else {
MutableCharacterStatsAPI charStats = (Global.getSector() != null && Global.getSector().getPlayerPerson() != null)
? Global.getSector().getPlayerPerson().getStats() : null;
int unusedOp = v.getUnusedOP(charStats);
box.lines.add(new HoverLine(
X1Localisation.trf(
"Keeps these %d mod(s) fitted as standard hullmods (consumes %d OP) and refunds +%d Story Point(s).",
"Conserve ces %d mod(s) equipes en version standard (consomme %d OP) et rembourse +%d Story Point(s).",
Integer.valueOf(count), Integer.valueOf(totalOpNeeded), Integer.valueOf(count)
),
Color.CYAN
));
if (unusedOp < totalOpNeeded) {
box.lines.add(new HoverLine(
X1Localisation.trf(
"Warning: Only %d free OP available (%d OP missing to downgrade).",
"Attention : Seulement %d OP libres disponibles (il manque %d OP pour declasser).",
Integer.valueOf(unusedOp), Integer.valueOf(totalOpNeeded - unusedOp)
),
new Color(255, 110, 110)
));
} else {
box.lines.add(new HoverLine(
X1Localisation.trf(
"Available OP check: OK (%d free OP >= %d OP needed).",
"Verification OP libres : OK (%d OP libres >= %d OP requis).",
Integer.valueOf(unusedOp), Integer.valueOf(totalOpNeeded)
),
new Color(130, 245, 185)
));
}
}
return box;
}
private static HoverBoxData buildDeleteHover(X1RefitState state) {
HoverBoxData box = new HoverBoxData();
box.title = X1Localisation.tr("DELETE ARCHIVE", "SUPPRESSION D'ARCHIVE");
box.borderColor = new Color(255, 95, 95);
box.lines.add(new HoverLine(X1Localisation.tr("Permanently removes the selected archive file.", "Supprime definitivement le fichier d'archive selectionne."), Color.WHITE));
return box;
}
private static HoverBoxData buildQuickCompareHover(X1RefitState state) {
HoverBoxData box = new HoverBoxData();
box.title = X1Localisation.tr("SOURCE VS TARGET", "SOURCE VS CIBLE");
box.borderColor = new Color(120, 225, 255);
box.lines.add(new HoverLine(X1Localisation.tr("Opens full side-by-side Tactical Comparison.", "Ouvre le comparateur tactique complet cote a cote."), Color.WHITE));
return box;
}
private static HoverBoxData buildUndoHover(X1RefitState state) {
HoverBoxData box = new HoverBoxData();
box.title = X1Localisation.tr("UNDO LAST REFIT", "ANNULER DERNIER REFIT");
box.borderColor = Color.ORANGE;
box.lines.add(new HoverLine(X1Localisation.tr("Restores the ship's exact state before the last apply.", "Restaure l'etat exact du vaisseau avant la derniere application."), Color.WHITE));
return box;
}
}