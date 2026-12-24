package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI;
import com.fs.starfarer.api.characters.MutableCharacterStatsAPI.SkillLevelAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.characters.SkillSpecAPI;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.MutableStat;
import com.fs.starfarer.api.combat.MutableStat.StatMod;
import com.fs.starfarer.api.combat.ShieldAPI.ShieldType;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.combat.StatBonus;
import com.fs.starfarer.api.combat.WeaponAPI.WeaponType;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.fleet.FleetMemberType;
import com.fs.starfarer.api.loading.FighterWingSpecAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import com.fs.starfarer.api.loading.WingRole;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class X1RefitStatsCalc {

    public static class WeaponCalculatedRow {
        public String slotId = "";
        public String weaponId = "";
        public String name = "";
        public String typeLabel = "";
        public int opCost = 0;
        public int baseDps = 0;
        public int modDps = 0;
        public int baseRange = 0;
        public int modRange = 0;
        public int baseFluxSec = 0;
        public int modFluxSec = 0;
        public boolean isPD = false;
        public boolean isMissile = false;
        public DamageType damageType = DamageType.OTHER;
    }

    public static class ModifierSourceGain {
        public String sourceCategory = "";
        public String name = "";
        public String summary = "";
    }

    public static class TacticalStats {
        public int opUsed = 0;
        public int opMax = 0;
        public int smodCount = 0;
        public int weaponCount = 0;
        public int wingCount = 0;
        public int totalBays = 0;
        public int wingCountFighters = 0;
        public int wingCountInterceptors = 0;
        public int wingCountBombers = 0;
        public int wingCountSupport = 0;
        public int wingBaseDps = 0;
        public int wingModDps = 0;
        public int wingKinDps = 0;
        public int wingHeDps = 0;
        public int wingEnDps = 0;
        public int wingFragDps = 0;
        public int wingMaxRange = 0;
        public float wingBaseAvgRefit = 0f;
        public float wingModAvgRefit = 0f;
        public String wingNamesSummary = "";

        public int dpBase = 0;
        public int dpEffective = 0;
        public int vents = 0;
        public int caps = 0;

        public int baseHull = 0;
        public int hull = 0;
        public String hullSources = "";

        public int baseArmor = 0;
        public int armor = 0;
        public String armorSources = "";

        public int baseTopSpeed = 0;
        public int topSpeed = 0;
        public String speedSources = "";

        public int baseFluxCapacity = 0;
        public int equippedFluxCapacity = 0;
        public int fluxCapacity = 0;
        public String fluxCapSources = "";

        public int baseFluxDissipation = 0;
        public int equippedFluxDissipation = 0;
        public int fluxDissipation = 0;
        public String fluxDissSources = "";

        public int shieldEffectiveHp = 0;
        public float shieldEfficiency = 1.0f;
        public float fullVentSeconds = 0f;

        public float suppliesPerMonth = 0f;
        public int maxBurn = 0;
        public int fuelCap = 0;
        public float fuelPerLY = 0f;
        public int cargoCap = 0;
        public int minCrew = 0;
        public int maxCrew = 0;
        public int sensorStrength = 0;
        public int sensorProfile = 0;

        public int baseTotalDps = 0;
        public int totalDps = 0;
        public int sustainedDps = 0;
        public String totalDpsSources = "";

        public int baseWeaponFluxPerSec = 0;
        public int weaponFluxPerSec = 0;
        public float baseDpsPerFlux = 0f;
        public float modDpsPerFlux = 0f;

        public int baseKinDps = 0;
        public int kinDps = 0;
        public String kinSources = "";

        public int baseHeDps = 0;
        public int heDps = 0;
        public String heSources = "";

        public int baseEnDps = 0;
        public int enDps = 0;
        public String enSources = "";

        public int baseFragDps = 0;
        public int fragDps = 0;
        public String fragSources = "";

        public int baseMisDps = 0;
        public int misDps = 0;
        public String misSources = "";

        public int baseEmpPerSec = 0;
        public int empPerSec = 0;
        public String empSources = "";

        public int pdCount = 0;
        public int basePdDps = 0;
        public int pdDps = 0;
        public String pdSources = "";

        public int baseWeightedRange = 0;
        public int weightedRange = 0;
        public String rangeSources = "";
        public int minCombatRange = 0;
        public int maxWeaponRange = 0;

        public List weaponDetails = new ArrayList();
        public List modifierGains = new ArrayList();
    }

    public static TacticalStats calculerStatsVaisseau(FleetMemberAPI member) {
        return calculerStatsVaisseau(member, null);
    }

    public static TacticalStats calculerStatsVaisseau(FleetMemberAPI member, PersonAPI commanderOverride) {
        TacticalStats st = new TacticalStats();
        if (member == null || member.getVariant() == null) return st;

        ShipVariantAPI var = member.getVariant();
        ShipHullSpecAPI hs = var.getHullSpec();
        MutableShipStatsAPI stats = member.getStats();
        if (hs == null || stats == null) return st;

        try {
            member.updateStats();
        } catch (Throwable ignored) {}

        st.opMax = hs.getOrdnancePoints(null);
        st.opUsed = st.opMax - var.getUnusedOP(null);
        st.smodCount = (var.getSMods() != null) ? var.getSMods().size() : 0;
        st.totalBays = hs.getFighterBays();
        List fittedWings = new ArrayList();
        if (var.getFittedWings() != null) {
            for (int i = 0; i < var.getFittedWings().size(); i++) {
                String wId = (String) var.getFittedWings().get(i);
                if (wId != null && !wId.isEmpty()) fittedWings.add(wId);
            }
        }
        st.wingCount = fittedWings.size();
        calculerMetriquesWings(fittedWings, stats, st);

        st.dpBase = (int) hs.getSuppliesToRecover();
        st.dpEffective = (int) member.getDeploymentPointsCost();

        st.baseHull = (int) hs.getHitpoints();
        st.hull = (int) stats.getHullBonus().computeEffective(hs.getHitpoints());
        st.hullSources = joindreSources(extraireSourcesStatBonus(stats.getHullBonus(), false));

        st.baseArmor = (int) hs.getArmorRating();
        st.armor = (int) stats.getArmorBonus().computeEffective(hs.getArmorRating());
        st.armorSources = joindreSources(extraireSourcesStatBonus(stats.getArmorBonus(), false));

        st.baseTopSpeed = hs.getEngineSpec() != null ? (int) hs.getEngineSpec().getMaxSpeed() : 0;
        st.topSpeed = (int) stats.getMaxSpeed().getModifiedValue();
        st.speedSources = joindreSources(extraireSourcesMutableStat(stats.getMaxSpeed(), false));

        int vents = var.getNumFluxVents();
        int caps = var.getNumFluxCapacitors();
        st.vents = vents;
        st.caps = caps;
        st.baseFluxCapacity = (int) hs.getFluxCapacity();
        st.equippedFluxCapacity = st.baseFluxCapacity + (caps * 200);
        st.fluxCapacity = (int) stats.getFluxCapacity().getModifiedValue();
        st.fluxCapSources = joindreSources(extraireSourcesMutableStat(stats.getFluxCapacity(), true));

        st.baseFluxDissipation = (int) hs.getFluxDissipation();
        st.equippedFluxDissipation = st.baseFluxDissipation + (vents * 10);
        st.fluxDissipation = (int) stats.getFluxDissipation().getModifiedValue();
        st.fluxDissSources = joindreSources(extraireSourcesMutableStat(stats.getFluxDissipation(), true));

        if (st.fluxDissipation > 0) {
            st.fullVentSeconds = (float) st.fluxCapacity / (float) st.fluxDissipation;
        }

        if (hs.getShieldType() != ShieldType.NONE && hs.getShieldType() != null && hs.getShieldSpec() != null) {
            float baseEff = hs.getShieldSpec().getFluxPerDamageAbsorbed();
            float modEff = baseEff * stats.getShieldDamageTakenMult().getModifiedValue();
            st.shieldEfficiency = Math.max(0.05f, modEff);
            st.shieldEffectiveHp = Math.round(st.fluxCapacity / st.shieldEfficiency);
        }

        st.suppliesPerMonth = stats.getSuppliesPerMonth().getModifiedValue();
        st.maxBurn = (int) stats.getMaxBurnLevel().getModifiedValue();
        st.fuelCap = (int) member.getFuelCapacity();
        st.fuelPerLY = member.getFuelUse();
        st.cargoCap = (int) member.getCargoCapacity();
        st.minCrew = (int) member.getMinCrew();
        st.maxCrew = (int) member.getMaxCrew();
        st.sensorStrength = (int) stats.getSensorStrength().getModifiedValue();
        st.sensorProfile = (int) stats.getSensorProfile().getModifiedValue();

        long baseRangeWeightSum = 0L;
        int baseRangeTotalDps = 0;
        long modRangeWeightSum = 0L;
        int modRangeTotalDps = 0;
        int minRng = Integer.MAX_VALUE;
        int maxRng = 0;

        Set allDpsSrc = new LinkedHashSet();
Set allRangeSrc = new LinkedHashSet();
Set kinSrc = new LinkedHashSet();
Set heSrc = new LinkedHashSet();
Set enSrc = new LinkedHashSet();
Set fragSrc = new LinkedHashSet();
Set misSrc = new LinkedHashSet();
Set pdSrc = new LinkedHashSet();
Set empSrc = new LinkedHashSet();
for (String slotId : var.getFittedWeaponSlots()) {
String wId = var.getWeaponId(slotId);
if (wId == null || wId.isEmpty() || !X1ModChecker.existeDansJeu(wId, X1ModChecker.TYPE_WEAPON)) continue;
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
if (ws == null) continue;
WeaponCalculatedRow row = calculerLigneArme(slotId, ws, stats, var);
st.weaponDetails.add(row);
st.weaponCount++;
st.baseTotalDps += row.baseDps;
st.totalDps += row.modDps;
st.baseWeaponFluxPerSec += row.baseFluxSec;
st.weaponFluxPerSec += row.modFluxSec;
Set wDpsSources = collecterSourcesDpsArme(ws, stats);
allDpsSrc.addAll(wDpsSources);
if (row.isPD) {
st.pdCount++;
st.basePdDps += row.baseDps;
st.pdDps += row.modDps;
pdSrc.addAll(wDpsSources);
}
if (row.isMissile) {
st.baseMisDps += row.baseDps;
st.misDps += row.modDps;
misSrc.addAll(wDpsSources);
} else if (row.damageType == DamageType.KINETIC) {
st.baseKinDps += row.baseDps;
st.kinDps += row.modDps;
kinSrc.addAll(wDpsSources);
} else if (row.damageType == DamageType.HIGH_EXPLOSIVE) {
st.baseHeDps += row.baseDps;
st.heDps += row.modDps;
heSrc.addAll(wDpsSources);
} else if (row.damageType == DamageType.ENERGY) {
st.baseEnDps += row.baseDps;
st.enDps += row.modDps;
enSrc.addAll(wDpsSources);
} else if (row.damageType == DamageType.FRAGMENTATION) {
st.baseFragDps += row.baseDps;
st.fragDps += row.modDps;
fragSrc.addAll(wDpsSources);
}
if (ws.getDerivedStats() != null && ws.getDerivedStats().getEmpPerSecond() > 0f) {
float empBase = ws.getDerivedStats().getEmpPerSecond();
st.baseEmpPerSec += Math.round(empBase);
st.empPerSec += Math.round(empBase * getMultiplicateurCadenceEtDegats(ws, stats));
empSrc.addAll(wDpsSources);
}
if (row.modRange > 0) {
if (row.modRange > maxRng) maxRng = row.modRange;
if (!row.isPD && row.modRange < minRng) minRng = row.modRange;
if (!row.isPD) {
int bWeight = Math.max(1, row.baseDps);
baseRangeWeightSum += (long) row.baseRange * bWeight;
baseRangeTotalDps += bWeight;
int mWeight = Math.max(1, row.modDps);
modRangeWeightSum += (long) row.modRange * mWeight;
modRangeTotalDps += mWeight;
allRangeSrc.addAll(collecterSourcesPorteeArme(ws, stats));
}
}
}
if (baseRangeTotalDps > 0) st.baseWeightedRange = (int) (baseRangeWeightSum / baseRangeTotalDps);
if (modRangeTotalDps > 0) st.weightedRange = (int) (modRangeWeightSum / modRangeTotalDps);
st.minCombatRange = (minRng == Integer.MAX_VALUE) ? 0 : minRng;
st.maxWeaponRange = maxRng;
st.totalDpsSources = joindreSources(allDpsSrc);
st.rangeSources = joindreSources(allRangeSrc);
st.kinSources = joindreSources(kinSrc);
st.heSources = joindreSources(heSrc);
st.enSources = joindreSources(enSrc);
st.fragSources = joindreSources(fragSrc);
st.misSources = joindreSources(misSrc);
st.pdSources = joindreSources(pdSrc);
st.empSources = joindreSources(empSrc);
if (st.baseWeaponFluxPerSec > 0) {
st.baseDpsPerFlux = (float) st.baseTotalDps / (float) st.baseWeaponFluxPerSec;
}
if (st.weaponFluxPerSec > 0) {
st.modDpsPerFlux = (float) st.totalDps / (float) st.weaponFluxPerSec;
}
if (st.weaponFluxPerSec <= st.fluxDissipation || st.weaponFluxPerSec <= 0) {
st.sustainedDps = st.totalDps;
} else {
float ratio = (float) st.fluxDissipation / (float) st.weaponFluxPerSec;
st.sustainedDps = Math.round(st.totalDps * Math.min(1f, ratio));
}
collecterGainsModificateurs(member, var, stats, st.modifierGains, commanderOverride);
return st;
}
public static void calculerMetriquesWings(List wingIds, MutableShipStatsAPI shipStats, TacticalStats st) {
if (st == null || wingIds == null || wingIds.isEmpty()) return;
float baseDpsSum = 0f;
float modDpsSum = 0f;
float kinSum = 0f;
float heSum = 0f;
float enSum = 0f;
float fragSum = 0f;
float baseRefitSum = 0f;
float modRefitSum = 0f;
int refitCount = 0;
int maxRng = 0;
List names = new ArrayList();
for (int i = 0; i < wingIds.size(); i++) {
String wId = String.valueOf(wingIds.get(i));
if (wId == null || wId.isEmpty() || !X1ModChecker.existeDansJeu(wId, X1ModChecker.TYPE_FIGHTER)) continue;
FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(wId);
if (fs == null) continue;
if (fs.getWingName() != null && !fs.getWingName().isEmpty()) {
names.add(fs.getWingName());
}
WingRole role = fs.getRole();
if (role == WingRole.BOMBER) st.wingCountBombers++;
else if (role == WingRole.INTERCEPTOR) st.wingCountInterceptors++;
else if (role == WingRole.SUPPORT) st.wingCountSupport++;
else st.wingCountFighters++;
float rBase = fs.getRefitTime();
if (rBase > 0f) {
float rMod = (shipStats != null && shipStats.getFighterRefitTimeMult() != null)
? (rBase * shipStats.getFighterRefitTimeMult().getModifiedValue())
: rBase;
baseRefitSum += rBase;
modRefitSum += rMod;
refitCount++;
}
int count = Math.max(1, fs.getNumFighters());
ShipVariantAPI fv = fs.getVariant();
if (fv != null && fv.getFittedWeaponSlots() != null) {
for (String sId : fv.getFittedWeaponSlots()) {
String fwId = fv.getWeaponId(sId);
if (fwId == null || fwId.isEmpty()) continue;
try {
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(fwId);
if (ws == null) continue;
float wDps = ws.getDerivedStats() != null ? ws.getDerivedStats().getDps() : 0f;
float effDps = wDps;
int rng = Math.round(ws.getMaxRange());
if (shipStats != null) {
WeaponType wt = ws.getType();
if (wt == WeaponType.BALLISTIC) {
effDps *= shipStats.getBallisticWeaponDamageMult().getModifiedValue();
effDps *= shipStats.getBallisticRoFMult().getModifiedValue();
rng = Math.round(shipStats.getBallisticWeaponRangeBonus().computeEffective(rng));
} else if (wt == WeaponType.ENERGY) {
effDps *= shipStats.getEnergyWeaponDamageMult().getModifiedValue();
effDps *= shipStats.getEnergyRoFMult().getModifiedValue();
rng = Math.round(shipStats.getEnergyWeaponRangeBonus().computeEffective(rng));
} else if (wt == WeaponType.MISSILE) {
effDps *= shipStats.getMissileWeaponDamageMult().getModifiedValue();
effDps *= shipStats.getMissileRoFMult().getModifiedValue();
rng = Math.round(shipStats.getMissileWeaponRangeBonus().computeEffective(rng));
}
}
if (rng > maxRng) maxRng = rng;
float wingSlotBase = wDps * count;
float wingSlotMod = effDps * count;
baseDpsSum += wingSlotBase;
modDpsSum += wingSlotMod;
DamageType dt = ws.getDamageType();
if (dt == DamageType.KINETIC) kinSum += wingSlotMod;
else if (dt == DamageType.HIGH_EXPLOSIVE) heSum += wingSlotMod;
else if (dt == DamageType.ENERGY) enSum += wingSlotMod;
else if (dt == DamageType.FRAGMENTATION) fragSum += wingSlotMod;
} catch (Throwable ignored) {}
}
}
}
st.wingBaseDps = Math.round(baseDpsSum);
st.wingModDps = Math.round(modDpsSum);
st.wingKinDps = Math.round(kinSum);
st.wingHeDps = Math.round(heSum);
st.wingEnDps = Math.round(enSum);
st.wingFragDps = Math.round(fragSum);
st.wingMaxRange = maxRng;
if (refitCount > 0) {
st.wingBaseAvgRefit = baseRefitSum / refitCount;
st.wingModAvgRefit = modRefitSum / refitCount;
}
StringBuilder sbNames = new StringBuilder();
for (int i = 0; i < names.size(); i++) {
if (i > 0) sbNames.append(", ");
sbNames.append(names.get(i));
}
st.wingNamesSummary = sbNames.toString();
}
    private static Set extraireSourcesStatBonus(StatBonus sb, boolean includeVentsCaps) {
        Set out = new LinkedHashSet();
        if (sb == null) return out;
        try {
            collecterDepuisMapStatMods(sb.getFlatBonuses(), out, includeVentsCaps);
            collecterDepuisMapStatMods(sb.getPercentBonuses(), out, includeVentsCaps);
            collecterDepuisMapStatMods(sb.getMultBonuses(), out, includeVentsCaps);
        } catch (Throwable ignored) {}
        return out;
    }

    private static Set extraireSourcesMutableStat(MutableStat ms, boolean includeVentsCaps) {
        Set out = new LinkedHashSet();
        if (ms == null) return out;
        try {
            collecterDepuisMapStatMods(ms.getFlatMods(), out, includeVentsCaps);
            collecterDepuisMapStatMods(ms.getPercentMods(), out, includeVentsCaps);
            collecterDepuisMapStatMods(ms.getMultMods(), out, includeVentsCaps);
        } catch (Throwable ignored) {}
        return out;
    }

    private static void collecterDepuisMapStatMods(Map map, Set out, boolean includeVentsCaps) {
        if (map == null || map.isEmpty()) return;
        Iterator it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry entry = (Map.Entry) it.next();
            String key = entry.getKey() != null ? String.valueOf(entry.getKey()) : "";
            Object valObj = entry.getValue();
            if (valObj instanceof StatMod) {
                StatMod sm = (StatMod) valObj;
                String label = resoudreLibelleSourceStatMod(key, sm, includeVentsCaps);
                if (!label.isEmpty()) out.add(label);
            }
        }
    }

    private static String resoudreLibelleSourceStatMod(String key, StatMod sm, boolean includeVentsCaps) {
        String k = (key != null) ? key.trim() : "";
        String desc = (sm != null && sm.desc != null) ? sm.desc.trim() : "";
        String lowKey = k.toLowerCase();
        String lowDesc = desc.toLowerCase();
        if (lowKey.contains("vents") || lowDesc.contains("flux vents")) {
            return includeVentsCaps ? X1Localisation.tr("Vents", "Vents") : "";
        }
        if (lowKey.contains("capacitors") || lowDesc.contains("flux capacitors")) {
            return includeVentsCaps ? X1Localisation.tr("Caps", "Caps") : "";
        }
        if (lowKey.contains("cr_") || lowKey.startsWith("cr") || lowDesc.contains("combat readiness")) {
            return "CR";
        }
        if (!k.isEmpty()) {
            try {
                if (X1ModChecker.existeDansJeu(k, X1ModChecker.TYPE_HULLMOD)) {
                    HullModSpecAPI hm = Global.getSettings().getHullModSpec(k);
                    if (hm != null && hm.getDisplayName() != null && !hm.getDisplayName().isEmpty()) {
                        return hm.getDisplayName();
                    }
                }
            } catch (Throwable ignored) {}
            try {
                if (X1ModChecker.existeDansJeu(k, X1ModChecker.TYPE_SKILL)) {
                    SkillSpecAPI sk = Global.getSettings().getSkillSpec(k);
                    if (sk != null && sk.getName() != null && !sk.getName().isEmpty()) {
                        return sk.getName();
                    }
                }
            } catch (Throwable ignored) {}
        }
        if (!desc.isEmpty()) {
            String clean = desc;
            int colonIdx = clean.indexOf(':');
            if (colonIdx > 0) clean = clean.substring(0, colonIdx).trim();
            if (clean.endsWith(" (S-mod)")) clean = clean.substring(0, clean.length() - 8).trim();
            if (!clean.isEmpty()) return clean;
        }
        return k;
    }

    private static String joindreSources(Set sources) {
        if (sources == null || sources.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        Iterator it = sources.iterator();
        int count = 0;
        while (it.hasNext()) {
            String s = String.valueOf(it.next());
            if (s == null || s.trim().isEmpty()) continue;
            if (count > 0) sb.append(", ");
            sb.append(s.trim());
            count++;
        }
        return sb.toString();
    }

    private static Set collecterSourcesDpsArme(WeaponSpecAPI ws, MutableShipStatsAPI stats) {
        Set out = new LinkedHashSet();
        if (ws == null || stats == null) return out;
        WeaponType wt = ws.getType();
        if (wt == WeaponType.BALLISTIC) {
            out.addAll(extraireSourcesMutableStat(stats.getBallisticWeaponDamageMult(), false));
            out.addAll(extraireSourcesMutableStat(stats.getBallisticRoFMult(), false));
        } else if (wt == WeaponType.ENERGY) {
            out.addAll(extraireSourcesMutableStat(stats.getEnergyWeaponDamageMult(), false));
            out.addAll(extraireSourcesMutableStat(stats.getEnergyRoFMult(), false));
        } else if (wt == WeaponType.MISSILE) {
            out.addAll(extraireSourcesMutableStat(stats.getMissileWeaponDamageMult(), false));
            out.addAll(extraireSourcesMutableStat(stats.getMissileRoFMult(), false));
        } else if (wt == WeaponType.HYBRID) {
            out.addAll(extraireSourcesMutableStat(stats.getBallisticWeaponDamageMult(), false));
            out.addAll(extraireSourcesMutableStat(stats.getEnergyWeaponDamageMult(), false));
            out.addAll(extraireSourcesMutableStat(stats.getBallisticRoFMult(), false));
            out.addAll(extraireSourcesMutableStat(stats.getEnergyRoFMult(), false));
        } else if (wt == WeaponType.COMPOSITE) {
            out.addAll(extraireSourcesMutableStat(stats.getBallisticWeaponDamageMult(), false));
            out.addAll(extraireSourcesMutableStat(stats.getMissileWeaponDamageMult(), false));
            out.addAll(extraireSourcesMutableStat(stats.getBallisticRoFMult(), false));
            out.addAll(extraireSourcesMutableStat(stats.getMissileRoFMult(), false));
        } else if (wt == WeaponType.SYNERGY) {
            out.addAll(extraireSourcesMutableStat(stats.getEnergyWeaponDamageMult(), false));
            out.addAll(extraireSourcesMutableStat(stats.getMissileWeaponDamageMult(), false));
            out.addAll(extraireSourcesMutableStat(stats.getEnergyRoFMult(), false));
            out.addAll(extraireSourcesMutableStat(stats.getMissileRoFMult(), false));
        }
        if (ws.isBeam()) {
            out.addAll(extraireSourcesMutableStat(stats.getBeamWeaponDamageMult(), false));
        }
        if (ws.getAIHints().contains(com.fs.starfarer.api.combat.WeaponAPI.AIHints.PD)
                || ws.getAIHints().contains(com.fs.starfarer.api.combat.WeaponAPI.AIHints.PD_ONLY)) {
            out.addAll(extraireSourcesMutableStat(stats.getDamageToFighters(), false));
        }
        return out;
    }

    private static Set collecterSourcesPorteeArme(WeaponSpecAPI ws, MutableShipStatsAPI stats) {
        Set out = new LinkedHashSet();
        if (ws == null || stats == null) return out;
        WeaponType wt = ws.getType();
        if (wt == WeaponType.BALLISTIC) {
            out.addAll(extraireSourcesStatBonus(stats.getBallisticWeaponRangeBonus(), false));
        } else if (wt == WeaponType.ENERGY) {
            out.addAll(extraireSourcesStatBonus(stats.getEnergyWeaponRangeBonus(), false));
        } else if (wt == WeaponType.MISSILE) {
            out.addAll(extraireSourcesStatBonus(stats.getMissileWeaponRangeBonus(), false));
        } else if (wt == WeaponType.HYBRID) {
            out.addAll(extraireSourcesStatBonus(stats.getBallisticWeaponRangeBonus(), false));
            out.addAll(extraireSourcesStatBonus(stats.getEnergyWeaponRangeBonus(), false));
        } else if (wt == WeaponType.COMPOSITE) {
            out.addAll(extraireSourcesStatBonus(stats.getBallisticWeaponRangeBonus(), false));
            out.addAll(extraireSourcesStatBonus(stats.getMissileWeaponRangeBonus(), false));
        } else if (wt == WeaponType.SYNERGY) {
            out.addAll(extraireSourcesStatBonus(stats.getEnergyWeaponRangeBonus(), false));
            out.addAll(extraireSourcesStatBonus(stats.getMissileWeaponRangeBonus(), false));
        }
        if (ws.isBeam()) {
            out.addAll(extraireSourcesStatBonus(stats.getBeamWeaponRangeBonus(), false));
        }
        return out;
    }

    private static PersonAPI construireCommandantSimuleArchive(X1StructureArchive arc) {
        if (arc == null || arc.commanderSkillsMeta == null || arc.commanderSkillsMeta.isEmpty()) return null;
        try {
            PersonAPI simCmd = Global.getFactory().createPerson();
            if (arc.commander != null && !arc.commander.isEmpty() && !"Inconnu".equalsIgnoreCase(arc.commander) && !"Unknown".equalsIgnoreCase(arc.commander)) {
                simCmd.getName().setFirst(arc.commander);
                simCmd.getName().setLast("");
            }
            if (arc.commanderLevel > 0) {
                simCmd.getStats().setLevel(arc.commanderLevel);
            }
            for (int i = 0; i < arc.commanderSkillsMeta.size(); i++) {
                X1SkillArchiveMeta sm = (X1SkillArchiveMeta) arc.commanderSkillsMeta.get(i);
                if (sm == null || sm.skillId == null || sm.skillId.isEmpty()) continue;
                if (X1ModChecker.existeDansJeu(sm.skillId, X1ModChecker.TYPE_SKILL)) {
                    simCmd.getStats().setSkillLevel(sm.skillId, Math.max(1, sm.level));
                }
            }
            return simCmd;
        } catch (Throwable ignored) {}
        return null;
    }

    public static TacticalStats calculerStatsArchive(X1StructureArchive arc, FleetMemberAPI cibleFallback) {
        if (arc == null) return new TacticalStats();
        if (arc.hullId != null && !arc.hullId.isEmpty() && X1ModChecker.existeDansJeu(arc.hullId, X1ModChecker.TYPE_HULL)) {
            try {
                ShipHullSpecAPI hs = Global.getSettings().getHullSpec(arc.hullId);
ShipVariantAPI simVar = Global.getSettings().createEmptyVariant("x1_sim_" + arc.hullId, hs);
simVar.setNumFluxVents(arc.fluxVents);
simVar.setNumFluxCapacitors(arc.fluxCapacitors);
for (int i = 0; i < arc.smods.size(); i++) {
String hm = (String) arc.smods.get(i);
if (X1ModChecker.existeDansJeu(hm, X1ModChecker.TYPE_HULLMOD)) simVar.addPermaMod(hm, true);
}
for (int i = 0; i < arc.permaMods.size(); i++) {
String hm = (String) arc.permaMods.get(i);
if (X1ModChecker.existeDansJeu(hm, X1ModChecker.TYPE_HULLMOD) && !simVar.hasHullMod(hm)) {
simVar.addPermaMod(hm, false);
}
}
for (int i = 0; i < arc.hullmods.size(); i++) {
String hm = (String) arc.hullmods.get(i);
if (X1ModChecker.existeDansJeu(hm, X1ModChecker.TYPE_HULLMOD) && !simVar.hasHullMod(hm)) {
simVar.addMod(hm);
}
}
for (Object key : arc.armes.keySet()) {
String sId = String.valueOf(key);
String wId = String.valueOf(arc.armes.get(key));
if (X1ModChecker.existeDansJeu(wId, X1ModChecker.TYPE_WEAPON)) {
simVar.addWeapon(sId, wId);
}
}
for (int i = 0; i < arc.wings.size(); i++) {
String fId = String.valueOf(arc.wings.get(i));
if (X1ModChecker.existeDansJeu(fId, X1ModChecker.TYPE_FIGHTER)) {
simVar.setWingId(i, fId);
}
}
FleetMemberAPI simMember = Global.getFactory().createFleetMember(FleetMemberType.SHIP, simVar);
PersonAPI simCommander = construireCommandantSimuleArchive(arc);
boolean isPlayerPiloted = arc.officerIsPlayer
|| (arc.officier != null && !arc.officier.isEmpty() && arc.officier.equalsIgnoreCase(arc.commander));
if (isPlayerPiloted && simCommander != null) {
simMember.setCaptain(simCommander);
} else if (arc.skillsMeta != null && !arc.skillsMeta.isEmpty()) {
PersonAPI simCap = Global.getFactory().createPerson();
if (arc.officerLevelInt > 0) simCap.getStats().setLevel(arc.officerLevelInt);
for (int i = 0; i < arc.skillsMeta.size(); i++) {
X1SkillArchiveMeta sm = (X1SkillArchiveMeta) arc.skillsMeta.get(i);
if (sm != null && X1ModChecker.existeDansJeu(sm.skillId, X1ModChecker.TYPE_SKILL)) {
simCap.getStats().setSkillLevel(sm.skillId, Math.max(1, sm.level));
}
}
simMember.setCaptain(simCap);
}
if (simCommander != null) {
try {
CampaignFleetAPI tmpFleet = Global.getFactory().createEmptyFleet("player", "x1_sim_fleet", true);
tmpFleet.setCommander(simCommander);
tmpFleet.getFleetData().addFleetMember(simMember);
tmpFleet.getFleetData().syncIfNeeded();
} catch (Throwable ignored) {}
}
if (simMember.getRepairTracker() != null) {
float targetCr = (arc.crPct >= 0) ? (arc.crPct / 100f) : 0.70f;
simMember.getRepairTracker().setCR(Math.max(0f, Math.min(1f, targetCr)));
}
simMember.updateStats();
TacticalStats res = calculerStatsVaisseau(simMember, simCommander);
if (res.opUsed <= 0) res.opUsed = calculerOpEstimeArchive(arc, cibleFallback);
if (res.smodCount <= 0 && arc.smods != null) res.smodCount = arc.smods.size();
if (res.weaponCount <= 0 && arc.armes != null) res.weaponCount = arc.armes.size();
if (res.wingCount <= 0 && arc.wings != null) {
res.wingCount = arc.wings.size();
calculerMetriquesWings(arc.wings, simMember.getStats(), res);
}
if (res.totalBays <= 0 && hs != null) res.totalBays = hs.getFighterBays();
return res;
} catch (Throwable ignored) {}
}
return calculerStatsArchiveFallback(arc, cibleFallback);
}
private static TacticalStats calculerStatsArchiveFallback(X1StructureArchive arc, FleetMemberAPI cibleFallback) {
TacticalStats st = new TacticalStats();
st.opMax = arc.hullOpMax;
st.opUsed = calculerOpEstimeArchive(arc, cibleFallback);
st.smodCount = (arc.smods != null) ? arc.smods.size() : 0;
st.weaponCount = (arc.armes != null) ? arc.armes.size() : 0;
st.wingCount = (arc.wings != null) ? arc.wings.size() : 0;
st.totalBays = st.wingCount;
calculerMetriquesWings(arc.wings, null, st);
st.vents = arc.fluxVents;
st.caps = arc.fluxCapacitors;
st.baseHull = 0;
st.hull = 0;
st.baseArmor = arc.hullArmor;
st.armor = arc.hullArmor;
st.baseFluxCapacity = arc.hullCapacity;
st.equippedFluxCapacity = arc.hullCapacity + (arc.fluxCapacitors * 200);
st.fluxCapacity = st.equippedFluxCapacity;
st.baseFluxDissipation = arc.hullDissipation;
st.equippedFluxDissipation = arc.hullDissipation + (arc.fluxVents * 10);
st.fluxDissipation = st.equippedFluxDissipation;
if (st.fluxDissipation > 0) {
st.fullVentSeconds = (float) st.fluxCapacity / (float) st.fluxDissipation;
}
long rangeWeightSum = 0L;
int rangeTotalDps = 0;
int minRng = Integer.MAX_VALUE;
int maxRng = 0;
for (int i = 0; i < arc.armesMeta.size(); i++) {
X1ArmeArchiveMeta am = (X1ArmeArchiveMeta) arc.armesMeta.get(i);
if (am == null) continue;
int dps = Math.round(am.dps);
int flx = Math.round(am.fluxPerSec);
st.baseTotalDps += dps;
st.totalDps += dps;
st.baseWeaponFluxPerSec += flx;
st.weaponFluxPerSec += flx;
String dt = am.damageType != null ? am.damageType.toUpperCase() : "";
String mt = am.mountType != null ? am.mountType.toUpperCase() : "";
if ("MISSILE".equals(mt)) {
st.baseMisDps += dps;
st.misDps += dps;
} else if ("KINETIC".equals(dt)) {
st.baseKinDps += dps;
st.kinDps += dps;
} else if ("HIGH_EXPLOSIVE".equals(dt)) {
st.baseHeDps += dps;
st.heDps += dps;
} else if ("ENERGY".equals(dt)) {
st.baseEnDps += dps;
st.enDps += dps;
} else if ("FRAGMENTATION".equals(dt)) {
st.baseFragDps += dps;
st.fragDps += dps;
}
if (am.range > 0) {
if (am.range > maxRng) maxRng = am.range;
if (am.range < minRng) minRng = am.range;
int w = Math.max(1, dps);
rangeWeightSum += (long) am.range * w;
rangeTotalDps += w;
}
}
if (rangeTotalDps > 0) {
st.baseWeightedRange = (int) (rangeWeightSum / rangeTotalDps);
st.weightedRange = st.baseWeightedRange;
}
st.minCombatRange = (minRng == Integer.MAX_VALUE) ? 0 : minRng;
st.maxWeaponRange = maxRng;
if (st.weaponFluxPerSec > 0) {
st.baseDpsPerFlux = (float) st.totalDps / (float) st.weaponFluxPerSec;
st.modDpsPerFlux = st.baseDpsPerFlux;
}
if (st.weaponFluxPerSec <= st.fluxDissipation || st.weaponFluxPerSec <= 0) {
st.sustainedDps = st.totalDps;
} else {
st.sustainedDps = Math.round(st.totalDps * ((float) st.fluxDissipation / (float) st.weaponFluxPerSec));
}
if (arc.commanderSkillsMeta != null) {
String cmdTitle = (arc.commander != null && !arc.commander.isEmpty()) ? arc.commander : X1Localisation.tr("Archived Cmd", "Cmd Archive");
for (int i = 0; i < arc.commanderSkillsMeta.size(); i++) {
X1SkillArchiveMeta sm = (X1SkillArchiveMeta) arc.commanderSkillsMeta.get(i);
if (sm == null || sm.skillId == null || sm.skillId.isEmpty()) continue;
ModifierSourceGain mg = new ModifierSourceGain();
mg.sourceCategory = X1Localisation.tr("Cmd Skill", "Skill Cmd");
mg.name = ((sm.displayName != null && !sm.displayName.isEmpty()) ? sm.displayName : sm.skillId)
+ (sm.level >= 2 ? " [ELITE]" : "") + " (" + cmdTitle + ")";
String skDesc = X1RefitSkillHelper.extraireDescriptionTechniqueSkill(sm.skillId, sm.level >= 2);
mg.summary = !skDesc.isEmpty() ? skDesc : X1Localisation.tr("Archived commander perk", "Bonus commandant archive");
st.modifierGains.add(mg);
}
}
return st;
}
private static WeaponCalculatedRow calculerLigneArme(String slotId, WeaponSpecAPI ws, MutableShipStatsAPI stats, ShipVariantAPI var) {
WeaponCalculatedRow row = new WeaponCalculatedRow();
row.slotId = slotId;
row.weaponId = ws.getWeaponId();
row.name = ws.getWeaponName();
row.damageType = ws.getDamageType() != null ? ws.getDamageType() : DamageType.OTHER;
row.isMissile = (ws.getType() == WeaponType.MISSILE);
row.isPD = ws.getAIHints().contains(com.fs.starfarer.api.combat.WeaponAPI.AIHints.PD)
|| ws.getAIHints().contains(com.fs.starfarer.api.combat.WeaponAPI.AIHints.PD_ONLY);
row.typeLabel = row.isMissile ? "MISSILE" : row.damageType.name();
row.opCost = Math.round(ws.getOrdnancePointCost(null));
float baseDps = (ws.getDerivedStats() != null) ? ws.getDerivedStats().getDps() : 0f;
float baseFlux = (ws.getDerivedStats() != null) ? ws.getDerivedStats().getFluxPerSecond() : 0f;
float baseRange = ws.getMaxRange();
row.baseDps = Math.round(baseDps);
row.baseFluxSec = Math.round(baseFlux);
row.baseRange = Math.round(baseRange);
float dmgRofMult = getMultiplicateurCadenceEtDegats(ws, stats);
float fluxMult = getMultiplicateurFluxArme(ws, stats);
float modRange = getPorteeModifieeArme(ws, stats);
row.modDps = Math.round(baseDps * dmgRofMult);
row.modFluxSec = Math.round(baseFlux * fluxMult);
row.modRange = Math.round(modRange);
return row;
}
public static float getMultiplicateurCadenceEtDegats(WeaponSpecAPI ws, MutableShipStatsAPI stats) {
if (ws == null || stats == null) return 1.0f;
float dmgMult = 1.0f;
float rofMult = 1.0f;
WeaponType wt = ws.getType();
if (wt == WeaponType.BALLISTIC) {
dmgMult *= stats.getBallisticWeaponDamageMult().getModifiedValue();
rofMult *= stats.getBallisticRoFMult().getModifiedValue();
} else if (wt == WeaponType.ENERGY) {
dmgMult *= stats.getEnergyWeaponDamageMult().getModifiedValue();
rofMult *= stats.getEnergyRoFMult().getModifiedValue();
} else if (wt == WeaponType.MISSILE) {
dmgMult *= stats.getMissileWeaponDamageMult().getModifiedValue();
rofMult *= stats.getMissileRoFMult().getModifiedValue();
} else if (wt == WeaponType.HYBRID) {
dmgMult *= Math.max(stats.getBallisticWeaponDamageMult().getModifiedValue(), stats.getEnergyWeaponDamageMult().getModifiedValue());
rofMult *= Math.max(stats.getBallisticRoFMult().getModifiedValue(), stats.getEnergyRoFMult().getModifiedValue());
} else if (wt == WeaponType.COMPOSITE) {
dmgMult *= Math.max(stats.getBallisticWeaponDamageMult().getModifiedValue(), stats.getMissileWeaponDamageMult().getModifiedValue());
rofMult *= Math.max(stats.getBallisticRoFMult().getModifiedValue(), stats.getMissileRoFMult().getModifiedValue());
} else if (wt == WeaponType.SYNERGY) {
dmgMult *= Math.max(stats.getEnergyWeaponDamageMult().getModifiedValue(), stats.getMissileWeaponDamageMult().getModifiedValue());
rofMult *= Math.max(stats.getEnergyRoFMult().getModifiedValue(), stats.getMissileRoFMult().getModifiedValue());
}
if (ws.isBeam()) {
dmgMult *= stats.getBeamWeaponDamageMult().getModifiedValue();
}
if (ws.getAIHints().contains(com.fs.starfarer.api.combat.WeaponAPI.AIHints.PD)
|| ws.getAIHints().contains(com.fs.starfarer.api.combat.WeaponAPI.AIHints.PD_ONLY)) {
dmgMult *= stats.getDamageToFighters().getModifiedValue();
}
return Math.max(0.1f, dmgMult * rofMult);
}
public static float getMultiplicateurFluxArme(WeaponSpecAPI ws, MutableShipStatsAPI stats) {
if (ws == null || stats == null) return 1.0f;
float fluxMult = 1.0f;
float rofMult = 1.0f;
WeaponType wt = ws.getType();
if (wt == WeaponType.BALLISTIC) {
fluxMult *= stats.getBallisticWeaponFluxCostMod().computeEffective(1.0f);
rofMult *= stats.getBallisticRoFMult().getModifiedValue();
} else if (wt == WeaponType.ENERGY) {
fluxMult *= stats.getEnergyWeaponFluxCostMod().computeEffective(1.0f);
rofMult *= stats.getEnergyRoFMult().getModifiedValue();
} else if (wt == WeaponType.MISSILE) {
fluxMult *= stats.getMissileWeaponFluxCostMod().computeEffective(1.0f);
rofMult *= stats.getMissileRoFMult().getModifiedValue();
}
if (ws.isBeam()) {
fluxMult *= stats.getBeamWeaponFluxCostMult().getModifiedValue();
}
return Math.max(0.05f, fluxMult * rofMult);
}
public static float getPorteeModifieeArme(WeaponSpecAPI ws, MutableShipStatsAPI stats) {
if (ws == null || stats == null) return ws != null ? ws.getMaxRange() : 0f;
float base = ws.getMaxRange();
WeaponType wt = ws.getType();
if (wt == WeaponType.BALLISTIC) {
return stats.getBallisticWeaponRangeBonus().computeEffective(base);
}
if (wt == WeaponType.ENERGY) {
return stats.getEnergyWeaponRangeBonus().computeEffective(base);
}
if (wt == WeaponType.MISSILE) {
return stats.getMissileWeaponRangeBonus().computeEffective(base);
}
if (wt == WeaponType.HYBRID) {
return Math.max(stats.getBallisticWeaponRangeBonus().computeEffective(base), stats.getEnergyWeaponRangeBonus().computeEffective(base));
}
return base;
}
private static void collecterGainsModificateurs(FleetMemberAPI member, ShipVariantAPI var, MutableShipStatsAPI stats, List out, PersonAPI commanderOverride) {
if (out == null || var == null) return;
HullSize hSize = (var.getHullSpec() != null) ? var.getHullSpec().getHullSize() : HullSize.CRUISER;
Set smods = new HashSet(var.getSMods());
Set builtIns = new HashSet(var.getHullSpec().getBuiltInMods());
for (String hmId : var.getHullMods()) {
if (!X1ModChecker.existeDansJeu(hmId, X1ModChecker.TYPE_HULLMOD)) continue;
HullModSpecAPI spec = Global.getSettings().getHullModSpec(hmId);
if (spec == null || spec.isHiddenEverywhere()) continue;
ModifierSourceGain mg = new ModifierSourceGain();
if (spec.hasTag("dmod")) mg.sourceCategory = "D-Mod";
else if (smods.contains(hmId)) mg.sourceCategory = "S-Mod";
else if (builtIns.contains(hmId)) mg.sourceCategory = "Built-In";
else mg.sourceCategory = "Hullmod";
mg.name = spec.getDisplayName();
mg.summary = resumerEffetHullmod(hmId, spec, hSize, member);
out.add(mg);
}
if (member != null && member.getCaptain() != null && !member.getCaptain().isDefault()) {
MutableCharacterStatsAPI capStats = member.getCaptain().getStats();
if (capStats != null) {
List skills = capStats.getSkillsCopy();
for (int i = 0; i < skills.size(); i++) {
SkillLevelAPI sl = (SkillLevelAPI) skills.get(i);
if (sl == null || sl.getLevel() <= 0f || sl.getSkill() == null || sl.getSkill().isAptitudeEffect()) continue;
boolean isElite = sl.getLevel() >= 2f;
ModifierSourceGain mg = new ModifierSourceGain();
mg.sourceCategory = X1Localisation.tr("Officer Skill", "Skill Officier");
mg.name = sl.getSkill().getName() + (isElite ? " [ELITE]" : "");
String skDesc = X1RefitSkillHelper.extraireDescriptionTechniqueSkill(sl.getSkill().getId(), isElite);
mg.summary = !skDesc.isEmpty() ? skDesc : X1Localisation.tr("Active pilot combat perk", "Bonus actif pilote");
out.add(mg);
}
}
}
PersonAPI cmdPerson = (commanderOverride != null)
? commanderOverride
: ((Global.getSector() != null) ? Global.getSector().getPlayerPerson() : null);
if (cmdPerson != null && cmdPerson.getStats() != null) {
String cmdTag = (commanderOverride != null && cmdPerson.getNameString() != null && !cmdPerson.getNameString().trim().isEmpty())
? (" (" + cmdPerson.getNameString().trim() + ")")
: "";
List pSkills = cmdPerson.getStats().getSkillsCopy();
for (int i = 0; i < pSkills.size(); i++) {
SkillLevelAPI sl = (SkillLevelAPI) pSkills.get(i);
if (sl == null || sl.getLevel() <= 0f || sl.getSkill() == null || sl.getSkill().isAptitudeEffect()) continue;
boolean isElite = sl.getLevel() >= 2f;
ModifierSourceGain mg = new ModifierSourceGain();
mg.sourceCategory = X1Localisation.tr("Cmd Skill", "Skill Cmd");
mg.name = sl.getSkill().getName() + (isElite ? " [ELITE]" : "") + cmdTag;
String skDesc = X1RefitSkillHelper.extraireDescriptionTechniqueSkill(sl.getSkill().getId(), isElite);
mg.summary = !skDesc.isEmpty() ? skDesc : X1Localisation.tr("Fleet commander perk", "Bonus commandant flotte");
out.add(mg);
}
}
}
    private static String condenserResumeUneLigne(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder();
        boolean lastWasSpace = false;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (Character.isWhitespace(c)) {
                if (!lastWasSpace && sb.length() > 0) {
                    sb.append(' ');
                    lastWasSpace = true;
                }
            } else {
                sb.append(c);
                lastWasSpace = false;
            }
        }
        String clean = sb.toString().trim();
        if (clean.isEmpty()) return "";
        int dotIdx = clean.indexOf(". ");
        if (dotIdx > 0 && dotIdx < clean.length() - 2) {
            String firstSentence = clean.substring(0, dotIdx + 1).trim();
            if (firstSentence.length() >= 18) {
                return firstSentence;
            }
        }
        return clean;
    }
