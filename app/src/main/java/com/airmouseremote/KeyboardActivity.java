package com.airmouseremote;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class KeyboardActivity extends AppCompatActivity {
    
    // UI Components
    private MaterialToolbar toolbar;
    private TextInputEditText etTextInput;
    private MaterialButton btnSendText;
    
    // Special key buttons
    private MaterialButton btnCtrl, btnAlt, btnShift, btnWin;
    private MaterialButton btnTab, btnEnter, btnEscape, btnSpace;
    private MaterialButton btnBackspace, btnDelete, btnHome, btnEnd;
    
    // Function key buttons
    private MaterialButton btnF1, btnF2, btnF3, btnF4, btnF5, btnF6;
    private MaterialButton btnF7, btnF8, btnF9, btnF10, btnF11, btnF12;
    
    // Network service
    private NetworkService networkService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_keyboard);
        
        initializeViews();
        setupToolbar();
        setupClickListeners();
        
        // Get network service from Application
        networkService = AirMouseApplication.getNetworkService();
    }
    
    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        etTextInput = findViewById(R.id.etTextInput);
        btnSendText = findViewById(R.id.btnSendText);
        
        // Special keys
        btnCtrl = findViewById(R.id.btnCtrl);
        btnAlt = findViewById(R.id.btnAlt);
        btnShift = findViewById(R.id.btnShift);
        btnWin = findViewById(R.id.btnWin);
        btnTab = findViewById(R.id.btnTab);
        btnEnter = findViewById(R.id.btnEnter);
        btnEscape = findViewById(R.id.btnEscape);
        btnSpace = findViewById(R.id.btnSpace);
        btnBackspace = findViewById(R.id.btnBackspace);
        btnDelete = findViewById(R.id.btnDelete);
        btnHome = findViewById(R.id.btnHome);
        btnEnd = findViewById(R.id.btnEnd);
        
        // Function keys
        btnF1 = findViewById(R.id.btnF1);
        btnF2 = findViewById(R.id.btnF2);
        btnF3 = findViewById(R.id.btnF3);
        btnF4 = findViewById(R.id.btnF4);
        btnF5 = findViewById(R.id.btnF5);
        btnF6 = findViewById(R.id.btnF6);
        btnF7 = findViewById(R.id.btnF7);
        btnF8 = findViewById(R.id.btnF8);
        btnF9 = findViewById(R.id.btnF9);
        btnF10 = findViewById(R.id.btnF10);
        btnF11 = findViewById(R.id.btnF11);
        btnF12 = findViewById(R.id.btnF12);
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }
    
    private void setupClickListeners() {
        // Text input
        btnSendText.setOnClickListener(v -> {
            String text = etTextInput.getText().toString();
            if (!text.isEmpty() && networkService != null && networkService.isConnected()) {
                networkService.sendText(text);
                etTextInput.setText("");
            }
        });
        
        // Special keys
        btnCtrl.setOnClickListener(v -> sendSpecialKey("ctrl"));
        btnAlt.setOnClickListener(v -> sendSpecialKey("alt"));
        btnShift.setOnClickListener(v -> sendSpecialKey("shift"));
        btnWin.setOnClickListener(v -> sendSpecialKey("windows"));
        btnTab.setOnClickListener(v -> sendSpecialKey("tab"));
        btnEnter.setOnClickListener(v -> sendSpecialKey("enter"));
        btnEscape.setOnClickListener(v -> sendSpecialKey("escape"));
        btnSpace.setOnClickListener(v -> sendSpecialKey("space"));
        btnBackspace.setOnClickListener(v -> sendSpecialKey("backspace"));
        btnDelete.setOnClickListener(v -> sendSpecialKey("delete"));
        btnHome.setOnClickListener(v -> sendSpecialKey("home"));
        btnEnd.setOnClickListener(v -> sendSpecialKey("end"));
        
        // Function keys
        btnF1.setOnClickListener(v -> sendSpecialKey("f1"));
        btnF2.setOnClickListener(v -> sendSpecialKey("f2"));
        btnF3.setOnClickListener(v -> sendSpecialKey("f3"));
        btnF4.setOnClickListener(v -> sendSpecialKey("f4"));
        btnF5.setOnClickListener(v -> sendSpecialKey("f5"));
        btnF6.setOnClickListener(v -> sendSpecialKey("f6"));
        btnF7.setOnClickListener(v -> sendSpecialKey("f7"));
        btnF8.setOnClickListener(v -> sendSpecialKey("f8"));
        btnF9.setOnClickListener(v -> sendSpecialKey("f9"));
        btnF10.setOnClickListener(v -> sendSpecialKey("f10"));
        btnF11.setOnClickListener(v -> sendSpecialKey("f11"));
        btnF12.setOnClickListener(v -> sendSpecialKey("f12"));
    }
    
    private void sendSpecialKey(String key) {
        if (networkService != null && networkService.isConnected()) {
            networkService.sendSpecialKey(key);
        }
    }
    
    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
