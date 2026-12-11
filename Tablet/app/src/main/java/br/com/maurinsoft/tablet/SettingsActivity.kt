package br.com.maurinsoft.tablet

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.Executors

class SettingsActivity : AppCompatActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var prefs: AppPreferences
    private lateinit var etHost: EditText
    private lateinit var etPort: EditText
    private lateinit var etSeconds: EditText
    private lateinit var etTitle: EditText
    private lateinit var spLanguage: Spinner
    private lateinit var tvTestResult: TextView
    private lateinit var cbBtPrint: CheckBox
    private lateinit var spPrinter: Spinner
    private val printers = mutableListOf<BluetoothPrinter.Device>()

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleHelper.wrap(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        prefs = AppPreferences(this)

        etHost = findViewById(R.id.etHost)
        etPort = findViewById(R.id.etPort)
        etSeconds = findViewById(R.id.etSeconds)
        etTitle = findViewById(R.id.etTitle)
        spLanguage = findViewById(R.id.spLanguage)
        tvTestResult = findViewById(R.id.tvTestResult)
        cbBtPrint = findViewById(R.id.cbBtPrint)
        spPrinter = findViewById(R.id.spPrinter)

        spLanguage.adapter = spinnerAdapter(LocaleHelper.LANG_NAMES.toList())
        etHost.setText(prefs.host)
        etPort.setText(prefs.port.toString())
        etSeconds.setText(prefs.ticketSeconds.toString())
        etTitle.setText(prefs.title)
        spLanguage.setSelection(LocaleHelper.indexForCode(prefs.language))

        cbBtPrint.isChecked = prefs.bluetoothPrint
        cbBtPrint.setOnCheckedChangeListener { _, checked -> if (checked) ensureBluetoothPermission() }
        loadPrinters()
        if (prefs.bluetoothPrint) ensureBluetoothPermission()

        findViewById<Button>(R.id.btTestPrint).setOnClickListener { testPrint() }
        findViewById<Button>(R.id.btTest).setOnClickListener { testConnection() }
        findViewById<Button>(R.id.btSave).setOnClickListener { save() }
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdownNow()
    }

    private fun spinnerAdapter(items: List<String>) =
        ArrayAdapter(this, android.R.layout.simple_spinner_item, items).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

    private fun ensureBluetoothPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !BluetoothPrinter.hasPermission(this)) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), REQUEST_BT)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_BT) loadPrinters()
    }

    private fun loadPrinters() {
        printers.clear()
        printers.addAll(BluetoothPrinter.pairedDevices(this))
        val labels = if (printers.isEmpty()) listOf(getString(R.string.bt_no_paired))
        else printers.map { it.toString() }
        spPrinter.adapter = spinnerAdapter(labels)
        val selected = printers.indexOfFirst { it.address == prefs.bluetoothAddress }
        spPrinter.setSelection(selected.coerceAtLeast(0))
    }

    private fun selectedPrinter(): BluetoothPrinter.Device? = printers.getOrNull(spPrinter.selectedItemPosition)

    private fun testPrint() {
        val device = selectedPrinter() ?: run {
            tvTestResult.setText(R.string.bt_no_paired)
            return
        }
        tvTestResult.setText(R.string.status_printing)
        val data = EscPosTicket.build(
            title = getString(R.string.app_name),
            ticket = "A000",
            queueName = getString(R.string.button_test_print),
            dateTime = DateFormat.getDateTimeInstance().format(Date()),
            footer = ""
        )
        executor.execute {
            val message = try {
                BluetoothPrinter.print(applicationContext, device.address, data)
                getString(R.string.bt_print_ok)
            } catch (e: Exception) {
                getString(R.string.bt_print_error, e.message)
            }
            handler.post { tvTestResult.text = message }
        }
    }

    private fun EditText.intValue(fallback: Int) = text.toString().trim().toIntOrNull() ?: fallback

    private fun testConnection() {
        val host = etHost.text.toString().trim()
        val port = etPort.intValue(TabletProtocol.DEFAULT_PORT)
        tvTestResult.setText(R.string.status_testing)
        executor.execute {
            val message = try {
                val line = FilaClient(host, port).send(TabletProtocol.listCommand())
                val types = TabletProtocol.parseTicketList(line)
                if (types != null) getString(R.string.test_ok, types.size)
                else getString(R.string.error_from_fila, line)
            } catch (e: Exception) {
                getString(R.string.error_connection, host, port)
            }
            handler.post { tvTestResult.text = message }
        }
    }

    private fun save() {
        val oldLanguage = prefs.language
        prefs.host = etHost.text.toString()
        val port = etPort.intValue(TabletProtocol.DEFAULT_PORT)
        prefs.port = if (port in 1..65535) port else TabletProtocol.DEFAULT_PORT
        prefs.ticketSeconds = etSeconds.intValue(5).coerceIn(2, 60)
        prefs.title = etTitle.text.toString()
        prefs.language = LocaleHelper.LANG_CODES[spLanguage.selectedItemPosition]
        prefs.bluetoothPrint = cbBtPrint.isChecked
        selectedPrinter()?.let { prefs.setBluetoothPrinter(it.address, it.name) }

        if (oldLanguage != prefs.language) {
            startActivity(Intent(this, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            ))
        }
        finish()
    }

    private companion object {
        const val REQUEST_BT = 10
    }
}
