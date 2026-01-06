# MyApp - Android Native Java Application

A simple Android mobile application built with native Java.

## Features
- Basic MainActivity with button interaction
- Click counter functionality
- Toast notifications
- Clean Material Design UI

## Project Structure
```
app/
├── src/main/
│   ├── java/com/example/myapp/
│   │   └── MainActivity.java
│   ├── res/
│   │   ├── layout/
│   │   │   └── activity_main.xml
│   │   └── values/
│   │       ├── strings.xml
│   │       └── colors.xml
│   └── AndroidManifest.xml
└── build.gradle
```

## Requirements
- Android Studio Arctic Fox or newer
- Android SDK 24 or higher
- Gradle 8.0+

## How to Build and Run

### Option 1: Using Android Studio
1. Open Android Studio
2. Select "Open an Existing Project"
3. Navigate to this directory
4. Wait for Gradle sync to complete
5. Click the "Run" button or press Shift + F10

### Option 2: Using Command Line
```bash
# Build the APK
./gradlew assembleDebug

# Install on connected device
./gradlew installDebug

# Build and run
./gradlew installDebug && adb shell am start -n com.example.myapp/.MainActivity
```

## Configuration
- Package name: `com.example.myapp`
- Min SDK: 24 (Android 7.0)
- Target SDK: 34 (Android 14)
- Compile SDK: 34

## Dependencies
- AndroidX AppCompat
- Material Design Components
- ConstraintLayout

## License
This project is open source and available for educational purposes.
