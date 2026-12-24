package data.plugins;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.impl.campaign.intel.BaseIntelPlugin;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.CutStyle;
import com.fs.starfarer.api.ui.IntelUIAPI;
import com.fs.starfarer.api.ui.SectorMapAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class X1OfficerMemoIntel extends BaseIntelPlugin {

    public static final String BTN_CLEAR_MEMO = "X1_OFFICER_MEMO_CLEAR";

    public static class MemoEntry {
        public String title = "";
        public String sourceLabel = "";
        public String profileLine = "";
        public List skillLines = new ArrayList();
    }

    private List entries = new ArrayList();

    public static X1OfficerMemoIntel getOuCreer() {
        if (Global.getSector() == null || Global.getSector().getIntelManager() == null) return null;
        List existing = Global.getSector().getIntelManager().getIntel(X1OfficerMemoIntel.class);
        if (existing != null && !existing.isEmpty()) {
            return (X1OfficerMemoIntel) existing.get(0);
        }
        X1OfficerMemoIntel intel = new X1OfficerMemoIntel();
        Global.getSector().getIntelManager().addIntel(intel, true);
        return intel;
    }

    public static X1OfficerMemoIntel getExistant() {
        if (Global.getSector() == null || Global.getSector().getIntelManager() == null) return null;
        List existing = Global.getSector().getIntelManager().getIntel(X1OfficerMemoIntel.class);
        if (existing != null && !existing.isEmpty()) {
            return (X1OfficerMemoIntel) existing.get(0);
        }
        return null;
    }

    public static void ajouterOuMettreAJourMemo(String title, String sourceLabel, String profileLine, List skillLines) {
        X1OfficerMemoIntel intel = getOuCreer();
        if (intel == null) return;
        intel.enregistrerEntree(title, sourceLabel, profileLine, skillLines);
        intel.setNew(true);
    }

    public static void effacerTout() {
        X1OfficerMemoIntel intel = getExistant();
        if (intel != null) {
            intel.entries.clear();
            intel.endImmediately();
            if (Global.getSector() != null && Global.getSector().getIntelManager() != null) {
                Global.getSector().getIntelManager().removeIntel(intel);
            }
        }
    }

    public void enregistrerEntree(String title, String sourceLabel, String profileLine, List skillLines) {
        String safeSource = (sourceLabel != null) ? sourceLabel : "";
        for (int i = 0; i < entries.size(); i++) {
            MemoEntry me = (MemoEntry) entries.get(i);
            if (safeSource.equals(me.sourceLabel)) {
                me.title = title;
                me.profileLine = profileLine;
                me.skillLines = new ArrayList(skillLines);
                return;
            }
        }
        MemoEntry ne = new MemoEntry();
        ne.title = title;
        ne.sourceLabel = safeSource;
        ne.profileLine = profileLine;
        ne.skillLines = new ArrayList(skillLines);
        entries.add(ne);
    }

    @Override
    public String getSmallDescriptionTitle() {
        return X1Localisation.tr("ExchangeRefit — Officer Build Memo", "ExchangeRefit — Pense-Bete Officier");
    }

    @Override
    public void createSmallDescription(TooltipMakerAPI info, float width, float height) {
        Color tc = Misc.getTextColor();
        info.addPara(X1Localisation.tr(
                "Reference checklist of officer alignments, types (Human / AI Core) and skills (including [ELITE] status) saved from your sources or imported archives.",
                "Fiche pense-bete des alignements, types (Humain / Noyau IA) et competences (y compris le statut [ELITE]) enregistres depuis vos sources ou archives importees."
        ), tc, 4f);

        if (entries.isEmpty()) {
            info.addPara(X1Localisation.tr("No officer memo saved.", "Aucun pense-bete officier enregistre."), Color.GRAY, 8f);
            return;
        }

        for (int i = 0; i < entries.size(); i++) {
            MemoEntry me = (MemoEntry) entries.get(i);
            info.addPara(me.title, new Color(255, 215, 70), 10f);
            if (!me.sourceLabel.isEmpty()) {
                info.addPara("   " + me.sourceLabel, Color.LIGHT_GRAY, 2f);
            }
            if (!me.profileLine.isEmpty()) {
                info.addPara("   " + me.profileLine, Color.CYAN, 2f);
            }
            for (int s = 0; s < me.skillLines.size(); s++) {
                String sk = (String) me.skillLines.get(s);
                Color col = sk.contains("[ELITE]") ? Color.GREEN : Color.WHITE;
                info.addPara("   " + sk, col, 2f);
            }
        }

        info.addSpacer(12f);
        info.addButton(
                X1Localisation.tr("Clear Officer Memo", "Effacer le Pense-Bete Officier"),
                BTN_CLEAR_MEMO, new Color(255, 110, 110), new Color(65, 20, 20),
                Alignment.MID, CutStyle.C2_MENU, width - 10f, 24f, 6f
        );
    }

    @Override
    public void buttonPressConfirmed(Object buttonId, IntelUIAPI ui) {
        if (BTN_CLEAR_MEMO.equals(buttonId)) {
            effacerTout();
            if (ui != null) ui.updateUIForItem(this);
        }
    }

    @Override
    public boolean doesButtonHaveConfirmDialog(Object buttonId) {
        return false;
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
}
