package data.plugins;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class X1ArchiveModels {

    public static class ArmeArchiveMeta {
        public String slotId = "";
        public String weaponId = "";
        public String displayName = "";
        public String modOrigin = "Vanilla";
        public String size = "SMALL";
        public String mountType = "UNIVERSAL";
        public String damageType = "OTHER";
        public int opCost = 0;
        public int range = 0;
        public float dps = 0f;
        public float fluxPerSec = 0f;
        public boolean disponibleDansJeu = true;
    }

    public static class HullmodArchiveMeta {
        public String modId = "";
        public String displayName = "";
        public String modOrigin = "Vanilla";
        public int opCost = 0;
        public boolean isSMod = false;
        public boolean disponibleDansJeu = true;
    }

    public static class WingArchiveMeta {
        public int bayIndex = 0;
        public String wingId = "";
        public String displayName = "";
        public String modOrigin = "Vanilla";
        public String role = "FIGHTER";
        public int numFighters = 0;
        public int opCost = 0;
        public float refitTime = 0f;
        public boolean disponibleDansJeu = true;
    }

    public static class SkillArchiveMeta {
        public String skillId = "";
        public String displayName = "";
        public String modOrigin = "Vanilla";
        public int level = 1;
        public boolean isCombat = true;
        public boolean disponibleDansJeu = true;
    }

    public static class StructureArchive {
        public String commander = "Unknown";
        public String cycle = "N/A";
        public String realtime = "";
        public String buildTag = "";

        public String hullId = "";
        public String hullName = "";
        public String hullModOrigin = "Vanilla";
        public String hullSize = "";
        public int hullArmor = 0;
        public int hullOpMax = 0;
        public int hullDissipation = 0;
        public int hullCapacity = 0;
        public boolean coqueDisponibleDansJeu = true;

        public int fluxCapacitors = 0;
        public int fluxVents = 0;

        public String officerId = "";
        public String officier = "No Officer Assigned";
        public String niveau = "";
        public int officerLevelInt = 0;
        public String personality = "steady";
        public boolean isAI = false;
        public List competences = new ArrayList();
        public List skillsMeta = new ArrayList();

        public Map armes = new HashMap();
        public List armesMeta = new ArrayList();
        public List hullmods = new ArrayList();
        public List smods = new ArrayList();
        public List hullmodsMeta = new ArrayList();
        public List wings = new ArrayList();
        public List wingsMeta = new ArrayList();
        public List weaponGroups = new ArrayList();
        public List agcTags = new ArrayList();
        public List upgradeTags = new ArrayList();

        public boolean hasMissingModContent = false;
        public List missingModLabels = new ArrayList();
    }
}
