package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

public class X1SModStripper {

    private static void log(TextPanelAPI tp, String msg, Color c) {
        if (tp != null) tp.addParagraph(msg, c);
    }

    public static void nettoyerVaisseauSMods(FleetMemberAPI member, TextPanelAPI textPanel, boolean wipeTotal) {
        if (member == null || member.getVariant() == null) {
            log(textPanel, "Error: Ship data is null.", Color.RED);
            return;
        }

        boolean enableSmodHandling = true;
        if (Global.getSector() != null && Global.getSector().getMemoryWithoutUpdate() != null) {
            if (Global.getSector().getMemoryWithoutUpdate().contains("$exchangerefit_hasProgSMods")) {
                enableSmodHandling = !Global.getSector().getMemoryWithoutUpdate().getBoolean("$exchangerefit_hasProgSMods");
            }
        }

        if (!enableSmodHandling) {
            log(textPanel, "!!! OPERATION DENIED !!!", Color.RED);
            log(textPanel, "S-Mod stripping disabled because Progressive S-Mods is active.", Color.YELLOW);
            return;
        }

        try {
            ShipVariantAPI variant = member.getVariant();
            List permanentMods = new ArrayList(variant.getPermaMods());
            List builtInMods = member.getHullSpec().getBuiltInMods();

            int countSMods = 0;
            for (int i = 0; i < permanentMods.size(); i++) {
                String modId = (String) permanentMods.get(i);
                if (builtInMods != null && builtInMods.contains(modId)) continue;
                if (variant.getSMods().contains(modId)) countSMods++;
            }

            if (countSMods == 0) {
                log(textPanel, "No player-installed S-Mods to process.", Color.YELLOW);
                return;
            }

            if (!wipeTotal) {
                int totalOpCostRequired = 0;
                for (int i = 0; i < permanentMods.size(); i++) {
                    String modId = (String) permanentMods.get(i);
                    if (builtInMods != null && builtInMods.contains(modId)) continue;
                    if (variant.getSMods().contains(modId)) {
                        totalOpCostRequired += X1SpecExtractor.getHullmodOpCost(modId, member);
                    }
                }

                MutableCharacterStatsAPI charStats = (Global.getSector() != null && Global.getSector().getPlayerPerson() != null)
                        ? Global.getSector().getPlayerPerson().getStats() : null;
                int currentUnusedOP = variant.getUnusedOP(charStats);

                if (currentUnusedOP < totalOpCostRequired) {
                    int manquant = totalOpCostRequired - currentUnusedOP;
                    log(textPanel, "!!! INSUFFICIENT ORDNANCE POINTS (" + manquant + " OP needed) !!!", Color.RED);
                    return;
                }
            }

            X1MecaniqueIO.sauvegarderBackupTemporaire(member);
            int countRefunded = 0;
            ArrayList details = new ArrayList();

            for (int i = 0; i < permanentMods.size(); i++) {
                String modId = (String) permanentMods.get(i);
                if (builtInMods != null && builtInMods.contains(modId)) continue;
                if (variant.getSMods().contains(modId)) {
                    HullModSpecAPI spec = Global.getSettings().getHullModSpec(modId);
                    if (spec != null) {
                        String origine = X1ModChecker.getNomModOrigine(modId, true);
                        int coutOP = X1SpecExtractor.getHullmodOpCost(modId, member);
                        details.add("   • " + spec.getDisplayName() + " [" + origine + "] (Cost: " + coutOP + " OP)");
                    }
                    if (wipeTotal) {
                        variant.removePermaMod(modId);
                        variant.removeMod(modId);
                    } else {
                        variant.removePermaMod(modId);
                        if (!variant.getHullMods().contains(modId)) variant.addMod(modId);
                    }
                    countRefunded++;
                }
            }

            if (countRefunded > 0) {
                if (Global.getSector() != null && Global.getSector().getPlayerPerson() != null) {
                    Global.getSector().getPlayerPerson().getStats().addStoryPoints(countRefunded);
                }
                member.updateStats();
                log(textPanel, "S-Mods processed: " + countRefunded + " refunded.", Color.GREEN);
                for (int i = 0; i < details.size(); i++) {
                    log(textPanel, (String) details.get(i), Color.WHITE);
                }
            }
        } catch (Throwable t) {
            log(textPanel, "Error: " + t.getMessage(), Color.RED);
        }
    }
}
