# Air Mouse Remote - Complete Android Remote Control App

Transform your Android device into a wireless mouse, trackpad, and keyboard for your computer.

## Features

### ✅ Complete Feature Set Implemented

**Connection Methods:**
- ✅ WiFi TCP connection with IP/Port configuration
- ✅ Bluetooth connection with device discovery and pairing
- ✅ Auto-reconnect functionality
- ✅ Connection status indicators

**Remote Control Modes:**
- ✅ **Trackpad Mode**: Multi-touch trackpad with left/right/middle click buttons
- ✅ **Air Mouse Mode**: Motion-based cursor control using gyroscope/accelerometer
- ✅ **Keyboard Mode**: Virtual keyboard with special keys and function keys

**Advanced Features:**
- ✅ Portrait and landscape mode support
- ✅ Sound feedback for clicks and interactions
- ✅ Haptic feedback (vibration)
- ✅ Adjustable tracking speed and scrolling speed
- ✅ Two-finger scrolling support
- ✅ Tap-to-click functionality
- ✅ Visual touch indicators
- ✅ Settings persistence
- ✅ Material Design 3 UI
- ✅ Comprehensive permissions handling

## Project Structure

```
AirMouseRemote/
├── build.gradle              (Project-level Gradle)
├── settings.gradle
├── gradle.properties
├── gradle/                   (Gradle wrapper)
├── app/                      (Main Android app)
│   ├── build.gradle          (App-level Gradle with all dependencies)
│   ├── proguard-rules.pro    (ProGuard configuration)
│   ├── src/main/
│   │   ├── AndroidManifest.xml (All permissions and activities)
│   │   ├── java/com/airmouseremote/
│   │   │   ├── MainActivity.java           (Main navigation & connection)
│   │   │   ├── TrackpadActivity.java       (Touch-based remote)
│   │   │   ├── AirMouseActivity.java       (Sensor-based remote) 
│   │   │   ├── KeyboardActivity.java       (Virtual keyboard)
│   │   │   ├── NetworkService.java         (WiFi/Bluetooth communication)
│   │   │   ├── TrackpadView.java          (Custom touch handling)
│   │   │   └── BluetoothDeviceAdapter.java (Bluetooth device list)
│   │   └── res/
│   │       ├── layout/                     (All activity layouts)
│   │       ├── values/                     (Strings, colors, styles)
│   │       ├── drawable/                   (Icons and backgrounds)
│   │       ├── mipmap*/                   (App launcher icons)
│   │       └── xml/                       (Backup rules)
│   └── libs/                              (External JARs if needed)
├── PCServer/
│   └── ServerMain.java                     (Enhanced PC server)
└── README.md                              (This file)
```

## Setup Instructions

### 1. Android App Setup

1. **Open in Android Studio:**
   ```bash
   # Open Android Studio and import the project
   # File -> Open -> Select the AirMouseRemote folder
   ```

2. **Verify Dependencies:**
   - All required dependencies are configured in `app/build.gradle`
   - Material Design Components, Bluetooth, Network, JSON handling

3. **Build the App:**
   ```bash
   # In Android Studio terminal or via Gradle
   ./gradlew assembleDebug
   ```

4. **Install on Device:**
   - Enable Developer Options and USB Debugging on your Android device
   - Connect via USB or use wireless debugging
   - Run from Android Studio or install the APK

### 2. PC Server Setup

1. **Requirements:**
   - Java 8 or higher
   - Gson library for JSON handling

2. **Compile the Server:**
   ```bash
   # Navigate to PCServer directory
   cd PCServer
   
   # Compile (assuming gson.jar is in the same directory)
   javac -cp ".:gson.jar" ServerMain.java
   
   # Or with explicit classpath
   javac -cp "gson-2.10.1.jar" ServerMain.java
   ```

3. **Run the Server:**
   ```bash
   # Default port 8080
   java -cp ".:gson.jar" pcserver.ServerMain
   
   # Custom port
   java -cp ".:gson.jar" pcserver.ServerMain 8080
   ```

