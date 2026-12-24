package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.loading.WeaponGroupSpec;
import com.fs.starfarer.api.loading.WeaponGroupType;
import java.util.List;

public class X1LigneParser {

    public static String traiterLigneImport(String line, ShipVariantAPI v, CargoAPI soute, String currentSlot, int wingIdx,
                                           boolean parseW, boolean parseH, boolean parseS, boolean parseT, boolean parseF,
                                           List elementsManquants) {
        try {
            if (line == null || line.isEmpty() || v == null) return currentSlot;

            if (line.startsWith("ARME_SLOT:")) {
                return line.substring(10).trim();
            }

            if (line.startsWith("ARME_ID:") && parseW) {
                String weaponId = line.substring(8).trim();
                if (!currentSlot.isEmpty() && weaponId != null && !weaponId.isEmpty()) {
                    if (X1ModChecker.existeDansJeu(weaponId, X1ModChecker.TYPE_WEAPON) && v.getHullSpec().getWeaponSlotAPI(currentSlot) != null) {
                        if (soute != null && soute.getNumWeapons(weaponId) > 0) {
                            v.clearSlot(currentSlot);
                            v.addWeapon(currentSlot, weaponId);
                            soute.removeWeapons(weaponId, 1);
                        } else if (elementsManquants != null) {
                            elementsManquants.add("Weapon: " + weaponId + " [" + currentSlot + "]");
                        }
                    } else if (elementsManquants != null) {
                        elementsManquants.add("Missing Mod Weapon: " + weaponId + " [" + currentSlot + "]");
                    }
                }
                return "";
            }

            if (line.startsWith("FLUX_CAPACITORS:") && parseH) {
                v.setNumFluxCapacitors(Integer.parseInt(line.substring(16).trim()));
                return currentSlot;
            }
            if (line.startsWith("FLUX_CAPS:") && parseH) {
                v.setNumFluxCapacitors(Integer.parseInt(line.substring(10).trim()));
                return currentSlot;
            }
            if (line.startsWith("FLUX_VENTS:") && parseH) {
                v.setNumFluxVents(Integer.parseInt(line.substring(11).trim()));
                return currentSlot;
            }

            if (line.startsWith("HULLMOD:") && parseH) {
                String modId = line.substring(8).trim();
                if (modId != null && !modId.isEmpty() && !modId.equals("progsmod_xptracker") && X1ModChecker.existeDansJeu(modId, X1ModChecker.TYPE_HULLMOD)) {
                    if (modId.startsWith("aitweaks_")) {
                        if (!v.getHullMods().contains(modId)) v.addMod(modId);
                        return currentSlot;
                    }
                    boolean connu = true;
                    if (Global.getSector() != null && Global.getSector().getPlayerFaction() != null) {
                        connu = Global.getSector().getPlayerFaction().getKnownHullMods().contains(modId);
                    }
                    if (connu && !v.getHullMods().contains(modId)) {
                        v.addMod(modId);
                    } else if (!connu && elementsManquants != null) {
                        elementsManquants.add("Unknown Hullmod Plan: " + modId);
                    }
                }
                return currentSlot;
            }

            if (line.startsWith("AITWEAKS_MOD:") && parseT) {
                String aiModId = line.substring(13).trim();
                if (aiModId != null && !aiModId.isEmpty() && X1ModChecker.existeDansJeu(aiModId, X1ModChecker.TYPE_HULLMOD)) {
                    if (!v.getHullMods().contains(aiModId)) v.addMod(aiModId);
                }
                return currentSlot;
            }

            if (line.startsWith("S_HULLMOD:") && parseS) {
                if (!X1Plugin.HAS_PROG_SMODS) {
                    String modId = line.substring(10).trim();
                    if (modId != null && !modId.isEmpty() && !modId.equals("progsmod_xptracker") && X1ModChecker.existeDansJeu(modId, X1ModChecker.TYPE_HULLMOD)) {
                        v.addPermaMod(modId, true);
                    }
                }
                return currentSlot;
            }

            if ((line.startsWith("FIGHTER_WING:") || line.startsWith("WING:")) && parseF) {
                String wingId = line.startsWith("FIGHTER_WING:") ? line.substring(13).trim() : line.substring(5).trim();
                if (wingId != null && !wingId.isEmpty() && X1ModChecker.existeDansJeu(wingId, X1ModChecker.TYPE_FIGHTER)) {
                    if (wingIdx < v.getHullSpec().getFighterBays()) {
                        if (soute != null && soute.getNumFighters(wingId) > 0) {
                            v.setWingId(wingIdx, wingId);
                            soute.removeFighters(wingId, 1);
                        } else if (elementsManquants != null) {
                            elementsManquants.add("Fighter Wing: " + wingId);
                        }
                    }
                }
                return currentSlot;
            }

            if (line.startsWith("AGC_TAG:") && parseT) {
                String tagId = line.substring(8).trim();
                if (tagId != null && !tagId.isEmpty()) v.addTag(tagId);
                return currentSlot;
            }

        } catch (Throwable t) {}
        return currentSlot;
    }

    public static void appliquerGroupeArmes(String rawGroupLine, ShipVariantAPI v) {
        if (rawGroupLine == null || v == null) return;
        try {
            String[] p = rawGroupLine.split("\\|");
            if (p.length < 4) return;
            int targetIdx = 0;
            try { targetIdx = Integer.parseInt(p[0].trim()); } catch (Throwable t) {}
            while (v.getWeaponGroups().size() < targetIdx && v.getWeaponGroups().size() < 7) {
                v.addWeaponGroup(new WeaponGroupSpec());
            }
            WeaponGroupSpec wg = new WeaponGroupSpec();
            if ("ALTERNATING".equalsIgnoreCase(p[1].trim())) wg.setType(WeaponGroupType.ALTERNATING);
            else wg.setType(WeaponGroupType.LINKED);
            wg.setAutofireOnByDefault("true".equalsIgnoreCase(p[2].trim()));
            String[] slots = p[3].split(",");
            for (int i = 0; i < slots.length; i++) {
                String sId = slots[i].trim();
                if (!sId.isEmpty() && v.getWeaponId(sId) != null) wg.addSlot(sId);
            }
            if (v.getWeaponGroups().size() < 7) {
                v.addWeaponGroup(wg);
            }
        } catch (Throwable t) {}
    }
}
