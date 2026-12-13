package com.airmouseremote;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.slider.Slider;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class TrackpadActivity extends AppCompatActivity {
    
    private static final String PREFS_NAME = "TrackpadPrefs";
    private static final String PREF_TRACKING_SPEED = "tracking_speed";
    private static final String PREF_SCROLLING_SPEED = "scrolling_speed";
    private static final String PREF_CLICK_SOUND = "click_sound";
    private static final String PREF_TWO_FINGER_SCROLL = "two_finger_scroll";
    private static final String PREF_TAP_TO_CLICK = "tap_to_click";
    
    // UI Components
    private MaterialToolbar toolbar;
    private TrackpadView trackpadView;
    private MaterialButton btnLeftClick, btnRightClick, btnMiddleClick;
    private Slider sliderTrackingSpeed, sliderScrollingSpeed;
    private TextView tvTrackingSpeedValue, tvScrollingSpeedValue;
    private SwitchMaterial swClickSound, swTwoFingerScroll, swTapToClick;
    
    // Services
    private NetworkService networkService;
    private SharedPreferences sharedPreferences;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trackpad);
        
        initializeViews();
        setupToolbar();
        setupTrackpad();
        setupClickListeners();
        setupSliders();
        setupSwitches();
        loadSettings();
        
        // Get network service instance from Application
        networkService = AirMouseApplication.getNetworkService();
        trackpadView.setNetworkService(networkService);
    }
    
    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        trackpadView = findViewById(R.id.trackpadView);
        btnLeftClick = findViewById(R.id.btnLeftClick);
        btnRightClick = findViewById(R.id.btnRightClick);
        btnMiddleClick = findViewById(R.id.btnMiddleClick);
        sliderTrackingSpeed = findViewById(R.id.sliderTrackingSpeed);
        sliderScrollingSpeed = findViewById(R.id.sliderScrollingSpeed);
        tvTrackingSpeedValue = findViewById(R.id.tvTrackingSpeedValue);
        tvScrollingSpeedValue = findViewById(R.id.tvScrollingSpeedValue);
        swClickSound = findViewById(R.id.swClickSound);
        swTwoFingerScroll = findViewById(R.id.swTwoFingerScroll);
        swTapToClick = findViewById(R.id.swTapToClick);
        
        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }
    
    private void setupTrackpad() {
        trackpadView.setTrackpadListener(new TrackpadView.TrackpadListener() {
            @Override
            public void onTouch(float x, float y) {
                // Optional: Show touch indicator at position
            }
            
            @Override
            public void onRelease() {
                // Optional: Hide touch indicator
            }
        });
    }
    
    private void setupClickListeners() {
        btnLeftClick.setOnClickListener(v -> {
            trackpadView.performLeftClick();
        });
        
        btnRightClick.setOnClickListener(v -> {
            trackpadView.performRightClick();
        });
        
        btnMiddleClick.setOnClickListener(v -> {
            trackpadView.performMiddleClick();
        });
    }
    
    private void setupSliders() {
        sliderTrackingSpeed.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) {
                float sensitivity = value / 100.0f * 2.0f; // Scale to 0-2.0 range
                trackpadView.setSensitivity(sensitivity);
                tvTrackingSpeedValue.setText(String.format("%.0f%%", value));
                savePreference(PREF_TRACKING_SPEED, (int) value);
            }
        });
        
        sliderScrollingSpeed.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) {
                float scrollSensitivity = value / 100.0f * 2.0f; // Scale to 0-2.0 range
                trackpadView.setScrollSensitivity(scrollSensitivity);
                tvScrollingSpeedValue.setText(String.format("%.0f%%", value));
                savePreference(PREF_SCROLLING_SPEED, (int) value);
            }
        });
    }
    
    private void setupSwitches() {
        swClickSound.setOnCheckedChangeListener((buttonView, isChecked) -> {
            trackpadView.setSoundEnabled(isChecked);
            trackpadView.setVibrationEnabled(isChecked);
            savePreference(PREF_CLICK_SOUND, isChecked);
        });
        
        swTwoFingerScroll.setOnCheckedChangeListener((buttonView, isChecked) -> {
            trackpadView.setTwoFingerScrollEnabled(isChecked);
            savePreference(PREF_TWO_FINGER_SCROLL, isChecked);
        });
        
        swTapToClick.setOnCheckedChangeListener((buttonView, isChecked) -> {
            trackpadView.setTapToClickEnabled(isChecked);
            savePreference(PREF_TAP_TO_CLICK, isChecked);
        });
    }
    
    private void loadSettings() {
        // Load tracking speed
        int trackingSpeed = sharedPreferences.getInt(PREF_TRACKING_SPEED, 50);
        sliderTrackingSpeed.setValue(trackingSpeed);
        float sensitivity = trackingSpeed / 100.0f * 2.0f;
        trackpadView.setSensitivity(sensitivity);
        tvTrackingSpeedValue.setText(String.format("%d%%", trackingSpeed));
        
        // Load scrolling speed
        int scrollingSpeed = sharedPreferences.getInt(PREF_SCROLLING_SPEED, 30);
        sliderScrollingSpeed.setValue(scrollingSpeed);
        float scrollSensitivity = scrollingSpeed / 100.0f * 2.0f;
        trackpadView.setScrollSensitivity(scrollSensitivity);
        tvScrollingSpeedValue.setText(String.format("%d%%", scrollingSpeed));
        
        // Load switch settings
        boolean clickSound = sharedPreferences.getBoolean(PREF_CLICK_SOUND, true);
        swClickSound.setChecked(clickSound);
        trackpadView.setSoundEnabled(clickSound);
        trackpadView.setVibrationEnabled(clickSound);
        
        boolean twoFingerScroll = sharedPreferences.getBoolean(PREF_TWO_FINGER_SCROLL, true);
        swTwoFingerScroll.setChecked(twoFingerScroll);
        trackpadView.setTwoFingerScrollEnabled(twoFingerScroll);
        
        boolean tapToClick = sharedPreferences.getBoolean(PREF_TAP_TO_CLICK, true);
        swTapToClick.setChecked(tapToClick);
        trackpadView.setTapToClickEnabled(tapToClick);
    }
    
    private void savePreference(String key, int value) {
        sharedPreferences.edit().putInt(key, value).apply();
    }
    
    private void savePreference(String key, boolean value) {
        sharedPreferences.edit().putBoolean(key, value).apply();
    }
    
    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        
        // Handle orientation changes
        boolean isLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE;
        
        // Adjust sensitivity for landscape mode if needed
        if (isLandscape) {
            // Optionally modify trackpad behavior for landscape
            trackpadView.invalidate();
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Ensure network service is still connected
        if (networkService != null) {
            trackpadView.setNetworkService(networkService);
        }
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        // Save current settings when pausing
        saveCurrentSettings();
    }
    
    private void saveCurrentSettings() {
        savePreference(PREF_TRACKING_SPEED, (int) sliderTrackingSpeed.getValue());
        savePreference(PREF_SCROLLING_SPEED, (int) sliderScrollingSpeed.getValue());
        savePreference(PREF_CLICK_SOUND, swClickSound.isChecked());
        savePreference(PREF_TWO_FINGER_SCROLL, swTwoFingerScroll.isChecked());
        savePreference(PREF_TAP_TO_CLICK, swTapToClick.isChecked());
    }
    
    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
