package com.airmouseremote;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.util.Log;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NetworkService {
    
    private static final String TAG = "NetworkService";
    private static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private static final int CONNECTION_TIMEOUT = 10000; // 10 seconds
    
    // Connection types
    public enum ConnectionType {
        WIFI, BLUETOOTH
    }
    
    // Connection callback interface
    public interface ConnectionCallback {
        void onConnected();
        void onDisconnected();
        void onError(String error);
    }
    
    // Command data classes
    public static class MouseCommand {
        public String type;
        public int x, y;
        public String button;
        public int scrollX, scrollY;
        public long timestamp;
        
        public MouseCommand(String type) {
            this.type = type;
            this.timestamp = System.currentTimeMillis();
        }
    }
    
    public static class KeyboardCommand {
        public String type;
        public String text;
        public String key;
        public boolean ctrl, alt, shift;
        public long timestamp;
        
        public KeyboardCommand(String type) {
            this.type = type;
            this.timestamp = System.currentTimeMillis();
        }
    }
    
    // Connection state
    private ConnectionType connectionType;
    private Socket wifiSocket;
    private BluetoothSocket bluetoothSocket;
    private OutputStream outputStream;
    private ConnectionCallback callback;
    private ExecutorService executor;
    private Gson gson;
    private boolean isConnected = false;
    
    public NetworkService() {
        executor = Executors.newSingleThreadExecutor();
        gson = new Gson();
    }
    
    public void connectWifi(String host, int port, ConnectionCallback callback) {
        this.callback = callback;
        this.connectionType = ConnectionType.WIFI;
        
        executor.execute(() -> {
            try {
                wifiSocket = new Socket();
                wifiSocket.connect(new InetSocketAddress(host, port), CONNECTION_TIMEOUT);
                wifiSocket.setKeepAlive(true);
                wifiSocket.setTcpNoDelay(true);
                
                outputStream = wifiSocket.getOutputStream();
                isConnected = true;
                
                if (callback != null) {
                    callback.onConnected();
                }
                
                Log.d(TAG, "WiFi connected to " + host + ":" + port);
                
            } catch (IOException e) {
                Log.e(TAG, "WiFi connection failed", e);
                isConnected = false;
                if (callback != null) {
                    callback.onError("Connection failed: " + e.getMessage());
                }
            }
        });
    }
    
    public void connectBluetooth(BluetoothDevice device, ConnectionCallback callback) {
        this.callback = callback;
        this.connectionType = ConnectionType.BLUETOOTH;
        
        executor.execute(() -> {
            try {
                bluetoothSocket = device.createRfcommSocketToServiceRecord(SPP_UUID);
                bluetoothSocket.connect();
                
                outputStream = bluetoothSocket.getOutputStream();
                isConnected = true;
                
                if (callback != null) {
                    callback.onConnected();
                }
                
                Log.d(TAG, "Bluetooth connected to " + device.getAddress());
                
            } catch (IOException e) {
                Log.e(TAG, "Bluetooth connection failed", e);
                isConnected = false;
                if (callback != null) {
                    callback.onError("Bluetooth connection failed: " + e.getMessage());
                }
                
                // Try fallback connection method
                try {
                    bluetoothSocket = (BluetoothSocket) device.getClass()
                        .getMethod("createRfcommSocket", new Class[]{int.class})
                        .invoke(device, 1);
                    bluetoothSocket.connect();
                    
                    outputStream = bluetoothSocket.getOutputStream();
                    isConnected = true;
                    
                    if (callback != null) {
                        callback.onConnected();
                    }
                    
                    Log.d(TAG, "Bluetooth connected via fallback method");
                    
                } catch (Exception fallbackException) {
                    Log.e(TAG, "Bluetooth fallback connection failed", fallbackException);
                    if (callback != null) {
                        callback.onError("Bluetooth connection failed");
                    }
                }
            }
        });
    }
    
    public void disconnect() {
        executor.execute(() -> {
            isConnected = false;
            
            try {
                if (outputStream != null) {
                    outputStream.close();
                    outputStream = null;
                }
                
                if (wifiSocket != null && !wifiSocket.isClosed()) {
                    wifiSocket.close();
                    wifiSocket = null;
                }
                
                if (bluetoothSocket != null && bluetoothSocket.isConnected()) {
                    bluetoothSocket.close();
                    bluetoothSocket = null;
                }
                
                if (callback != null) {
                    callback.onDisconnected();
                }
                
                Log.d(TAG, "Disconnected from " + connectionType);
                
            } catch (IOException e) {
                Log.e(TAG, "Error during disconnect", e);
            }
        });
    }
    
    public boolean isConnected() {
        return isConnected && outputStream != null;
    }
    
    public void sendMouseMove(int deltaX, int deltaY) {
        MouseCommand command = new MouseCommand("mouse_move");
        command.x = deltaX;
        command.y = deltaY;
        sendCommand(command);
    }
    
    public void sendMouseClick(String button) {
        MouseCommand command = new MouseCommand("mouse_click");
        command.button = button;
        sendCommand(command);
    }
    
    public void sendMousePress(String button) {
        MouseCommand command = new MouseCommand("mouse_press");
        command.button = button;
        sendCommand(command);
    }
    
    public void sendMouseRelease(String button) {
        MouseCommand command = new MouseCommand("mouse_release");
        command.button = button;
        sendCommand(command);
    }
    
    public void sendMouseScroll(int scrollX, int scrollY) {
        MouseCommand command = new MouseCommand("mouse_scroll");
        command.scrollX = scrollX;
        command.scrollY = scrollY;
        sendCommand(command);
    }
    
    public void sendKeyPress(String key) {
        KeyboardCommand command = new KeyboardCommand("key_press");
        command.key = key;
        sendCommand(command);
    }
    
    public void sendKeyRelease(String key) {
        KeyboardCommand command = new KeyboardCommand("key_release");
        command.key = key;
        sendCommand(command);
    }
    
    public void sendKeyType(String key) {
        KeyboardCommand command = new KeyboardCommand("key_type");
        command.key = key;
        sendCommand(command);
    }
    
    public void sendText(String text) {
        KeyboardCommand command = new KeyboardCommand("text_type");
        command.text = text;
        sendCommand(command);
    }
    
    public void sendKeyCombo(String key, boolean ctrl, boolean alt, boolean shift) {
        KeyboardCommand command = new KeyboardCommand("key_combo");
        command.key = key;
        command.ctrl = ctrl;
        command.alt = alt;
        command.shift = shift;
        sendCommand(command);
    }
    
    public void sendSpecialKey(String specialKey) {
        KeyboardCommand command = new KeyboardCommand("special_key");
        command.key = specialKey;
        sendCommand(command);
    }
    
    private void sendCommand(Object command) {
        if (!isConnected() || outputStream == null) {
            Log.w(TAG, "Cannot send command: not connected");
            return;
        }
        
        executor.execute(() -> {
            try {
                String json = gson.toJson(command);
                String message = json + "\n";
                outputStream.write(message.getBytes("UTF-8"));
                outputStream.flush();
                
                Log.d(TAG, "Sent command: " + json);
                
            } catch (IOException e) {
                Log.e(TAG, "Failed to send command", e);
                isConnected = false;
                if (callback != null) {
                    callback.onError("Connection lost");
                }
            }
        });
    }
    
    // Utility methods for coordinate transformation
    public static class CoordinateHelper {
        
        public static int[] transformCoordinates(float rawX, float rawY, int viewWidth, int viewHeight, 
                                               float sensitivity, boolean isLandscape) {
            float deltaX = rawX * sensitivity;
            float deltaY = rawY * sensitivity;
            
            // Apply landscape transformation if needed
            if (isLandscape) {
                float temp = deltaX;
                deltaX = -deltaY;
                deltaY = temp;
            }
            
            return new int[]{(int) deltaX, (int) deltaY};
        }
        
        public static int[] transformScrollCoordinates(float scrollX, float scrollY, float sensitivity) {
            int deltaScrollX = (int) (scrollX * sensitivity);
            int deltaScrollY = (int) (scrollY * sensitivity);
            return new int[]{deltaScrollX, deltaScrollY};
        }
        
        public static int[] transformAirMouseCoordinates(float[] sensorValues, float sensitivity, 
                                                       float[] calibrationValues, boolean isLandscape) {
            // Apply calibration offset
            float adjustedX = sensorValues[0] - calibrationValues[0];
            float adjustedY = sensorValues[1] - calibrationValues[1];
            
            // Apply sensitivity
            float deltaX = adjustedX * sensitivity * 100;
            float deltaY = adjustedY * sensitivity * 100;
            
            // Apply landscape transformation if needed
            if (isLandscape) {
                float temp = deltaX;
                deltaX = -deltaY;
                deltaY = temp;
            }
            
            // Clamp values to reasonable range
            deltaX = Math.max(-50, Math.min(50, deltaX));
            deltaY = Math.max(-50, Math.min(50, deltaY));
            
            return new int[]{(int) deltaX, (int) deltaY};
        }
    }
    
    public void cleanup() {
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
    }
    
    @Override
    protected void finalize() throws Throwable {
        cleanup();
        super.finalize();
    }
}
