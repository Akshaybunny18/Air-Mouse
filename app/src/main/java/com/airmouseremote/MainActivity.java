package com.airmouseremote;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.os.Vibrator;
import android.util.Patterns;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import android.widget.EditText;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class MainActivity extends AppCompatActivity {
    
    private static final String PREFS_NAME = "AirMousePrefs";
    private static final String PREF_IP_ADDRESS = "ip_address";
    private static final String PREF_PORT = "port";
    private static final String PREF_VIBRATION = "vibration_enabled";
    private static final String PREF_KEEP_SCREEN_ON = "keep_screen_on";
    private static final String PREF_AUTO_RECONNECT = "auto_reconnect";
    
    private static final int PERMISSION_REQUEST_BLUETOOTH = 1001;
    private static final int PERMISSION_REQUEST_LOCATION = 1002;
    
    // UI Components
    private TextView tvConnectionStatus;
    private EditText etIpAddress, etPort;
    private MaterialButton btnConnectWifi, btnScanBluetooth;
    private MaterialButton btnTrackpadMode, btnAirMouseMode, btnKeyboardMode;
    private SwitchMaterial swVibration, swKeepScreenOn, swAutoReconnect;
    private RecyclerView rvBluetoothDevices;
    
    // Bluetooth
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothDeviceAdapter bluetoothDeviceAdapter;
    private List<BluetoothDevice> bluetoothDevices;
    private BroadcastReceiver bluetoothReceiver;
    
    // Network Service
    private NetworkService networkService;
    private boolean isConnected = false;
    
    // Settings
    private SharedPreferences sharedPreferences;
    private Vibrator vibrator;
    
    // Permission launchers
    private ActivityResultLauncher<String[]> bluetoothPermissionLauncher;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        initializeViews();
        initializeServices();
        setupPermissionLaunchers();
        setupClickListeners();
        setupBluetoothReceiver();
        loadSettings();
        updateConnectionStatus();
    }
    
    private void initializeViews() {
        tvConnectionStatus = findViewById(R.id.tvConnectionStatus);
        etIpAddress = findViewById(R.id.etIpAddress);
        etPort = findViewById(R.id.etPort);
        btnConnectWifi = findViewById(R.id.btnConnectWifi);
        btnScanBluetooth = findViewById(R.id.btnScanBluetooth);
        btnTrackpadMode = findViewById(R.id.btnTrackpadMode);
        btnAirMouseMode = findViewById(R.id.btnAirMouseMode);
        btnKeyboardMode = findViewById(R.id.btnKeyboardMode);
        swVibration = findViewById(R.id.swVibration);
        swKeepScreenOn = findViewById(R.id.swKeepScreenOn);
        swAutoReconnect = findViewById(R.id.swAutoReconnect);
        rvBluetoothDevices = findViewById(R.id.rvBluetoothDevices);
        
        // Setup RecyclerView
        bluetoothDevices = new ArrayList<>();
        bluetoothDeviceAdapter = new BluetoothDeviceAdapter(bluetoothDevices, this::connectBluetooth);
        rvBluetoothDevices.setLayoutManager(new LinearLayoutManager(this));
        rvBluetoothDevices.setAdapter(bluetoothDeviceAdapter);
    }
    
    private void initializeServices() {
        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        networkService = AirMouseApplication.getNetworkService();
    }
    
    private void setupPermissionLaunchers() {
        bluetoothPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            result -> {
                boolean allGranted = result.values().stream().allMatch(granted -> granted);
                if (allGranted) {
                    startBluetoothScan();
                } else {
                    showPermissionDialog(getString(R.string.bluetooth_permission_message));
                }
            }
        );
        
        locationPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            result -> {
                boolean locationGranted = result.get(Manifest.permission.ACCESS_FINE_LOCATION);
                if (locationGranted) {
                    requestBluetoothPermissions();
                } else {
                    showPermissionDialog(getString(R.string.location_permission_message));
                }
            }
        );
    }
    
    private void setupClickListeners() {
        btnConnectWifi.setOnClickListener(v -> connectWifi());
        btnScanBluetooth.setOnClickListener(v -> scanBluetooth());
        
        btnTrackpadMode.setOnClickListener(v -> openTrackpadMode());
        btnAirMouseMode.setOnClickListener(v -> openAirMouseMode());
        btnKeyboardMode.setOnClickListener(v -> openKeyboardMode());
        
        swVibration.setOnCheckedChangeListener((v, isChecked) -> {
            savePreference(PREF_VIBRATION, isChecked);
            if (isChecked && vibrator != null) {
                vibrator.vibrate(50);
            }
        });
        
        swKeepScreenOn.setOnCheckedChangeListener((v, isChecked) -> {
            savePreference(PREF_KEEP_SCREEN_ON, isChecked);
            updateScreenOnSetting(isChecked);
        });
        
        swAutoReconnect.setOnCheckedChangeListener((v, isChecked) -> {
            savePreference(PREF_AUTO_RECONNECT, isChecked);
        });
    }
    
    private void setupBluetoothReceiver() {
        bluetoothReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                    BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                    if (device != null && !bluetoothDevices.contains(device)) {
                        bluetoothDevices.add(device);
                        bluetoothDeviceAdapter.notifyItemInserted(bluetoothDevices.size() - 1);
                        rvBluetoothDevices.setVisibility(RecyclerView.VISIBLE);
                    }
                }
            }
        };
        
        IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_FOUND);
        registerReceiver(bluetoothReceiver, filter);
    }
    
    private void connectWifi() {
        String ip = etIpAddress.getText().toString().trim();
        String portStr = etPort.getText().toString().trim();
        
        if (ip.isEmpty() || !Patterns.IP_ADDRESS.matcher(ip).matches()) {
            etIpAddress.setError(getString(R.string.error_invalid_ip));
            return;
        }
        
        int port;
        try {
            port = Integer.parseInt(portStr);
            if (port < 1 || port > 65535) {
                etPort.setError("Port must be between 1 and 65535");
                return;
            }
        } catch (NumberFormatException e) {
            etPort.setError("Invalid port number");
            return;
        }
        
        if (!isNetworkAvailable()) {
            Toast.makeText(this, getString(R.string.error_no_internet), Toast.LENGTH_SHORT).show();
            return;
        }
        
        updateConnectionStatus(getString(R.string.connecting));
        
        // Save connection settings
        savePreference(PREF_IP_ADDRESS, ip);
        savePreference(PREF_PORT, portStr);
        
        // Connect via NetworkService
        networkService.connectWifi(ip, port, new NetworkService.ConnectionCallback() {
            @Override
            public void onConnected() {
                runOnUiThread(() -> {
                    isConnected = true;
                    updateConnectionStatus(getString(R.string.connected));
                    enableRemoteModes();
                    vibrateIfEnabled();
                });
            }
            
            @Override
            public void onDisconnected() {
                runOnUiThread(() -> {
                    isConnected = false;
                    updateConnectionStatus(getString(R.string.disconnected));
                    disableRemoteModes();
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    updateConnectionStatus(getString(R.string.connection_failed));
                    Toast.makeText(MainActivity.this, error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
    
    private void scanBluetooth() {
        if (bluetoothAdapter == null) {
            Toast.makeText(this, getString(R.string.error_bluetooth_not_supported), Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (!bluetoothAdapter.isEnabled()) {
            Intent enableBtIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
            startActivityForResult(enableBtIntent, 1000);
            return;
        }
        
        // Check location permission first (required for Bluetooth scanning on Android 6+)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) 
                != PackageManager.PERMISSION_GRANTED) {
            requestLocationPermissions();
            return;
        }
        
        requestBluetoothPermissions();
    }
    
    private void requestLocationPermissions() {
        if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION)) {
            showPermissionDialog(getString(R.string.location_permission_message));
        } else {
            locationPermissionLauncher.launch(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }
    
    private void requestBluetoothPermissions() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            // Android 12+ permissions
            String[] permissions = {
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE
            };
            
            boolean needsPermission = false;
            for (String permission : permissions) {
                if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                    needsPermission = true;
                    break;
                }
            }
            
            if (needsPermission) {
                bluetoothPermissionLauncher.launch(permissions);
            } else {
                startBluetoothScan();
            }
        } else {
            // Pre-Android 12 permissions
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH) != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_ADMIN) != PackageManager.PERMISSION_GRANTED) {
                bluetoothPermissionLauncher.launch(new String[]{
                    Manifest.permission.BLUETOOTH,
                    Manifest.permission.BLUETOOTH_ADMIN
                });
            } else {
                startBluetoothScan();
            }
        }
    }
    
    private void startBluetoothScan() {
        bluetoothDevices.clear();
        bluetoothDeviceAdapter.notifyDataSetChanged();
        
        // Add paired devices
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
            Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();
            bluetoothDevices.addAll(pairedDevices);
            bluetoothDeviceAdapter.notifyDataSetChanged();
        }
        
        // Start discovery
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED) {
            bluetoothAdapter.startDiscovery();
            btnScanBluetooth.setText("Scanning...");
            btnScanBluetooth.setEnabled(false);
            
            // Re-enable button after 12 seconds
            btnScanBluetooth.postDelayed(() -> {
                btnScanBluetooth.setText(getString(R.string.scan_devices));
                btnScanBluetooth.setEnabled(true);
                bluetoothAdapter.cancelDiscovery();
            }, 12000);
        }
        
        if (!bluetoothDevices.isEmpty()) {
            rvBluetoothDevices.setVisibility(RecyclerView.VISIBLE);
        }
    }
    
    private void connectBluetooth(BluetoothDevice device) {
        updateConnectionStatus(getString(R.string.connecting));
        
        networkService.connectBluetooth(device, new NetworkService.ConnectionCallback() {
            @Override
            public void onConnected() {
                runOnUiThread(() -> {
                    isConnected = true;
                    updateConnectionStatus(getString(R.string.connected));
                    enableRemoteModes();
                    vibrateIfEnabled();
                });
            }
            
            @Override
            public void onDisconnected() {
                runOnUiThread(() -> {
                    isConnected = false;
                    updateConnectionStatus(getString(R.string.disconnected));
                    disableRemoteModes();
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    updateConnectionStatus(getString(R.string.connection_failed));
                    Toast.makeText(MainActivity.this, error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
    
    private void openTrackpadMode() {
        if (isConnected) {
            Intent intent = new Intent(this, TrackpadActivity.class);
            startActivity(intent);
        } else {
            Toast.makeText(this, "Please connect to a device first", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void openAirMouseMode() {
        if (isConnected) {
            Intent intent = new Intent(this, AirMouseActivity.class);
            startActivity(intent);
        } else {
            Toast.makeText(this, "Please connect to a device first", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void openKeyboardMode() {
        if (isConnected) {
            Intent intent = new Intent(this, KeyboardActivity.class);
            startActivity(intent);
        } else {
            Toast.makeText(this, "Please connect to a device first", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void enableRemoteModes() {
        btnTrackpadMode.setEnabled(true);
        btnAirMouseMode.setEnabled(true);
        btnKeyboardMode.setEnabled(true);
    }
    
    private void disableRemoteModes() {
        btnTrackpadMode.setEnabled(false);
        btnAirMouseMode.setEnabled(false);
        btnKeyboardMode.setEnabled(false);
    }
    
    private void updateConnectionStatus() {
        updateConnectionStatus(getString(R.string.disconnected));
    }
    
    private void updateConnectionStatus(String status) {
        tvConnectionStatus.setText(status);
        
        if (status.equals(getString(R.string.connected))) {
            tvConnectionStatus.setTextColor(getColor(R.color.connected));
        } else if (status.equals(getString(R.string.connecting))) {
            tvConnectionStatus.setTextColor(getColor(R.color.connecting));
        } else {
            tvConnectionStatus.setTextColor(getColor(R.color.disconnected));
        }
    }
    
    private void loadSettings() {
        String savedIp = sharedPreferences.getString(PREF_IP_ADDRESS, "192.168.1.100");
        String savedPort = sharedPreferences.getString(PREF_PORT, "8080");
        boolean vibrationEnabled = sharedPreferences.getBoolean(PREF_VIBRATION, true);
        boolean keepScreenOn = sharedPreferences.getBoolean(PREF_KEEP_SCREEN_ON, false);
        boolean autoReconnect = sharedPreferences.getBoolean(PREF_AUTO_RECONNECT, true);
        
        etIpAddress.setText(savedIp);
        etPort.setText(savedPort);
        swVibration.setChecked(vibrationEnabled);
        swKeepScreenOn.setChecked(keepScreenOn);
        swAutoReconnect.setChecked(autoReconnect);
        
        updateScreenOnSetting(keepScreenOn);
    }
    
    private void savePreference(String key, String value) {
        sharedPreferences.edit().putString(key, value).apply();
    }
    
    private void savePreference(String key, boolean value) {
        sharedPreferences.edit().putBoolean(key, value).apply();
    }
    
    private void updateScreenOnSetting(boolean keepOn) {
        if (keepOn) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }
    
    private void vibrateIfEnabled() {
        if (swVibration.isChecked() && vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(100);
        }
    }
    
    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
        return activeNetworkInfo != null && activeNetworkInfo.isConnected();
    }
    
    private void showPermissionDialog(String message) {
        new AlertDialog.Builder(this)
            .setTitle(getString(R.string.permission_required))
            .setMessage(message)
            .setPositiveButton(getString(R.string.grant_permission), (dialog, which) -> {
                // User can manually go to settings
            })
            .setNegativeButton(getString(R.string.cancel), null)
            .show();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (bluetoothReceiver != null) {
            unregisterReceiver(bluetoothReceiver);
        }
        if (bluetoothAdapter != null && ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED) {
            bluetoothAdapter.cancelDiscovery();
        }
        if (networkService != null) {
            networkService.disconnect();
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Update connection status when returning to main activity
        if (networkService != null && !networkService.isConnected()) {
            isConnected = false;
            updateConnectionStatus(getString(R.string.disconnected));
            disableRemoteModes();
        }
    }
}
