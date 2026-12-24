package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BaseCustomUIPanelPlugin;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI.SkillLevelAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.characters.SkillSpecAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShieldAPI.ShieldType;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.combat.WeaponAPI.WeaponType;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.loading.FighterWingSpecAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.loading.WeaponGroupSpec;
import com.fs.starfarer.api.loading.WeaponSlotAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.lwjgl.opengl.GL11;

public class X1RefitDetailHelper {

    private static class EliteSkillIconPlugin extends BaseCustomUIPanelPlugin {
        private final String spriteName;
        private final boolean isElite;
        private final boolean disponible;
        private PositionAPI pos;

        public EliteSkillIconPlugin(String spriteName, boolean isElite, boolean disponible) {
            this.spriteName = spriteName;
            this.isElite = isElite;
            this.disponible = disponible;
        }

        public void positionChanged(PositionAPI position) {
            this.pos = position;
        }

        public void renderBelow(float alphaMult) {
            if (pos == null) return;
            float x = pos.getX();
            float y = pos.getY();
            float w = pos.getWidth();
            float h = pos.getHeight();

            if (isElite && disponible) {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                GL11.glColor4f(0.10f, 0.35f, 0.16f, 0.45f * alphaMult);
                GL11.glBegin(GL11.GL_QUADS);
                GL11.glVertex2f(x, y);
                GL11.glVertex2f(x + w, y);
                GL11.glVertex2f(x + w, y + h);
                GL11.glVertex2f(x, y + h);
                GL11.glEnd();
            }

            if (spriteName != null && !spriteName.isEmpty()) {
                try {
                    SpriteAPI sp = Global.getSettings().getSprite(spriteName);
                    if (sp != null) {
                        float pad = 3f;
                        sp.setSize(w - pad * 2f, h - pad * 2f);
                        sp.setAlphaMult(disponible ? alphaMult : 0.45f * alphaMult);
                        sp.render(x + pad, y + pad);
                    }
                } catch (Throwable ignored) {}
            }
        }

        public void render(float alphaMult) {
            if (pos == null) return;
            float x = pos.getX();
            float y = pos.getY();
            float w = pos.getWidth();
            float h = pos.getHeight();

            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

            if (!disponible) {
                GL11.glLineWidth(1.5f);
                GL11.glColor4f(1.0f, 0.35f, 0.35f, 0.90f * alphaMult);
            } else if (isElite) {
                GL11.glLineWidth(2.2f);
                GL11.glColor4f(0.22f, 1.0f, 0.42f, 0.98f * alphaMult);
            } else {
                GL11.glLineWidth(1.0f);
                GL11.glColor4f(0.45f, 0.65f, 0.80f, 0.55f * alphaMult);
            }

            GL11.glBegin(GL11.GL_LINE_LOOP);
            GL11.glVertex2f(x + 0.5f, y + 0.5f);
            GL11.glVertex2f(x + w - 0.5f, y + 0.5f);
            GL11.glVertex2f(x + w - 0.5f, y + h - 0.5f);
            GL11.glVertex2f(x + 0.5f, y + h - 0.5f);
            GL11.glEnd();
            GL11.glLineWidth(1.0f);
        }
    }

