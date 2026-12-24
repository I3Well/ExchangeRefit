package data.plugins;

import java.util.ArrayList;
import java.util.List;

public class X1BilanLogistique {
    public List armesRestituees = new ArrayList();
    public List armesPrelevees = new ArrayList();
    public List armesStockages = new ArrayList();
    public List armesDonneurs = new ArrayList();
    public List armesManquantes = new ArrayList();

    public List wingsRestitues = new ArrayList();
    public List wingsPreleves = new ArrayList();
    public List wingsStockages = new ArrayList();
    public List wingsDonneurs = new ArrayList();
    public List wingsManquants = new ArrayList();

    public List hullmodsInconnus = new ArrayList();
    public List contenuModAbsent = new ArrayList();

    public int opUtilisesEstimes = 0;
    public int opMaxVaisseau = 0;
    public boolean depassementOP = false;
    public int storyPointsRequis = 0;

    public int dpsAvant = 0;
    public int dpsApres = 0;
    public int weaponFluxAvant = 0;
    public int weaponFluxApres = 0;
    public int fluxDissAvant = 0;
    public int fluxDissApres = 0;
    public int fluxCapAvant = 0;
    public int fluxCapApres = 0;
    public int ventsAvant = 0;
    public int ventsApres = 0;
    public int capsAvant = 0;
    public int capsApres = 0;
    public int armureAvant = 0;
    public int armureApres = 0;
    public int coqueAvant = 0;
    public int coqueApres = 0;
}
