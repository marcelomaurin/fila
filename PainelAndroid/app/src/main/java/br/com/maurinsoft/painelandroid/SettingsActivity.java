package br.com.maurinsoft.painelandroid;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

public class SettingsActivity extends AppCompatActivity {

    private EditText etPort;
    private EditText etPanelId;
    private EditText etPanelName;
    private EditText etPanelUnit;
    private EditText etAdminUrl;
    private EditText etPanelToken;
    private SwitchCompat switchTts;
    private SwitchCompat switchChime;
    private EditText etAdsUrl;
    private EditText etIdleSeconds;
    private Button btnSave;
    private Button btnTestCall;
    private Button btnCheckUpdate;
    private TextView tvDiagnostics;
    private Spinner spLanguage;
    private AppPreferences preferences;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        preferences = new AppPreferences(this);

        etPort = findViewById(R.id.etPort);
        etPanelId = findViewById(R.id.etPanelId);
        etPanelName = findViewById(R.id.etPanelName);
        etPanelUnit = findViewById(R.id.etPanelUnit);
        etAdminUrl = findViewById(R.id.etAdminUrl);
        etPanelToken = findViewById(R.id.etPanelToken);
        switchTts = findViewById(R.id.switchTts);
        switchChime = findViewById(R.id.switchChime);
        etAdsUrl = findViewById(R.id.etAdsUrl);
        etIdleSeconds = findViewById(R.id.etIdleSeconds);
        btnSave = findViewById(R.id.btnSave);
        btnTestCall = findViewById(R.id.btnTestCall);
        btnCheckUpdate = findViewById(R.id.btnCheckUpdate);
        tvDiagnostics = findViewById(R.id.tvDiagnostics);
        spLanguage = findViewById(R.id.spLanguage);

        if (spLanguage != null) {
            ArrayAdapter<String> langAdapter = new ArrayAdapter<>(
                    this, android.R.layout.simple_spinner_item, LocaleHelper.LANG_NAMES);
            langAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spLanguage.setAdapter(langAdapter);
        }

        loadPreferences();
        refreshDiagnostics();

