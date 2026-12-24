package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.ShieldAPI.ShieldType;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.loading.WeaponSlotAPI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class X1HullDoctrineEvaluator {

    public static class DirectionOption {
        public String posture;
        public String role;
        public String label;
        public int score;
        public String reason;
        public DirectionOption(String p, String r, String lbl, int sc, String reas) {
            this.posture = p; this.role = r; this.label = lbl; this.score = sc; this.reason = reas;
        }
    }

    public static class ChassisAnalysis {
        public List forces = new ArrayList();
        public List faiblesses = new ArrayList();
        public List builtInNotes = new ArrayList();
        public List top3 = new ArrayList();
    }

    public static ChassisAnalysis analyserChassisNu(ShipHullSpecAPI hull, boolean useFleet, FleetMemberAPI excludeMember) {
        ChassisAnalysis res = new ChassisAnalysis();
        if (hull == null) return res;

        float armor = hull.getArmorRating();
        float fluxCap = hull.getFluxCapacity();
        float fluxDiss = hull.getFluxDissipation();
        int op = hull.getOrdnancePoints(null);
        int bays = hull.getFighterBays();
        float speed = hull.getEngineSpec() != null ? hull.getEngineSpec().getMaxSpeed() : 50f;
        boolean hasShield = hull.getShieldType() != null && hull.getShieldType() != ShieldType.NONE;
        boolean isPhase = hull.getShieldType() == ShieldType.PHASE;

        int largeSlots = 0, medSlots = 0, missileSlots = 0, ballisticSlots = 0, energySlots = 0;
        List slots = hull.getAllWeaponSlotsCopy();
        for (int i = 0; i < slots.size(); i++) {
            WeaponSlotAPI ws = (WeaponSlotAPI) slots.get(i);
            if (ws.isDecorative() || ws.isSystemSlot() || ws.isBuiltIn()) continue;
            if (ws.getSlotSize() != null && "LARGE".equals(ws.getSlotSize().name())) largeSlots++;
            if (ws.getSlotSize() != null && "MEDIUM".equals(ws.getSlotSize().name())) medSlots++;
            if (ws.getWeaponType() != null) {
                String wt = ws.getWeaponType().name();
                if ("MISSILE".equals(wt)) missileSlots++;
                else if ("BALLISTIC".equals(wt) || "COMPOSITE".equals(wt)) ballisticSlots++;
                else if ("ENERGY".equals(wt) || "SYNERGY".equals(wt)) energySlots++;
            }
        }

        if (isPhase) {
            res.forces.add(X1Localisation.tr("Native phase cloak system (Stealth strike & disengage)", "Systeme de dephasage natif (Frappe furtive & repli)"));
        } else if (hasShield && hull.getShieldSpec() != null && hull.getShieldSpec().getFluxPerDamageAbsorbed() <= 0.7f) {
            res.forces.add(X1Localisation.tr("Highly efficient shield (", "Bouclier tres efficace (") + hull.getShieldSpec().getFluxPerDamageAbsorbed() + " flux/dmg)");
        }
        if (armor >= 1000f) {
            res.forces.add(X1Localisation.trf("Heavy structural armor (%d)", "Blindage structurel lourd (%d)", Integer.valueOf((int) armor)));
        }
        if (speed >= 95f) {
            res.forces.add(X1Localisation.trf("High native mobility (%d su/s)", "Haute mobilite native (%d su/s)", Integer.valueOf((int) speed)));
        }
        if (bays >= 2) {
            res.forces.add(X1Localisation.trf("Carrier capability (%d fighter bays)", "Capacite aeronavale (%d baies de chasseurs)", Integer.valueOf(bays)));
        }
        if (largeSlots >= 2) {
            res.forces.add(X1Localisation.trf("Heavy firepower (%d Large slots)", "Puissance de feu lourde (%d slots Large)", Integer.valueOf(largeSlots)));
        }
        if (fluxDiss >= op * 3.5f) {
            res.forces.add(X1Localisation.trf("Excellent flux dissipation (%d/s)", "Excellente dissipation de flux (%d/s)", Integer.valueOf((int) fluxDiss)));
        }

        if (!hasShield && !isPhase) {
            res.faiblesses.add(X1Localisation.tr("No shield (Direct armor exposure)", "Aucun bouclier (Exposition directe du blindage)"));
        }
        if (fluxDiss < op * 2.2f) {
            res.faiblesses.add(X1Localisation.trf("Modest flux dissipation relative to OP (%d/s)", "Dissipation de flux modeste par rapport aux OP (%d/s)", Integer.valueOf((int) fluxDiss)));
        }
        if (speed <= 45f) {
            res.faiblesses.add(X1Localisation.trf("Low combat speed (%d su/s)", "Vitesse de combat faible (%d su/s)", Integer.valueOf((int) speed)));
        }
        if (hull.getCargo() >= 250f || hull.getFuel() >= 300f) {
            res.forces.add(X1Localisation.trf("Native logistics capacity (Cargo: %d / Fuel: %d)", "Capacite logistique native (Cargo : %d / Fuel : %d)", Integer.valueOf((int) hull.getCargo()), Integer.valueOf((int) hull.getFuel())));
        }

        List builtIns = hull.getBuiltInMods();
        if (builtIns != null) {
            for (int i = 0; i < builtIns.size(); i++) {
                String bId = (String) builtIns.get(i);
                HullModSpecAPI spec = Global.getSettings().getHullModSpec(bId);
                if (spec != null) res.builtInNotes.add(spec.getDisplayName() + X1Localisation.tr(" (Built-In)", " (Integre)"));
            }
        }

        genererTop3(res, hull, isPhase, hasShield, armor, speed, bays, largeSlots, medSlots, missileSlots, ballisticSlots, energySlots, useFleet, excludeMember);
        return res;
    }

    private static void genererTop3(ChassisAnalysis res, ShipHullSpecAPI hull, boolean isPhase, boolean hasShield,
                                    float armor, float speed, int bays, int large, int med, int mis, int bal, int ene,
                                    boolean useFleet, FleetMemberAPI exclude) {
        List candidates = new ArrayList();
        int fleetKinBonus = 0, fleetHeBonus = 0, fleetCarrierBonus = 0, fleetLogiBonus = 0;
        if (useFleet && Global.getSector() != null && Global.getSector().getPlayerFleet() != null) {
            X1FleetAdvisorHelper.FleetSummary fs = X1FleetAdvisorHelper.analyserFlotteJoueur(exclude);
            if (fs.kineticRatio > 0.62f) fleetHeBonus = 15;
            if (fs.heRatio > 0.62f) fleetKinBonus = 15;
            if (fs.totalBays <= 1) fleetCarrierBonus = 14;
            if (fs.minBurn <= 8 || fs.supplyPerDay > 18f) fleetLogiBonus = 16;
        }

        if (isPhase) {
            candidates.add(new DirectionOption("CLOSE", "PHASE_ECM",
                    X1Localisation.tr("Close Range + Infiltration & EW", "Proximite + Infiltration & Guerre Elec."),
                    95, X1Localisation.tr("Phase hull ideal for alpha strikes and disengagement", "Coque de phase ideale pour frappe alpha et repli")));
        }
        if (bays >= 2) {
            candidates.add(new DirectionOption("LONGRANGE", "CARRIER",
                    X1Localisation.tr("Long Range + Carrier", "Grande Distance + Porte-Chasseurs"),
                    92 + fleetCarrierBonus, X1Localisation.trf("%d built-in bays: safe long-range strike projection", "%d baies integrees : projection a distance securisee", Integer.valueOf(bays))));
        }
        if (mis >= 3) {
            candidates.add(new DirectionOption("LINE", "MISSILE_SAT",
                    X1Localisation.tr("Line + Missile Saturation", "Ligne + Saturation Missiles"),
                    88 + fleetHeBonus, X1Localisation.trf("%d missile slots: heavy salvo saturation capacity", "%d slots missiles : forte capacite de salve", Integer.valueOf(mis))));
        }
        if (bal >= 3 && (large + med) >= 3) {
            candidates.add(new DirectionOption("LINE", "SHIELD_BREAKER",
                    X1Localisation.tr("Line + Shield Breaker", "Ligne + Briseur de Bouclier"),
                    85 + fleetKinBonus, X1Localisation.tr("Ballistic slots suited for kinetic shield overload", "Slots balistiques adaptes a la saturation cinetique")));
        }
        if (ene >= 3 && large >= 1) {
            candidates.add(new DirectionOption("LONGRANGE", "ARMOR_BREAKER",
                    X1Localisation.tr("Long Range + Armor Breaker", "Grande Distance + Perce-Blindage"),
                    84 + fleetHeBonus, X1Localisation.tr("Heavy energy slots for beams and armor-piercing fire", "Slots energetiques lourds pour rayons et perce-armure")));
        }
        if (speed >= 95f && !isPhase) {
            candidates.add(new DirectionOption("BRAWL", "HARASS_EMP",
                    X1Localisation.tr("Brawl + Harass & EMP", "Corps a corps + Harcelement & EMP"),
                    86, X1Localisation.tr("High native speed suited for aggressive flanking", "Haute vitesse native favorable au flanquement agressif")));
        }
        if (hasShield && armor >= 850f && speed <= 65f) {
            candidates.add(new DirectionOption("LINE", "SHIELD_TANK",
                    X1Localisation.tr("Line + Shield Tank / Anchor", "Ligne + Tank Bouclier / Ancre"),
                    87, X1Localisation.tr("Sturdy hull built to anchor the battleline", "Chassis robuste taille pour tenir la ligne de front")));
        }
        if (!hasShield && armor >= 900f) {
            candidates.add(new DirectionOption("BRAWL", "ARMOR_TANK",
                    X1Localisation.tr("Brawl + Armor Tank / Bruiser", "Corps a corps + Tank Blindage / Coque"),
                    89, X1Localisation.tr("Heavy armor without shields: close-quarters brawling", "Blindage lourd sans bouclier : combat rapproche")));
        }
if (hull.getCargo() >= 200f || hull.getFuel() >= 250f || (hull.getBuiltInMods() != null && (hull.getBuiltInMods().contains("civgrade") || hull.getBuiltInMods().contains("surveying_equipment")))) {
candidates.add(new DirectionOption("LOGISTICS", "CARGO_SUPPLIES",
X1Localisation.tr("Logistics + Cargo & Supply Hauler", "Logistique + Cargo & Ravitaillement"),
90 + fleetLogiBonus, X1Localisation.tr("Logistics chassis optimized for fleet support", "Chassis logistique optimise pour le soutien de flotte")));
}
candidates.add(new DirectionOption("LINE", "BALANCED",
X1Localisation.tr("Line + Balanced / Duelist", "Ligne + Polyvalent / Dueliste"),
78, X1Localisation.tr("Balanced kinetic / explosive / PD configuration", "Configuration equilibree cinetique / explosif / PD")));
candidates.add(new DirectionOption("CLOSE", "BALANCED",
X1Localisation.tr("Close Range + Balanced / Duelist", "Proximite + Polyvalent / Dueliste"),
74, X1Localisation.tr("Mobile all-rounder approach", "Approche mobile polyvalente")));
Collections.sort(candidates, new Comparator() {
public int compare(Object o1, Object o2) {
return ((DirectionOption) o2).score - ((DirectionOption) o1).score;
}
});
for (int i = 0; i < Math.min(3, candidates.size()); i++) res.top3.add(candidates.get(i));
}
}