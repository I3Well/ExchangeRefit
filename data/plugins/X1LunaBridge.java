package data.plugins.luna;

public class X1LunaBridge {

    public static boolean lireConfigurationLangue() {
        try {
            Boolean val = lunalib.lunaSettings.LunaSettings.getBoolean("exchangerefit", "exchange_refit_language");
            return val != null && val.booleanValue();
        } catch (Throwable t) {}
        return false;
    }
}
