package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.CargoStackAPI;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.econ.SubmarketAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.ShieldAPI.ShieldType;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.WeaponAPI.AIHints;
import com.fs.starfarer.api.combat.WeaponAPI.WeaponSize;
import com.fs.starfarer.api.combat.WeaponAPI.WeaponType;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.Submarkets;
import com.fs.starfarer.api.loading.FighterWingSpecAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.loading.WeaponSlotAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class X1RefitAdvisorView {

    private static class SlotSuggestion {
        String slotId = "";
        String slotSizeStr = "";
        String slotTypeStr = "";
        String neededRole = "";
        WeaponSpecAPI bestWeapon = null;
        String sourceTag = "";
        float score = 0f;
    }

    private static class HullmodSuggestion {
        HullModSpecAPI spec = null;
        String reason = "";
        String sourceTag = "";
        float score = 0f;
    }

    private static class WingSuggestion {
        FighterWingSpecAPI spec = null;
        String sourceTag = "";
        String roleLabel = "";
        float score = 0f;
    }

    public static void afficherOngletConseiller(TooltipMakerAPI tp, X1RefitState state, FleetMemberAPI member, X1StructureArchive arc, float width) {
        if (tp == null) return;
        X1RefitTacticalAnalyzer.TacticalReport rep = X1RefitTacticalAnalyzer.analyserContexte(state);
        X1RefitTacticalAnalyzer.TacticalState cur = rep.currentState;
        if (cur == null) return;

        X1RefitInspectTabsHelper.ajouterTitreSectionAere(
                tp,
                X1Localisation.tr("TACTICAL BUILD ADVISOR: ", "CONSEILLER TACTIQUE DE BUILD : ") + cur.title,
                new Color(135, 255, 195),
                2f
        );

        String sub = X1Localisation.tr(
                "Analysis based on your Admiral skills, officer personality, AGC rules, known blueprints, cargo, unlearned chips, and colony storages.",
                "Analyse basee sur vos competences d'Amiral, l'officier, les regles AGC, les plans connus, la soute, les puces non apprises et vos entrepots."
        );
        tp.addPara(sub, Color.LIGHT_GRAY, 2f);

        afficherDiagnosticAmiralEtFlotte(tp, state, cur);
        afficherDiagnosticEquilibreArmement(tp, cur, member, arc);
        afficherRecommandationsArmesDisponibles(tp, cur, member, arc);
        if (cur.totalBays > 0) {
            afficherRecommandationsWingsDisponibles(tp, cur, member, arc);
        }
        afficherRecommandationsHullmodsDisponibles(tp, cur, member, arc);
        afficherConseilsOfficierEtAGC(tp, cur, member, arc);
        tp.addSpacer(8f);
    }

    private static void afficherDiagnosticAmiralEtFlotte(TooltipMakerAPI tp, X1RefitState state, X1RefitTacticalAnalyzer.TacticalState cur) {
        X1RefitInspectTabsHelper.ajouterTitreSectionAere(
                tp,
                X1Localisation.tr("1. ADMIRAL DOCTRINE & FLEET SYNERGY", "1. DOCTRINE D'AMIRAL & SYNERGIE DE FLOTTE"),
                new Color(235, 185, 255),
                6f
        );
        X1TacticalAuditReport.PlayerSkillAudit pa = X1RefitTacticalAnalyzer.auditerCompetencesJoueur(state);
        String pLine = X1Localisation.tr("Detected Admiral Profile: ", "Profil d'Amiral Detecte : ") + pa.detectedPlaystyle
                + " (Niv." + pa.playerLevel + "  |  Combat " + pa.combatPts + " / Lead " + pa.leadershipPts
                + " / Tech " + pa.technologyPts + " / Ind " + pa.industryPts + ")";
        LabelAPI lbl = tp.addPara(pLine, Color.WHITE, 2f);
        lbl.setHighlight(new String[]{pa.detectedPlaystyle});
        lbl.setHighlightColors(new Color[]{new Color(235, 185, 255)});

        PersonAPI player = (Global.getSector() != null) ? Global.getSector().getPlayerPerson() : null;
        if (player != null && player.getStats() != null) {
            List conseilsDoctrine = new ArrayList();
            if (aCompetence(player, "wolfpack_tactics") && (cur.hullSize == HullSize.FRIGATE || cur.hullSize == HullSize.DESTROYER)) {
                conseilsDoctrine.add(X1Localisation.tr(
                        "[Wolfpack Tactics Active] Assign an Aggressive/Reckless officer to maximize +20% damage vs larger ships.",
                        "[Wolfpack Tactics Actif] Assigne un officier Agressif/Temeraire pour maximiser le bonus de degats contre les gros vaisseaux."
                ));
            }
            if (aCompetence(player, "carrier_group") || aCompetence(player, "fighter_uplink")) {
                if (cur.totalBays > 0) {
                    conseilsDoctrine.add(X1Localisation.tr(
                            "[Carrier Doctrine Active] Your fighter wings get boosted replacement rate and combat stats on this hull.",
                            "[Doctrine Aeronavale Active] Tes escadrilles beneficient d'un refit accelere et de bonus de combat sur cette coque."
                    ));
                } else {
                    conseilsDoctrine.add(X1Localisation.tr(
                            "[Carrier Doctrine Active] Consider Converted Hangar if you need fighter/interceptor screen on this cruiser/capital.",
                            "[Doctrine Aeronavale Active] Envisage Converted Hangar si tu veux ajouter un ecran d'intercepteurs sur ce croiseur/capital."
                    ));
                }
            }
            if (aCompetence(player, "flux_regulation")) {
                conseilsDoctrine.add(X1Localisation.tr(
                        "[Flux Regulation Active] Extra +10% flux dissipation and capacity allows heavier sustained firepower.",
                        "[Flux Regulation Actif] Le bonus de +10% dissipation et capacite permet d'installer un armement plus gourmand en flux."
                ));
            }
            if (aCompetence(player, "cybernetic_augmentation") || aCompetence(player, "neural_link")) {
                conseilsDoctrine.add(X1Localisation.tr(
                        "[Neural / Cybernetic Doctrine] Prioritize elite officers or Neural Integrator on flagship-grade hulls.",
                        "[Doctrine Neurale / Cybernetique] Priorise des officiers d'elite ou Neural Integrator sur tes coques maitresses."
                ));
            }
            if (aCompetence(player, "tactical_drills") || aCompetence(player, "coordinated_maneuvers")) {
                conseilsDoctrine.add(X1Localisation.tr(
                        "[Fleet Coordination] Ensure at least 1-2 fast frigates/destroyers in fleet to capture nav buoys for +10% top speed.",
                        "[Coordination de Flotte] Garde 1 a 2 fregates/destroyers rapides dans la flotte pour capturer les balises nav (+10% vitesse)."
                ));
            }
            if (conseilsDoctrine.isEmpty()) {
                conseilsDoctrine.add(X1Localisation.tr(
                        "Balanced Admiral tree: adapt hullmods to the officer's personality and keep OP focused on vents + primary weapons.",
                        "Arbre d'Amiral polyvalent : adapte les hullmods a la personnalite de l'officier et priorise les vents + armes principales."
                ));
            }
            for (int i = 0; i < conseilsDoctrine.size(); i++) {
                tp.addPara("  • " + String.valueOf(conseilsDoctrine.get(i)), new Color(210, 235, 255), 1f);
            }
        }
    }

    private static boolean aCompetence(PersonAPI p, String skillId) {
        if (p == null || p.getStats() == null) return false;
        try {
            return p.getStats().getSkillLevel(skillId) > 0f;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void afficherDiagnosticEquilibreArmement(TooltipMakerAPI tp, X1RefitTacticalAnalyzer.TacticalState cur, FleetMemberAPI member, X1StructureArchive arc) {
        X1RefitInspectTabsHelper.ajouterTitreSectionAere(
                tp,
                X1Localisation.tr("2. FIREPOWER, FLUX & DEFENSE BALANCE", "2. EQUILIBRE PUISSANCE DE FEU, FLUX & DEFENSE"),
                new Color(255, 210, 115),
                6f
        );
        List notes = new ArrayList();
        int totalDmg = Math.max(1, cur.modKinDps + cur.modHeDps + cur.modEnDps + cur.modFragDps + cur.wingModDps);
        float kinRatio = (cur.modKinDps + cur.wingKinDps) / (float) totalDmg;
        float heRatio = (cur.modHeDps + cur.wingHeDps) / (float) totalDmg;
        float enRatio = (cur.modEnDps + cur.wingEnDps) / (float) totalDmg;

        if (cur.modTotalDps <= 0 && cur.wingModDps <= 0) {
            notes.add(X1Localisation.tr(
                    "[CRITICAL] No weapons or fighter wings fitted yet. Start by filling large/medium mounts with primary Kinetic + HE weapons.",
                    "[CRITIQUE] Aucune arme ni escadrille equipee. Commence par remplir les emplacements larges/moyens avec des armes Cinetiques + HE."
));
} else {
if (kinRatio < 0.25f && enRatio < 0.45f) {
notes.add(X1Localisation.tr(
"[Anti-Shield Gap] Kinetic DPS is low (" + Math.round(kinRatio * 100f) + "%). Add Railguns, Autocannons, Needlers, or Sabot missiles to strip shields.",
"[Manque Anti-Bouclier] Le DPS Cinetique est faible (" + Math.round(kinRatio * 100f) + "%). Ajoute Railguns, Autocannons, Needlers ou missiles Sabot."
));
}
if (heRatio < 0.22f && enRatio < 0.45f) {
notes.add(X1Localisation.tr(
"[Anti-Armor Gap] High-Explosive DPS is low (" + Math.round(heRatio * 100f) + "%). Add Hellbore, Hephaestus, Heavy Mauler, or Reaper/Atropos torpedoes.",
"[Manque Anti-Blindage] Le DPS Haut Explosif est faible (" + Math.round(heRatio * 100f) + "%). Ajoute Hellbore, Hephaestus, Heavy Mauler ou torpilles Reaper."
));
}
if (kinRatio >= 0.30f && heRatio >= 0.25f) {
notes.add(X1Localisation.tr(
"[Optimal Synergy] Strong Kinetic (" + Math.round(kinRatio * 100f) + "%) + HE (" + Math.round(heRatio * 100f) + "%) pairing for both shields and armor.",
"[Synergie Optimale] Excellent duo Cinetique (" + Math.round(kinRatio * 100f) + "%) + HE (" + Math.round(heRatio * 100f) + "%) contre boucliers et blindage."
));
}
}
if (cur.modWeaponFlux > 0 && cur.modFluxDiss > 0) {
float loadRatio = (float) cur.modWeaponFlux / (float) cur.modFluxDiss;
if (loadRatio > 1.35f) {
notes.add(X1Localisation.tr(
"[Flux Overload Risk] Weapon flux (" + cur.modWeaponFlux + "/s) exceeds dissipation (" + cur.modFluxDiss + "/s) by " + Math.round((loadRatio - 1f) * 100f) + "%. Max out Flux Vents or add Flux Distributor.",
"[Risque Surcharge Flux] Le flux des armes (" + cur.modWeaponFlux + "/s) depasse la dissipation (" + cur.modFluxDiss + "/s) de " + Math.round((loadRatio - 1f) * 100f) + "%. Maximise les Vents ou ajoute Flux Distributor."
));
} else if (loadRatio < 0.70f && cur.opMax - cur.opUsed >= 10) {
notes.add(X1Localisation.tr(
"[Spare Flux Headroom] You have unused flux dissipation (" + cur.modFluxDiss + "/s vs " + cur.modWeaponFlux + "/s) and " + (cur.opMax - cur.opUsed) + " OP left for heavier weapons or capacitors.",
"[Marge de Flux Disponible] Tu as de la dissipation libre (" + cur.modFluxDiss + "/s vs " + cur.modWeaponFlux + "/s) et " + (cur.opMax - cur.opUsed) + " OP libres pour des armes plus lourdes."
));
}
}
if (cur.pdCount == 0 && cur.hullSize != HullSize.FRIGATE) {
notes.add(X1Localisation.tr(
"[Point Defense Missing] Fit at least 1-2 Vulcan Cannons, LR PD Lasers, or Flak Cannons on rear/flank small slots to intercept missiles.",
"[Defense Point Absente] Installe 1 a 2 Vulcan Cannons, LR PD Lasers ou Flak Cannons sur les petits slots lateraux/arriere contre les missiles."
));
}
if (cur.totalBays > 0 && cur.wingCount < cur.totalBays) {
notes.add(X1Localisation.tr(
"[Empty Fighter Bays] " + (cur.totalBays - cur.wingCount) + " bay(s) empty! Check Section 4 below for available fighter wings.",
"[Baies de Chasseurs Vides] " + (cur.totalBays - cur.wingCount) + " baie(s) vide(s) ! Consulte la Section 4 ci-dessous pour les escadrilles disponibles."
));
}
for (int i = 0; i < notes.size(); i++) {
String n = String.valueOf(notes.get(i));
Color c = n.startsWith("[CRITICAL]") || n.startsWith("[CRITIQUE]") || n.contains("Risk") || n.contains("Risque")
? new Color(255, 135, 115)
: (n.contains("Optimal") ? Color.GREEN : Color.WHITE);
tp.addPara("  • " + n, c, 2f);
}
}
    private static void scannerCargoPourItems(CargoAPI cargo, String lieuTag, Map weaponsOut, Map wingsOut, Map hullmodsOut) {
        if (cargo == null) return;
        try {
            if (weaponsOut != null && cargo.getWeapons() != null) {
                for (String wId : cargo.getWeapons()) {
                    int qty = cargo.getNumWeapons(wId);
                    if (qty > 0 && !weaponsOut.containsKey(wId)) {
                        weaponsOut.put(wId, lieuTag + " x" + qty);
                    }
                }
            }
            if (wingsOut != null && cargo.getFighters() != null) {
                for (String fId : cargo.getFighters()) {
                    int qty = cargo.getNumFighters(fId);
                    if (qty > 0 && !wingsOut.containsKey(fId)) {
                        wingsOut.put(fId, lieuTag + " x" + qty);
                    }
                }
            }
            List stacks = cargo.getStacksCopy();
            if (stacks != null) {
                for (int i = 0; i < stacks.size(); i++) {
                    CargoStackAPI st = (CargoStackAPI) stacks.get(i);
                    if (st == null || st.getSize() <= 0f) continue;
                    SpecialItemData sid = st.getSpecialDataIfSpecial();
                    if (sid == null || sid.getId() == null || sid.getData() == null) continue;
                    String itemId = sid.getId();
                    String paramId = sid.getData();
                    if (paramId.isEmpty()) continue;

                    if ("fighter_bp".equals(itemId) && wingsOut != null && !wingsOut.containsKey(paramId)) {
                        wingsOut.put(paramId, X1Localisation.tr("Unlearned Chip: ", "Puce Plan: ") + lieuTag);
                    } else if ("fighter_lpc".equals(itemId) && wingsOut != null && !wingsOut.containsKey(paramId)) {
                        wingsOut.put(paramId, lieuTag + " x" + (int) st.getSize());
                    } else if ("weapon_bp".equals(itemId) && weaponsOut != null && !weaponsOut.containsKey(paramId)) {
                        weaponsOut.put(paramId, X1Localisation.tr("Unlearned Chip: ", "Puce Plan: ") + lieuTag);
                    } else if ("modspec".equals(itemId) && hullmodsOut != null && !hullmodsOut.containsKey(paramId)) {
                        hullmodsOut.put(paramId, X1Localisation.tr("Unlearned Modspec: ", "Modspec: ") + lieuTag);
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private static void scannerEntrepotsSecteur(Map weaponsOut, Map wingsOut, Map hullmodsOut) {
        if (Global.getSector() == null || Global.getSector().getEconomy() == null) return;
        try {
            List markets = Global.getSector().getEconomy().getMarketsCopy();
            if (markets == null) return;
            for (int i = 0; i < markets.size(); i++) {
                MarketAPI m = (MarketAPI) markets.get(i);
                if (m == null) continue;
                SubmarketAPI storage = m.getSubmarket(Submarkets.SUBMARKET_STORAGE);
                if (storage == null || storage.getCargo() == null) continue;
                if (storage.getCargo().isEmpty()) continue;
                String mName = m.getName() != null ? m.getName() : "Storage";
                String tag = X1Localisation.tr("Storage (", "Entrepot (") + mName + ")";
                scannerCargoPourItems(storage.getCargo(), tag, weaponsOut, wingsOut, hullmodsOut);
            }
        } catch (Throwable ignored) {}
    }

    private static Map collecterInventaireArmesDisponibles() {
        Map map = new HashMap();
        FactionAPI pf = (Global.getSector() != null) ? Global.getSector().getPlayerFaction() : null;
        if (pf != null && pf.getKnownWeapons() != null) {
            for (String wId : pf.getKnownWeapons()) {
                map.put(wId, X1Localisation.tr("Blueprint", "Plan Connu"));
            }
        }
        CampaignFleetAPI fleet = (Global.getSector() != null) ? Global.getSector().getPlayerFleet() : null;
        if (fleet != null && fleet.getCargo() != null) {
            scannerCargoPourItems(fleet.getCargo(), X1Localisation.tr("Cargo", "Soute"), map, null, null);
        }
        scannerEntrepotsSecteur(map, null, null);
        return map;
    }

    private static Map collecterInventaireWingsDisponibles() {
        Map map = new HashMap();
        FactionAPI pf = (Global.getSector() != null) ? Global.getSector().getPlayerFaction() : null;
        if (pf != null && pf.getKnownFighters() != null) {
            for (String fId : pf.getKnownFighters()) {
                map.put(fId, X1Localisation.tr("Blueprint", "Plan Connu"));
            }
        }
        CampaignFleetAPI fleet = (Global.getSector() != null) ? Global.getSector().getPlayerFleet() : null;
        if (fleet != null && fleet.getCargo() != null) {
            scannerCargoPourItems(fleet.getCargo(), X1Localisation.tr("Cargo", "Soute"), null, map, null);
        }
        scannerEntrepotsSecteur(null, map, null);
        return map;
    }

    private static Map collecterHullmodsDisponibles() {
        Map map = new HashMap();
        FactionAPI pf = (Global.getSector() != null) ? Global.getSector().getPlayerFaction() : null;
        if (pf != null && pf.getKnownHullMods() != null) {
            for (String hmId : pf.getKnownHullMods()) {
                map.put(hmId, X1Localisation.tr("Known", "Connu"));
            }
        }
        try {
            List all = Global.getSettings().getAllHullModSpecs();
            if (all != null) {
                for (int i = 0; i < all.size(); i++) {
                    HullModSpecAPI hm = (HullModSpecAPI) all.get(i);
                    if (hm != null && hm.isAlwaysUnlocked() && !map.containsKey(hm.getId())) {
                        map.put(hm.getId(), X1Localisation.tr("Standard", "Standard"));
                    }
                }
            }
        } catch (Throwable ignored) {}
        CampaignFleetAPI fleet = (Global.getSector() != null) ? Global.getSector().getPlayerFleet() : null;
        if (fleet != null && fleet.getCargo() != null) {
            scannerCargoPourItems(fleet.getCargo(), X1Localisation.tr("Cargo", "Soute"), null, null, map);
        }
        scannerEntrepotsSecteur(null, null, map);
        return map;
    }

    private static void afficherRecommandationsArmesDisponibles(TooltipMakerAPI tp, X1RefitTacticalAnalyzer.TacticalState cur, FleetMemberAPI member, X1StructureArchive arc) {
        X1RefitInspectTabsHelper.ajouterTitreSectionAere(
                tp,
                X1Localisation.tr("3. RECOMMENDED WEAPONS (BLUEPRINTS / CARGO / STORAGE)", "3. ARMES RECOMMANDEES (PLANS / SOUTE / ENTREPOTS)"),
                new Color(115, 225, 255),
                6f
        );
        ShipHullSpecAPI hs = (!cur.hullId.isEmpty() && X1ModChecker.existeDansJeu(cur.hullId, X1ModChecker.TYPE_HULL))
                ? Global.getSettings().getHullSpec(cur.hullId) : null;
        if (hs == null) {
            tp.addPara(X1Localisation.tr("Hull specification unavailable.", "Specifications de coque indisponibles."), Color.GRAY, 2f);
            return;
        }

        Map fitted = new HashMap();
        if (member != null && member.getVariant() != null) {
            for (String sId : member.getVariant().getFittedWeaponSlots()) {
                fitted.put(sId, member.getVariant().getWeaponId(sId));
            }
        } else if (arc != null && arc.armes != null) {
            fitted.putAll(arc.armes);
        }

        Map availWeapons = collecterInventaireArmesDisponibles();
        if (availWeapons.isEmpty()) {
            tp.addPara(X1Localisation.tr("No weapons found in blueprints, cargo, or storages.", "Aucune arme trouvee dans les plans, la soute ou les entrepots."), Color.GRAY, 2f);
            return;
        }

        boolean needKinetic = cur.modKinDps <= cur.modHeDps;
        boolean needPD = cur.pdCount < 2 && cur.hullSize != HullSize.FRIGATE;
        int targetRange = cur.weightedRange > 0 ? cur.weightedRange : (cur.hullSize == HullSize.FRIGATE ? 550 : 850);

        List slots = hs.getAllWeaponSlotsCopy();
        List suggestions = new ArrayList();

        for (int i = 0; i < slots.size(); i++) {
            WeaponSlotAPI slot = (WeaponSlotAPI) slots.get(i);
            if (slot == null || slot.isDecorative() || slot.isBuiltIn() || slot.isSystemSlot() || slot.isStationModule()) continue;
            String curW = (String) fitted.get(slot.getId());
            if (curW != null && !curW.isEmpty()) continue;

            boolean isRearOrSmallPd = slot.getSlotSize() == WeaponSize.SMALL && (Math.abs(slot.getAngle()) > 105f || needPD);
            String role = isRearOrSmallPd ? "PD / Defense" : (needKinetic ? "Kinetic / Anti-Shield" : "HE / Anti-Armor");

            WeaponSpecAPI bestWs = null;
            String bestSrc = "";
            float bestScore = -1f;

            Iterator it = availWeapons.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry entry = (Map.Entry) it.next();
                String wId = (String) entry.getKey();
                if (!X1ModChecker.existeDansJeu(wId, X1ModChecker.TYPE_WEAPON)) continue;
                WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
                if (ws == null) continue;
                if (!slot.weaponFits(ws)) continue;

                float sc = evaluerScoreArmePourSlot(ws, slot, isRearOrSmallPd, needKinetic, targetRange);
                String srcVal = String.valueOf(entry.getValue());
                if (srcVal.startsWith("Cargo") || srcVal.startsWith("Soute")) sc += 8f;
                if (sc > bestScore) {
                    bestScore = sc;
                    bestWs = ws;
                    bestSrc = srcVal;
                }
            }

            if (bestWs != null) {
                SlotSuggestion sug = new SlotSuggestion();
sug.slotId = slot.getId();
sug.slotSizeStr = slot.getSlotSize() != null ? slot.getSlotSize().name() : "";
sug.slotTypeStr = slot.getWeaponType() != null ? slot.getWeaponType().name() : "";
sug.neededRole = role;
sug.bestWeapon = bestWs;
sug.sourceTag = bestSrc;
sug.score = bestScore;
suggestions.add(sug);
if (isRearOrSmallPd) needPD = false;
else needKinetic = !needKinetic;
}
}
if (suggestions.isEmpty()) {
tp.addPara(X1Localisation.tr(
"All weapon mounts are already filled! Review Section 2 if you want to swap damage ratios.",
"Tous les emplacements d'armes sont deja remplis ! Consulte la Section 2 si tu souhaites reequilibrer les types de degats."
), Color.GREEN, 2f);
return;
}
Collections.sort(suggestions, new Comparator() {
public int compare(Object o1, Object o2) {
return Float.compare(((SlotSuggestion) o2).score, ((SlotSuggestion) o1).score);
}
});
int maxShow = Math.min(suggestions.size(), 8);
for (int i = 0; i < maxShow; i++) {
SlotSuggestion s = (SlotSuggestion) suggestions.get(i);
String mod = X1ModChecker.getNomModOrigineParType(s.bestWeapon.getWeaponId(), X1ModChecker.TYPE_WEAPON);
String line1 = "[" + s.slotId + " - " + s.slotSizeStr + " " + s.slotTypeStr + "] -> "
+ s.bestWeapon.getWeaponName() + " [" + mod + "] (" + s.sourceTag + ")";
String line2 = X1Localisation.tr("Target Role: ", "Role Cible : ") + s.neededRole
+ "  |  " + X1RefitInspectTabsHelper.formaterLigneStatsArme(s.bestWeapon, null);
String sprite = X1RefitInspectTabsHelper.getSpriteArme(s.bestWeapon);
Color cW = X1RefitInspectTabsHelper.getCouleurArme(s.bestWeapon);
X1RefitInspectTabsHelper.ajouterFicheArmeAvecBadge(
tp, sprite, line1, line2, cW, cW, "[" + s.slotId + " - " + s.slotSizeStr + " " + s.slotTypeStr + "]", Color.CYAN,
X1RefitInspectTabsHelper.getTokenParenDegats(s.bestWeapon)
);
}
}
private static float evaluerScoreArmePourSlot(WeaponSpecAPI ws, WeaponSlotAPI slot, boolean wantPD, boolean wantKin, int targetRange) {
float dps = ws.getDerivedStats() != null ? ws.getDerivedStats().getDps() : 0f;
float flx = Math.max(1f, ws.getDerivedStats() != null ? ws.getDerivedStats().getFluxPerSecond() : 1f);
float rng = ws.getMaxRange();
float score = (dps / 12f) + (dps / flx) * 14f;
boolean isPd = ws.getAIHints() != null && (ws.getAIHints().contains(AIHints.PD) || ws.getAIHints().contains(AIHints.PD_ONLY));
if (wantPD) {
score += isPd ? 85f : -40f;
return score;
} else if (isPd) {
score -= 35f;
}
if (ws.getType() == WeaponType.MISSILE) {
score += 24f;
} else {
float rngDiff = Math.abs(rng - targetRange);
score += Math.max(-25f, 30f - (rngDiff / 25f));
}
DamageType dt = ws.getDamageType();
if (wantKin && dt == DamageType.KINETIC) score += 35f;
if (!wantKin && dt == DamageType.HIGH_EXPLOSIVE) score += 35f;
if (dt == DamageType.ENERGY) score += 18f;
return score;
}
private static void afficherRecommandationsWingsDisponibles(TooltipMakerAPI tp, X1RefitTacticalAnalyzer.TacticalState cur, FleetMemberAPI member, X1StructureArchive arc) {
X1RefitInspectTabsHelper.ajouterTitreSectionAere(
tp,
"4. " + X1Localisation.tr("RECOMMENDED FIGHTER WINGS (BLUEPRINTS / CARGO / STORAGE)", "ESCADRILLES RECOMMANDEES (PLANS / SOUTE / ENTREPOTS)"),
new Color(150, 225, 255),
6f
);
Map availWings = collecterInventaireWingsDisponibles();
if (availWings.isEmpty()) {
tp.addPara(X1Localisation.tr("No fighter wings found in blueprints, cargo, or storages.", "Aucune escadrille trouvee dans les plans, la soute ou les entrepots."), Color.GRAY, 2f);
return;
}
boolean needEscort = cur.wingCountBombers > 0 && (cur.wingCountFighters + cur.wingCountInterceptors) == 0;
boolean needStrike = cur.wingCountBombers == 0 && (cur.wingCountFighters + cur.wingCountInterceptors) > 0;
int opLeft = Math.max(0, cur.opMax - cur.opUsed);
List list = new ArrayList();
Iterator it = availWings.entrySet().iterator();
while (it.hasNext()) {
Map.Entry e = (Map.Entry) it.next();
String fId = (String) e.getKey();
if (!X1ModChecker.existeDansJeu(fId, X1ModChecker.TYPE_FIGHTER)) continue;
FighterWingSpecAPI fw = Global.getSettings().getFighterWingSpec(fId);
if (fw == null) continue;
int op = (int) fw.getOpCost(member != null ? member.getStats() : null);
String role = (fw.getRole() != null) ? fw.getRole().name() : "FIGHTER";
float sc = 50f - (op * 0.6f);
if (opLeft > 0 && op <= opLeft) sc += 20f;
if (needEscort && ("FIGHTER".equals(role) || "INTERCEPTOR".equals(role))) sc += 35f;
if (needStrike && "BOMBER".equals(role)) sc += 35f;
if (!needEscort && !needStrike && ("FIGHTER".equals(role) || "BOMBER".equals(role))) sc += 18f;
String src = String.valueOf(e.getValue());
if (src.startsWith("Cargo") || src.startsWith("Soute")) sc += 10f;
WingSuggestion ws = new WingSuggestion();
ws.spec = fw;
ws.sourceTag = src;
ws.roleLabel = role;
ws.score = sc;
list.add(ws);
}
Collections.sort(list, new Comparator() {
public int compare(Object o1, Object o2) {
return Float.compare(((WingSuggestion) o2).score, ((WingSuggestion) o1).score);
}
});
int maxShow = Math.min(list.size(), 6);
for (int i = 0; i < maxShow; i++) {
WingSuggestion ws = (WingSuggestion) list.get(i);
String fId = ws.spec.getId();
int op = (int) ws.spec.getOpCost(member != null ? member.getStats() : null);
String mod = X1ModChecker.getNomModOrigineParType(fId, X1ModChecker.TYPE_FIGHTER);
String l1 = ws.spec.getWingName() + " (" + op + " OP) [" + mod + "] (" + ws.sourceTag + ")";
String l2 = X1RefitDetailHelper.construireResumeStatsWing(ws.spec, member != null ? member.getStats() : null);
String l3 = X1RefitDetailHelper.construireResumeArmementWing(ws.spec, member != null ? member.getStats() : null);
X1RefitDetailHelper.afficherCarteWingAvecIcone(
tp,
X1RefitDetailHelper.getSpriteWing(ws.spec),
l1,
l2,
l3,
X1RefitDetailHelper.getCouleurChasseur(ws.roleLabel)
);
}
}
private static void afficherRecommandationsHullmodsDisponibles(TooltipMakerAPI tp, X1RefitTacticalAnalyzer.TacticalState cur, FleetMemberAPI member, X1StructureArchive arc) {
int secNum = (cur.totalBays > 0) ? 5 : 4;
X1RefitInspectTabsHelper.ajouterTitreSectionAere(
tp,
secNum + ". " + X1Localisation.tr("TOP HULLMODS TO CONSIDER (KNOWN / CARGO / STORAGE)", "MEILLEURS HULLMODS A ENVISAGER (CONNUS / SOUTE / ENTREPOTS)"),
new Color(175, 255, 175),
6f
);
Set installed = new HashSet();
if (member != null && member.getVariant() != null) {
installed.addAll(member.getVariant().getHullMods());
} else if (arc != null && arc.hullmods != null) {
installed.addAll(arc.hullmods);
}
ShipHullSpecAPI hs = (!cur.hullId.isEmpty() && X1ModChecker.existeDansJeu(cur.hullId, X1ModChecker.TYPE_HULL))
? Global.getSettings().getHullSpec(cur.hullId) : null;
if (hs == null) return;
boolean hasShield = hs.getShieldType() != null && hs.getShieldType() != ShieldType.NONE;
Map knownModsMap = collecterHullmodsDisponibles();
List allSpecs = Global.getSettings().getAllHullModSpecs();
List candidates = new ArrayList();
for (int i = 0; i < allSpecs.size(); i++) {
HullModSpecAPI hm = (HullModSpecAPI) allSpecs.get(i);
if (hm == null || hm.isHidden() || hm.isHiddenEverywhere()) continue;
if (hm.hasTag("dmod") || installed.contains(hm.getId())) continue;
if (!knownModsMap.containsKey(hm.getId())) continue;
float sc = 0f;
String reason = "";
String id = hm.getId();
if ("targetingunit".equals(id) && cur.hullSize != HullSize.FRIGATE && !installed.contains("advancedcore")) {
sc = 95f;
reason = X1Localisation.tr("Essential +20% to +60% weapon range for line ships.", "Indispensable (+20% a +60% portee) pour dominer a distance.");
} else if ("advancedcore".equals(id) && cur.hullSize == HullSize.FRIGATE) {
sc = 78f;
reason = X1Localisation.tr("Extends frigate engagement range safely.", "Etend la portee des fregates pour harceler sans s'exposer.");
} else if ("fluxdistributor".equals(id) && cur.modWeaponFlux > cur.modFluxDiss) {
sc = 90f;
reason = X1Localisation.tr("Directly boosts flux dissipation to sustain firing.", "Augmente directement la dissipation de flux pour soutenir le tir.");
} else if ("fluxcoil".equals(id) && hasShield && cur.shieldEffHp < cur.modHull) {
sc = 82f;
reason = X1Localisation.tr("Increases flux capacity and effective shield HP.", "Augmente la capacite de flux et les PV effectifs du bouclier.");
} else if ("hardenedshieldemitter".equals(id) && hasShield) {
sc = 88f;
reason = X1Localisation.tr("Reduces damage taken by shields (-15% flux/dmg) and EMP arcs.", "Reduit les degats subis par le bouclier (-15% flux/degat) et les arcs EMP.");
} else if ("frontemitter".equals(id) && hs.getShieldType() == ShieldType.FRONT) {
sc = 74f;
reason = X1Localisation.tr("Doubles front shield arc to prevent flanking shots.", "Double l'arc du bouclier frontal pour bloquer les tirs de flanc.");
} else if ("stabilizedshieldemitter".equals(id) && hasShield) {
sc = 72f;
reason = X1Localisation.tr("Halves shield upkeep flux, freeing dissipation for weapons.", "Divise par deux le cout d'entretien du bouclier pour vos armes.");
} else if ("heavyarmor".equals(id) && (!hasShield || cur.baseArmor >= 800)) {
sc = 89f;
reason = X1Localisation.tr("Massive flat armor boost ideal for armor-tanking hulls.", "Bonus massif de blindage brut ideal pour encaisser sur la coque.");
} else if ("reinforcedhull".equals(id) && !hasShield) {
sc = 76f;
reason = X1Localisation.tr("Adds +40% hull integrity and reduces EMP/hull breach risks.", "Ajoute +40% de coque et protege les composants internes.");
} else if ("unstable_injector".equals(id) && (cur.hullSize == HullSize.FRIGATE || cur.hullSize == HullSize.DESTROYER)) {
sc = 75f;
reason = X1Localisation.tr("Adds +15/+20 top speed for flanking and disengagement.", "Ajoute +15/+20 de vitesse max pour contourner et rompre le combat.");
} else if ("expanded_deck_crew".equals(id) && cur.totalBays >= 2) {
sc = 92f;
reason = X1Localisation.tr("Accelerates fighter replacement rate and reduces crew losses.", "Accelere le remplacement des chasseurs et limite les pertes d'equipage.");
} else if ("recovery_shuttles".equals(id) && cur.totalBays >= 2) {
sc = 84f;
reason = X1Localisation.tr("Preserves pilot veterancy and reduces fighter replacement decay.", "Preserve l'experience des pilotes et ralentit la baisse de refit.");
} else if ("converted_hangar".equals(id) && cur.totalBays == 0 && (cur.hullSize == HullSize.CRUISER || cur.hullSize == HullSize.CAPITAL_SHIP)) {
sc = 68f;
reason = X1Localisation.tr("Adds 1 fighter bay for cheap interceptor or bomber support.", "Ajoute 1 baie de chasseurs pour un soutien d'intercepteurs ou bombardiers.");
} else if ("eccm".equals(id) && cur.modMisDps >= 120) {
sc = 80f;
reason = X1Localisation.tr("Improves missile speed, guidance, and resistance to enemy flares/PD.", "Ameliore la vitesse, le guidage et la resistance aux leurres/PD des missiles.");
} else if ("missleracks".equals(id) && cur.modMisDps >= 150) {
sc = 83f;
reason = X1Localisation.tr("Doubles missile ammo capacity for prolonged engagements.", "Double les munitions de missiles pour les combats prolonges.");
} else if ("pointdefenseai".equals(id) && cur.pdCount >= 2) {
sc = 70f;
reason = X1Localisation.tr("Turns small weapons into hyper-accurate anti-missile/fighter turrets.", "Transforme vos petites armes en tourelles anti-missiles/chasseurs ultra-precises.");
}
if (sc > 0f) {
HullmodSuggestion hsug = new HullmodSuggestion();
hsug.spec = hm;
hsug.reason = reason;
hsug.sourceTag = String.valueOf(knownModsMap.get(id));
hsug.score = sc;
candidates.add(hsug);
}
}
if (candidates.isEmpty()) {
tp.addPara(X1Localisation.tr(
"Core hullmods are already well covered on this build.",
"Les hullmods essentiels sont deja bien couverts sur ce build."
), Color.GREEN, 2f);
return;
}
Collections.sort(candidates, new Comparator() {
public int compare(Object o1, Object o2) {
return Float.compare(((HullmodSuggestion) o2).score, ((HullmodSuggestion) o1).score);
}
});
int maxShow = Math.min(candidates.size(), 6);
for (int i = 0; i < maxShow; i++) {
HullmodSuggestion c = (HullmodSuggestion) candidates.get(i);
int op = c.spec.getCostFor(cur.hullSize);
String origin = X1ModChecker.getNomModOrigineParType(c.spec.getId(), X1ModChecker.TYPE_HULLMOD);
String srcPart = (!"Known".equals(c.sourceTag) && !"Connu".equals(c.sourceTag) && !"Standard".equals(c.sourceTag))
? (" (" + c.sourceTag + ")") : "";
String title = c.spec.getDisplayName() + " [" + origin + "] - " + op + " OP" + srcPart;
X1RefitDetailHelper.afficherCarteHullmodAvecIcone(tp, c.spec.getSpriteName(), title, c.reason, new Color(175, 255, 175));
}
}
private static void afficherConseilsOfficierEtAGC(TooltipMakerAPI tp, X1RefitTacticalAnalyzer.TacticalState cur, FleetMemberAPI member, X1StructureArchive arc) {
int secNum = (cur.totalBays > 0) ? 6 : 5;
X1RefitInspectTabsHelper.ajouterTitreSectionAere(
tp,
secNum + ". " + X1Localisation.tr("OFFICER, WINGS & AGC AUTOMATION TUNING", "REGLAGES OFFICIER, WINGS & AUTOMATISATION AGC"),
Color.CYAN,
6f
);
for (int i = 0; i < cur.synergyAdvice.size(); i++) {
tp.addPara("  > " + String.valueOf(cur.synergyAdvice.get(i)), new Color(165, 235, 255), 1f);
}
X1WeaponAgcAdvisor.afficherSyntheseAGC(tp, null, member, arc);
}
}