package data.plugins;

import com.fs.starfarer.api.Global;

public class X1Localisation {

    private static Boolean overrideFrench = null;

    public static void setFrenchOverride(Boolean val) {
        overrideFrench = val;
    }

    public static boolean isFrench() {
        if (overrideFrench != null) {
            return overrideFrench.booleanValue();
        }

        try {
            if (Global.getSettings().getModManager().isModEnabled("lunalib")) {
                Boolean val = lunalib.lunaSettings.LunaSettings.getBoolean("exchangerefit", "exchange_refit_language");
                if (val != null) {
                    overrideFrench = val;
                    return val.booleanValue();
                }
            }
        } catch (Throwable t) {}

        try {
            org.json.JSONObject config = Global.getSettings().loadJSON("data/config/exchangerefit_config.json");
            if (config != null && config.has("french_translation")) {
                boolean val = config.getBoolean("french_translation");
                overrideFrench = Boolean.valueOf(val);
                return val;
            }
        } catch (Throwable t) {}

        overrideFrench = Boolean.FALSE;
        return false;
    }

    public static String tr(String en, String fr) {
        return isFrench() ? fr : en;
    }

    public static String trf(String enPattern, String frPattern, Object a1) {
        String pat = isFrench() ? frPattern : enPattern;
        try {
            return String.format(pat, new Object[]{a1});
        } catch (Throwable t) {
            return pat;
        }
    }

    public static String trf(String enPattern, String frPattern, Object a1, Object a2) {
        String pat = isFrench() ? frPattern : enPattern;
        try {
            return String.format(pat, new Object[]{a1, a2});
        } catch (Throwable t) {
            return pat;
        }
    }

    public static String trf(String enPattern, String frPattern, Object a1, Object a2, Object a3) {
        String pat = isFrench() ? frPattern : enPattern;
        try {
            return String.format(pat, new Object[]{a1, a2, a3});
        } catch (Throwable t) {
            return pat;
        }
    }

    public static String trf(String enPattern, String frPattern, Object a1, Object a2, Object a3, Object a4) {
        String pat = isFrench() ? frPattern : enPattern;
        try {
            return String.format(pat, new Object[]{a1, a2, a3, a4});
        } catch (Throwable t) {
            return pat;
        }
    }

    public static String trf(String enPattern, String frPattern, Object a1, Object a2, Object a3, Object a4, Object a5) {
        String pat = isFrench() ? frPattern : enPattern;
        try {
            return String.format(pat, new Object[]{a1, a2, a3, a4, a5});
        } catch (Throwable t) {
            return pat;
        }
    }

    public static String trf(String enPattern, String frPattern, Object a1, Object a2, Object a3, Object a4, Object a5, Object a6) {
        String pat = isFrench() ? frPattern : enPattern;
        try {
            return String.format(pat, new Object[]{a1, a2, a3, a4, a5, a6});
        } catch (Throwable t) {
            return pat;
        }
    }

    public static String get(String key) {
        boolean fr = isFrench();
        if (key == null) return "";

        if (key.equals("DIAG_TITLE")) return fr ? "--- DIAGNOSTIC DU MATÉRIEL ÉQUIPÉ ---" : "--- CURRENT MOUNTED MATERIAL DIAGNOSTIC ---";
        if (key.equals("HULL_SEL")) return fr ? "Coque Sélectionnée : " : "Hull Selected: ";
        if (key.equals("HULL_METRICS")) return fr ? " Métriques : Blindage : " : " Hull Metrics: Armor: ";
        if (key.equals("ASSIGN_CAP")) return fr ? "Capitaine Assigné : " : "Assignee Captain: ";
        if (key.equals("VACANT")) return fr ? "[EMPLACEMENT DE PONT VACANT] - Aucun Officier à bord" : "[VACANT MOUNT POINT] - No Officer on deck";
        if (key.equals("WEAPONS_LAYOUT")) return fr ? "Arsenal d'Armes Équipées (Trié par Taille & OP) :" : "Equipped Weapons Arsenal (Sorted by Size & OP):";
        if (key.equals("FIGHTERS_LAYOUT")) return fr ? "Configuration des Escadrons de Chasseurs :" : "Equipped Fighter Squadrons Layout:";
        if (key.equals("HULLMODS_LAYOUT")) return fr ? "Modifications de Coque Standards (Trié par OP) :" : "Equipped Standard Hull Modifications (Sorted by OP):";
        if (key.equals("SMODS_LAYOUT")) return fr ? "Modifications d'Histoire Intégrées (S-Mods) :" : "Built-in Story Modifications (S-Mods):";
        if (key.equals("OFFICER_AI")) return fr ? "Profil du Noyau d'IA Intégré :" : "Integrated AI Core Profile:";
        if (key.equals("OFFICER_STANDARD")) return fr ? "Profil de l'Officier Actif :" : "Active Officer Profile:";

        if (key.equals("SHORTAGE_WEAPONS")) return fr ? "Pénuries d'Armes Requises en Soute :" : "Required Stockpile Weapon Shortages:";
        if (key.equals("SHORTAGE_FIGHTERS")) return fr ? "Pénuries d'Escadrons en Soute :" : "Required Stockpile Fighter Wing Shortages:";
        if (key.equals("SHORTAGE_HULLMODS")) return fr ? "Plans Techniques de Hullmods Inconnus de la Faction :" : "Unknown Faction Tech Blueprint Shortages:";
        if (key.equals("SHORTAGE_EMPTY")) return fr ? "  Toutes les armes et escadrilles requises sont disponibles." : "  All required weapons and wings are available in stock.";
        if (key.equals("SHORTAGE_HM_EMPTY")) return fr ? "  Tous les plans de hullmods requis sont connus par votre faction." : "  All required hullmod plans are known by your faction.";

        if (key.equals("STOCK_SUMMARY_TITLE")) return fr ? "BILAN LOGISTIQUE DE SOUTE & OP" : "CARGO LOGISTICS & OP SUMMARY";
        if (key.equals("STOCK_RETURNED")) return fr ? "Restitué en soute (démonté) :" : "Returned to cargo (unmounted):";
        if (key.equals("STOCK_TAKEN")) return fr ? "Prélevé en soute (installé) :" : "Taken from cargo (installed):";
        if (key.equals("STOCK_MISSING")) return fr ? "Manquant (laissera le slot vide) :" : "Missing (will leave slot empty):";
        if (key.equals("CROSSMOD_WARNING")) return fr ? "[MOD ABSENT] Lecture via métadonnées embarquées" : "[MISSING MOD] Reading embedded blueprint metadata";

        if (key.equals("SMOD_STRIP_TITLE")) return fr ? "--- ATELIER DE RECYCLAGE DES S-MODS ---" : "--- S-MOD STRIPPING & RECYCLING WORKSHOP ---";
        if (key.equals("SMOD_STRIP_DESC")) return fr ? "Permet d'extraire les modifications d'histoire. Rembourse vos Story Points." : "Extract built-in Story Modifications. Refunds Story Points.";
        if (key.equals("ACTION_STRIP_SMODS")) return fr ? "Retirer et Déclasser les S-Mods" : "Strip and Downgrade S-Mods";
        if (key.equals("SMOD_STRIP_SUCCESS")) return fr ? "Nettoyage structurel terminé. Story Points restitués avec succès." : "Structural cleanup complete. Story Points successfully refunded.";

        if (key.equals("BTN_LEAVE")) return fr ? "Quitter le Terminal" : "Leave Terminal";
        if (key.equals("BTN_BACK")) return fr ? "<- Retour" : "<- Back";

        return key;
    }
}
