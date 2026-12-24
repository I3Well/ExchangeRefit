package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class X1RefitExecutor {

    private static void setStatus(X1RefitState state, String msg, boolean isError) {
        if (state == null) return;
        state.lastStatusMessage = (msg != null) ? msg : "";
        state.lastStatusIsError = isError;
    }

    public static void rafraichirListeArchives(X1RefitState state) {
        if (state == null) return;
        String prevLeft = state.getSelectedArchiveFile();
        String prevRight = state.getRightArchiveFile();

        List found = new ArrayList();
        Set seen = new HashSet();

        Set hullIdsToScan = new HashSet();
        if (state.leftShip != null && state.leftShip.getHullSpec() != null) {
            hullIdsToScan.add(state.leftShip.getHullSpec().getHullId());
        }
        if (!state.filterArchivesByTargetHull) {
            if (state.targetShip != null && state.targetShip.getHullSpec() != null) {
                hullIdsToScan.add(state.targetShip.getHullSpec().getHullId());
            }
            if (Global.getSector() != null && Global.getSector().getPlayerFleet() != null) {
                List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
                if (members != null) {
                    for (int i = 0; i < members.size(); i++) {
                        FleetMemberAPI m = (FleetMemberAPI) members.get(i);
                        if (m != null && m.getHullSpec() != null) {
                            hullIdsToScan.add(m.getHullSpec().getHullId());
                        }
                    }
                }
            }
        }

        List hullList = new ArrayList(hullIdsToScan);
        for (int h = 0; h < hullList.size(); h++) {
            String hId = (String) hullList.get(h);
            for (int s = 1; s <= 10; s++) {
                String fName = X1MecaniqueIO.assainirNomFichier(hId, s);
                if (!seen.contains(fName) && Global.getSettings().fileExistsInCommon(fName)) {
                    try {
                        String raw = Global.getSettings().readTextFileFromCommon(fName);
                        if (raw != null && !raw.trim().isEmpty()) {
                            seen.add(fName);
                            found.add(fName);
                        }
                    } catch (Throwable ignored) {}
                }
            }
        }

        for (int i = 0; i < 100; i++) {
            String impName = "exchangerefit_import_" + i + ".txt";
            if (!seen.contains(impName) && Global.getSettings().fileExistsInCommon(impName)) {
                try {
                    String raw = Global.getSettings().readTextFileFromCommon(impName);
                    if (raw != null && !raw.trim().isEmpty()) {
                        seen.add(impName);
                        found.add(impName);
                    }
                } catch (Throwable ignored) {}
            }
        }

        if (!prevLeft.isEmpty() && !seen.contains(prevLeft) && Global.getSettings().fileExistsInCommon(prevLeft)) {
            try {
                String raw = Global.getSettings().readTextFileFromCommon(prevLeft);
                if (raw != null && !raw.trim().isEmpty()) {
                    seen.add(prevLeft);
                    found.add(prevLeft);
                }
            } catch (Throwable ignored) {}
        }

        if (!prevRight.isEmpty() && !seen.contains(prevRight) && Global.getSettings().fileExistsInCommon(prevRight)) {
            try {
                String raw = Global.getSettings().readTextFileFromCommon(prevRight);
                if (raw != null && !raw.trim().isEmpty()) {
                    seen.add(prevRight);
                    found.add(prevRight);
                }
            } catch (Throwable ignored) {}
        }

        state.archiveFiles = found;
        if (found.isEmpty()) {
            state.selectedArchiveIndex = 0;
            state.rightArchiveIndex = 0;
        } else {
            int idxL = (!prevLeft.isEmpty()) ? found.indexOf(prevLeft) : -1;
            state.selectedArchiveIndex = (idxL != -1) ? idxL : Math.max(0, Math.min(state.selectedArchiveIndex, found.size() - 1));
            int idxR = (!prevRight.isEmpty()) ? found.indexOf(prevRight) : -1;
            state.rightArchiveIndex = (idxR != -1) ? idxR : Math.max(0, Math.min(state.rightArchiveIndex, found.size() - 1));
        }
    }

    public static void executerValidation(X1RefitState state) {
        if (state == null || state.pendingAction.isEmpty()) return;

        if ("COPY".equals(state.pendingAction)) {
            executerCopy(state);
        } else if ("PASTE".equals(state.pendingAction)) {
            executerPaste(state);
        } else if ("STRIP_SMODS".equals(state.pendingAction)) {
            executerStrip(state);
        } else if ("DELETE".equals(state.pendingAction)) {
            executerDelete(state);
        } else if ("FLEET_SAVE".equals(state.pendingAction)) {
            executerFleetSave(state);
        } else if ("FLEET_DUPLICATE".equals(state.pendingAction)) {
            executerFleetDuplicate(state);
        } else if ("FLEET_RESTORE".equals(state.pendingAction)) {
            executerFleetRestore(state);
        }
        state.pendingAction = "";
    }

    private static void executerFleetSave(X1RefitState state) {
        int slot = state.selectedFleetSlot;
        String res = X1FleetArchiveIO.sauvegarderFlotteDansSlot(slot, state);
        setStatus(state, res, res.startsWith("[ERROR]") || res.startsWith("[ERREUR]"));
    }

    private static void executerFleetDuplicate(X1RefitState state) {
        int srcSlot = state.leftFleetArchiveSlot;
        int dstSlot = state.selectedFleetSlot;
        String res = X1FleetArchiveIO.dupliquerArchiveFlotte(srcSlot, dstSlot, state);
        setStatus(state, res, res.startsWith("[ERROR]") || res.startsWith("[ERREUR]"));
    }

    private static void executerFleetRestore(X1RefitState state) {
        int slot = state.selectedFleetSlot;
        String res = X1FleetArchiveIO.chargerFlotteDepuisSlot(slot, state);
        setStatus(state, res, res.startsWith("[ERROR]") || res.startsWith("[ERREUR]"));
    }

    private static void executerCopy(X1RefitState state) {
        String customTag = state.customArchiveTag != null ? state.customArchiveTag.trim() : "";

        if ("ARCHIVE".equals(state.rightTargetMode)) {
            String dstFile = state.getRightArchiveFile();
            if (dstFile.isEmpty()) {
                setStatus(state, X1Localisation.tr("ERR: No target archive.", "ERR : Aucune archive cible."), true);
                return;
            }
            if ("ARCHIVE".equals(state.leftSourceMode)) {
                String srcFile = state.getSelectedArchiveFile();
                if (srcFile.isEmpty() || srcFile.equals(dstFile)) {
                    setStatus(state, X1Localisation.tr("ERR: Select a different source archive.", "ERR : Selectionnez une archive source differente."), true);
                    return;
                }
                if (dupliquerFichierArchive(srcFile, dstFile, customTag)) {
                    state.customArchiveTag = "";
                    rafraichirListeArchives(state);
                    setStatus(state, X1Localisation.tr("SUCCESS: Archive duplicated!", "SUCCES : Archive dupliquee !"), false);
                } else {
                    setStatus(state, X1Localisation.tr("ERR: Failed to duplicate archive.", "ERR : Echec duplication archive."), true);
                }
                return;
            }
            if (state.leftShip == null) {
                setStatus(state, X1Localisation.tr("ERR: No source ship.", "ERR : Aucun vaisseau source."), true);
                return;
            }
            String data = X1MecaniqueExport.serialiserAvecFiltres(
                    state.leftShip, customTag,
                    state.filterWeapons, state.filterHullmods, state.filterSMods,
                    state.filterFighters, state.filterGroups, state.filterImplants, state.filterAlterations
            );
            try {
                Global.getSettings().writeTextFileToCommon(dstFile, data);
                state.customArchiveTag = "";
                rafraichirListeArchives(state);
                setStatus(state, X1Localisation.tr("SUCCESS: Build overwritten!", "SUCCES : Build ecrase avec succes !"), false);
            } catch (Throwable t) {
                setStatus(state, "ERR: " + t.getMessage(), true);
            }
            return;
        }

        if ("ARCHIVE".equals(state.leftSourceMode)) {
            String srcFile = state.getSelectedArchiveFile();
            if (srcFile.isEmpty()) {
                setStatus(state, X1Localisation.tr("ERR: No source archive.", "ERR : Aucune archive source."), true);
                return;
            }
            X1StructureArchive arc = state.getArchiveChargee(srcFile);
            String dstFile = X1MecaniqueIO.assainirNomFichier(arc.hullId, state.selectedSlot);
            if (dupliquerFichierArchive(srcFile, dstFile, customTag)) {
                state.customArchiveTag = "";
                rafraichirListeArchives(state);
                setStatus(state, X1Localisation.tr("SUCCESS: Build saved into Slot!", "SUCCES : Build enregistre dans le Slot !"), false);
            } else {
                setStatus(state, X1Localisation.tr("ERR: Failed to save build.", "ERR : Echec sauvegarde build."), true);
}
return;
}
if (state.leftShip == null) {
setStatus(state, X1Localisation.tr("ERR: No source ship.", "ERR : Aucun vaisseau source."), true);
return;
}
String res = X1MecaniqueExport.executerExportationBruteAvecFiltres(state.leftShip, state.selectedSlot, customTag, state, null);
if (res.startsWith("ERR:")) {
setStatus(state, res, true);
} else {
state.customArchiveTag = "";
rafraichirListeArchives(state);
setStatus(state, X1Localisation.trf("SUCCESS: Build saved into Slot #%d!", "SUCCES : Build enregistre dans le Slot #%d !", Integer.valueOf(state.selectedSlot)), false);
}
}
private static void executerPaste(X1RefitState state) {
if (state.targetShip == null) {
setStatus(state, X1Localisation.tr("ERR: No target ship.", "ERR : Aucun vaisseau cible."), true);
return;
}
String arcFile = state.getSelectedArchiveFile();
boolean tempCreated = false;
if ("FLEET".equals(state.leftSourceMode) && state.leftShip != null) {
arcFile = "exchangerefit_tmp_ship_transfer.txt";
String raw = X1MecaniqueExport.serialiserAvecFiltres(
state.leftShip, "",
state.filterWeapons, state.filterHullmods, state.filterSMods,
state.filterFighters, state.filterGroups, state.filterImplants, state.filterAlterations
);
try {
Global.getSettings().writeTextFileToCommon(arcFile, raw);
tempCreated = true;
} catch (Throwable t) {
setStatus(state, "ERR: " + t.getMessage(), true);
return;
}
}
if (arcFile.isEmpty() || !Global.getSettings().fileExistsInCommon(arcFile)) {
setStatus(state, X1Localisation.tr("ERR: No archive selected.", "ERR : Aucune archive selectionnee."), true);
return;
}
List manquants = X1MecaniqueIO.executerApplicationFichier(
state.targetShip, arcFile,
state.filterWeapons, state.filterHullmods, state.filterSMods,
state.filterTags, state.filterFighters, state.filterGroups, state.filterOfficer,
state.filterImplants, state.filterAlterations
);
if (tempCreated) {
try { Global.getSettings().writeTextFileToCommon(arcFile, ""); } catch (Throwable ignored) {}
}
if (manquants != null && !manquants.isEmpty()) {
setStatus(state, X1Localisation.trf("APPLIED (%d missing item(s) skipped).", "APPLIQUE (%d element(s) manquant(s) ignore(s)).", Integer.valueOf(manquants.size())), false);
} else {
setStatus(state, X1Localisation.tr("SUCCESS: Configuration applied!", "SUCCES : Configuration appliquee !"), false);
}
}
private static void executerStrip(X1RefitState state) {
FleetMemberAPI shipToStrip = ("FLEET".equals(state.leftSourceMode) && state.leftShip != null)
? state.leftShip
: state.targetShip;
if (shipToStrip == null || shipToStrip.getVariant() == null) {
setStatus(state, X1Localisation.tr("ERR: No source ship.", "ERR : Aucun vaisseau source."), true);
return;
}
if (X1Plugin.HAS_PROG_SMODS) {
setStatus(state, X1Localisation.tr("ERR: Disabled while Progressive S-Mods is active.", "ERR : Desactive lorsque Progressive S-Mods est actif."), true);
return;
}
ShipVariantAPI v = shipToStrip.getVariant();
List builtIn = (v.getHullSpec() != null && v.getHullSpec().getBuiltInMods() != null)
? v.getHullSpec().getBuiltInMods() : new ArrayList();
List permaMods = (v.getPermaMods() != null) ? new ArrayList(v.getPermaMods()) : new ArrayList();
int countSMods = 0;
int totalOpRequired = 0;
for (int i = 0; i < permaMods.size(); i++) {
String modId = (String) permaMods.get(i);
if (builtIn.contains(modId)) continue;
if (v.getSMods() != null && v.getSMods().contains(modId)) {
countSMods++;
totalOpRequired += X1SpecExtractor.getHullmodOpCost(modId, shipToStrip);
}
}
if (countSMods == 0) {
setStatus(state, X1Localisation.tr("ERR: No player-installed S-Mods on source ship.", "ERR : Aucun S-Mod installe sur le vaisseau source."), true);
return;
}
if (!state.stripWipeTotal) {
MutableCharacterStatsAPI charStats = (Global.getSector() != null && Global.getSector().getPlayerPerson() != null)
? Global.getSector().getPlayerPerson().getStats() : null;
int unusedOp = v.getUnusedOP(charStats);
if (unusedOp < totalOpRequired) {
int missing = totalOpRequired - unusedOp;
setStatus(state, X1Localisation.trf("ERR: Insufficient OP to downgrade (%d OP needed).", "ERR : OP insuffisants pour declasser (%d OP requis).", Integer.valueOf(missing)), true);
return;
}
}
X1SModStripper.nettoyerVaisseauSMods(shipToStrip, null, state.stripWipeTotal);
String msg = state.stripWipeTotal
? X1Localisation.trf("SUCCESS: %d S-Mod(s) recycled (+%d SP refunded).", "SUCCES : %d S-Mod(s) recycle(s) (+%d SP rembourses).", Integer.valueOf(countSMods), Integer.valueOf(countSMods))
: X1Localisation.trf("SUCCESS: %d S-Mod(s) downgraded to standard (+%d SP refunded).", "SUCCES : %d S-Mod(s) declasse(s) en standard (+%d SP rembourses).", Integer.valueOf(countSMods), Integer.valueOf(countSMods));
setStatus(state, msg, false);
}
private static void executerDelete(X1RefitState state) {
String arcFile = state.getSelectedArchiveFile();
if (arcFile.isEmpty()) return;
try {
if (Global.getSettings().fileExistsInCommon(arcFile)) {
Global.getSettings().writeTextFileToCommon(arcFile, "");
}
rafraichirListeArchives(state);
setStatus(state, X1Localisation.tr("SUCCESS: Archive deleted.", "SUCCES : Archive supprimee."), false);
} catch (Throwable t) {
setStatus(state, "ERR: " + t.getMessage(), true);
}
}
public static void executerUndo(X1RefitState state) {
if (state == null) return;
FleetMemberAPI ship = (state.leftShip != null && X1MecaniqueIO.hasBackupFor(state.leftShip))
? state.leftShip
: state.targetShip;
if (ship == null || !X1MecaniqueIO.hasBackupFor(ship)) {
setStatus(state, X1Localisation.tr("ERR: No Undo backup available.", "ERR : Aucune sauvegarde Undo disponible."), true);
return;
}
boolean ok = X1MecaniqueIO.restaurerBackupTemporaire(ship);
if (ok) {
setStatus(state, X1Localisation.tr("SUCCESS: Previous state restored (Undo).", "SUCCES : Etat precedent restaure (Undo)."), false);
} else {
setStatus(state, X1Localisation.tr("ERR: Undo restoration failed.", "ERR : Echec restauration Undo."), true);
}
}
public static void executerExportPressePapiers(X1RefitState state) {
if (state == null) return;
String raw = "";
if ("ARCHIVE".equals(state.leftSourceMode)) {
String fName = state.getSelectedArchiveFile();
if (!fName.isEmpty() && Global.getSettings().fileExistsInCommon(fName)) {
try { raw = Global.getSettings().readTextFileFromCommon(fName); } catch (Throwable ignored) {}
}
} else if (state.leftShip != null) {
raw = X1MecaniqueExport.serialiserAvecFiltres(
state.leftShip, "",
state.filterWeapons, state.filterHullmods, state.filterSMods,
state.filterFighters, state.filterGroups, state.filterImplants, state.filterAlterations
);
}
if (raw == null || raw.trim().isEmpty()) {
setStatus(state, X1Localisation.tr("ERR: Nothing to export.", "ERR : Rien a exporter."), true);
return;
}
try {
String token = Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
if (token == null || token.isEmpty()) {
setStatus(state, X1Localisation.tr("ERR: Encoding failed.", "ERR : Echec encodage."), true);
return;
}
StringSelection sel = new StringSelection(token);
Toolkit.getDefaultToolkit().getSystemClipboard().setContents(sel, sel);
setStatus(state, X1Localisation.tr("SUCCESS: Build copied to clipboard!", "SUCCES : Build copie dans le presse-papiers !"), false);
} catch (Throwable t) {
setStatus(state, X1Localisation.tr("ERR: Export failed -> ", "ERR : Echec export -> ") + t.getMessage(), true);
}
}
public static void executerImportPressePapiers(X1RefitState state) {
if (state == null) return;
String clip = "";
try {
Object data = Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
if (data != null) clip = data.toString().trim();
} catch (Throwable ignored) {}
if (clip.isEmpty()) {
setStatus(state, X1Localisation.tr("ERR: Empty clipboard.", "ERR : Presse-papiers vide."), true);
return;
}
String decoded = "";
try {
byte[] bytes = Base64.getDecoder().decode(clip);
decoded = new String(bytes, StandardCharsets.UTF_8);
} catch (Throwable ignored) {}
if (decoded.isEmpty() || !decoded.contains("HULL_ID:")) {
setStatus(state, X1Localisation.tr("ERR: Invalid build code.", "ERR : Code de build invalide."), true);
return;
}
int freeIdx = 0;
for (int i = 0; i < 100; i++) {
String cand = "exchangerefit_import_" + i + ".txt";
if (!Global.getSettings().fileExistsInCommon(cand)) {
freeIdx = i;
break;
}
try {
String existing = Global.getSettings().readTextFileFromCommon(cand);
if (existing == null || existing.trim().isEmpty()) {
freeIdx = i;
break;
}
} catch (Throwable ignored) {}
}
String impName = "exchangerefit_import_" + freeIdx + ".txt";
try {
Global.getSettings().writeTextFileToCommon(impName, decoded);
rafraichirListeArchives(state);
int idx = state.archiveFiles.indexOf(impName);
if (idx != -1) {
state.selectedArchiveIndex = idx;
state.leftSourceMode = "ARCHIVE";
}
setStatus(state, X1Localisation.tr("SUCCESS: Build imported from clipboard!", "SUCCES : Build importe depuis le presse-papiers !"), false);
} catch (Throwable t) {
setStatus(state, X1Localisation.tr("ERR: Import failed -> ", "ERR : Echec import -> ") + t.getMessage(), true);
}
}
public static void appliquerTagSurArchive(X1RefitState state) {
if (state == null) return;
String targetFile = "";
if ("ARCHIVE".equals(state.rightTargetMode) && !state.getRightArchiveFile().isEmpty()) {
targetFile = state.getRightArchiveFile();
} else if ("ARCHIVE".equals(state.leftSourceMode) && !state.getSelectedArchiveFile().isEmpty()) {
targetFile = state.getSelectedArchiveFile();
}
if (targetFile.isEmpty() || !Global.getSettings().fileExistsInCommon(targetFile)) {
setStatus(state, X1Localisation.tr("ERR: No archive selected to tag.", "ERR : Aucune archive selectionnee pour tagger."), true);
return;
}
String newTag = state.customArchiveTag != null ? state.customArchiveTag.trim() : "";
if (dupliquerFichierArchive(targetFile, targetFile, newTag)) {
rafraichirListeArchives(state);
setStatus(state, X1Localisation.tr("SUCCESS: Archive tag updated!", "SUCCES : Tag de l'archive mis a jour !"), false);
} else {
setStatus(state, X1Localisation.tr("ERR: Failed to update archive tag.", "ERR : Echec mise a jour tag."), true);
}
}
private static boolean dupliquerFichierArchive(String srcFile, String dstFile, String customTag) {
try {
if (!Global.getSettings().fileExistsInCommon(srcFile)) return false;
String raw = Global.getSettings().readTextFileFromCommon(srcFile);
if (raw == null || raw.trim().isEmpty()) return false;
String[] lines = raw.replace("\r", "").split("\n");
StringBuilder sb = new StringBuilder();
boolean tagWritten = false;
String escapedTag = (customTag != null && !customTag.isEmpty()) ? X1MecaniqueExport.echapperValeur(customTag) : "";
for (int i = 0; i < lines.length; i++) {
String l = lines[i];
if (l.startsWith("METADATA_TAG:")) {
if (!escapedTag.isEmpty() && !tagWritten) {
sb.append("METADATA_TAG:").append(escapedTag).append("\n");
tagWritten = true;
}
continue;
}
sb.append(l).append("\n");
if (l.startsWith("METADATA_REALTIME:") && !escapedTag.isEmpty() && !tagWritten) {
sb.append("METADATA_TAG:").append(escapedTag).append("\n");
tagWritten = true;
}
}
if (!escapedTag.isEmpty() && !tagWritten) {
sb.insert(0, "METADATA_TAG:" + escapedTag + "\n");
}
Global.getSettings().writeTextFileToCommon(dstFile, sb.toString());
return true;
} catch (Throwable t) {
return false;
}
}
}