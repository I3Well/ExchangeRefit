package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.impl.campaign.intel.BaseIntelPlugin;
import com.fs.starfarer.api.loading.FighterWingSpecAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.IntelUIAPI;
import com.fs.starfarer.api.ui.SectorMapAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class X1ShoppingListIntel extends BaseIntelPlugin {

    public static final String BTN_CLEAR_LIST = "X1_SHOPPING_CLEAR_ALL";
    public static final String BTN_COURSE_PREFIX = "X1_SHOPPING_COURSE_";

    public static class ShoppingEntry {
        public String itemId = "";
        public String itemName = "";
        public boolean isWing = false;
        public int countNeeded = 1;
        public String targetShipId = "";
        public String targetShipName = "";
        public String sourceLocationName = "";
        public String sourceEntityId = "";
    }

    private List entries = new ArrayList();

    public static X1ShoppingListIntel getOuCreer() {
        if (Global.getSector() == null || Global.getSector().getIntelManager() == null) return null;
        List existing = Global.getSector().getIntelManager().getIntel(X1ShoppingListIntel.class);
        if (existing != null && !existing.isEmpty()) {
            return (X1ShoppingListIntel) existing.get(0);
        }
        X1ShoppingListIntel intel = new X1ShoppingListIntel();
        Global.getSector().getIntelManager().addIntel(intel, true);
        return intel;
    }

    public static X1ShoppingListIntel getExistant() {
        if (Global.getSector() == null || Global.getSector().getIntelManager() == null) return null;
        List existing = Global.getSector().getIntelManager().getIntel(X1ShoppingListIntel.class);
        if (existing != null && !existing.isEmpty()) {
            return (X1ShoppingListIntel) existing.get(0);
        }
        return null;
    }

    public static void ajouterArticle(String itemId, String itemName, boolean isWing, int qty,
                                      String targetShipId, String targetShipName,
                                      String sourceLocName, SectorEntityToken sourceEntity) {
        if (itemId == null || itemId.isEmpty() || qty <= 0) return;
        X1ShoppingListIntel intel = getOuCreer();
        if (intel == null) return;
        intel.ajouterOuCumuler(itemId, itemName, isWing, qty, targetShipId, targetShipName,
                sourceLocName, sourceEntity != null ? sourceEntity.getId() : "");
        intel.setNew(true);
    }

    public static void effacerListeComplete() {
        X1ShoppingListIntel intel = getExistant();
        if (intel != null) {
            intel.entries.clear();
            intel.endImmediately();
            if (Global.getSector() != null && Global.getSector().getIntelManager() != null) {
                Global.getSector().getIntelManager().removeIntel(intel);
            }
        }
    }

    public static int getNombreArticlesActifs() {
        X1ShoppingListIntel intel = getExistant();
        if (intel == null) return 0;
        intel.nettoyerArticlesSatisfait();
        return intel.entries.size();
    }

    public void ajouterOuCumuler(String itemId, String itemName, boolean isWing, int qty,
                                 String targetShipId, String targetShipName,
                                 String sourceLocName, String sourceEntityId) {
        for (int i = 0; i < entries.size(); i++) {
            ShoppingEntry e = (ShoppingEntry) entries.get(i);
            if (e.itemId.equals(itemId) && e.isWing == isWing && e.targetShipId.equals(targetShipId)) {
                e.countNeeded += qty;
                if (sourceLocName != null && !sourceLocName.isEmpty()) e.sourceLocationName = sourceLocName;
                if (sourceEntityId != null && !sourceEntityId.isEmpty()) e.sourceEntityId = sourceEntityId;
                return;
            }
        }
        ShoppingEntry ne = new ShoppingEntry();
        ne.itemId = itemId;
        ne.itemName = (itemName != null && !itemName.isEmpty()) ? itemName : resoudreNom(itemId, isWing);
        ne.isWing = isWing;
        ne.countNeeded = qty;
        ne.targetShipId = targetShipId != null ? targetShipId : "";
        ne.targetShipName = targetShipName != null ? targetShipName : "";
        ne.sourceLocationName = sourceLocName != null ? sourceLocName : "";
        ne.sourceEntityId = sourceEntityId != null ? sourceEntityId : "";
        entries.add(ne);
    }

    private String resoudreNom(String id, boolean isWing) {
        if (isWing) {
            FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(id);
            if (fs != null) return fs.getWingName();
        } else {
            WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(id);
            if (ws != null) return ws.getWeaponName();
        }
        return id;
    }

    public void nettoyerArticlesSatisfait() {
        if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null) return;
        com.fs.starfarer.api.campaign.CargoAPI cargo = Global.getSector().getPlayerFleet().getCargo();
        List members = Global.getSector().getPlayerFleet().getFleetData().getMembersInPriorityOrder();

        Iterator it = entries.iterator();
        while (it.hasNext()) {
            ShoppingEntry e = (ShoppingEntry) it.next();
            int inCargo = (cargo != null) ? (e.isWing ? cargo.getNumFighters(e.itemId) : cargo.getNumWeapons(e.itemId)) : 0;
            int onTargetShip = compterSurVaisseauCible(members, e.targetShipId, e.itemId, e.isWing);
            if ((inCargo + onTargetShip) >= e.countNeeded) {
                it.remove();
            }
        }
        if (entries.isEmpty()) {
            endImmediately();
            if (Global.getSector().getIntelManager() != null) {
                Global.getSector().getIntelManager().removeIntel(this);
            }
        }
    }

    private int compterSurVaisseauCible(List members, String shipId, String itemId, boolean isWing) {
        if (shipId == null || shipId.isEmpty() || members == null) return 0;
        for (int i = 0; i < members.size(); i++) {
            FleetMemberAPI m = (FleetMemberAPI) members.get(i);
            if (m == null || !shipId.equals(m.getId()) || m.getVariant() == null) continue;
            int count = 0;
            if (isWing) {
                List wings = m.getVariant().getFittedWings();
                for (int w = 0; w < wings.size(); w++) {
                    if (itemId.equals(wings.get(w))) count++;
                }
            } else {
                for (String sId : m.getVariant().getFittedWeaponSlots()) {
                    if (itemId.equals(m.getVariant().getWeaponId(sId))) count++;
                }
            }
            return count;
        }
        return 0;
    }

    @Override
    protected void advanceImpl(float amount) {
        nettoyerArticlesSatisfait();
    }

    @Override
    public String getSmallDescriptionTitle() {
        return X1Localisation.tr("ExchangeRefit — Equipment Shopping List", "ExchangeRefit — Liste de Courses Equipement");
    }

    @Override
    public void createSmallDescription(TooltipMakerAPI info, float width, float height) {
        nettoyerArticlesSatisfait();
        Color h = Misc.getHighlightColor();
        Color tc = Misc.getTextColor();
        float pad = 4f;

        info.addPara(X1Localisation.tr(
                "Equipment stored in your personal storages or previously spotted in visited markets. Note: public market inventories rotate monthly, so items seen during past visits may no longer be in stock.",
                "Equipements reperes dans vos stockages personnels ou sur des marches deja visites. Note : les stocks des marches tournent chaque mois, un article vu lors d'une visite passee peut ne plus etre disponible."
        ), tc, pad);

        if (entries.isEmpty()) {
            info.addPara(X1Localisation.tr("All equipment on this list has been retrieved!", "Tous les equipements de cette liste ont ete recuperes !"), Color.GREEN, 8f);
            return;
        }

        for (int i = 0; i < entries.size(); i++) {
            ShoppingEntry e = (ShoppingEntry) entries.get(i);
            String typeTag = e.isWing ? "[WING] " : "[WEAPON] ";
            String shipTxt = !e.targetShipName.isEmpty()
                    ? (X1Localisation.tr(" -> For: ", " -> Pour : ") + e.targetShipName) : "";
            String locTxt = !e.sourceLocationName.isEmpty()
                    ? (e.sourceLocationName.contains("(Storage)")
                        ? (X1Localisation.tr(" | Your Personal Storage: ", " | Votre Stockage Personnel : ") + e.sourceLocationName)
                        : (X1Localisation.tr(" | Visited Market: ", " | Marche Visite : ") + e.sourceLocationName + X1Localisation.tr(" (Subject to market rotation)", " (Sujet a la rotation des stocks)")))
                    : X1Localisation.tr(" | Source: Blueprint / To acquire", " | Source : Plan / A acquerir");

            info.addPara("• " + typeTag + e.countNeeded + "x " + e.itemName + shipTxt, h, 6f);
            info.addPara("   " + locTxt, Color.CYAN, 2f);

            if (!e.sourceEntityId.isEmpty()) {
                SectorEntityToken ent = Global.getSector().getEntityById(e.sourceEntityId);
                if (ent != null) {
                    ButtonAPI btnCourse = info.addButton(
X1Localisation.tr("Lay in Course -> ", "Tracer Cap Auto -> ") + ent.getName(),
BTN_COURSE_PREFIX + i, Misc.getBasePlayerColor(), Misc.getDarkPlayerColor(),
Alignment.MID, com.fs.starfarer.api.ui.CutStyle.C2_MENU, width - 20f, 22f, 3f);
}
}
}
info.addSpacer(10f);
info.addButton(
X1Localisation.tr("Clear Entire Shopping List", "Effacer Toute la Liste de Courses"),
BTN_CLEAR_LIST, new Color(255, 110, 110), new Color(65, 20, 20),
Alignment.MID, com.fs.starfarer.api.ui.CutStyle.C2_MENU, width - 10f, 24f, 6f);
}
@Override
public void buttonPressConfirmed(Object buttonId, IntelUIAPI ui) {
if (!(buttonId instanceof String)) return;
String id = (String) buttonId;
if (BTN_CLEAR_LIST.equals(id)) {
effacerListeComplete();
if (ui != null) ui.updateUIForItem(this);
return;
}
if (id.startsWith(BTN_COURSE_PREFIX)) {
try {
int idx = Integer.parseInt(id.substring(BTN_COURSE_PREFIX.length()));
if (idx >= 0 && idx < entries.size()) {
ShoppingEntry e = (ShoppingEntry) entries.get(idx);
SectorEntityToken ent = Global.getSector().getEntityById(e.sourceEntityId);
if (ent != null && Global.getSector() != null) {
Global.getSector().layInCourseFor(ent);
}
}
} catch (Throwable t) {}
}
}
@Override
public boolean doesButtonHaveConfirmDialog(Object buttonId) {
return BTN_CLEAR_LIST.equals(buttonId);
}
@Override
public void createConfirmationPrompt(Object buttonId, TooltipMakerAPI prompt) {
prompt.addPara(X1Localisation.tr(
"Are you sure you want to delete your entire ExchangeRefit shopping list?",
"Voulez-vous vraiment effacer toute votre liste de courses ExchangeRefit ?"
), Misc.getTextColor(), 4f);
}
@Override
public String getIcon() {
return Global.getSettings().getSpriteName("intel", "fleet_log");
}
@Override
public Set getIntelTags(SectorMapAPI map) {
Set tags = super.getIntelTags(map);
tags.add(Tags.INTEL_FLEET_LOG);
return tags;
}
@Override
public SectorEntityToken getMapLocation(SectorMapAPI map) {
for (int i = 0; i < entries.size(); i++) {
ShoppingEntry e = (ShoppingEntry) entries.get(i);
if (!e.sourceEntityId.isEmpty()) {
SectorEntityToken ent = Global.getSector().getEntityById(e.sourceEntityId);
if (ent != null) return ent;
}
}
return null;
}
public List getEntries() {
return entries;
}
}