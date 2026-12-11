package br.com.maurinsoft.tablettouch;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SettingsActivity extends AppCompatActivity {
    private static final int REQUEST_BT = 10;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private AppPreferences prefs;
    private EditText etHost;
    private EditText etPort;
    private EditText etSeconds;
    private EditText etTitle;
    private Spinner spLanguage;
    private TextView tvTestResult;
    private CheckBox cbBtPrint;
    private Spinner spPrinter;
    private final List<BluetoothPrinter.Device> printers = new ArrayList<>();

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleHelper.wrap(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        prefs = new AppPreferences(this);

        etHost = findViewById(R.id.etHost);
        etPort = findViewById(R.id.etPort);
        etSeconds = findViewById(R.id.etSeconds);
        etTitle = findViewById(R.id.etTitle);
        spLanguage = findViewById(R.id.spLanguage);
        tvTestResult = findViewById(R.id.tvTestResult);
        cbBtPrint = findViewById(R.id.cbBtPrint);
        spPrinter = findViewById(R.id.spPrinter);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, LocaleHelper.LANG_NAMES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spLanguage.setAdapter(adapter);

        etHost.setText(prefs.getHost());
        etPort.setText(String.valueOf(prefs.getPort()));
        etSeconds.setText(String.valueOf(prefs.getTicketSeconds()));
        etTitle.setText(prefs.getTitle());
        spLanguage.setSelection(LocaleHelper.indexForCode(prefs.getLanguage()));

        cbBtPrint.setChecked(prefs.isBluetoothPrint());
        cbBtPrint.setOnCheckedChangeListener((b, checked) -> {
            if (checked) ensureBluetoothPermission();
        });
        loadPrinters();
        if (prefs.isBluetoothPrint()) ensureBluetoothPermission();
        findViewById(R.id.btTestPrint).setOnClickListener(v -> testPrint());

        findViewById(R.id.btTest).setOnClickListener(v -> testConnection());
        findViewById(R.id.btSave).setOnClickListener(v -> save());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void ensureBluetoothPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !BluetoothPrinter.hasPermission(this)) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, REQUEST_BT);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_BT) loadPrinters();
    }

    private void loadPrinters() {
        printers.clear();
        printers.addAll(BluetoothPrinter.pairedDevices(this));
        List<String> labels = new ArrayList<>();
        int selected = 0;
        if (printers.isEmpty()) {
            labels.add(getString(R.string.bt_no_paired));
        }
        for (int i = 0; i < printers.size(); i++) {
            labels.add(printers.get(i).toString());
            if (printers.get(i).address.equals(prefs.getBluetoothAddress())) selected = i;
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spPrinter.setAdapter(adapter);
        spPrinter.setSelection(selected);
    }

    private BluetoothPrinter.Device selectedPrinter() {
        int pos = spPrinter.getSelectedItemPosition();
        return (pos >= 0 && pos < printers.size()) ? printers.get(pos) : null;
    }

    private void testPrint() {
        final BluetoothPrinter.Device device = selectedPrinter();
        if (device == null) {
            tvTestResult.setText(R.string.bt_no_paired);
            return;
        }
        tvTestResult.setText(R.string.status_printing);
        final byte[] data = EscPosTicket.build(getString(R.string.app_name), "A000",
                getString(R.string.button_test_print),
                DateFormat.getDateTimeInstance().format(new Date()), "");
        executor.execute(() -> {
            String message;
            try {
                BluetoothPrinter.print(getApplicationContext(), device.address, data);
                message = getString(R.string.bt_print_ok);
            } catch (Exception e) {
                message = getString(R.string.bt_print_error, e.getMessage());
            }
            final String m = message;
            handler.post(() -> tvTestResult.setText(m));
        });
    }

    private int parseInt(EditText field, int fallback) {
        try {
            return Integer.parseInt(field.getText().toString().trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void testConnection() {
        final String host = etHost.getText().toString().trim();
        final int port = parseInt(etPort, TabletProtocol.DEFAULT_PORT);
        tvTestResult.setText(R.string.status_testing);
        executor.execute(() -> {
            String message;
            try {
                String line = new FilaClient(host, port).send(TabletProtocol.listCommand());
                List<TabletProtocol.TicketType> types = TabletProtocol.parseTicketList(line);
                message = types != null
                        ? getString(R.string.test_ok, types.size())
                        : getString(R.string.error_from_fila, line);
            } catch (Exception e) {
                message = getString(R.string.error_connection, host, port);
            }
            final String m = message;
            handler.post(() -> tvTestResult.setText(m));
        });
    }

    private void save() {
        String oldLanguage = prefs.getLanguage();
        prefs.setHost(etHost.getText().toString());
        int port = parseInt(etPort, TabletProtocol.DEFAULT_PORT);
        prefs.setPort(port > 0 && port <= 65535 ? port : TabletProtocol.DEFAULT_PORT);
        int seconds = parseInt(etSeconds, 5);
        prefs.setTicketSeconds(Math.max(2, Math.min(seconds, 60)));
        prefs.setTitle(etTitle.getText().toString());
        prefs.setLanguage(LocaleHelper.LANG_CODES[spLanguage.getSelectedItemPosition()]);
        prefs.setBluetoothPrint(cbBtPrint.isChecked());
        BluetoothPrinter.Device device = selectedPrinter();
        if (device != null) prefs.setBluetoothPrinter(device.address, device.name);

        if (!oldLanguage.equals(prefs.getLanguage())) {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        }
        finish();
    }
}
