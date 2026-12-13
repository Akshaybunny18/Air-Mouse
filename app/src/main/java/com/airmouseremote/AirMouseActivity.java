package com.airmouseremote;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.slider.Slider;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class AirMouseActivity extends AppCompatActivity implements SensorEventListener {
    
    // UI Components
    private MaterialToolbar toolbar;
    private MaterialButton btnCalibrate;
    private SwitchMaterial swEnableAirMouse;
    private Slider sliderSensitivity;
    private TextView tvAirMouseStatus;
    
    // Sensor management
    private SensorManager sensorManager;
    private Sensor gyroscopeSensor;
    private Sensor accelerometerSensor;
    
    // Calibration values
    private float[] calibrationValues = {0f, 0f, 0f};
    private boolean isCalibrated = false;
    private boolean isAirMouseEnabled = false;
    
    // Sensitivity
    private float sensitivity = 1.0f;
    
    // Network service
    private NetworkService networkService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_air_mouse);
        
        initializeViews();
        setupToolbar();
        setupSensors();
        setupControls();
    }
    
    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        btnCalibrate = findViewById(R.id.btnCalibrate);
        swEnableAirMouse = findViewById(R.id.swEnableAirMouse);
        sliderSensitivity = findViewById(R.id.sliderSensitivity);
        tvAirMouseStatus = findViewById(R.id.tvAirMouseStatus);
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }
    
    private void setupSensors() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        gyroscopeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        
        if (gyroscopeSensor == null && accelerometerSensor == null) {
            tvAirMouseStatus.setText(getString(R.string.gyro_not_available));
            swEnableAirMouse.setEnabled(false);
            btnCalibrate.setEnabled(false);
        }
    }
    
    private void setupControls() {
        btnCalibrate.setOnClickListener(v -> calibrate());
        
        swEnableAirMouse.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isAirMouseEnabled = isChecked;
            updateAirMouseStatus();
            
            if (isChecked && isCalibrated) {
                registerSensorListeners();
            } else {
                unregisterSensorListeners();
            }
        });
        
        sliderSensitivity.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) {
                sensitivity = value;
            }
        });
        
        // Get network service from Application
        networkService = AirMouseApplication.getNetworkService();
        
        updateAirMouseStatus();
    }
    
    private void calibrate() {
        // Simple calibration - just reset to zero
        calibrationValues[0] = 0f;
        calibrationValues[1] = 0f;
        calibrationValues[2] = 0f;
        isCalibrated = true;
        
        btnCalibrate.setText("Calibrated");
        updateAirMouseStatus();
    }
    
    private void updateAirMouseStatus() {
        if (isAirMouseEnabled && isCalibrated) {
            tvAirMouseStatus.setText("Air Mouse Active");
            tvAirMouseStatus.setTextColor(getColor(R.color.air_mouse_active));
        } else if (isCalibrated) {
            tvAirMouseStatus.setText("Air Mouse Ready");
            tvAirMouseStatus.setTextColor(getColor(R.color.air_mouse_inactive));
        } else {
            tvAirMouseStatus.setText("Air Mouse Disabled");
            tvAirMouseStatus.setTextColor(getColor(R.color.air_mouse_inactive));
        }
    }
    
    private void registerSensorListeners() {
        if (gyroscopeSensor != null) {
            sensorManager.registerListener(this, gyroscopeSensor, SensorManager.SENSOR_DELAY_GAME);
        } else if (accelerometerSensor != null) {
            sensorManager.registerListener(this, accelerometerSensor, SensorManager.SENSOR_DELAY_GAME);
        }
    }
    
    private void unregisterSensorListeners() {
        sensorManager.unregisterListener(this);
    }
    
    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!isAirMouseEnabled || !isCalibrated || networkService == null) return;
        
        if (event.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            // Use gyroscope data for air mouse
            float x = event.values[0] - calibrationValues[0];
            float y = event.values[1] - calibrationValues[1];
            
            // Apply sensitivity and transform coordinates
            int[] coords = NetworkService.CoordinateHelper.transformAirMouseCoordinates(
                event.values, sensitivity, calibrationValues, false);
            
            if (networkService.isConnected()) {
                networkService.sendMouseMove(coords[0], coords[1]);
            }
        } else if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            // Fallback to accelerometer if no gyroscope
            float x = event.values[0] - calibrationValues[0];
            float y = event.values[1] - calibrationValues[1];
            
            // Apply sensitivity (reduced for accelerometer)
            int deltaX = (int) (x * sensitivity * 5);
            int deltaY = (int) (-y * sensitivity * 5); // Invert Y
            
            if (networkService.isConnected()) {
                networkService.sendMouseMove(deltaX, deltaY);
            }
        }
    }
    
    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Not used
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        if (isAirMouseEnabled && isCalibrated) {
            registerSensorListeners();
        }
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        unregisterSensorListeners();
    }
    
    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
