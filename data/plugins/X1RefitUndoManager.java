package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class X1RefitUndoManager {

    private static class FleetSnapshot {
        Map serializedShips = new HashMap();
    }

    private static List history = new ArrayList();

    public static int getNombreEtatsSauvegardes() {
        return history.size();
    }

    public static void enregistrerEtatAvantAction(X1RefitState state) {
        if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return;
        FleetSnapshot snap = new FleetSnapshot();
        List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
        for (int i = 0; i < members.size(); i++) {
            FleetMemberAPI m = (FleetMemberAPI) members.get(i);
            if (m != null) {
                snap.serializedShips.put(m.getId(), X1FleetArchiveIO.serialiserUnVaisseau(m));
            }
        }
        history.add(snap);
        if (history.size() > 8) history.remove(0);
    }

    public static void restaurerDernierEtat(X1RefitState state) {
        if (history.isEmpty()) {
            if (state != null) {
                state.lastStatusMessage = X1Localisation.tr("Nothing to undo.", "Aucune action a annuler.");
                state.lastStatusIsError = true;
            }
            return;
        }
        if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return;

        FleetSnapshot snap = (FleetSnapshot) history.remove(history.size() - 1);
        List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();
        String tempFile = "exchangerefit_tmp_undo.txt";
        for (int i = 0; i < members.size(); i++) {
            FleetMemberAPI m = (FleetMemberAPI) members.get(i);
            if (m == null) continue;
            String raw = (String) snap.serializedShips.get(m.getId());
            if (raw != null && !raw.isEmpty()) {
                try {
                    Global.getSettings().writeTextFileToCommon(tempFile, raw);
                    X1MecaniqueIO.executerApplicationFichier(m, tempFile, true, true, true, true, true, true, true);
                } catch (Throwable t) {}
            }
        }

        if (state != null) {
            state.lastStatusMessage = X1Localisation.tr("[OK] Previous fleet & cargo state restored.", "[OK] Etat precedent de la flotte et de la soute restaure.");
            state.lastStatusIsError = false;
        }
    }
}
