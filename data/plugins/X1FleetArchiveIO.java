package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class X1FleetArchiveIO {

    public static final String AUTO_BACKUP_FILE = "exchangerefit_fleet_autobackup.txt";

    public static String getNomFichierFlotte(int slot) {
        return "exchangerefit_fleet_slot" + slot + ".txt";
    }

    public static boolean estSlotFlotteOccupe(int slot) {
        String fName = getNomFichierFlotte(slot);
        if (!Global.getSettings().fileExistsInCommon(fName)) return false;
        try {
            String raw = Global.getSettings().readTextFileFromCommon(fName);
            return raw != null && !extraireBlocsVaisseaux(raw).isEmpty();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static int trouverPremierSlotFlotteLibre() {
        for (int s = 1; s <= 13; s++) {
            if (!estSlotFlotteOccupe(s)) return s;
        }
        return 1;
    }

    public static int trouverArchiveFlotteIdentique(X1RefitState state) {
        String srcSig = calculerSignatureFlotteSource(state);
        if (srcSig.isEmpty()) return -1;
        for (int s = 1; s <= 13; s++) {
            if (!estSlotFlotteOccupe(s)) continue;
            if ("FLEET_ARCHIVE".equals(state.leftSourceMode) && state.leftFleetArchiveSlot == s) continue;
            String slotSig = calculerSignatureSlotFlotte(s);
            if (!slotSig.isEmpty() && srcSig.equals(slotSig)) {
                return s;
            }
        }
        return -1;
    }

    private static String calculerSignatureFlotteSource(X1RefitState state) {
        if (state != null && "FLEET_ARCHIVE".equals(state.leftSourceMode)) {
            return calculerSignatureSlotFlotte(state.leftFleetArchiveSlot);
        }
        if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return "";
        List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
        if (members == null || members.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < members.size(); i++) {
            FleetMemberAPI m = (FleetMemberAPI) members.get(i);
            if (m == null || m.getVariant() == null) continue;
            sb.append(normaliserBlocVaisseau(serialiserUnVaisseau(m))).append("||");
        }
        return sb.toString();
    }

    private static String calculerSignatureSlotFlotte(int slot) {
        String fName = getNomFichierFlotte(slot);
        if (!Global.getSettings().fileExistsInCommon(fName)) return "";
        try {
            String raw = Global.getSettings().readTextFileFromCommon(fName);
            List blocks = extraireBlocsVaisseaux(raw);
            if (blocks.isEmpty()) return "";
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < blocks.size(); i++) {
                sb.append(normaliserBlocVaisseau((String) blocks.get(i))).append("||");
            }
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    private static String normaliserBlocVaisseau(String rawBlock) {
        if (rawBlock == null) return "";
        String[] lines = rawBlock.replace("\r", "").split("\n");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            String l = lines[i].trim();
            if (l.isEmpty() || l.startsWith("METADATA_") || l.startsWith("CYCLE:") || l.startsWith("COMMANDER:")) {
                continue;
            }
            sb.append(l).append(";");
        }
        return sb.toString();
    }

    public static String sauvegarderFlotteDansSlot(int slot, X1RefitState state) {
        String fName = getNomFichierFlotte(slot);
        String saved = exporterFlotteVersFichier(fName, "FLEET SLOT #" + slot);
        if (saved.isEmpty()) {
            return X1Localisation.tr("[ERROR] Could not save fleet archive.", "[ERREUR] Impossible de sauvegarder l'archive flotte.");
        }
        return X1Localisation.trf("[OK] Active fleet saved into Fleet Slot [F%d].", "[OK] Flotte active sauvegardee dans le Slot Flotte [F%d].", Integer.valueOf(slot));
    }

    public static String dupliquerArchiveFlotte(int srcSlot, int dstSlot, X1RefitState state) {
        if (srcSlot == dstSlot) {
            return X1Localisation.tr("[ERROR] Source and target fleet slots are identical.", "[ERREUR] Les slots flotte source et cible sont identiques.");
        }
        String srcFile = getNomFichierFlotte(srcSlot);
        String dstFile = getNomFichierFlotte(dstSlot);
        if (!Global.getSettings().fileExistsInCommon(srcFile)) {
            return X1Localisation.trf("[ERROR] Source Fleet Slot [F%d] is empty.", "[ERREUR] Le Slot Flotte Source [F%d] est vide.", Integer.valueOf(srcSlot));
        }
        try {
            String raw = Global.getSettings().readTextFileFromCommon(srcFile);
            if (raw == null || raw.trim().isEmpty()) {
                return X1Localisation.trf("[ERROR] Source Fleet Slot [F%d] is empty.", "[ERREUR] Le Slot Flotte Source [F%d] est vide.", Integer.valueOf(srcSlot));
            }
            Global.getSettings().writeTextFileToCommon(dstFile, raw);
            return X1Localisation.trf("[OK] Fleet Archive [F%d] duplicated into [F%d].", "[OK] Archive Flotte [F%d] dupliquee vers [F%d].", Integer.valueOf(srcSlot), Integer.valueOf(dstSlot));
        } catch (Throwable t) {
            return X1Localisation.tr("[ERROR] Could not duplicate fleet archive.", "[ERREUR] Impossible de dupliquer l'archive flotte.");
        }
    }

    public static String chargerFlotteDepuisSlot(int slot, X1RefitState state) {
        String fName = getNomFichierFlotte(slot);
        if (!Global.getSettings().fileExistsInCommon(fName)) {
            return X1Localisation.trf("[ERROR] Fleet Slot [F%d] is empty.", "[ERREUR] Le Slot Flotte [F%d] est vide.", Integer.valueOf(slot));
        }
        int applied = appliquerFlotteDepuisFichier(fName, state);
        return X1Localisation.trf("[OK] Fleet Slot [F%d] applied onto %d matching ship(s).", "[OK] Slot Flotte [F%d] applique sur %d vaisseau(x) correspondant(s).", Integer.valueOf(slot), Integer.valueOf(applied));
    }

    public static String sauvegarderAutoBackupFlotte() {
        return exporterFlotteVersFichier(AUTO_BACKUP_FILE, "AUTO-BACKUP SECURITE");
    }

    public static String getInfosAutoBackup() {
        try {
            if (!Global.getSettings().fileExistsInCommon(AUTO_BACKUP_FILE)) return "";
            String raw = Global.getSettings().readTextFileFromCommon(AUTO_BACKUP_FILE);
            if (raw == null || raw.isEmpty()) return "";
            String[] lines = raw.replace("\r", "").split("\n");
            String cycle = "?", real = "", count = "?";
            for (int i = 0; i < Math.min(12, lines.length); i++) {
                String l = lines[i].trim();
                if (l.startsWith("FLEET_CYCLE:")) cycle = l.substring(12).trim();
                else if (l.startsWith("FLEET_REALTIME:")) real = l.substring(15).trim();
                else if (l.startsWith("FLEET_SHIP_COUNT:")) count = l.substring(17).trim();
            }
            return X1Localisation.trf("Cycle %s | %s (%s ships)", "Cycle %s | %s (%s vaisseaux)", cycle, real, count);
        } catch (Throwable t) {
            return "";
        }
    }

    public static String exporterFlotteVersFichier(String fileName, String tag) {
        if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return "";
        try {
            List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
            if (members == null || members.isEmpty()) return "";

            int cyc = Global.getSector().getClock() != null ? (int) Global.getSector().getClock().getCycle() : 206;
            String dateJeu = Global.getSector().getClock() != null
                    ? ("Cycle " + cyc + " - " + Global.getSector().getClock().getMonthString() + " " + Global.getSector().getClock().getDay())
                    : ("Cycle " + cyc);
            String horodatage = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date());
            String cmdName = (Global.getSector().getPlayerPerson() != null)
                    ? Global.getSector().getPlayerPerson().getNameString()
                    : "";

            StringBuilder sb = new StringBuilder();
            sb.append("FLEET_ARCHIVE_V1:true\n");
            sb.append("FLEET_TAG:").append(X1MecaniqueExport.echapperValeur(tag)).append("\n");
            sb.append("COMMANDER:").append(X1MecaniqueExport.echapperValeur(cmdName)).append("\n");
            sb.append("CYCLE:").append(X1MecaniqueExport.echapperValeur(dateJeu)).append("\n");
            sb.append("FLEET_CYCLE:").append(cyc).append("\n");
            sb.append("FLEET_DATE_JEU:").append(X1MecaniqueExport.echapperValeur(dateJeu)).append("\n");
            sb.append("FLEET_REALTIME:").append(horodatage).append("\n");
            sb.append("FLEET_SHIP_COUNT:").append(members.size()).append("\n");

            for (int i = 0; i < members.size(); i++) {
                FleetMemberAPI m = (FleetMemberAPI) members.get(i);
                if (m == null || m.getVariant() == null) continue;
                sb.append("=== SHIP_ENTRY_START:").append(i).append(" ===\n");
                sb.append(serialiserUnVaisseau(m));
                sb.append("=== SHIP_ENTRY_END ===\n");
            }

            Global.getSettings().writeTextFileToCommon(fileName, sb.toString());
            return fileName;
        } catch (Throwable t) {
            return "";
        }
    }

    public static String serialiserUnVaisseau(FleetMemberAPI member) {
        return X1MecaniqueExport.serialiserCompletPourFlotte(member, "");
    }
public static boolean remplacerVaisseauDansArchiveFlotte(String fleetFileName, int entryIndex, FleetMemberAPI updatedShip) {
if (fleetFileName == null || updatedShip == null || !Global.getSettings().fileExistsInCommon(fleetFileName)) return false;
try {
String raw = Global.getSettings().readTextFileFromCommon(fleetFileName);
String startMarker = "=== SHIP_ENTRY_START:" + entryIndex + " ===";
String endMarker = "=== SHIP_ENTRY_END ===";
int sPos = raw.indexOf(startMarker);
if (sPos == -1) return false;
int ePos = raw.indexOf(endMarker, sPos);
if (ePos == -1) return false;
String before = raw.substring(0, sPos + startMarker.length()) + "\n";
String after = raw.substring(ePos);
String updatedBlock = serialiserUnVaisseau(updatedShip);
Global.getSettings().writeTextFileToCommon(fleetFileName, before + updatedBlock + after);
return true;
} catch (Throwable t) {
return false;
}
}
public static int appliquerFlotteDepuisFichier(String fleetFileName, X1RefitState state) {
if (fleetFileName == null || !Global.getSettings().fileExistsInCommon(fleetFileName)) return 0;
if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return 0;
try {
String raw = Global.getSettings().readTextFileFromCommon(fleetFileName);
List blocks = extraireBlocsVaisseaux(raw);
List fleetMembers = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
List usedTargets = new ArrayList();
int appliedCount = 0;
for (int i = 0; i < blocks.size(); i++) {
String block = (String) blocks.get(i);
String hId = lireCleDansBloc(block, "HULL_ID:");
if (hId.isEmpty()) continue;
FleetMemberAPI target = null;
for (int j = 0; j < fleetMembers.size(); j++) {
FleetMemberAPI cand = (FleetMemberAPI) fleetMembers.get(j);
if (cand != null && !usedTargets.contains(cand) && hId.equals(cand.getHullSpec().getHullId())) {
if (state != null && state.estVaisseauVerrouille(cand.getId())) continue;
target = cand;
usedTargets.add(cand);
break;
}
}
if (target != null) {
String tempFile = "exchangerefit_tmp_fleet_apply.txt";
Global.getSettings().writeTextFileToCommon(tempFile, block);
X1MecaniqueIO.executerApplicationFichier(
target, tempFile,
state.filterWeapons, state.filterHullmods, state.filterSMods,
state.filterTags, state.filterFighters, state.filterGroups, state.filterOfficer,
state.filterImplants, state.filterAlterations
);
appliedCount++;
}
}
return appliedCount;
} catch (Throwable t) {
return 0;
}
}
public static List extraireBlocsVaisseaux(String raw) {
List list = new ArrayList();
if (raw == null) return list;
String[] parts = raw.split("=== SHIP_ENTRY_START:");
for (int i = 1; i < parts.length; i++) {
int nl = parts[i].indexOf("\n");
int end = parts[i].indexOf("=== SHIP_ENTRY_END ===");
if (nl != -1 && end != -1 && end > nl) {
list.add(parts[i].substring(nl + 1, end));
}
}
return list;
}
public static String lireCleDansBloc(String block, String key) {
if (block == null) return "";
String[] lines = block.replace("\r", "").split("\n");
for (int i = 0; i < lines.length; i++) {
String l = lines[i].trim();
if (l.startsWith(key)) return X1ArchiveMetaParser.unescape(l.substring(key.length()).trim());
}
return "";
}
public static void sauvegarderFlotteActive(int slot, X1RefitState state) {
String msg = sauvegarderFlotteDansSlot(slot, state);
if (state != null) state.fleetStatusMessage = msg;
}
public static void restaurerFlotteDepuisSlot(int slot, X1RefitState state) {
String msg = chargerFlotteDepuisSlot(slot, state);
if (state != null) state.fleetStatusMessage = msg;
}
public static void restaurerBackupAutoFlotte(X1RefitState state) {
if (!Global.getSettings().fileExistsInCommon(AUTO_BACKUP_FILE)) {
if (state != null) {
state.fleetStatusMessage = X1Localisation.tr("[ERROR] No auto-backup file found.", "[ERREUR] Aucune sauvegarde automatique trouvee.");
}
return;
}
int applied = appliquerFlotteDepuisFichier(AUTO_BACKUP_FILE, state);
if (state != null) {
state.fleetStatusMessage = X1Localisation.trf(
"[OK] Auto-backup restored onto %d ship(s).",
"[OK] Sauvegarde automatique restauree sur %d vaisseau(x).",
Integer.valueOf(applied)
);
}
}
public static void supprimerSlotFlotte(int slot, X1RefitState state) {
String fName = getNomFichierFlotte(slot);
try {
if (Global.getSettings().fileExistsInCommon(fName)) {
Global.getSettings().writeTextFileToCommon(fName, "");
if (state != null) {
state.fleetStatusMessage = X1Localisation.trf(
"[OK] Fleet Slot [F%d] cleared.",
"[OK] Slot Flotte [F%d] efface.",
Integer.valueOf(slot)
);
}
}
} catch (Throwable t) {
if (state != null) {
state.fleetStatusMessage = X1Localisation.tr("[ERROR] Could not clear fleet slot.", "[ERREUR] Impossible d'effacer le slot flotte.");
}
}
}
}
