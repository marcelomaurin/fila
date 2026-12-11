package br.com.maurinsoft.tablet

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Tela de retirada de senha, igual a do Fila (Fila/menu.lfm): rotulo no topo,
 * um botao por tipo de ticket e rodape. Toque longo no rotulo abre as configuracoes.
 */
class MainActivity : AppCompatActivity() {
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var prefs: AppPreferences
    private lateinit var tvRotulo: TextView
    private lateinit var tvStatus: TextView
    private lateinit var buttonContainer: LinearLayout
    private lateinit var ticketOverlay: View
    private lateinit var tvTicketNumber: TextView
    private lateinit var tvTicketQueue: TextView
    private var requesting = false

    private val refreshTask = Runnable { loadTicketTypes() }
    private val hideTicketTask = Runnable { ticketOverlay.visibility = View.GONE }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleHelper.wrap(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(R.layout.activity_main)

        prefs = AppPreferences(this)
        tvRotulo = findViewById(R.id.tvRotulo)
        tvStatus = findViewById(R.id.tvStatus)
        buttonContainer = findViewById(R.id.buttonContainer)
        ticketOverlay = findViewById(R.id.ticketOverlay)
        tvTicketNumber = findViewById(R.id.tvTicketNumber)
        tvTicketQueue = findViewById(R.id.tvTicketQueue)

        tvRotulo.setOnLongClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
            true
        }
        ticketOverlay.setOnClickListener { hideTicketTask.run() }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        tvRotulo.text = prefs.title.ifEmpty { getString(R.string.rotulo_default) }
        if (!prefs.isConfigured) {
            buttonContainer.removeAllViews()
            tvStatus.text = getString(R.string.status_not_configured)
            return
        }
        loadTicketTypes()
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(refreshTask)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
    }

    private fun client() = FilaClient(prefs.host, prefs.port)

    private fun connectionError() = getString(R.string.error_connection, prefs.host, prefs.port)

    private fun loadTicketTypes() {
        handler.removeCallbacks(refreshTask)
        val client = client()
        executor.execute {
            var types: List<TabletProtocol.TicketType>? = null
            var error: String? = null
            try {
                val line = client.send(TabletProtocol.listCommand())
                types = TabletProtocol.parseTicketList(line)
                if (types == null) {
                    error = TabletProtocol.parseError(line) ?: getString(R.string.error_invalid_response)
                }
            } catch (e: Exception) {
                error = connectionError()
            }
            handler.post { onTicketTypes(types, error) }
        }
    }

    private fun onTicketTypes(types: List<TabletProtocol.TicketType>?, error: String?) {
        if (isFinishing) return
        if (types == null) {
            // Mantem os botoes atuais, se houver, e tenta de novo em breve.
            tvStatus.text = error
            handler.postDelayed(refreshTask, RETRY_INTERVAL_MS)
            return
        }
        buttonContainer.removeAllViews()
        if (types.isEmpty()) {
            tvStatus.text = getString(R.string.status_no_queues)
        } else {
            types.forEach { buttonContainer.addView(createButton(it)) }
            tvStatus.text = getString(R.string.status_connected, prefs.host)
        }
        handler.postDelayed(refreshTask, REFRESH_INTERVAL_MS)
    }

    /** Botao no estilo de BtFila1..BtFila5 do Fila: largo, branco, borda cinza. */
    private fun createButton(type: TabletProtocol.TicketType): Button = Button(this).apply {
        text = type.name
        isAllCaps = false
        setTextColor(getColor(R.color.fila_text))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
        setBackgroundResource(R.drawable.bg_ticket_button)
        stateListAnimator = null
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(110)
        ).apply { setMargins(0, dp(12), 0, dp(24)) }
        setOnClickListener { requestTicket(type) }
    }

    private fun requestTicket(type: TabletProtocol.TicketType) {
        if (requesting) return
        requesting = true
        setButtonsEnabled(false)
        tvStatus.text = getString(R.string.status_requesting)
        val client = client()
        executor.execute {
            val result = try {
                TabletProtocol.parseTicket(client.send(TabletProtocol.requestCommand(type.queueId)))
            } catch (e: Exception) {
                null
            }
            handler.post { onTicketResult(type, result) }
        }
    }

    private fun onTicketResult(type: TabletProtocol.TicketType, result: TabletProtocol.TicketResult?) {
        requesting = false
        setButtonsEnabled(true)
        if (isFinishing) return
        when (result) {
            null -> {
                tvStatus.text = connectionError()
                showMessage(getString(R.string.error_try_again), "")
            }
            is TabletProtocol.TicketResult.Failure -> {
                tvStatus.text = getString(R.string.error_from_fila, result.reason)
                showMessage(getString(R.string.error_try_again), "")
                loadTicketTypes()
            }
            is TabletProtocol.TicketResult.Success -> {
                tvStatus.text = getString(R.string.status_connected, prefs.host)
                showMessage(result.ticket, type.name)
                if (prefs.bluetoothPrint) printOnTablet(result.ticket, type.name)
            }
        }
    }

    /** Imprime o ticket na impressora Bluetooth do tablet. */
    private fun printOnTablet(ticket: String, queueName: String) {
        val address = prefs.bluetoothAddress
        val data = EscPosTicket.build(
            title = prefs.title.ifEmpty { getString(R.string.app_name) },
            ticket = ticket,
            queueName = queueName,
            dateTime = DateFormat.getDateTimeInstance().format(Date()),
            footer = getString(R.string.ticket_footer)
        )
        executor.execute {
            try {
                BluetoothPrinter.print(applicationContext, address, data)
            } catch (e: Exception) {
                val msg = getString(R.string.bt_print_error, e.message)
                handler.post { tvStatus.text = msg }
            }
        }
    }

    /** Mostra a senha (ou um aviso) e volta a tela de escolha depois de alguns segundos. */
    private fun showMessage(big: String, small: String) {
        tvTicketNumber.text = big
        tvTicketNumber.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (big.length > 8) 40f else 110f)
        tvTicketQueue.text = small
        val isTicket = small.isNotEmpty()
        findViewById<View>(R.id.tvTicketLabel).visibility = if (isTicket) View.VISIBLE else View.GONE
        findViewById<View>(R.id.tvTicketHint).visibility = if (isTicket) View.VISIBLE else View.GONE
        ticketOverlay.visibility = View.VISIBLE
        handler.removeCallbacks(hideTicketTask)
        handler.postDelayed(hideTicketTask, prefs.ticketSeconds.coerceAtLeast(2) * 1000L)
    }

    private fun setButtonsEnabled(enabled: Boolean) {
        for (i in 0 until buttonContainer.childCount) buttonContainer.getChildAt(i).isEnabled = enabled
    }

    private fun dp(value: Int): Int = Math.round(value * resources.displayMetrics.density)

    private companion object {
        const val REFRESH_INTERVAL_MS = 30_000L
        const val RETRY_INTERVAL_MS = 5_000L
    }
}
