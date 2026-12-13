# Air Mouse Remote - Setup & Build Instructions

## Overview
Air Mouse Remote is an Android application that transforms your smartphone into a wireless remote control for your PC. It supports three control modes:
- **Trackpad Mode** - Touch-based mouse control
- **Air Mouse Mode** - Gyroscope-based motion control
- **Keyboard Mode** - Virtual keyboard with special keys

## Prerequisites

### Android Development
- **Android Studio** Arctic Fox (2020.3.1) or later
- **JDK 11** or higher
- **Android SDK** with API Level 34
- **Gradle 8.9** (included via Gradle Wrapper)

### PC Server
- **Java Runtime Environment (JRE) 8** or higher
- **Gson library** for JSON parsing

## Project Structure

```
RemoteControlApp/
├── app/                          # Android application
│   ├── src/main/
│   │   ├── java/com/airmouseremote/
│   │   │   ├── MainActivity.java
│   │   │   ├── TrackpadActivity.java
│   │   │   ├── AirMouseActivity.java
│   │   │   ├── KeyboardActivity.java
│   │   │   ├── NetworkService.java
│   │   │   ├── TrackpadView.java
│   │   │   ├── BluetoothDeviceAdapter.java
│   │   │   └── AirMouseApplication.java
│   │   └── res/
│   │       ├── layout/
│   │       ├── values/
│   │       └── drawable/
│   └── build.gradle
├── PCServer/                     # PC server application
│   └── ServerMain.java
├── build.gradle
└── settings.gradle
```

## Building the Android App

### Using Android Studio

1. **Open the Project**
   - Launch Android Studio
   - Select "Open an Existing Project"
   - Navigate to `RemoteControlApp` folder
   - Click "OK"

2. **Sync Gradle**
   - Wait for Gradle sync to complete
   - If prompted, accept any SDK license agreements
   - Resolve any dependency issues automatically

3. **Build the APK**
   - Click `Build` → `Build Bundle(s) / APK(s)` → `Build APK(s)`
   - Or use the keyboard shortcut: `Ctrl+F9` (Windows/Linux) or `Cmd+F9` (Mac)

4. **Run on Device/Emulator**
   - Connect an Android device via USB (with USB debugging enabled)
   - Or start an Android emulator
   - Click the "Run" button (green triangle) or press `Shift+F10`

### Using Command Line (Gradle)

```bash
# Windows
cd C:\Users\aksha\Desktop\RemoteControlApp
.\gradlew.bat assembleDebug

# Linux/Mac
cd /path/to/RemoteControlApp
./gradlew assembleDebug
```

The APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

## Building the PC Server

### Prerequisites
Download Gson library:
```bash
# Download gson-2.10.1.jar from Maven Central
# https://repo1.maven.org/maven2/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar
```

### Compile the Server

```bash
# Windows
cd PCServer
javac -cp ".;gson-2.10.1.jar" ServerMain.java

# Linux/Mac
cd PCServer
javac -cp ".:gson-2.10.1.jar" ServerMain.java
```

### Run the Server

```bash
# Windows
java -cp ".;gson-2.10.1.jar" pcserver.ServerMain

# Linux/Mac
java -cp ".:gson-2.10.1.jar" pcserver.ServerMain
```

The server will start listening on port **8080** by default.

## Configuration

### Android App Settings

1. **WiFi Connection**
   - Enter your PC's IP address (e.g., `192.168.1.100`)
   - Default port: `8080`
   - Click "Connect via WiFi"

2. **Bluetooth Connection**
   - Pair your phone with PC via Bluetooth first
   - Click "Scan for Devices"
   - Select your PC from the list
   - Click "Connect"

3. **Permissions Required**
   - Internet access
   - Bluetooth (for Bluetooth connectivity)
   - Location (required for Bluetooth scanning on Android 6+)
   - Sensors (for Air Mouse mode)

### PC Server Configuration

The server accepts JSON commands over TCP socket:

**Mouse Movement:**
```json
{"type":"mouse_move","x":10,"y":5}
```

**Mouse Click:**
```json
{"type":"mouse_click","button":"left"}
```

**Keyboard Input:**
```json
{"type":"text_type","text":"Hello World"}
```

**Special Keys:**
```json
{"type":"special_key","key":"enter"}
```

## Troubleshooting

### Build Errors

**Problem:** Gradle sync fails
- **Solution:** Update Android Gradle Plugin version in `build.gradle`
- Check internet connection for dependency downloads

**Problem:** SDK not found
- **Solution:** Set `ANDROID_HOME` environment variable
- Update `local.properties` with correct SDK path

**Problem:** Java version mismatch
- **Solution:** Ensure JDK 11+ is installed and selected in Android Studio
- File → Project Structure → SDK Location

### Runtime Issues

**Problem:** Cannot connect via WiFi
- Ensure PC and phone are on the same network
- Check firewall settings on PC
- Verify server is running on correct port

**Problem:** Bluetooth not working
- Enable Bluetooth on both devices
- Pair devices before attempting connection
- Grant all requested permissions

**Problem:** Air Mouse not responding
- Calibrate before use
- Check if device has gyroscope sensor
- Grant sensor permissions

## Testing

### Unit Tests
```bash
.\gradlew.bat test
```

### Instrumented Tests (on device/emulator)
```bash
.\gradlew.bat connectedAndroidTest
```

## Release Build

### Generate Signed APK

1. **Create Keystore**
   ```bash
   keytool -genkey -v -keystore my-release-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias my-alias
   ```

2. **Configure Signing in build.gradle**
   ```gradle
   android {
       signingConfigs {
           release {
               storeFile file("my-release-key.jks")
               storePassword "password"
               keyAlias "my-alias"
               keyPassword "password"
           }
       }
       buildTypes {
           release {
               signingConfig signingConfigs.release
               minifyEnabled true
               proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
           }
       }
   }
   ```

3. **Build Release APK**
   ```bash
   .\gradlew.bat assembleRelease
   ```

## Performance Optimization

### ProGuard Rules
The release build uses ProGuard for code optimization and obfuscation:
- Keep NetworkService and command classes
- Preserve Gson serialization classes
- See `proguard-rules.pro` for details

### Network Optimization
- Commands are sent asynchronously
- TCP_NODELAY enabled for low latency
- Connection keep-alive for stability

## Known Issues & Limitations

1. **Bluetooth Range:** Limited to ~10 meters
2. **WiFi Latency:** Depends on network quality
3. **Air Mouse Accuracy:** Varies by device sensor quality
4. **Android 12+:** Requires additional Bluetooth permissions

## Future Improvements

- [ ] Add voice control
- [ ] Support media controls
- [ ] Add gesture recognition
- [ ] Multi-device support
- [ ] Custom button mapping
- [ ] Dark mode theme

## License

This project is for educational purposes.

## Support

For issues and questions:
- Check the GitHub Issues page
- Review the troubleshooting section
- Contact the development team

---

**Version:** 1.0  
**Last Updated:** November 2, 2025  
**Minimum Android Version:** 5.0 (API 21)  
**Target Android Version:** 14 (API 34)
