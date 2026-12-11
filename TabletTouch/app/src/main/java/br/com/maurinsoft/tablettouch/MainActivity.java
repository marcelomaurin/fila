package br.com.maurinsoft.tablettouch;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Tela touch do Fila: mostra os tipos de ticket e pede a senha ao Fila.
 * Toque longo no titulo abre as configuracoes.
 */
public class MainActivity extends AppCompatActivity {
    private static final long REFRESH_INTERVAL_MS = 30_000;
    private static final long RETRY_INTERVAL_MS = 5_000;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private AppPreferences prefs;
    private TextView tvTitle;
    private TextView tvStatus;
    private LinearLayout buttonContainer;
    private View ticketOverlay;
    private TextView tvTicketNumber;
    private TextView tvTicketQueue;
    private boolean requesting;

    private final Runnable refreshTask = this::loadTicketTypes;
    private final Runnable hideTicketTask = () -> ticketOverlay.setVisibility(View.GONE);

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleHelper.wrap(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_main);

        prefs = new AppPreferences(this);
        tvTitle = findViewById(R.id.tvTitle);
        tvStatus = findViewById(R.id.tvStatus);
        buttonContainer = findViewById(R.id.buttonContainer);
        ticketOverlay = findViewById(R.id.ticketOverlay);
        tvTicketNumber = findViewById(R.id.tvTicketNumber);
        tvTicketQueue = findViewById(R.id.tvTicketQueue);

        tvTitle.setOnLongClickListener(v -> {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        });
        ticketOverlay.setOnClickListener(v -> hideTicketTask.run());
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemBars();
        String title = prefs.getTitle();
        tvTitle.setText(title.isEmpty() ? getString(R.string.title_default) : title);
        if (!prefs.isConfigured()) {
            buttonContainer.removeAllViews();
            setStatus(getString(R.string.status_not_configured));
            return;
        }
        loadTicketTypes();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(refreshTask);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        executor.shutdownNow();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    @SuppressWarnings("deprecation")
    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    private FilaClient client() {
        return new FilaClient(prefs.getHost(), prefs.getPort());
    }

    private void loadTicketTypes() {
        handler.removeCallbacks(refreshTask);
        final FilaClient client = client();
        executor.execute(() -> {
            List<TabletProtocol.TicketType> types = null;
            String error = null;
            try {
                String line = client.send(TabletProtocol.listCommand());
                types = TabletProtocol.parseTicketList(line);
                if (types == null) {
                    String reason = TabletProtocol.parseError(line);
                    error = reason != null ? reason : getString(R.string.error_invalid_response);
                }
            } catch (Exception e) {
                error = getString(R.string.error_connection, prefs.getHost(), prefs.getPort());
            }
            final List<TabletProtocol.TicketType> result = types;
            final String err = error;
            handler.post(() -> onTicketTypes(result, err));
        });
    }

    private void onTicketTypes(List<TabletProtocol.TicketType> types, String error) {
        if (isFinishing()) return;
        if (types == null) {
            // Mantem os botoes anteriores, se houver, e tenta de novo em breve.
            setStatus(error);
            handler.postDelayed(refreshTask, RETRY_INTERVAL_MS);
            return;
        }
        buttonContainer.removeAllViews();
        if (types.isEmpty()) {
            setStatus(getString(R.string.status_no_queues));
        } else {
            for (TabletProtocol.TicketType type : types) {
                buttonContainer.addView(createButton(type));
            }
            setStatus(getString(R.string.status_connected, prefs.getHost()));
        }
        handler.postDelayed(refreshTask, REFRESH_INTERVAL_MS);
    }

    private Button createButton(TabletProtocol.TicketType type) {
        Button button = new Button(this);
        button.setText(type.name);
        button.setAllCaps(false);
        button.setTextColor(getColor(R.color.bg_dark));
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 36);
        button.setBackgroundResource(R.drawable.bg_ticket_button);
        int height = dp(130);
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height);
        lp.setMargins(0, dp(10), 0, dp(10));
        button.setLayoutParams(lp);
        button.setOnClickListener(v -> requestTicket(type));
        return button;
    }

    private void requestTicket(TabletProtocol.TicketType type) {
        if (requesting) return;
        requesting = true;
        setButtonsEnabled(false);
        setStatus(getString(R.string.status_requesting));
        final FilaClient client = client();
        executor.execute(() -> {
            TabletProtocol.TicketResult result;
            try {
                result = TabletProtocol.parseTicket(client.send(TabletProtocol.requestCommand(type.queueId)));
            } catch (Exception e) {
                result = null;
            }
            final TabletProtocol.TicketResult r = result;
            handler.post(() -> onTicketResult(type, r));
        });
    }

    private void onTicketResult(TabletProtocol.TicketType type, TabletProtocol.TicketResult result) {
        requesting = false;
        setButtonsEnabled(true);
        if (isFinishing()) return;
        if (result == null) {
            setStatus(getString(R.string.error_connection, prefs.getHost(), prefs.getPort()));
            showMessage(getString(R.string.error_try_again), "");
            return;
        }
        if (!result.ok) {
            setStatus(getString(R.string.error_from_fila, result.error));
            showMessage(getString(R.string.error_try_again), "");
            loadTicketTypes();
            return;
        }
        setStatus(getString(R.string.status_connected, prefs.getHost()));
        showMessage(result.ticket, type.name);
        if (prefs.isBluetoothPrint()) printOnTablet(result.ticket, type.name);
    }

    /** Imprime o ticket na impressora Bluetooth do tablet. */
    private void printOnTablet(String ticket, String queueName) {
        final String address = prefs.getBluetoothAddress();
        final String title = prefs.getTitle().isEmpty() ? getString(R.string.app_name) : prefs.getTitle();
        final byte[] data = EscPosTicket.build(title, ticket, queueName,
                DateFormat.getDateTimeInstance().format(new Date()),
                getString(R.string.ticket_footer));
        executor.execute(() -> {
            try {
                BluetoothPrinter.print(getApplicationContext(), address, data);
            } catch (Exception e) {
                final String msg = getString(R.string.bt_print_error, e.getMessage());
                handler.post(() -> setStatus(msg));
            }
        });
    }

    private void showMessage(String big, String small) {
        tvTicketNumber.setText(big);
        tvTicketNumber.setTextSize(TypedValue.COMPLEX_UNIT_SP, big.length() > 8 ? 48 : 110);
        tvTicketQueue.setText(small);
        boolean isTicket = !small.isEmpty();
        findViewById(R.id.tvTicketLabel).setVisibility(isTicket ? View.VISIBLE : View.GONE);
        findViewById(R.id.tvTicketHint).setVisibility(isTicket ? View.VISIBLE : View.GONE);
        ticketOverlay.setVisibility(View.VISIBLE);
        handler.removeCallbacks(hideTicketTask);
        handler.postDelayed(hideTicketTask, Math.max(2, prefs.getTicketSeconds()) * 1000L);
    }

    private void setButtonsEnabled(boolean enabled) {
        for (int i = 0; i < buttonContainer.getChildCount(); i++) {
            buttonContainer.getChildAt(i).setEnabled(enabled);
        }
    }

    private void setStatus(String text) {
        tvStatus.setText(text);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
