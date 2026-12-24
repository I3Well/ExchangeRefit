package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.loading.FighterWingSpecAPI;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import com.fs.starfarer.api.loading.WeaponSpecAPI;
import java.util.regex.Pattern;

public class X1ArchiveMetaParser {

    public static String unescape(String val) {
        if (val == null) return "";
        return val.replace("§§", ":").trim();
    }

    public static int parseIntSafe(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Throwable t) { return def; }
    }

    public static float parseFloatSafe(String s, float def) {
        try { return Float.parseFloat(s.trim()); } catch (Throwable t) { return def; }
    }

    public static String[] splitPipe(String raw) {
        if (raw == null) return new String[0];
        return raw.split(Pattern.quote("|"));
    }

    public static void decoderArmeMeta(X1StructureArchive sa, String raw) {
        String[] p = splitPipe(raw);
        if (p.length < 4) return;
        X1ArmeArchiveMeta am = new X1ArmeArchiveMeta();
        am.slotId = p[0].trim();
        am.weaponId = p[1].trim();
        am.displayName = unescape(p[2]);
        am.modOrigin = unescape(p[3]);
        if (p.length >= 5) am.size = p[4].trim();
        if (p.length >= 6) am.mountType = p[5].trim();
        if (p.length >= 7) am.damageType = p[6].trim();
        if (p.length >= 8) am.opCost = parseIntSafe(p[7], 0);
        if (p.length >= 9) am.range = parseIntSafe(p[8], 0);
        if (p.length >= 10) am.dps = parseFloatSafe(p[9], 0f);
        if (p.length >= 11) am.fluxPerSec = parseFloatSafe(p[10], 0f);
        am.disponibleDansJeu = X1ModChecker.existeDansJeu(am.weaponId, X1ModChecker.TYPE_WEAPON);
        if (!am.disponibleDansJeu) {
            sa.hasMissingModContent = true;
            String label = am.displayName + " (" + am.modOrigin + ")";
            if (!sa.missingModLabels.contains(label)) sa.missingModLabels.add(label);
        }
        sa.armes.put(am.slotId, am.weaponId);
        for (int i = 0; i < sa.armesMeta.size(); i++) {
            X1ArmeArchiveMeta existing = (X1ArmeArchiveMeta) sa.armesMeta.get(i);
            if (existing != null && am.slotId.equals(existing.slotId)) {
                sa.armesMeta.set(i, am);
                return;
            }
        }
        sa.armesMeta.add(am);
    }

    public static void decoderArmeIdBrut(X1StructureArchive sa, String slotId, String wId) {
        if (sa.armes.containsKey(slotId)) return;
        sa.armes.put(slotId, wId);
        X1ArmeArchiveMeta am = new X1ArmeArchiveMeta();
        am.slotId = slotId;
        am.weaponId = wId;
        am.disponibleDansJeu = X1ModChecker.existeDansJeu(wId, X1ModChecker.TYPE_WEAPON);
        if (am.disponibleDansJeu) {
            WeaponSpecAPI ws = Global.getSettings().getWeaponSpec(wId);
            am.displayName = ws.getWeaponName();
            am.modOrigin = X1ModChecker.getNomModOrigineParType(wId, X1ModChecker.TYPE_WEAPON);
            am.size = ws.getSize() != null ? ws.getSize().name() : "SMALL";
            am.mountType = ws.getMountType() != null ? ws.getMountType().name() : "UNIVERSAL";
            am.damageType = ws.getDamageType() != null ? ws.getDamageType().name() : "OTHER";
            am.opCost = (int) ws.getOrdnancePointCost(null);
            am.range = (int) ws.getMaxRange();
            am.dps = ws.getDerivedStats() != null ? ws.getDerivedStats().getDps() : 0f;
            am.fluxPerSec = ws.getDerivedStats() != null ? ws.getDerivedStats().getFluxPerSecond() : 0f;
        } else {
            am.displayName = wId;
            am.modOrigin = "Missing Mod";
            sa.hasMissingModContent = true;
        }
        sa.armesMeta.add(am);
    }

    public static void decoderHullmodMeta(X1StructureArchive sa, String raw) {
        String[] p = splitPipe(raw);
        if (p.length < 5) return;
        X1HullmodArchiveMeta hm = new X1HullmodArchiveMeta();
        hm.modId = p[0].trim();
        hm.displayName = unescape(p[1]);
        hm.modOrigin = unescape(p[2]);
        hm.opCost = parseIntSafe(p[3], 0);
        hm.isSMod = "true".equalsIgnoreCase(p[4].trim());
        hm.disponibleDansJeu = X1ModChecker.existeDansJeu(hm.modId, X1ModChecker.TYPE_HULLMOD);
        if (!hm.disponibleDansJeu) {
            sa.hasMissingModContent = true;
            String label = hm.displayName + " (" + hm.modOrigin + ")";
            if (!sa.missingModLabels.contains(label)) sa.missingModLabels.add(label);
        }
        boolean replaced = false;
        for (int i = 0; i < sa.hullmodsMeta.size(); i++) {
            X1HullmodArchiveMeta existing = (X1HullmodArchiveMeta) sa.hullmodsMeta.get(i);
            if (existing != null && hm.modId.equals(existing.modId)) {
                sa.hullmodsMeta.set(i, hm);
                replaced = true;
                break;
            }
        }
        if (!replaced) sa.hullmodsMeta.add(hm);
        if (hm.isSMod) {
            if (!sa.smods.contains(hm.modId)) sa.smods.add(hm.modId);
        } else {
            if (!sa.hullmods.contains(hm.modId)) sa.hullmods.add(hm.modId);
        }
    }

    public static void ajouterHullmodMetaFallback(X1StructureArchive sa, String mId, boolean isSMod) {
        for (int i = 0; i < sa.hullmodsMeta.size(); i++) {
            X1HullmodArchiveMeta existing = (X1HullmodArchiveMeta) sa.hullmodsMeta.get(i);
            if (existing.modId.equals(mId)) return;
        }
        X1HullmodArchiveMeta hm = new X1HullmodArchiveMeta();
        hm.modId = mId;
        hm.isSMod = isSMod;
        hm.disponibleDansJeu = X1ModChecker.existeDansJeu(mId, X1ModChecker.TYPE_HULLMOD);
        if (hm.disponibleDansJeu) {
            HullModSpecAPI spec = Global.getSettings().getHullModSpec(mId);
            hm.displayName = spec.getDisplayName();
            hm.modOrigin = X1ModChecker.getNomModOrigineParType(mId, X1ModChecker.TYPE_HULLMOD);
            hm.opCost = spec.getCostFor(HullSize.CRUISER);
        } else {
            hm.displayName = mId;
            hm.modOrigin = "Missing Mod";
            sa.hasMissingModContent = true;
        }
        sa.hullmodsMeta.add(hm);
    }

    public static void decoderWingMeta(X1StructureArchive sa, String raw, int fallbackIdx) {
        String[] p = splitPipe(raw);
        if (p.length < 4) return;
        X1WingArchiveMeta wm = new X1WingArchiveMeta();
        wm.bayIndex = parseIntSafe(p[0], fallbackIdx);
        wm.wingId = p[1].trim();
        wm.displayName = unescape(p[2]);
        wm.modOrigin = unescape(p[3]);
        if (p.length >= 5) wm.role = p[4].trim();
        if (p.length >= 6) wm.numFighters = parseIntSafe(p[5], 0);
        if (p.length >= 7) wm.opCost = parseIntSafe(p[6], 0);
        if (p.length >= 8) wm.refitTime = parseFloatSafe(p[7], 0f);
        wm.disponibleDansJeu = X1ModChecker.existeDansJeu(wm.wingId, X1ModChecker.TYPE_FIGHTER);
        if (!wm.disponibleDansJeu) {
            sa.hasMissingModContent = true;
            String label = wm.displayName + " (" + wm.modOrigin + ")";
            if (!sa.missingModLabels.contains(label)) sa.missingModLabels.add(label);
        }
        for (int i = 0; i < sa.wingsMeta.size(); i++) {
            X1WingArchiveMeta existing = (X1WingArchiveMeta) sa.wingsMeta.get(i);
            if (existing != null && existing.bayIndex == wm.bayIndex) {
                sa.wingsMeta.set(i, wm);
                if (i < sa.wings.size()) sa.wings.set(i, wm.wingId);
                return;
            }
        }
        sa.wingsMeta.add(wm);
        sa.wings.add(wm.wingId);
    }

    public static void decoderWingBrut(X1StructureArchive sa, int idx, String wId) {
        if (wId == null || wId.isEmpty()) return;
        sa.wings.add(wId);
        X1WingArchiveMeta wm = new X1WingArchiveMeta();
        wm.bayIndex = idx;
        wm.wingId = wId;
        wm.disponibleDansJeu = X1ModChecker.existeDansJeu(wId, X1ModChecker.TYPE_FIGHTER);
        if (wm.disponibleDansJeu) {
            FighterWingSpecAPI fs = Global.getSettings().getFighterWingSpec(wId);
            wm.displayName = fs.getWingName();
            wm.modOrigin = X1ModChecker.getNomModOrigineParType(wId, X1ModChecker.TYPE_FIGHTER);
            wm.role = fs.getRole() != null ? fs.getRole().name() : "FIGHTER";
            wm.numFighters = fs.getNumFighters();
            wm.opCost = (int) fs.getOpCost(null);
            wm.refitTime = fs.getRefitTime();
        } else {
            wm.displayName = wId;
            wm.modOrigin = "Missing Mod";
            sa.hasMissingModContent = true;
        }
        sa.wingsMeta.add(wm);
    }
}