### 2.1 Windows Quick Commands (Start / Check / Stop)

Use these in PowerShell from the project root.

**Start (initial, recommended):**
```powershell
.\start-pc-server.bat
```

**Start manually on port 8081 (if 8080 is busy):**
```powershell
Set-Location .\PCServer
java -cp ".;gson-2.10.1.jar" pcserver.ServerMain 8081
```

**Check whether server is running on 8080/8081:**
```powershell
Get-NetTCPConnection -LocalPort 8080,8081 -State Listen |
Select-Object LocalAddress, LocalPort, OwningProcess
```

If no rows are returned, server is not running on those ports.

**Check process name for a port:**
```powershell
Get-Process -Id (Get-NetTCPConnection -LocalPort 8081 -State Listen).OwningProcess
```

**Stop server running on port 8081:**
```powershell
$pid = (Get-NetTCPConnection -LocalPort 8081 -State Listen).OwningProcess
Stop-Process -Id $pid -Force
```

**Stop server running on port 8080:**
```powershell
$pid = (Get-NetTCPConnection -LocalPort 8080 -State Listen).OwningProcess
Stop-Process -Id $pid -Force
```

### 3. Usage Instructions

**First Time Setup:**
1. Start the PC server on your computer
2. Note the computer's IP address (`ipconfig` on Windows, `ifconfig` on Linux/Mac)
3. Open Air Mouse Remote app on Android
4. Enter the IP address and port (default 8080)
5. Tap "Connect via WiFi"

**Using the Remote:**

- **Trackpad Mode**: Touch the trackpad area to move cursor, use click buttons
- **Air Mouse Mode**: Calibrate first, then enable to use device motion for cursor control  
- **Keyboard Mode**: Type text or use special/function keys

**Settings Available:**
- Tracking speed adjustment
- Scrolling speed adjustment  
- Sound feedback toggle
- Vibration feedback toggle
- Two-finger scroll toggle
- Tap-to-click toggle
- Keep screen on option
- Auto-reconnect option

## Technical Implementation Details

### Android App Architecture

- **MainActivity**: Connection management, device discovery, navigation
- **NetworkService**: Handles WiFi/Bluetooth communication with command serialization
- **TrackpadView**: Custom View with advanced multi-touch handling
- **Activities**: Separate activities for each remote mode with individual settings

### Communication Protocol

Commands are sent as JSON over TCP/Bluetooth:

```json
// Mouse movement
{"type":"mouse_move","x":10,"y":-5,"timestamp":1234567890}

// Mouse click
{"type":"mouse_click","button":"left","timestamp":1234567890}

// Text input
{"type":"text_type","text":"Hello World","timestamp":1234567890}

// Special keys
{"type":"special_key","key":"enter","timestamp":1234567890}

// Key combinations
{"type":"key_combo","key":"c","ctrl":true,"timestamp":1234567890}
```

### PC Server Features

- Multi-client support with threading
- Comprehensive key mapping including all special keys and F1-F12
- Mouse movement with screen boundary clamping
- Scroll wheel support
- Text typing with shift key handling
- Key combination support (Ctrl+C, Alt+Tab, etc.)

## Troubleshooting

**Connection Issues:**
- Ensure both devices are on the same network for WiFi
- Check firewall settings on PC (allow port 8080)
- For Bluetooth: Ensure devices are paired first
- Grant all requested permissions on Android

**Performance Issues:**
- Adjust tracking/scrolling sensitivity in settings
- Close other apps for better sensor performance
- Keep devices close for Bluetooth connections

## Future Enhancements

- Media control keys
- File transfer functionality  
- Multiple monitor support
- Custom gesture recognition
- iOS companion app
- Advanced security/encryption

## Contributing

This is a complete implementation including:
- Full Material Design 3 UI
- Comprehensive permission handling
- Portrait/landscape support  
- Settings persistence
- Error handling
- Code documentation
- ProGuard configuration

The app is production-ready and can be published to Google Play Store with additional testing and polishing.

## License

MIT License - Feel free to modify and distribute.
