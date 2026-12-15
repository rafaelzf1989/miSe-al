package com.misenal.app;

import android.Manifest;
import android.app.TabActivity;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Bundle;
import android.telephony.CellInfo;
import android.telephony.CellInfoGsm;
import android.telephony.CellInfoLte;
import android.telephony.CellInfoWcdma;
import android.telephony.CellSignalStrength;
import android.telephony.TelephonyManager;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TabHost;
import android.widget.TextView;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends TabActivity {

    private TextView tvOperator, tvNetworkType, tvConnectionState, tvSignalStrength;
    private ProgressBar progressSignal;
    private TextView tvCellId, tvLac, tvArfcn;
    private TextView tvSpeedResult;
    private Button btnTestSpeed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        TabHost tabHost = getTabHost();
        TabHost.TabSpec spec = tabHost.newTabSpec("Señal");
        spec.setIndicator("Señal");
        spec.setContent(R.id.tab_signal);
        tabHost.addTab(spec);

        spec = tabHost.newTabSpec("Test de Velocidad");
        spec.setIndicator("Test de Velocidad");
        spec.setContent(R.id.tab_speed);
        tabHost.addTab(spec);

        tvOperator = findViewById(R.id.tv_operator);
        tvNetworkType = findViewById(R.id.tv_network_type);
        tvConnectionState = findViewById(R.id.tv_connection_state);
        progressSignal = findViewById(R.id.progress_signal);
        tvSignalStrength = findViewById(R.id.tv_signal_strength);
        tvCellId = findViewById(R.id.tv_cell_id);
        tvLac = findViewById(R.id.tv_lac);
        tvArfcn = findViewById(R.id.tv_arfcn);
        tvSpeedResult = findViewById(R.id.tv_speed_result);
        btnTestSpeed = findViewById(R.id.btn_test_speed);

        if (Build.VERSION.SDK_INT >= 23) {
            requestPermissions(new String[]{
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.ACCESS_FINE_LOCATION
            }, 1);
        }

        loadNetworkInfo();

        btnTestSpeed.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startSpeedTest();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNetworkInfo();
    }

    private void loadNetworkInfo() {
        TelephonyManager tm = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);

        if (tm != null) {
            try {
                String operator = tm.getNetworkOperatorName();
                if (operator != null && !operator.isEmpty()) {
                    tvOperator.setText(operator);
                }
            } catch (SecurityException e) {
                tvOperator.setText("Permiso requerido");
            }

            try {
                int networkType = tm.getNetworkType();
                tvNetworkType.setText(getNetworkTypeString(networkType));
            } catch (SecurityException e) {
                tvNetworkType.setText("Permiso requerido");
            }

            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            if (activeNetwork != null && activeNetwork.isConnected()) {
                tvConnectionState.setText("Estado de conexión: Conectada");
            } else {
                tvConnectionState.setText("Estado de conexión: Desconectada");
            }

            try {
                List<CellInfo> cellInfoList = tm.getAllCellInfo();
                if (cellInfoList != null && !cellInfoList.isEmpty()) {
                    for (CellInfo cellInfo : cellInfoList) {
                        if (cellInfo.isRegistered()) {
                            if (cellInfo instanceof CellInfoLte) {
                                CellInfoLte lte = (CellInfoLte) cellInfo;
                                CellSignalStrength signalStrength = lte.getCellSignalStrength();
                                int dbm = signalStrength.getDbm();
                                progressSignal.setProgress(Math.max(0, Math.min(100, (dbm + 120) * 100 / 80)));
                                tvSignalStrength.setText("Señal: " + dbm + " dBm");
                                tvCellId.setText("Cell ID: " + lte.getCellIdentity().getCi());
                                tvLac.setText("LAC: " + lte.getCellIdentity().getTac());
                                tvArfcn.setText("Canal (ARFCN): " + lte.getCellIdentity().getEarfcn());
                            } else if (cellInfo instanceof CellInfoGsm) {
                                CellInfoGsm gsm = (CellInfoGsm) cellInfo;
                                CellSignalStrength signalStrength = gsm.getCellSignalStrength();
                                int dbm = signalStrength.getDbm();
                                progressSignal.setProgress(Math.max(0, Math.min(100, (dbm + 120) * 100 / 80)));
                                tvSignalStrength.setText("Señal: " + dbm + " dBm");
                                tvCellId.setText("Cell ID: " + gsm.getCellIdentity().getCid());
                                tvLac.setText("LAC: " + gsm.getCellIdentity().getLac());
                                tvArfcn.setText("Canal (ARFCN): " + gsm.getCellIdentity().getArfcn());
                            } else if (cellInfo instanceof CellInfoWcdma) {
                                CellInfoWcdma wcdma = (CellInfoWcdma) cellInfo;
                                CellSignalStrength signalStrength = wcdma.getCellSignalStrength();
                                int dbm = signalStrength.getDbm();
                                progressSignal.setProgress(Math.max(0, Math.min(100, (dbm + 120) * 100 / 80)));
                                tvSignalStrength.setText("Señal: " + dbm + " dBm");
                                tvCellId.setText("Cell ID: " + wcdma.getCellIdentity().getCid());
                                tvLac.setText("LAC: " + wcdma.getCellIdentity().getLac());
                                tvArfcn.setText("Canal (ARFCN): " + wcdma.getCellIdentity().getUarfcn());
                            }
                            break;
                        }
                    }
                }
            } catch (SecurityException e) {
                tvSignalStrength.setText("Permiso de ubicación requerido");
            }
        }
    }

    private String getNetworkTypeString(int type) {
        switch (type) {
            case TelephonyManager.NETWORK_TYPE_GPRS: return "2G GPRS";
            case TelephonyManager.NETWORK_TYPE_EDGE: return "2G EDGE";
            case TelephonyManager.NETWORK_TYPE_UMTS: return "3G UMTS";
            case TelephonyManager.NETWORK_TYPE_HSDPA: return "3G HSDPA";
            case TelephonyManager.NETWORK_TYPE_HSUPA: return "3G HSUPA";
            case TelephonyManager.NETWORK_TYPE_HSPA: return "3G HSPA";
            case TelephonyManager.NETWORK_TYPE_HSPAP: return "3G HSPA+";
            case TelephonyManager.NETWORK_TYPE_LTE: return "4G LTE";
            default: return "Desconocido";
        }
    }

    private void startSpeedTest() {
        tvSpeedResult.setText("Iniciando test de velocidad...");
        btnTestSpeed.setEnabled(false);

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    URL url = new URL("https://speed.hetzner.de/10MB.bin");
                    HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                    connection.setRequestMethod("GET");
                    connection.setConnectTimeout(15000);
                    connection.setReadTimeout(15000);

                    long startTime = System.currentTimeMillis();
                    InputStream inputStream = connection.getInputStream();
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    long totalBytes = 0;

                    while ((bytesRead = inputStream.read(buffer)) != -1) {
                        totalBytes += bytesRead;
                    }
                    long endTime = System.currentTimeMillis();
                    inputStream.close();
                    connection.disconnect();

                    long duration = endTime - startTime;
                    double speedMbps = (totalBytes * 8.0) / (duration / 1000.0) / 1024 / 1024;

                    final String result = String.format("Velocidad de descarga: %.2f Mbps", speedMbps);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            tvSpeedResult.setText(result);
                            btnTestSpeed.setEnabled(true);
                        }
                    });

                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            tvSpeedResult.setText("Error en el test: " + e.getMessage());
                            btnTestSpeed.setEnabled(true);
                        }
                    });
                }
            }
        });
    }
}
