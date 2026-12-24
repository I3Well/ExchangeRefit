package data.plugins;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class X1StructureArchive {
    public String commander = "Inconnu";
    public int commanderLevel = 0;
    public String cycle = "?";
    public String realtime = "";
    public String buildTag = "";
    public String hullId = "";
    public String hullName = "";
    public String hullModOrigin = "Vanilla";
    public String hullSize = "CRUISER";
    public int hullArmor = 0;
    public int hullOpMax = 0;
    public int hullDissipation = 0;
    public int hullCapacity = 0;
    public boolean coqueDisponibleDansJeu = false;
    public boolean hasMissingModContent = false;

    public String officerId = "";
    public String officier = "Aucun";
    public String niveau = "";
    public int officerLevelInt = 0;
    public String personality = "steady";
    public boolean isAI = false;
    public boolean officerIsPlayer = false;
    public int crPct = -1;

    public int fluxCapacitors = 0;
    public int fluxVents = 0;

    public Map armes = new HashMap();
    public List armesMeta = new ArrayList();
    public List hullmods = new ArrayList();
    public List smods = new ArrayList();
    public List permaMods = new ArrayList();
    public List permaModsMeta = new ArrayList();
    public List hullmodsMeta = new ArrayList();
    public List alterations = new ArrayList();
    public List alterationsMeta = new ArrayList();
    public List wings = new ArrayList();
    public List wingsMeta = new ArrayList();
    public List competences = new ArrayList();
    public List skillsMeta = new ArrayList();
    public List commanderSkillsMeta = new ArrayList();
    public List weaponGroups = new ArrayList();
    public List agcTags = new ArrayList();
    public List agcMemory = new ArrayList();
    public List upgradeTags = new ArrayList();
    public List requiredMods = new ArrayList();
    public List missingModLabels = new ArrayList();
}