private static String resumerEffetHullmod(String hmId, HullModSpecAPI spec, HullSize hSize, FleetMemberAPI member) {
if (spec != null) {
String full = X1RefitSkillHelper.extraireStatsHullmod(spec, hSize, member);
if (full != null && !full.trim().isEmpty()) {
return condenserResumeUneLigne(full);
}
if ("hiressensors".equals(hmId)) {
return X1Localisation.tr("+50/+75/+100/+150 Sensor Strength (diminishing returns)", "+50/+75/+100/+150 Puissance Capteurs (rendements decroissants)");
}
if ("surveying_equipment".equals(hmId)) {
return X1Localisation.tr("-5/-10/-20/-40 Supplies & Heavy Machinery to Survey", "-5/-10/-20/-40 Supplies & Machinerie Lourde pour Scan");
}
String rawDesc = spec.getDescription(hSize);
if (rawDesc != null && !rawDesc.trim().isEmpty() && !rawDesc.contains("%s")) {
return condenserResumeUneLigne(rawDesc);
}
}
return "";
}
public static int calculerOpEstimeArchive(X1StructureArchive arc, FleetMemberAPI cibleFallback) {
if (arc == null) return 0;
int total = arc.fluxVents + arc.fluxCapacitors;
HullSize hSize = HullSize.CRUISER;
if (arc.hullId != null && X1ModChecker.existeDansJeu(arc.hullId, X1ModChecker.TYPE_HULL)) {
ShipHullSpecAPI hs = Global.getSettings().getHullSpec(arc.hullId);
if (hs != null) hSize = hs.getHullSize();
} else if (cibleFallback != null && cibleFallback.getHullSpec() != null) {
hSize = cibleFallback.getHullSpec().getHullSize();
}
Map metaOpBySlot = new HashMap();
if (arc.armesMeta != null) {
for (int i = 0; i < arc.armesMeta.size(); i++) {
X1ArmeArchiveMeta am = (X1ArmeArchiveMeta) arc.armesMeta.get(i);
if (am != null && am.slotId != null) metaOpBySlot.put(am.slotId, Integer.valueOf(am.opCost));
}
}
for (Object key : arc.armes.keySet()) {
String slot = String.valueOf(key);
String wId = String.valueOf(arc.armes.get(key));
if (X1ModChecker.existeDansJeu(wId, X1ModChecker.TYPE_WEAPON)) {
WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
if (ws != null) {
total += (int) ws.getOrdnancePointCost(null);
continue;
}
}
if (metaOpBySlot.containsKey(slot)) {
total += ((Integer) metaOpBySlot.get(slot)).intValue();
}
}
for (int i = 0; i < arc.wings.size(); i++) {
String fId = String.valueOf(arc.wings.get(i));
if (X1ModChecker.existeDansJeu(fId, X1ModChecker.TYPE_FIGHTER)) {
FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(fId);
if (fs != null) {
total += (int) fs.getOpCost(null);
continue;
}
}
if (arc.wingsMeta != null && i < arc.wingsMeta.size()) {
X1WingArchiveMeta wm = (X1WingArchiveMeta) arc.wingsMeta.get(i);
if (wm != null) total += wm.opCost;
}
}
Set builtIns = new HashSet();
if (arc.hullId != null && X1ModChecker.existeDansJeu(arc.hullId, X1ModChecker.TYPE_HULL)) {
ShipHullSpecAPI hs = Global.getSettings().getHullSpec(arc.hullId);
if (hs != null && hs.getBuiltInMods() != null) builtIns.addAll(hs.getBuiltInMods());
}
Map hmMetaCost = new HashMap();
if (arc.hullmodsMeta != null) {
for (int i = 0; i < arc.hullmodsMeta.size(); i++) {
X1HullmodArchiveMeta hm = (X1HullmodArchiveMeta) arc.hullmodsMeta.get(i);
if (hm != null && hm.modId != null) hmMetaCost.put(hm.modId, Integer.valueOf(hm.opCost));
}
}
for (int i = 0; i < arc.hullmods.size(); i++) {
String mId = (String) arc.hullmods.get(i);
if (arc.smods.contains(mId) || arc.permaMods.contains(mId) || builtIns.contains(mId)) continue;
if (X1ModChecker.existeDansJeu(mId, X1ModChecker.TYPE_HULLMOD)) {
HullModSpecAPI spec = Global.getSettings().getHullModSpec(mId);
if (spec != null) {
total += spec.getCostFor(hSize);
continue;
}
}
if (hmMetaCost.containsKey(mId)) {
total += ((Integer) hmMetaCost.get(mId)).intValue();
}
}
return total;
}
}