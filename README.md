JMLTV

What it is
A lightweight home screen for Android TV. Built for remote control navigation, fast startup, and a clean dark interface. No ads, no tracking, no internet permission.
This repository also includes a small ADB script for TV performance and storage cleanup (without uninstalling apps).

Preview
![JMLTV home](assets/home.png)

Navigation
![JMLTV navigation](assets/demo.gif)

Install on TV

Option A: Install with ADB
1. On the TV, enable Developer options and Network debugging (ADB over Wi-Fi).
2. On your computer, connect to the TV:
   adb connect YOUR_TV_IP:5555
3. Install the APK:
   adb install -r JMLTV.apk
4. Press Home on the TV remote and select JMLTV as the default launcher.

Option B: Build the APK and send it to the TV
1. Open this project in Android Studio and let Gradle sync.
2. Build a release APK:
   .\gradlew.bat assembleRelease
   (The signed APK can also be generated from Android Studio: Build > Generate Signed Bundle / APK.)
3. Copy the APK to the TV using "Send Files to TV" (or any file transfer app).
4. On the TV, open the APK with a file manager and install it.
   If needed, allow installs from unknown sources for that file manager.
5. Press Home on the TV remote and select JMLTV as the default launcher.

TV optimization (optional)
The included script applies safe ADB tweaks: disables system animations, limits background processes, clears logs and temporary cache. It does not uninstall apps.

    .\scripts\optimize-tv.ps1 -Device YOUR_TV_IP:5555 -Adb "C:\path\to\adb.exe"

Technical details
- Language: Kotlin
- UI: AndroidX AppCompat, RecyclerView, ConstraintLayout, ViewBinding
- Min SDK: 21
- Target SDK: 34
- Dependencies: AndroidX/Material only (no third-party libraries)
- Release build: minify + resource shrinking enabled
- Package: com.focuslauncher.tv

Project structure
app/src/main/java/com/focuslauncher/tv/   Launcher source code
app/src/main/res/                          Layouts, drawables, values
scripts/optimize-tv.ps1                    ADB optimization script
JMLTV.apk                                  Prebuilt release APK