        btnSave.setOnClickListener(v -> saveAndExit());
        btnTestCall.setOnClickListener(v -> simulateTestCall());
        btnCheckUpdate.setOnClickListener(v -> checkUpdateNow());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshDiagnostics();
    }

    private void refreshDiagnostics() {
        if (tvDiagnostics == null) return;

        long now = System.currentTimeMillis();
        long startedAt = preferences.getServiceStartedAt();
        long uptimeMs = startedAt > 0 ? Math.max(0L, now - startedAt) : 0L;
        long uptimeSeconds = uptimeMs / 1000L;
        long hours = uptimeSeconds / 3600L;
        long minutes = (uptimeSeconds % 3600L) / 60L;
        long seconds = uptimeSeconds % 60L;

        String lastCall = "Nunca";
        long lastCallAt = preferences.getLastCallAt();
        if (lastCallAt > 0) {
            lastCall = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                    .format(new Date(lastCallAt));
        }

        String status = preferences.isServerRunning() ? "ONLINE" : "OFFLINE";
        String lastError = preferences.getLastError();
        if (lastError == null || lastError.trim().isEmpty()) {
            lastError = "Nenhum";
        }

        String hb = "Nunca";
        long hbAt = preferences.getLastHeartbeatAt();
        if (hbAt > 0) {
            hb = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                    .format(new Date(hbAt));
        }
        String hbError = preferences.getLastHeartbeatError();
        if (hbError == null || hbError.trim().isEmpty()) hbError = "Nenhum";

        String diagnostics = String.format(Locale.getDefault(),
                "Painel: %s\nVersão: %s\nIP: %s\nPorta: %d\nTCP: %s\nUptime: %02d:%02d:%02d\n" +
                        "Chamadas recebidas: %d\nÚltima chamada: %s\nTentativas de reconexão: %d\n" +
                        "Último erro TCP: %s\nÚltimo heartbeat: %s\nErro heartbeat: %s",
                preferences.getPanelId(),
                getAppVersionName(),
                NetworkUtils.getLocalIpAddress(this),
                preferences.getPort(),
                status,
                hours, minutes, seconds,
                preferences.getCallCount(),
                lastCall,
                preferences.getRetryCount(),
                lastError,
                hb,
                hbError);

        long updateAt = preferences.getLastUpdateCheckAt();
        String updateCheck = updateAt > 0
                ? new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                    .format(new Date(updateAt))
                : "Nunca";
        String updateVersion = preferences.getLastUpdateVersion();
        String updateError = preferences.getLastUpdateError();
        if (updateError == null || updateError.trim().isEmpty()) updateError = "Nenhum";

        diagnostics += String.format(Locale.getDefault(),
                "\nÚltima verificação de atualização: %s\nVersão remota: %s\nErro atualização: %s",
                updateCheck,
                updateVersion == null || updateVersion.isEmpty() ? "-" : updateVersion,
                updateError);

        tvDiagnostics.setText(diagnostics);
    }

    private String getAppVersionName() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            return info.versionName == null ? "?" : info.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "?";
        }
    }

    private void loadPreferences() {
        etPanelId.setText(preferences.getPanelId());
        etPanelName.setText(preferences.getPanelName());
        etPanelUnit.setText(preferences.getPanelUnit());
        etAdminUrl.setText(preferences.getAdminUrl());
        etPanelToken.setText(preferences.getPanelToken());
        etPort.setText(String.valueOf(preferences.getPort()));
        switchTts.setChecked(preferences.isTtsEnabled());
        switchChime.setChecked(preferences.isChimeEnabled());
        etAdsUrl.setText(preferences.getAdsUrl());
        etIdleSeconds.setText(String.valueOf(preferences.getIdleSeconds()));
        if (spLanguage != null) {
            spLanguage.setSelection(LocaleHelper.indexForCode(preferences.getLanguage()));
        }
    }

    private void saveAndExit() {
        try {
            int port = Integer.parseInt(etPort.getText().toString().trim());
            if (port < 1 || port > 65535) {
                throw new NumberFormatException("Porta fora da faixa");
            }

            String panelId = etPanelId.getText().toString().trim();
            if (!panelId.matches("[A-Za-z0-9._-]{3,80}")) {
                Toast.makeText(this, "ID do painel inválido!", Toast.LENGTH_SHORT).show();
                return;
            }

            preferences.setPanelId(panelId);
            preferences.setPanelName(etPanelName.getText().toString().trim());
            preferences.setPanelUnit(etPanelUnit.getText().toString().trim());
            preferences.setAdminUrl(etAdminUrl.getText().toString().trim());
            preferences.setPanelToken(etPanelToken.getText().toString().trim());
            preferences.setPort(port);
            preferences.setTtsEnabled(switchTts.isChecked());
            preferences.setChimeEnabled(switchChime.isChecked());
            preferences.setAdsUrl(etAdsUrl.getText().toString().trim());
            if (spLanguage != null) {
                int idx = spLanguage.getSelectedItemPosition();
                if (idx >= 0 && idx < LocaleHelper.LANG_CODES.length) {
                    preferences.setLanguage(LocaleHelper.LANG_CODES[idx]);
                }
            }
            int idleSeconds = Integer.parseInt(etIdleSeconds.getText().toString().trim());
            preferences.setIdleSeconds(Math.max(5, Math.min(3600, idleSeconds)));

            Toast.makeText(this, "Configurações salvas!", Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Porta inválida!", Toast.LENGTH_SHORT).show();
        }
    }

    private void checkUpdateNow() {
        if (!preferences.isCentralAdminEnabled()) {
            Toast.makeText(this, "Configure a administração central primeiro.", Toast.LENGTH_LONG).show();
            return;
        }

        btnCheckUpdate.setEnabled(false);
        Toast.makeText(this, "Verificando atualização...", Toast.LENGTH_SHORT).show();

        UpdateManager manager = new UpdateManager(this, preferences);
        manager.checkAndPrepare((available, version, error) -> runOnUiThread(() -> {
            btnCheckUpdate.setEnabled(true);
            manager.shutdown();
            refreshDiagnostics();

            if (error != null && !error.trim().isEmpty()) {
                Toast.makeText(this, "Falha: " + error, Toast.LENGTH_LONG).show();
            } else if (available) {
                Toast.makeText(this, "Atualização " + version + " pronta para instalar.", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Aplicativo já está atualizado.", Toast.LENGTH_SHORT).show();
            }
        }));
    }

    private void simulateTestCall() {
        Intent resultIntent = new Intent();
        resultIntent.putExtra("SIMULATE_CALL", true);
        resultIntent.putExtra("TEST_GUICHE", "01");
        resultIntent.putExtra("TEST_SENHA", "A001");
        setResult(RESULT_OK, resultIntent);
        finish();
    }
}
