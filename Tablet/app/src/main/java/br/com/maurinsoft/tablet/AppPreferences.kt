package br.com.maurinsoft.tablet

import android.content.Context

/** Configuracoes do tablet, gravadas em SharedPreferences. */
class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("tablet_prefs", Context.MODE_PRIVATE)

    var host: String
        get() = prefs.getString("fila_host", "") ?: ""
        set(v) = prefs.edit().putString("fila_host", v.trim()).apply()

    var port: Int
        get() = prefs.getInt("fila_port", TabletProtocol.DEFAULT_PORT)
        set(v) = prefs.edit().putInt("fila_port", v).apply()

    /** Segundos que a senha fica na tela antes de voltar a tela de escolha. */
    var ticketSeconds: Int
        get() = prefs.getInt("ticket_seconds", 5)
        set(v) = prefs.edit().putInt("ticket_seconds", v).apply()

    /** Texto da faixa superior; vazio usa o texto padrao traduzido (igual ao Fila). */
    var title: String
        get() = prefs.getString("title", "") ?: ""
        set(v) = prefs.edit().putString("title", v.trim()).apply()

    var language: String
        get() = prefs.getString("app_language", "pt") ?: "pt"
        set(v) = prefs.edit().putString("app_language", LocaleHelper.normalizeCode(v)).apply()

    /** Imprimir o ticket no tablet, em impressora Bluetooth. */
    var bluetoothPrint: Boolean
        get() = prefs.getBoolean("bt_print", false)
        set(v) = prefs.edit().putBoolean("bt_print", v).apply()

    val bluetoothAddress: String get() = prefs.getString("bt_address", "") ?: ""

    fun setBluetoothPrinter(address: String, name: String) {
        prefs.edit().putString("bt_address", address).putString("bt_name", name).apply()
    }

    val isConfigured: Boolean get() = host.isNotEmpty()
}
