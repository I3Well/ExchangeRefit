package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.SubmarketPlugin;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.econ.SubmarketAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.Submarkets;
import com.fs.starfarer.api.loading.FighterWingSpecAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import com.fs.starfarer.api.util.Misc;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class X1GlobalInventoryScanner {

    public static final String SOURCE_CARGO = "CARGO";
    public static final String SOURCE_STORAGE = "STORAGE";
    public static final String SOURCE_SHIP = "SHIP";

    public static class ItemLocationEntry {
        public String itemId = "";
        public String displayName = "";
        public boolean isWing = false;
        public String sourceType = SOURCE_CARGO;
        public String locationId = "";
        public String locationName = "";
        public String starSystemName = "";
        public int count = 0;
        public boolean isDockedOrNear = false;
        public SectorEntityToken targetEntity = null;
        public SubmarketAPI submarketRef = null;
        public FleetMemberAPI donorShipRef = null;
    }

    public static class GlobalInventorySnapshot {
        public Map weaponEntries = new HashMap();
        public Map wingEntries = new HashMap();
        public Set knownWeapons = new HashSet();
        public Set knownFighters = new HashSet();
        public Set knownHullmods = new HashSet();
        public Set knownHulls = new HashSet();
        public int totalRemoteLocations = 0;
    }

    public static GlobalInventorySnapshot scannerInventaireGlobal(X1RefitState state) {
        GlobalInventorySnapshot snap = new GlobalInventorySnapshot();
        if (Global.getSector() == null) return snap;

        CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
        if (fleet != null && fleet.getCargo() != null) {
            scannerCargo(fleet.getCargo(), SOURCE_CARGO, "PLAYER_CARGO",
                    X1Localisation.tr("Fleet Cargo", "Soute de Flotte"), "", true, null, null, snap);
        }

        scannerStockagesSecteur(fleet, snap);
        scannerVaisseauxDonneurs(fleet, state, snap);
        scannerBlueprintsJoueur(snap);

        return snap;
    }

    private static void scannerStockagesSecteur(CampaignFleetAPI fleet, GlobalInventorySnapshot snap) {
        Set visitedCargos = new HashSet();
        Set countedLocations = new HashSet();

        if (Global.getSector().getEconomy() != null) {
            List markets = Global.getSector().getEconomy().getMarketsCopy();
            for (int i = 0; i < markets.size(); i++) {
                MarketAPI m = (MarketAPI) markets.get(i);
                if (m == null) continue;
                SectorEntityToken primary = m.getPrimaryEntity();
                if (primary != null && primary.isDiscoverable()) continue;
                boolean near = estFlotteProcheOuAmarree(fleet, primary);
                String sysName = (primary != null && primary.getContainingLocation() != null)
                        ? primary.getContainingLocation().getNameWithLowercaseType() : "";

                List subs = m.getSubmarketsCopy();
                if (subs == null) continue;
                for (int s = 0; s < subs.size(); s++) {
                    SubmarketAPI sub = (SubmarketAPI) subs.get(s);
                    if (sub == null || !estSubmarketStockageJoueurLegitime(m, sub, near)) continue;
                    CargoAPI c = null;
                    try { c = sub.getCargo(); } catch (Throwable t) {}
                    if (c == null || visitedCargos.contains(c)) continue;
                    visitedCargos.add(c);

                    String locId = m.getId() + "_" + sub.getSpecId();
                    String locLabel = m.getName() + " (" + sub.getNameOneLine() + ")";
                    int beforeW = snap.weaponEntries.size();
                    int beforeF = snap.wingEntries.size();
                    scannerCargo(c, SOURCE_STORAGE, locId, locLabel, sysName, near, primary, sub, snap);
                    if ((snap.weaponEntries.size() > beforeW || snap.wingEntries.size() > beforeF) && !countedLocations.contains(locId)) {
                        countedLocations.add(locId);
                        snap.totalRemoteLocations++;
                    }
                }
            }
        }

        List allSystems = Global.getSector().getStarSystems();
        if (allSystems != null) {
            for (int i = 0; i < allSystems.size(); i++) {
                com.fs.starfarer.api.campaign.StarSystemAPI sys = (com.fs.starfarer.api.campaign.StarSystemAPI) allSystems.get(i);
                if (sys == null) continue;
                List entities = sys.getAllEntities();
                for (int e = 0; e < entities.size(); e++) {
                    SectorEntityToken ent = (SectorEntityToken) entities.get(e);
                    if (ent == null || ent.isDiscoverable()) continue;
                    MarketAPI m = ent.getMarket();
                    if (m == null) continue;
                    boolean near = estFlotteProcheOuAmarree(fleet, ent);
                    String sysName = sys.getNameWithLowercaseType();
                    List subs = m.getSubmarketsCopy();
                    if (subs == null) continue;
                    for (int s = 0; s < subs.size(); s++) {
                        SubmarketAPI sub = (SubmarketAPI) subs.get(s);
                        if (sub == null || !estSubmarketStockageJoueurLegitime(m, sub, near)) continue;
                        CargoAPI c = null;
                        try { c = sub.getCargo(); } catch (Throwable t) {}
                        if (c == null || visitedCargos.contains(c)) continue;
                        visitedCargos.add(c);

                        String locId = ent.getId() + "_" + sub.getSpecId();
                        String locLabel = ent.getName() + " (" + sub.getNameOneLine() + ")";
                        int beforeW = snap.weaponEntries.size();
                        int beforeF = snap.wingEntries.size();
                        scannerCargo(c, SOURCE_STORAGE, locId, locLabel, sysName, near, ent, sub, snap);
                        if ((snap.weaponEntries.size() > beforeW || snap.wingEntries.size() > beforeF) && !countedLocations.contains(locId)) {
                            countedLocations.add(locId);
                            snap.totalRemoteLocations++;
                        }
                    }
                }
            }
        }
    }

    private static boolean estSubmarketStockageJoueurLegitime(MarketAPI m, SubmarketAPI sub, boolean isDockedOrNear) {
        if (m == null || sub == null) return false;
        String id = sub.getSpecId();
        if (m.isPlayerOwned()) {
            return Submarkets.SUBMARKET_STORAGE.equals(id) || Submarkets.LOCAL_RESOURCES.equals(id);
        }
        if (Submarkets.SUBMARKET_STORAGE.equals(id)) {
            if (isDockedOrNear) return true;
            try {
                if (sub.getPlugin() != null) {
                    return sub.getPlugin().getOnClickAction(null) == SubmarketPlugin.OnClickAction.OPEN_SUBMARKET;
                }
            } catch (Throwable t) {}
            return false;
        }
        return false;
    }

    public static boolean estFlotteProcheOuAmarree(CampaignFleetAPI fleet, SectorEntityToken target) {
        if (fleet == null || target == null) return false;
        if (fleet.getContainingLocation() != target.getContainingLocation()) return false;
        try {
            if (Global.getSector().getCampaignUI() != null
                    && Global.getSector().getCampaignUI().getCurrentInteractionDialog() != null) {
                SectorEntityToken inter = Global.getSector().getCampaignUI().getCurrentInteractionDialog().getInteractionTarget();
                if (inter == target) return true;
                if (inter != null && inter.getMarket() != null && inter.getMarket() == target.getMarket()) return true;
            }
        } catch (Throwable t) {}
        float dist = Misc.getDistance(fleet.getLocation(), target.getLocation());
        return dist <= 160f;
    }

    private static void scannerCargo(CargoAPI cargo, String sourceType, String locId, String locLabel,
                                     String sysName, boolean near, SectorEntityToken entity,
                                     SubmarketAPI sub, GlobalInventorySnapshot snap) {
        if (cargo == null) return;
        List weapons = cargo.getWeapons();
        if (weapons != null) {
            for (int i = 0; i < weapons.size(); i++) {
                CargoAPI.CargoItemQuantity q = (CargoAPI.CargoItemQuantity) weapons.get(i);
                if (q == null || q.getCount() <= 0 || q.getItem() == null) continue;
                String wId = q.getItem().toString();
                WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
                String name = (ws != null) ? ws.getWeaponName() : wId;
                ajouterEntree(snap.weaponEntries, wId, name, false, sourceType, locId, locLabel, sysName, q.getCount(), near, entity, sub, null);
            }
        }
        List fighters = cargo.getFighters();
        if (fighters != null) {
            for (int i = 0; i < fighters.size(); i++) {
                CargoAPI.CargoItemQuantity q = (CargoAPI.CargoItemQuantity) fighters.get(i);
                if (q == null || q.getCount() <= 0 || q.getItem() == null) continue;
                String fId = q.getItem().toString();
FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(fId);
String name = (fs != null) ? fs.getWingName() : fId;
ajouterEntree(snap.wingEntries, fId, name, true, sourceType, locId, locLabel, sysName, q.getCount(), near, entity, sub, null);
}
}
}
private static void scannerVaisseauxDonneurs(CampaignFleetAPI fleet, X1RefitState state, GlobalInventorySnapshot snap) {
if (fleet == null || fleet.getFleetData() == null) return;
List members = fleet.getFleetData().getMembersInPriorityOrder();
for (int i = 0; i < members.size(); i++) {
FleetMemberAPI m = (FleetMemberAPI) members.get(i);
if (m == null || m.getVariant() == null) continue;
if (state != null && state.lockedShipIds != null && state.lockedShipIds.contains(m.getId())) continue;
if (state != null && state.estVaisseauVerrouille(m.getId())) continue;
ShipVariantAPI v = m.getVariant();
Map wCounts = new HashMap();
for (String sId : v.getFittedWeaponSlots()) {
if (v.getHullSpec().getBuiltInWeapons().containsKey(sId)) continue;
String wId = v.getWeaponId(sId);
if (wId == null || wId.isEmpty()) continue;
Integer cur = (Integer) wCounts.get(wId);
wCounts.put(wId, new Integer((cur != null ? cur.intValue() : 0) + 1));
}
java.util.Iterator it = wCounts.keySet().iterator();
while (it.hasNext()) {
String wId = (String) it.next();
int qty = ((Integer) wCounts.get(wId)).intValue();
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
String name = (ws != null) ? ws.getWeaponName() : wId;
ajouterEntree(snap.weaponEntries, wId, name, false, SOURCE_SHIP, m.getId(),
X1Localisation.tr("Ship: ", "Vaisseau : ") + m.getShipName(), "", qty, true, null, null, m);
}
List wings = v.getFittedWings();
int builtInWings = v.getHullSpec().getBuiltInWings() != null ? v.getHullSpec().getBuiltInWings().size() : 0;
Map fCounts = new HashMap();
for (int w = builtInWings; w < wings.size(); w++) {
String fId = (String) wings.get(w);
if (fId == null || fId.isEmpty()) continue;
Integer cur = (Integer) fCounts.get(fId);
fCounts.put(fId, new Integer((cur != null ? cur.intValue() : 0) + 1));
}
java.util.Iterator itF = fCounts.keySet().iterator();
while (itF.hasNext()) {
String fId = (String) itF.next();
int qty = ((Integer) fCounts.get(fId)).intValue();
FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(fId);
String name = (fs != null) ? fs.getWingName() : fId;
ajouterEntree(snap.wingEntries, fId, name, true, SOURCE_SHIP, m.getId(),
X1Localisation.tr("Ship: ", "Vaisseau : ") + m.getShipName(), "", qty, true, null, null, m);
}
}
}
private static void scannerBlueprintsJoueur(GlobalInventorySnapshot snap) {
if (Global.getSector() == null || Global.getSector().getPlayerFaction() == null) return;
com.fs.starfarer.api.campaign.FactionAPI pf = Global.getSector().getPlayerFaction();
if (pf.getKnownWeapons() != null) snap.knownWeapons.addAll(pf.getKnownWeapons());
if (pf.getKnownFighters() != null) snap.knownFighters.addAll(pf.getKnownFighters());
if (pf.getKnownHullMods() != null) snap.knownHullmods.addAll(pf.getKnownHullMods());
if (pf.getKnownShips() != null) snap.knownHulls.addAll(pf.getKnownShips());
}
private static void ajouterEntree(Map targetMap, String itemId, String displayName, boolean isWing,
String sourceType, String locId, String locLabel, String sysName,
int count, boolean near, SectorEntityToken entity,
SubmarketAPI sub, FleetMemberAPI donor) {
List list = (List) targetMap.get(itemId);
if (list == null) {
list = new ArrayList();
targetMap.put(itemId, list);
}
ItemLocationEntry entry = new ItemLocationEntry();
entry.itemId = itemId;
entry.displayName = displayName;
entry.isWing = isWing;
entry.sourceType = sourceType;
entry.locationId = locId;
entry.locationName = locLabel;
entry.starSystemName = sysName;
entry.count = count;
entry.isDockedOrNear = near;
entry.targetEntity = entity;
entry.submarketRef = sub;
entry.donorShipRef = donor;
list.add(entry);
}
public static int getTotalDisponible(GlobalInventorySnapshot snap, String itemId, boolean isWing) {
if (snap == null || itemId == null) return 0;
Map map = isWing ? snap.wingEntries : snap.weaponEntries;
List list = (List) map.get(itemId);
if (list == null) return 0;
int sum = 0;
for (int i = 0; i < list.size(); i++) {
sum += ((ItemLocationEntry) list.get(i)).count;
}
return sum;
}
public static String resumerProvenances(GlobalInventorySnapshot snap, String itemId, boolean isWing) {
if (snap == null || itemId == null) return "";
Map map = isWing ? snap.wingEntries : snap.weaponEntries;
List list = (List) map.get(itemId);
if (list == null || list.isEmpty()) return "";
StringBuilder sb = new StringBuilder();
for (int i = 0; i < list.size(); i++) {
ItemLocationEntry e = (ItemLocationEntry) list.get(i);
if (e.count <= 0) continue;
if (sb.length() > 0) sb.append(" + ");
sb.append(e.count).append("x ").append(e.locationName);
if (SOURCE_STORAGE.equals(e.sourceType) && e.isDockedOrNear) {
sb.append(X1Localisation.tr(" [DOCKED]", " [AMARRE]"));
}
}
return sb.toString();
}
public static boolean preleverDepuisStockageProche(ItemLocationEntry entry, int qty) {
if (entry == null || qty <= 0 || !SOURCE_STORAGE.equals(entry.sourceType)) return false;
if (!entry.isDockedOrNear || entry.submarketRef == null) return false;
try {
CargoAPI subCargo = entry.submarketRef.getCargo();
CargoAPI playerCargo = Global.getSector().getPlayerFleet().getCargo();
if (subCargo == null || playerCargo == null) return false;
if (entry.isWing) {
int avail = subCargo.getNumFighters(entry.itemId);
int take = Math.min(avail, qty);
if (take <= 0) return false;
subCargo.removeFighters(entry.itemId, take);
playerCargo.addFighters(entry.itemId, take);
} else {
int avail = subCargo.getNumWeapons(entry.itemId);
int take = Math.min(avail, qty);
if (take <= 0) return false;
subCargo.removeWeapons(entry.itemId, take);
playerCargo.addWeapons(entry.itemId, take);
}
entry.count -= qty;
return true;
} catch (Throwable t) {
return false;
}
}
}