    public static boolean prechargerTexture(String spriteName) {
        if (spriteName == null || spriteName.isEmpty()) return false;
        try {
            Global.getSettings().loadTexture(spriteName);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static MutableCharacterStatsAPI getCharStats(FleetMemberAPI member) {
        if (member != null && member.getCaptain() != null && member.getCaptain().getStats() != null) {
            return member.getCaptain().getStats();
        }
        if (Global.getSector() != null && Global.getSector().getPlayerPerson() != null) {
            return Global.getSector().getPlayerPerson().getStats();
        }
        return null;
    }

    public static List detecterModulesIAIntegres(ShipVariantAPI v) {
        List found = new ArrayList();
        if (v == null || v.getHullMods() == null) return found;
        List allMods = new ArrayList(v.getHullMods());
        for (int i = 0; i < allMods.size(); i++) {
            String hmId = (String) allMods.get(i);
            if (hmId == null) continue;
            HullModSpecAPI hm = Global.getSettings().getHullModSpec(hmId);
            String lowId = hmId.toLowerCase();
            String lowName = (hm != null && hm.getDisplayName() != null) ? hm.getDisplayName().toLowerCase() : "";
            boolean isAutoAI = "automated".equals(lowId)
                    || lowId.contains("dustkeeper")
                    || lowId.contains("seraph")
                    || lowId.contains("remnant")
                    || lowId.contains("ai_core")
                    || lowId.contains("automated_ship")
                    || lowName.contains("automated ship")
                    || lowName.contains("dustkeeper")
                    || lowName.contains("seraph");
            if (isAutoAI) {
                found.add(hmId);
            }
        }
        return found;
    }

    public static void afficherEncartIAIntegree(TooltipMakerAPI tp, ShipVariantAPI v) {
        if (tp == null || v == null) return;
        X1RefitInspectTabsHelper.ajouterTitreSectionAere(
                tp,
                X1Localisation.tr("OFFICER  &  AI  PROFILE", "PROFIL  OFFICIER  &  IA"),
                Color.YELLOW,
                12f
        );
        List aiMods = detecterModulesIAIntegres(v);
        if (aiMods.isEmpty()) {
            tp.addPara(X1Localisation.tr("   No officer or AI core assigned to this ship.", "   Aucun officier ou noyau IA assigne a ce vaisseau."), Color.GRAY, 4f);
            return;
        }
        HullSize hSize = v.getHullSize();
        tp.addPara(X1Localisation.tr(
                "Autonomous AI Hull Detected (No external captain assigned):",
                "Coque IA Autonome Detectee (Aucun capitaine externe assigne) :"
        ), Color.ORANGE, 4f);
        for (int i = 0; i < aiMods.size(); i++) {
            String hmId = (String) aiMods.get(i);
            HullModSpecAPI hm = Global.getSettings().getHullModSpec(hmId);
            String name = hm != null ? hm.getDisplayName() : hmId;
            String mod = X1ModChecker.getNomModOrigineParType(hmId, X1ModChecker.TYPE_HULLMOD);
            String desc = X1RefitInspectTabsHelper.nettoyerDescriptionHullmod(hm, hSize, "");
            afficherCarteHullmodAvecIcone(tp, hm != null ? hm.getSpriteName() : hmId, name + " [" + mod + "]", desc, Color.ORANGE);
        }
    }

    public static Color getCouleurArme(String weaponId) {
        return X1RefitInspectTabsHelper.getCouleurArme(weaponId);
    }

    public static Color getCouleurArme(WeaponSpecAPI ws) {
        return X1RefitInspectTabsHelper.getCouleurArme(ws);
    }

    public static Color getCouleurArme(String a, String b) {
        if (a != null && !a.isEmpty()) {
            try {
                WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(a);
                if (ws != null) return X1RefitInspectTabsHelper.getCouleurArme(ws);
            } catch (Throwable ignored) {}
        }
        String combo = ((a != null ? a : "") + " " + (b != null ? b : "")).toUpperCase();
        if (combo.contains("MISSILE")) return new Color(175, 115, 255);
        if (combo.contains("HIGH_EXPLOSIVE") || combo.contains("HIGH EXPLOSIVE") || combo.contains("HE")) return new Color(235, 110, 110);
        if (combo.contains("KINETIC") || combo.contains("BALLISTIC")) return new Color(245, 245, 220);
        if (combo.contains("ENERGY")) return new Color(95, 155, 255);
        if (combo.contains("FRAGMENTATION") || combo.contains("FRAG")) return new Color(220, 205, 80);
        return Color.WHITE;
    }

    public static void afficherCarteArmeAvecIcone(TooltipMakerAPI tp, String weaponIdOrSprite, String ligne1, String ligne2, Color couleur) {
        if (tp == null) return;
        WeaponSpecAPI ws = null;
        String sprite = null;
        if (weaponIdOrSprite != null && !weaponIdOrSprite.isEmpty()) {
            if (weaponIdOrSprite.contains("/") || weaponIdOrSprite.endsWith(".png")) {
                sprite = weaponIdOrSprite;
            } else {
                try {
                    ws = Global.getSettings().getWeaponSpec(weaponIdOrSprite);
                } catch (Throwable ignored) {}
if (ws != null) sprite = X1RefitInspectTabsHelper.getSpriteArme(ws);
}
}
Color cTitre = (couleur != null) ? couleur : X1RefitInspectTabsHelper.getCouleurArme(ws);
Color cStats = (ws != null) ? X1RefitInspectTabsHelper.getCouleurDegatsArme(ws) : Color.LIGHT_GRAY;
String token = X1RefitInspectTabsHelper.getTokenParenDegats(ws);
X1RefitInspectTabsHelper.ajouterFicheArmeDeuxLignes(tp, sprite, ligne1, ligne2, cTitre, cStats, token);
}
public static void afficherCarteArmeAvecIcone(TooltipMakerAPI tp, WeaponSpecAPI ws, String ligne1, String ligne2, Color couleur) {
String sprite = X1RefitInspectTabsHelper.getSpriteArme(ws);
Color cTitre = (couleur != null) ? couleur : X1RefitInspectTabsHelper.getCouleurArme(ws);
Color cStats = (ws != null) ? X1RefitInspectTabsHelper.getCouleurDegatsArme(ws) : Color.LIGHT_GRAY;
String token = X1RefitInspectTabsHelper.getTokenParenDegats(ws);
X1RefitInspectTabsHelper.ajouterFicheArmeDeuxLignes(tp, sprite, ligne1, ligne2, cTitre, cStats, token);
}
public static void afficherCarteHullmodAvecIcone(TooltipMakerAPI tp, String hullmodIdOrSprite, String ligne1, String ligne2, Color couleur) {
if (tp == null) return;
String sprite = null;
if (hullmodIdOrSprite != null && !hullmodIdOrSprite.isEmpty()) {
if (hullmodIdOrSprite.contains("/") || hullmodIdOrSprite.endsWith(".png")) {
sprite = hullmodIdOrSprite;
} else {
try {
HullModSpecAPI hm = Global.getSettings().getHullModSpec(hullmodIdOrSprite);
if (hm != null) sprite = hm.getSpriteName();
} catch (Throwable ignored) {}
}
}
Color c = (couleur != null) ? couleur : Color.WHITE;
if (prechargerTexture(sprite)) {
try {
float imgH = (ligne2 != null && !ligne2.trim().isEmpty()) ? 34f : 26f;
TooltipMakerAPI row = tp.beginImageWithText(sprite, imgH);
row.addPara(ligne1, c, 0f);
if (ligne2 != null && !ligne2.trim().isEmpty()) {
row.setParaFont(Fonts.DEFAULT_SMALL);
row.addPara(ligne2.trim(), Color.LIGHT_GRAY, 2f);
row.setParaFontDefault();
}
tp.addImageWithText(5f);
return;
} catch (Throwable ignored) {}
}
tp.addPara("• " + ligne1, c, 3f);
if (ligne2 != null && !ligne2.trim().isEmpty()) {
tp.setParaFont(Fonts.DEFAULT_SMALL);
tp.addPara("   " + ligne2.trim(), Color.LIGHT_GRAY, 2f);
tp.setParaFontDefault();
}
}
public static void afficherCarteHullmodAvecIcone(TooltipMakerAPI tp, String hullmodId, String texte, Color couleur) {
afficherCarteHullmodAvecIcone(tp, hullmodId, texte, null, couleur);
}
private static String formaterValeurStatWing(int baseVal, int modVal, String unit) {
if (baseVal <= 0 && modVal <= 0) return "";
if (modVal != baseVal) {
return baseVal + "->" + modVal + unit;
}
return modVal + unit;
}
public static String construireResumeStatsWing(FighterWingSpecAPI fs) {
return construireResumeStatsWing(fs, null);
}
public static String construireResumeStatsWing(FighterWingSpecAPI fs, MutableShipStatsAPI shipStats) {
if (fs == null) return "";
StringBuilder sb = new StringBuilder();
int num = fs.getNumFighters();
if (num > 0) sb.append(num).append("x");
String role = (fs.getRoleDesc() != null && !fs.getRoleDesc().trim().isEmpty())
? fs.getRoleDesc().trim()
: (fs.getRole() != null ? fs.getRole().name() : "");
if (!role.isEmpty()) {
if (sb.length() > 0) sb.append("  |  ");
sb.append(role);
}
float baseRefit = fs.getRefitTime();
if (baseRefit > 0f) {
float modRefit = (shipStats != null && shipStats.getFighterRefitTimeMult() != null)
? (baseRefit * shipStats.getFighterRefitTimeMult().getModifiedValue())
: baseRefit;
if (sb.length() > 0) sb.append("  |  ");
sb.append("Refit: ").append(formaterValeurStatWing(Math.round(baseRefit), Math.round(modRefit), "s"));
}
if (fs.getVariant() != null && fs.getVariant().getHullSpec() != null) {
ShipHullSpecAPI fHull = fs.getVariant().getHullSpec();
int baseHp = Math.round(fHull.getHitpoints());
int baseArm = Math.round(fHull.getArmorRating());
int baseSpd = (fHull.getEngineSpec() != null) ? Math.round(fHull.getEngineSpec().getMaxSpeed()) : 0;
if (baseHp > 0) sb.append("  |  HP: ").append(baseHp);
if (baseArm > 0) sb.append("  |  Arm: ").append(baseArm);
if (fHull.getShieldType() != null && fHull.getShieldType() != ShieldType.NONE && fHull.getShieldSpec() != null) {
int baseSh = Math.round(fHull.getFluxCapacity());
float shEff = fHull.getShieldSpec().getFluxPerDamageAbsorbed();
sb.append("  |  ").append(X1Localisation.tr("Shield: ", "Bouclier: ")).append(baseSh);
if (shEff > 0f) {
sb.append(String.format(" (Eff %.2f)", Float.valueOf(shEff)));
}
}
if (baseSpd > 0) sb.append("  |  ").append(X1Localisation.tr("Spd: ", "Vit: ")).append(baseSpd);
}
return sb.toString();
}
    public static String construireResumeArmementWing(FighterWingSpecAPI fs) {
        return construireResumeArmementWing(fs, null);
    }

    public static String construireResumeArmementWing(FighterWingSpecAPI fs, MutableShipStatsAPI shipStats) {
        if (fs == null || fs.getVariant() == null) return "";
        ShipVariantAPI fv = fs.getVariant();
        int count = Math.max(1, fs.getNumFighters());
        float baseUnitDps = 0f;
        float modUnitDps = 0f;
        int baseMaxRange = 0;
        int modMaxRange = 0;
        Set dmgTags = new HashSet();
        Map weaponCounts = new LinkedHashMap();

        if (fv.getFittedWeaponSlots() != null) {
            for (String sId : fv.getFittedWeaponSlots()) {
                String wId = fv.getWeaponId(sId);
                if (wId == null || wId.isEmpty()) continue;
                try {
                    WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
                    if (ws == null) continue;
                    String wName = ws.getWeaponName() != null ? ws.getWeaponName() : wId;
                    int ammo = ws.getMaxAmmo();
                    if (ammo > 0 && ws.getType() == WeaponType.MISSILE) {
                        int modAmmo = (shipStats != null) ? Math.round(shipStats.getMissileAmmoBonus().computeEffective(ammo)) : ammo;
                        wName = wName + " [" + (modAmmo != ammo ? (ammo + "->" + modAmmo) : String.valueOf(modAmmo)) + " mun.]";
                    }
                    Integer prev = (Integer) weaponCounts.get(wName);
                    weaponCounts.put(wName, Integer.valueOf(prev != null ? prev.intValue() + 1 : 1));

                    float wDps = ws.getDerivedStats() != null ? ws.getDerivedStats().getDps() : 0f;
                    baseUnitDps += wDps;
                    float effDps = wDps;
                    int baseRng = Math.round(ws.getMaxRange());
                    int effRng = baseRng;
                    if (shipStats != null) {
                        WeaponType wt = ws.getType();
                        if (wt == WeaponType.BALLISTIC) {
                            effDps *= shipStats.getBallisticWeaponDamageMult().getModifiedValue();
                            effDps *= shipStats.getBallisticRoFMult().getModifiedValue();
                            effRng = Math.round(shipStats.getBallisticWeaponRangeBonus().computeEffective(baseRng));
                        } else if (wt == WeaponType.ENERGY) {
                            effDps *= shipStats.getEnergyWeaponDamageMult().getModifiedValue();
                            effDps *= shipStats.getEnergyRoFMult().getModifiedValue();
                            effRng = Math.round(shipStats.getEnergyWeaponRangeBonus().computeEffective(baseRng));
                        } else if (wt == WeaponType.MISSILE) {
                            effDps *= shipStats.getMissileWeaponDamageMult().getModifiedValue();
                            effDps *= shipStats.getMissileRoFMult().getModifiedValue();
                            effRng = Math.round(shipStats.getMissileWeaponRangeBonus().computeEffective(baseRng));
                        }
                    }
                    modUnitDps += effDps;
                    if (baseRng > baseMaxRange) baseMaxRange = baseRng;
                    if (effRng > modMaxRange) modMaxRange = effRng;

                    DamageType dt = ws.getDamageType();
                    if (dt == DamageType.KINETIC) dmgTags.add("(KIN)");
                    else if (dt == DamageType.HIGH_EXPLOSIVE) dmgTags.add("(HE)");
                    else if (dt == DamageType.ENERGY) dmgTags.add("(ENE)");
                    else if (dt == DamageType.FRAGMENTATION) dmgTags.add("(FRAG)");
                } catch (Throwable ignored) {}
            }
        }

        if (weaponCounts.isEmpty() && baseUnitDps <= 0f) return "";
        StringBuilder sb = new StringBuilder();
        int baseWingDps = Math.round(baseUnitDps * count);
        int modWingDps = Math.round(modUnitDps * count);
        if (baseWingDps > 0 || modWingDps > 0) {
            sb.append(X1Localisation.tr("Wing DPS: ", "DPS Escadrille: "));
            sb.append(formaterValeurStatWing(baseWingDps, modWingDps, ""));
            if (count > 1) {
                sb.append(" (").append(Math.round(modUnitDps)).append("/u)");
            }
        }
        if (!dmgTags.isEmpty()) {
            if (sb.length() > 0) sb.append("  |  ");
            sb.append(X1Localisation.tr("Dmg: ", "Degats: "));
            boolean firstTag = true;
            Iterator itTag = dmgTags.iterator();
            while (itTag.hasNext()) {
                if (!firstTag) sb.append(" ");
                sb.append(itTag.next());
                firstTag = false;
            }
        }
        if (baseMaxRange > 0) {
            if (sb.length() > 0) sb.append("  |  ");
            sb.append(X1Localisation.tr("Range: ", "Portee: ")).append(formaterValeurStatWing(baseMaxRange, modMaxRange, ""));
        }
        if (!weaponCounts.isEmpty()) {
            if (sb.length() > 0) sb.append("  |  ");
            sb.append(X1Localisation.tr("Weapons: ", "Armes: "));
            boolean firstW = true;
            Iterator itW = weaponCounts.entrySet().iterator();
            while (itW.hasNext()) {
                Map.Entry e = (Map.Entry) itW.next();
                if (!firstW) sb.append(", ");
                int q = ((Integer) e.getValue()).intValue();
                if (q > 1) sb.append(q).append("x ");
                sb.append(e.getKey());
                firstW = false;
            }
        }
        return sb.toString();
    }

    public static String getSpriteWing(FighterWingSpecAPI fs) {
        if (fs == null) return null;
        if (fs.getVariant() != null && fs.getVariant().getHullSpec() != null) {
            String sp = fs.getVariant().getHullSpec().getSpriteName();
            if (sp != null && !sp.isEmpty()) return sp;
        }
        return null;
    }

    public static void afficherCarteWingAvecIcone(TooltipMakerAPI tp, String wingIdOrSprite, String ligne1, String ligne2, String ligne3, Color couleur) {
        if (tp == null) return;
        String sprite = null;
        if (wingIdOrSprite != null && !wingIdOrSprite.isEmpty()) {
            if (wingIdOrSprite.contains("/") || wingIdOrSprite.endsWith(".png")) {
                sprite = wingIdOrSprite;
            } else {
                try {
                    FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(wingIdOrSprite);
                    sprite = getSpriteWing(fs);
                } catch (Throwable ignored) {}
            }
        }
        Color c = (couleur != null) ? couleur : Color.WHITE;
        boolean hasL2 = (ligne2 != null && !ligne2.trim().isEmpty());
        boolean hasL3 = (ligne3 != null && !ligne3.trim().isEmpty());
        if (prechargerTexture(sprite)) {
            try {
                float imgH = hasL3 ? 72f : (hasL2 ? 64f : 52f);
                TooltipMakerAPI row = tp.beginImageWithText(sprite, imgH);
                row.addPara(ligne1, c, 0f);
                if (hasL2) {
                    row.setParaFont(Fonts.DEFAULT_SMALL);
                    row.addPara(ligne2.trim(), Color.LIGHT_GRAY, 3f);
                    row.setParaFontDefault();
                }
                if (hasL3) {
                    row.setParaFont(Fonts.DEFAULT_SMALL);
                    LabelAPI l3 = row.addPara(ligne3.trim(), new Color(195, 225, 245), 2f);
                    if (l3 != null) {
                        List hl = new ArrayList();
                        List cols = new ArrayList();
                        if (ligne3.contains("(KIN)")) { hl.add("(KIN)"); cols.add(new Color(245, 245, 220)); }
                        if (ligne3.contains("(HE)")) { hl.add("(HE)"); cols.add(new Color(235, 110, 110)); }
                        if (ligne3.contains("(ENE)")) { hl.add("(ENE)"); cols.add(new Color(95, 155, 255)); }
                        if (ligne3.contains("(FRAG)")) { hl.add("(FRAG)"); cols.add(new Color(220, 205, 80)); }
                        if (!hl.isEmpty()) {
                            l3.setHighlight((String[]) hl.toArray(new String[hl.size()]));
                            l3.setHighlightColors((Color[]) cols.toArray(new Color[cols.size()]));
                        }
                    }
                    row.setParaFontDefault();
                }
                tp.addImageWithText(10f);
                return;
            } catch (Throwable ignored) {}
        }
        tp.addPara("• " + ligne1, c, 4f);
        if (hasL2) {
            tp.setParaFont(Fonts.DEFAULT_SMALL);
            tp.addPara("   " + ligne2.trim(), Color.LIGHT_GRAY, 2f);
            tp.setParaFontDefault();
        }
        if (hasL3) {
            tp.setParaFont(Fonts.DEFAULT_SMALL);
            tp.addPara("   " + ligne3.trim(), new Color(195, 225, 245), 2f);
            tp.setParaFontDefault();
        }
    }

    public static void afficherCarteWingAvecIcone(TooltipMakerAPI tp, String wingIdOrSprite, String ligne1, String ligne2, Color couleur) {
        afficherCarteWingAvecIcone(tp, wingIdOrSprite, ligne1, ligne2, null, couleur);
    }

    public static void afficherCarteWingAvecIcone(TooltipMakerAPI tp, String wingId, String texte, Color couleur) {
        afficherCarteWingAvecIcone(tp, wingId, texte, null, null, couleur);
    }

    public static void afficherCarteSkillAvecIcone(TooltipMakerAPI tp, SkillSpecAPI skill, String skillId, String displayName, float level, boolean isCommander, boolean disponible, String modOrigin, float width) {
        if (tp == null) return;
        String sprite = (skill != null && skill.getSpriteName() != null) ? skill.getSpriteName() : null;
        if (sprite != null && !sprite.isEmpty()) prechargerTexture(sprite);

        boolean isElite = (level >= 2.0f);
        String eliteTag = isElite ? X1Localisation.tr(" [ELITE]", " [ELITE]") : "";
String modTag = (modOrigin != null && !modOrigin.isEmpty()) ? (" [" + modOrigin + "]") : "";
String dispTag = !disponible ? X1Localisation.tr(" [MISSING]", " [ABSENT]") : "";
String title = displayName + eliteTag + modTag + dispTag;
Color cTitle = !disponible ? X1RefitInspectTabsHelper.COL_MOD_ABSENT : (isElite ? new Color(110, 255, 145) : (isCommander ? new Color(225, 185, 255) : Color.WHITE));
String desc = X1RefitSkillHelper.extraireDescriptionTechniqueSkill(skillId, isElite);
float rowW = Math.max(320f, width - 24f);
float iconSz = 36f;
float textW = Math.max(200f, rowW - iconSz - 10f);
float rowH = Math.max(iconSz + 4f, desc.isEmpty() ? 38f : (38f + (float) Math.ceil(desc.length() / Math.max(35.0, textW / 6.2)) * 14f));
CustomPanelAPI rowPanel = Global.getSettings().createCustom(rowW, rowH, null);
EliteSkillIconPlugin iconPlug = new EliteSkillIconPlugin(sprite, isElite, disponible);
CustomPanelAPI iconBox = rowPanel.createCustomPanel(iconSz, iconSz, iconPlug);
rowPanel.addComponent(iconBox).inTL(2f, 2f);
TooltipMakerAPI textTp = rowPanel.createUIElement(textW, rowH, false);
LabelAPI lTitle = textTp.addPara(title, cTitle, 0f);
if (lTitle != null && isElite && disponible) {
lTitle.setHighlight(new String[]{eliteTag.trim()});
lTitle.setHighlightColors(new Color[]{new Color(80, 255, 130)});
}
if (!desc.isEmpty()) {
textTp.setParaFont(Fonts.DEFAULT_SMALL);
LabelAPI lDesc = textTp.addPara(desc, Color.LIGHT_GRAY, 2f);
if (lDesc != null && isElite && desc.contains("Elite:")) {
lDesc.setHighlight(new String[]{"Elite:"});
lDesc.setHighlightColors(new Color[]{new Color(255, 215, 0)});
}
textTp.setParaFontDefault();
}
rowPanel.addUIElement(textTp).inTL(iconSz + 10f, 1f);
tp.addCustom(rowPanel, 4f);
}
public static void afficherDetailsVaisseauCible(TooltipMakerAPI tp, FleetMemberAPI member, float width) {
afficherDetailsVaisseauFlotte(tp, member, width);
}
public static void afficherDetailsVaisseauCible(TooltipMakerAPI tp, FleetMemberAPI member) {
afficherDetailsVaisseauFlotte(tp, member, 460f);
}
public static void afficherDetailsVaisseauFlotte(TooltipMakerAPI tp, FleetMemberAPI member, float width) {
if (tp == null || member == null || member.getVariant() == null) return;
ShipVariantAPI v = member.getVariant();
ShipHullSpecAPI hs = v.getHullSpec();
MutableShipStatsAPI st = member.getStats();
int vents = v.getNumFluxVents();
int caps = v.getNumFluxCapacitors();
int baseMaxVC = 10;
if (hs != null && hs.getHullSize() != null) {
if (hs.getHullSize() == HullSize.DESTROYER) baseMaxVC = 20;
else if (hs.getHullSize() == HullSize.CRUISER) baseMaxVC = 30;
else if (hs.getHullSize() == HullSize.CAPITAL_SHIP) baseMaxVC = 50;
}
MutableCharacterStatsAPI cStats = getCharStats(member);
int maxVents = cStats != null ? Math.round(cStats.getMaxVentsBonus().computeEffective(baseMaxVC)) : baseMaxVC;
int maxCaps = cStats != null ? Math.round(cStats.getMaxCapacitorsBonus().computeEffective(baseMaxVC)) : baseMaxVC;
int opUsed = v.computeOPCost(cStats);
int opMax = hs != null ? hs.getOrdnancePoints(cStats) : 0;
float dp = member.getDeploymentPointsCost();
String modHull = hs != null ? X1ModChecker.getNomModOrigineParType(hs.getHullId(), X1ModChecker.TYPE_HULL) : "Vanilla";
X1RefitInspectTabsHelper.ajouterTitreSectionAere(
tp,
(hs != null ? hs.getHullName() : member.getShipName()) + " [" + modHull + "]",
Color.CYAN,
2f
);
String topSummary = "OP: " + opUsed + "/" + opMax
+ "  |  DP: " + Math.round(dp)
+ "  |  Vents: " + vents + "/" + maxVents
+ "  |  Caps: " + caps + "/" + maxCaps;
tp.addPara(topSummary, Color.LIGHT_GRAY, 2f);
int hull = Math.round(st != null ? st.getHullBonus().computeEffective(hs.getHitpoints()) : (hs != null ? hs.getHitpoints() : 0));
int armor = Math.round(st != null ? st.getArmorBonus().computeEffective(hs.getArmorRating()) : (hs != null ? hs.getArmorRating() : 0));
int speed = Math.round(st != null ? st.getMaxSpeed().getModifiedValue() : (hs != null && hs.getEngineSpec() != null ? hs.getEngineSpec().getMaxSpeed() : 0));
int fluxDiss = Math.round(st != null ? st.getFluxDissipation().getModifiedValue() : (hs != null ? hs.getFluxDissipation() : 0));
int fluxCap = Math.round(st != null ? st.getFluxCapacity().getModifiedValue() : (hs != null ? hs.getFluxCapacity() : 0));
tp.addPara(
X1Localisation.tr("Hull: ", "Coque : ") + hull
+ X1Localisation.tr("  |  Armor: ", "  |  Blindage : ") + armor
+ X1Localisation.tr("  |  Speed: ", "  |  Vitesse : ") + speed
+ X1Localisation.tr("  |  Flux: ", "  |  Flux : ") + fluxDiss + "/s (Cap " + fluxCap + ")",
Color.WHITE,
3f
);
X1RefitInspectTabsHelper.afficherSousOngletArmes(tp, null, null, member, "GROUPS");
X1RefitInspectTabsHelper.afficherSousOngletWings(tp, null, member);
afficherTousHullmodsDetailles(tp, member);
afficherSectionAlterationsVaisseau(tp, member);
afficherSectionOfficierVaisseau(tp, member, width);
X1RefitInspectTabsHelper.afficherProfilCommandant(tp, null, width);
}
    public static void afficherTousHullmodsDetailles(TooltipMakerAPI tp, FleetMemberAPI member) {
        if (tp == null || member == null || member.getVariant() == null) return;
        ShipVariantAPI v = member.getVariant();
        ShipHullSpecAPI hs = v.getHullSpec();
        HullSize hSize = hs != null ? hs.getHullSize() : HullSize.CRUISER;

        Set sMods = v.getSMods() != null ? new HashSet(v.getSMods()) : new HashSet();
        Set permaMods = v.getPermaMods() != null ? new HashSet(v.getPermaMods()) : new HashSet();
        List builtIn = (hs != null && hs.getBuiltInMods() != null) ? hs.getBuiltInMods() : new ArrayList();
        List allMods = v.getHullMods() != null ? new ArrayList(v.getHullMods()) : new ArrayList();

        X1RefitInspectTabsHelper.ajouterTitreSectionAere(
                tp,
                X1Localisation.tr("S-MODS  (PERMANENT  UPGRADES)", "S-MODS  (AMELIORATIONS  PERMANENTES)"),
                new Color(255, 215, 0),
                12f
        );
        int cSmod = 0;
        for (int i = 0; i < allMods.size(); i++) {
            String mId = (String) allMods.get(i);
            if (!sMods.contains(mId)) continue;
            cSmod++;
            HullModSpecAPI hm = Global.getSettings().getHullModSpec(mId);
            String name = hm != null ? hm.getDisplayName() : mId;
            String mod = X1ModChecker.getNomModOrigineParType(mId, X1ModChecker.TYPE_HULLMOD);
            String desc = X1RefitInspectTabsHelper.nettoyerDescriptionHullmod(hm, hSize, "");
            afficherCarteHullmodAvecIcone(tp, hm != null ? hm.getSpriteName() : mId, name + " [" + mod + "] - S-Mod", desc, new Color(255, 215, 0));
        }
        if (cSmod == 0) {
            tp.addPara(X1Localisation.tr("   No S-Mod installed.", "   Aucun S-Mod installe."), Color.GRAY, 4f);
        }

        X1RefitInspectTabsHelper.ajouterTitreSectionAere(
                tp,
                X1Localisation.tr("STANDARD,  BUILT-IN  &  D-MODS", "HULLMODS  STANDARDS,  INTEGRES  &  D-MODS"),
                Color.WHITE,
                12f
        );
        int cStd = 0;
        for (int i = 0; i < allMods.size(); i++) {
            String mId = (String) allMods.get(i);
            if (sMods.contains(mId)) continue;
            if (X1RefitModDetector.estHullmodAlteration(mId)) continue;
            cStd++;
            HullModSpecAPI hm = Global.getSettings().getHullModSpec(mId);
            String name = hm != null ? hm.getDisplayName() : mId;
            String mod = X1ModChecker.getNomModOrigineParType(mId, X1ModChecker.TYPE_HULLMOD);
            boolean isDmod = hm != null && hm.hasTag("dmod");
            boolean isBuiltIn = builtIn.contains(mId);
            boolean isPerma = permaMods.contains(mId);
            int op = hm != null ? hm.getCostFor(hSize) : 0;
            String suffix = isDmod ? " - D-Mod" : (isBuiltIn ? " - Built-In" : (isPerma ? " - Perma-Mod" : (" - " + op + " OP")));
            Color col = isDmod ? new Color(235, 95, 95) : (isBuiltIn ? new Color(130, 210, 255) : (isPerma ? new Color(165, 245, 195) : Color.WHITE));
            String desc = X1RefitInspectTabsHelper.nettoyerDescriptionHullmod(hm, hSize, "");
            afficherCarteHullmodAvecIcone(tp, hm != null ? hm.getSpriteName() : mId, name + " [" + mod + "]" + suffix, desc, col);
        }
        if (cStd == 0) {
            tp.addPara(X1Localisation.tr("   No standard hullmod, built-in or D-Mod installed.", "   Aucun hullmod standard, integre ni D-Mod installe."), Color.GRAY, 4f);
        }
    }

    public static void afficherSectionAlterationsVaisseau(TooltipMakerAPI tp, FleetMemberAPI member) {
        if (tp == null || member == null || member.getVariant() == null) return;
        X1RefitInspectTabsHelper.ajouterTitreSectionAere(
                tp,
                X1Localisation.tr("HULL  ALTERATIONS  (EXOTICA  &  SPECIAL  MODULES)", "ALTERATIONS  DE  COQUE  (EXOTICA  &  MODULES  SPECIAUX)"),
                new Color(255, 195, 95),
                12f
        );
        List altList = X1RefitModDetector.listerAlterationsVaisseau(member);
        if (altList.isEmpty()) {
            tp.addPara(X1Localisation.tr("   No hull alteration installed.", "   Aucune alteration de coque installee."), Color.GRAY, 4f);
            return;
        }
        HullSize hSize = member.getHullSpec() != null ? member.getHullSpec().getHullSize() : HullSize.CRUISER;
        for (int i = 0; i < altList.size(); i++) {
            String hmId = (String) altList.get(i);
            HullModSpecAPI hm = Global.getSettings().getHullModSpec(hmId);
            String name = hm != null ? hm.getDisplayName() : hmId;
            String mod = X1ModChecker.getNomModOrigineParType(hmId, X1ModChecker.TYPE_HULLMOD);
            String desc = X1RefitInspectTabsHelper.nettoyerDescriptionHullmod(hm, hSize, "");
            afficherCarteHullmodAvecIcone(tp, hm != null ? hm.getSpriteName() : hmId, name + " [" + mod + "]", desc, new Color(255, 215, 130));
        }
    }

    public static void afficherSectionOfficierVaisseau(TooltipMakerAPI tp, FleetMemberAPI member, float width) {
        if (tp == null || member == null) return;
        PersonAPI cap = member.getCaptain();
        if (cap == null || cap.isDefault()) {
            afficherEncartIAIntegree(tp, member.getVariant());
            return;
        }
        X1RefitInspectTabsHelper.ajouterTitreSectionAere(
                tp,
                X1Localisation.tr("OFFICER  PROFILE  &  TECHNICAL  SKILLS", "PROFIL  &  COMPETENCES  TECHNIQUES  DE  L'OFFICIER"),
                Color.YELLOW,
                12f
        );
        if (cap.isPlayer()) {
            tp.addPara(X1Localisation.tr(
                    "   Piloted directly by the Commander (" + cap.getNameString() + "). See Commander section below.",
                    "   Pilote directement par le Commandant (" + cap.getNameString() + "). Voir la section Commandant ci-dessous."
            ), Color.CYAN, 4f);
            return;
        }
        String pers = (cap.getPersonalityAPI() != null && cap.getPersonalityAPI().getDisplayName() != null)
                ? (" | " + cap.getPersonalityAPI().getDisplayName())
                : "";
        int lvl = cap.getStats() != null ? cap.getStats().getLevel() : 1;
        tp.addPara("   " + cap.getNameString() + " (" + X1Localisation.tr("Lvl ", "Niv ") + lvl + pers + ")", Color.YELLOW, 4f);
        if (cap.getStats() == null || cap.getStats().getSkillsCopy() == null) return;
        List skills = cap.getStats().getSkillsCopy();
        List combatSkills = new ArrayList();
        List implantSkills = new ArrayList();
        for (int i = 0; i < skills.size(); i++) {
            SkillLevelAPI sl = (SkillLevelAPI) skills.get(i);
            if (sl == null || sl.getLevel() <= 0f || sl.getSkill() == null || sl.getSkill().isAptitudeEffect()) continue;
            if (X1RefitSkillHelper.estSkillImplantOuAugment(sl.getSkill().getId())) implantSkills.add(sl);
            else combatSkills.add(sl);
        }
        if (combatSkills.isEmpty()) {
            tp.addPara(X1Localisation.tr("   No active combat skill.", "   Aucune competence de combat active."), Color.GRAY, 4f);
        } else {
            for (int i = 0; i < combatSkills.size(); i++) {
                SkillLevelAPI sl = (SkillLevelAPI) combatSkills.get(i);
                String skId = sl.getSkill().getId();
                String mod = X1ModChecker.getNomModOrigineParType(skId, X1ModChecker.TYPE_SKILL);
                afficherCarteSkillAvecIcone(tp, sl.getSkill(), skId, sl.getSkill().getName(), sl.getLevel(), false, true, mod, width);
            }
        }
        X1RefitInspectTabsHelper.ajouterTitreSectionAere(
                tp,
                X1Localisation.tr("CYBERNETIC  IMPLANTS  &  AUGMENTATIONS", "IMPLANTS  CYBERNETIQUES  &  AUGMENTATIONS"),
                new Color(130, 245, 185),
                12f
        );
        if (implantSkills.isEmpty()) {
            tp.addPara(X1Localisation.tr("   No cybernetic implant installed on officer.", "   Aucun implant cybernetique installe sur l'officier."), Color.GRAY, 4f);
        } else {
            for (int i = 0; i < implantSkills.size(); i++) {
                SkillLevelAPI sl = (SkillLevelAPI) implantSkills.get(i);
                String skId = sl.getSkill().getId();
                String mod = X1ModChecker.getNomModOrigineParType(skId, X1ModChecker.TYPE_SKILL);
                afficherCarteSkillAvecIcone(tp, sl.getSkill(), skId, sl.getSkill().getName(), sl.getLevel(), false, true, mod, width);
            }
        }
    }

    public static String getLibelleMontageSlot(WeaponSlotAPI slot) {
        if (slot == null) return "";
        String mount = slot.isTurret() ? "TURRET" : (slot.isHardpoint() ? "HARDPOINT" : (slot.isBuiltIn() ? "BUILT-IN" : "SLOT"));
        float arc = slot.getArc();
        String arcTxt = (arc <= 5f)
                ? X1Localisation.tr("Fixed", "Fixe")
                : (Math.round(arc) + " deg");
        return mount + " (" + arcTxt + ") | Arc " + arcTxt;
    }

    public static String getSpriteArme(WeaponSpecAPI ws, WeaponSlotAPI slot) {
        if (ws == null) return "";
        if (slot != null && slot.isHardpoint() && ws.getHardpointSpriteName() != null && !ws.getHardpointSpriteName().isEmpty()) {
            return ws.getHardpointSpriteName();
        }
        if (ws.getTurretSpriteName() != null && !ws.getTurretSpriteName().isEmpty()) {
            return ws.getTurretSpriteName();
        }
        if (ws.getHardpointSpriteName() != null && !ws.getHardpointSpriteName().isEmpty()) {
            return ws.getHardpointSpriteName();
        }
        return "";
    }

    public static Color getCouleurChasseur(String role) {
        if (role == null) return Color.WHITE;
        String u = role.toUpperCase();
        if (u.contains("BOMBER")) return new Color(255, 145, 95);
        if (u.contains("INTERCEPTOR")) return new Color(120, 235, 255);
if (u.contains("SUPPORT")) return new Color(150, 255, 165);
return new Color(185, 215, 255);
}
private static boolean estValeurAgcSignificative(String s) {
if (s == null) return false;
String t = s.trim();
if (t.isEmpty() || "[]".equals(t) || "{}".equals(t) || "null".equalsIgnoreCase(t) || "none".equalsIgnoreCase(t) || "default".equalsIgnoreCase(t)) {
return false;
}
return true;
}
private static List extraireValeursAGC(Object entry) {
List out = new ArrayList();
if (entry == null) return out;
if (entry instanceof Collection) {
Iterator it = ((Collection) entry).iterator();
while (it.hasNext()) {
Object item = it.next();
if (item != null) {
String s = String.valueOf(item).trim();
if (estValeurAgcSignificative(s) && !out.contains(s)) out.add(s);
}
}
return out;
}
if (entry instanceof Map) {
Map m = (Map) entry;
Iterator it = m.keySet().iterator();
while (it.hasNext()) {
Object k = it.next();
Object v = m.get(k);
if (v instanceof Collection) {
List sub = extraireValeursAGC(v);
for (int i = 0; i < sub.size(); i++) {
String val = (String) sub.get(i);
if (!out.contains(val)) out.add(val);
}
} else if (v != null) {
String s = String.valueOf(v).trim();
if (estValeurAgcSignificative(s)) {
String line = (k instanceof Integer) ? ("G" + (((Integer) k).intValue() + 1) + ": " + s) : s;
if (!out.contains(line)) out.add(line);
}
}
}
return out;
}
String raw = String.valueOf(entry).trim();
if (estValeurAgcSignificative(raw)) out.add(raw);
return out;
}
private static void extraireValeursDepuisTexteAGC(String raw, String prefix, List out) {
if (raw == null || raw.trim().isEmpty()) return;
String clean = raw.trim();
if (clean.startsWith("[") && clean.endsWith("]") && clean.length() > 2) {
clean = clean.substring(1, clean.length() - 1).trim();
}
String[] parts = clean.split(",");
for (int i = 0; i < parts.length; i++) {
String p = parts[i].trim();
if (estValeurAgcSignificative(p)) {
String line = (prefix != null && !prefix.isEmpty()) ? (prefix + ": " + p) : p;
if (!out.contains(line)) out.add(line);
}
}
}
private static void afficherLigneGroupeAGC(TooltipMakerAPI tp, String grpHeader, String weaponsTxt, String ruleTxt) {
if (tp == null) return;
boolean hasWeapons = weaponsTxt != null && !weaponsTxt.trim().isEmpty();
boolean hasRule = ruleTxt != null && !ruleTxt.trim().isEmpty();
String wPart = hasWeapons ? (" " + weaponsTxt.trim()) : "";
String rPart = hasRule ? (" -> " + ruleTxt.trim()) : "";
String fullLine = "• " + grpHeader + wPart + rPart;
Color baseColor = hasWeapons ? Color.WHITE : new Color(100, 230, 255);
LabelAPI lbl = tp.addPara(fullLine, baseColor, 2f);
if (lbl != null) {
List hlList = new ArrayList();
List colList = new ArrayList();
if (hasWeapons) {
hlList.add(grpHeader);
colList.add(new Color(100, 230, 255));
}
if (hasRule) {
hlList.add(rPart.trim());
colList.add(new Color(255, 215, 110));
}
if (!hlList.isEmpty()) {
lbl.setHighlight((String[]) hlList.toArray(new String[hlList.size()]));
lbl.setHighlightColors((Color[]) colList.toArray(new Color[colList.size()]));
}
}
}
public static void afficherSectionReglagesAGC(TooltipMakerAPI tp, FleetMemberAPI member, X1StructureArchive arc) {
if (tp == null) return;
Map groupRules = new LinkedHashMap();
List shipModes = new ArrayList();
if (member != null && member.getVariant() != null) {
ShipVariantAPI v = member.getVariant();
String mId = member.getId();
String vId = v.getHullVariantId();
List weaponGroups = v.getWeaponGroups();
try {
if (Global.getSector() != null && Global.getSector().getPersistentData() != null) {
Map pData = Global.getSector().getPersistentData();
Iterator it = pData.keySet().iterator();
while (it.hasNext()) {
Object kObj = it.next();
if (kObj == null) continue;
String topKey = String.valueOf(kObj);
String lowTop = topKey.toLowerCase();
if (!lowTop.contains("agc") && !lowTop.contains("gunnery")) continue;
Object topVal = pData.get(kObj);
if (!(topVal instanceof Map)) continue;
Map map = (Map) topVal;
Object shipEntry = null;
if (mId != null && map.containsKey(mId)) shipEntry = map.get(mId);
else if (vId != null && map.containsKey(vId)) shipEntry = map.get(vId);
if (shipEntry == null) continue;
if (lowTop.contains("shipmode") || lowTop.contains("mode")) {
List modes = extraireValeursAGC(shipEntry);
for (int i = 0; i < modes.size(); i++) {
String md = (String) modes.get(i);
if (!shipModes.contains(md)) shipModes.add(md);
}
} else if (shipEntry instanceof Map) {
Map sub = (Map) shipEntry;
Iterator gIt = sub.keySet().iterator();
while (gIt.hasNext()) {
Object gk = gIt.next();
if (!(gk instanceof Integer)) continue;
int gIdx = ((Integer) gk).intValue();
List rules = extraireValeursAGC(sub.get(gk));
if (!rules.isEmpty()) {
Integer keyInt = Integer.valueOf(gIdx);
List existing = (List) groupRules.get(keyInt);
if (existing == null) {
existing = new ArrayList();
groupRules.put(keyInt, existing);
}
for (int r = 0; r < rules.size(); r++) {
String ruleStr = (String) rules.get(r);
if (!existing.contains(ruleStr)) existing.add(ruleStr);
}
}
}
}
}
}
} catch (Throwable ignored) {}
if (shipModes.isEmpty() && X1Plugin.HAS_AGC) {
shipModes.add("NoSystem");
}
boolean hasAnyGroup = (weaponGroups != null && !weaponGroups.isEmpty());
if (!hasAnyGroup && groupRules.isEmpty() && shipModes.isEmpty() && !X1RefitModDetector.aReglageAGC(member)) {
return;
}
X1RefitInspectTabsHelper.ajouterTitreSectionAere(
tp,
X1Localisation.tr("AGC  SETTINGS  (ADVANCED  GUNNERY  CONTROL)", "REGLAGES  AGC  (ADVANCED  GUNNERY  CONTROL)"),
new Color(145, 225, 255),
12f
);
for (int i = 0; i < shipModes.size(); i++) {
String modeVal = String.valueOf(shipModes.get(i));
String prefix = X1Localisation.tr("Ship Mode / AGC System : ", "Mode Vaisseau / Systeme AGC : ");
LabelAPI mLbl = tp.addPara("• " + prefix + modeVal, Color.WHITE, 2f);
if (mLbl != null) {
mLbl.setHighlight(new String[]{prefix.trim(), modeVal});
mLbl.setHighlightColors(new Color[]{new Color(255, 215, 110), new Color(100, 230, 255)});
}
}
int totalGroups = Math.max(weaponGroups != null ? weaponGroups.size() : 0, groupRules.isEmpty() ? 0 : (((Integer) Collections.max(groupRules.keySet())).intValue() + 1));
for (int gIdx = 0; gIdx < totalGroups; gIdx++) {
Integer gKey = Integer.valueOf(gIdx);
List rules = (List) groupRules.get(gKey);
String modeStr = "";
StringBuilder wNames = new StringBuilder();
if (weaponGroups != null && gIdx < weaponGroups.size()) {
WeaponGroupSpec wg = (WeaponGroupSpec) weaponGroups.get(gIdx);
if (wg != null) {
String mName = wg.getType() != null ? wg.getType().name() : "";
boolean isAuto = wg.isAutofireOnByDefault();
modeStr = isAuto ? ("(" + mName + " / AUTO)") : ("(" + mName + ")");
Set seenNames = new HashSet();
if (wg.getSlots() != null) {
for (String sId : wg.getSlots()) {
String wId = v.getWeaponId(sId);
if (wId == null || wId.isEmpty()) continue;
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
String wn = ws != null ? ws.getWeaponName() : wId;
if (!seenNames.contains(wn)) {
seenNames.add(wn);
if (wNames.length() > 0) wNames.append(", ");
wNames.append(wn);
}
}
}
}
}
if (wNames.length() == 0 && (rules == null || rules.isEmpty())) continue;
StringBuilder ruleJoined = new StringBuilder();
if (rules != null && !rules.isEmpty()) {
for (int r = 0; r < rules.size(); r++) {
if (ruleJoined.length() > 0) ruleJoined.append(", ");
ruleJoined.append(rules.get(r));
}
}
String grpHeader = "[G" + (gIdx + 1) + "]" + (!modeStr.isEmpty() ? (" " + modeStr) : "");
afficherLigneGroupeAGC(tp, grpHeader, wNames.toString(), ruleJoined.toString());
}
return;
}
if (arc != null) {
Map arcGroupRules = new LinkedHashMap();
List arcShipModes = new ArrayList();
if (arc.agcMemory != null) {
for (int i = 0; i < arc.agcMemory.size(); i++) {
String entry = String.valueOf(arc.agcMemory.get(i));
int eq = entry.indexOf('=');
String k = (eq > 0) ? entry.substring(0, eq).trim() : "";
String val = (eq > 0) ? entry.substring(eq + 1).trim() : entry.trim();
String lowK = k.toLowerCase();
if (lowK.contains("shipmode") || lowK.contains("mode")) {
extraireValeursDepuisTexteAGC(val, "", arcShipModes);
} else if (lowK.contains("group_")) {
int idxPos = lowK.indexOf("group_") + 6;
int gIdx = X1ArchiveMetaParser.parseIntSafe(lowK.substring(idxPos).replaceAll("[^0-9]", ""), -1);
if (gIdx >= 0) {
Integer gKey = Integer.valueOf(gIdx);
List list = (List) arcGroupRules.get(gKey);
if (list == null) {
list = new ArrayList();
arcGroupRules.put(gKey, list);
}
extraireValeursDepuisTexteAGC(val, "", list);
}
} else {
extraireValeursDepuisTexteAGC(val, k, arcShipModes);
}
}
}
if (arcGroupRules.isEmpty() && arcShipModes.isEmpty() && arc.agcTags.isEmpty()) return;
X1RefitInspectTabsHelper.ajouterTitreSectionAere(
tp,
X1Localisation.tr("AGC  SETTINGS  (ADVANCED  GUNNERY  CONTROL)", "REGLAGES  AGC  (ADVANCED  GUNNERY  CONTROL)"),
new Color(145, 225, 255),
12f
);
for (int i = 0; i < arcShipModes.size(); i++) {
String modeVal = String.valueOf(arcShipModes.get(i));
String prefix = X1Localisation.tr("Ship Mode / AGC System : ", "Mode Vaisseau / Systeme AGC : ");
LabelAPI mLbl = tp.addPara("• " + prefix + modeVal, Color.WHITE, 2f);
if (mLbl != null) {
mLbl.setHighlight(new String[]{prefix.trim(), modeVal});
mLbl.setHighlightColors(new Color[]{new Color(255, 215, 110), new Color(100, 230, 255)});
}
}
List sortedGroups = new ArrayList(arcGroupRules.keySet());
Collections.sort(sortedGroups);
for (int i = 0; i < sortedGroups.size(); i++) {
Integer gKey = (Integer) sortedGroups.get(i);
int gIdx = gKey.intValue();
List rules = (List) arcGroupRules.get(gKey);
if (rules == null || rules.isEmpty()) continue;
StringBuilder ruleJoined = new StringBuilder();
for (int r = 0; r < rules.size(); r++) {
if (ruleJoined.length() > 0) ruleJoined.append(", ");
ruleJoined.append(rules.get(r));
}
afficherLigneGroupeAGC(tp, "[G" + (gIdx + 1) + "]", "", ruleJoined.toString());
}
for (int i = 0; i < arc.agcTags.size(); i++) {
tp.addPara("• Tag AGC : " + arc.agcTags.get(i), new Color(165, 225, 255), 2f);
}
}
}
}