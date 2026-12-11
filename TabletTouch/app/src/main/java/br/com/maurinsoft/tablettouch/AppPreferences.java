package br.com.maurinsoft.tablettouch;

import android.content.Context;
import android.content.SharedPreferences;

public class AppPreferences {
    private static final String PREF_NAME = "tablet_touch_prefs";
    private static final String KEY_HOST = "fila_host";
    private static final String KEY_PORT = "fila_port";
    private static final String KEY_TICKET_SECONDS = "ticket_seconds";
    private static final String KEY_TITLE = "title";
    private static final String KEY_LANGUAGE = "app_language";
    private static final String KEY_BT_PRINT = "bt_print";
    private static final String KEY_BT_ADDRESS = "bt_address";
    private static final String KEY_BT_NAME = "bt_name";

    private final SharedPreferences prefs;

    public AppPreferences(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public String getHost() { return prefs.getString(KEY_HOST, ""); }
    public void setHost(String v) { prefs.edit().putString(KEY_HOST, v.trim()).apply(); }

    public int getPort() { return prefs.getInt(KEY_PORT, TabletProtocol.DEFAULT_PORT); }
    public void setPort(int v) { prefs.edit().putInt(KEY_PORT, v).apply(); }

    public int getTicketSeconds() { return prefs.getInt(KEY_TICKET_SECONDS, 5); }
    public void setTicketSeconds(int v) { prefs.edit().putInt(KEY_TICKET_SECONDS, v).apply(); }

    /** Titulo personalizado; vazio usa o texto padrao traduzido. */
    public String getTitle() { return prefs.getString(KEY_TITLE, ""); }
    public void setTitle(String v) { prefs.edit().putString(KEY_TITLE, v.trim()).apply(); }

    public String getLanguage() { return prefs.getString(KEY_LANGUAGE, "pt"); }
    public void setLanguage(String v) {
        prefs.edit().putString(KEY_LANGUAGE, LocaleHelper.normalizeCode(v)).apply();
    }

    /** Imprimir o ticket no tablet, em impressora Bluetooth. */
    public boolean isBluetoothPrint() { return prefs.getBoolean(KEY_BT_PRINT, false); }
    public void setBluetoothPrint(boolean v) { prefs.edit().putBoolean(KEY_BT_PRINT, v).apply(); }

    public String getBluetoothAddress() { return prefs.getString(KEY_BT_ADDRESS, ""); }
    public String getBluetoothName() { return prefs.getString(KEY_BT_NAME, ""); }
    public void setBluetoothPrinter(String address, String name) {
        prefs.edit().putString(KEY_BT_ADDRESS, address).putString(KEY_BT_NAME, name).apply();
    }

    public boolean isConfigured() { return !getHost().isEmpty(); }
}
