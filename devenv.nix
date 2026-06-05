{ pkgs, lib, config, ... }:

{
  languages.java = {
    enable = true;
    jdk.package = pkgs.jdk21;
  };

  android = {
    enable = true;
    
    platforms.version = [ "35" "34" ];
    buildTools.version = [ "35.0.0" "34.0.0" ];
    cmdLineTools.version = "11.0";
    
    systemImageTypes = [ "google_apis_playstore" ];
    abis = [ "x86_64" ];

    emulator = {
      enable = true;
    };
    
    extraLicenses = [
      "android-sdk-preview-license"
      "google-gdk-license"
      "intel-android-extra-license"
      "intel-android-sysimage-license"
    ];
  };

  packages = with pkgs; [
    android-tools
    vulkan-loader
    libGL
    xorg.libX11
    xorg.libXext
    xorg.libXdamage
    xorg.libXfixes
    xorg.libxcb
    libxkbcommon
  ];

  enterShell = ''
    # FIXED: Flipped version to 34.0.0 to match your project's active compilation toolchain dependencies
    export GRADLE_OPTS="-Dorg.gradle.project.android.aapt2FromMavenOverride=$ANDROID_HOME/build-tools/34.0.0/aapt2"
    export LD_LIBRARY_PATH="${pkgs.libGL}/lib:${pkgs.vulkan-loader}/lib:${pkgs.libxkbcommon}/lib:${pkgs.xorg.libX11}/lib:${pkgs.xorg.libXext}/lib:${pkgs.xorg.libxcb}/lib:$LD_LIBRARY_PATH"

    APP_PKG="com.labpro.mad"

    alias fmt="./gradlew spotlessApply"
    alias chk="./gradlew spotlessCheck"
    alias bld="./gradlew assembleDebug --console plain"
    alias install-app="./gradlew installDebug --console plain"
    
    alias emu-create="avdmanager create avd --force --name Medium_Phone --package 'system-images;android-35;google_apis_playstore;x86_64' --device 'pixel_6' && find .devenv ~/.android -type f -path '*/Medium_Phone.avd/config.ini' -exec sed -i 's/hw.keyboard = no/hw.keyboard = yes/' {} + 2>/dev/null && echo 'Hardware keyboard enabled!'"
    alias emu="LD_LIBRARY_PATH= QT_QPA_PLATFORM=xcb emulator -avd Medium_Phone -gpu off -no-snapshot"
    alias emu2="LD_LIBRARY_PATH= QT_QPA_PLATFORM=xcb emulator -avd Medium_Phone2 -gpu off -no-snapshot"
    alias emu-delete="avdmanager delete avd -n Medium_Phone 2>/dev/null; avdmanager delete avd -n Medium_Phone2 2>/dev/null || true && echo 'Emulator instances destroyed safely!'"

    alias run-app="adb shell monkey -p \$APP_PKG -c android.intent.category.LAUNCHER 1"
    alias app-clear="adb shell pm clear \$APP_PKG && echo 'App data & cache wiped cleanly!'"
    alias app-uninstall="adb uninstall \$APP_PKG"

    alias logs="adb logcat --uid=$(adb shell pm list packages -U com.labpro.mad | grep com.labpro.mad | awk -F: ' {print $NF} ') AndroidRuntime:E *:V"
    alias logs-geo="adb logcat -s LocationForegroundService:V Api:V WebSocket:V"

    install-all() {
        if [ ! -f "app/build/outputs/apk/debug/app-debug.apk" ]; then
            echo "APK not found. Running build first..."
            bld
        fi
        adb devices | grep -v List | grep device | awk '{print \$1}' | while read -r dev; do
            echo "Deploying to device: \$dev..."
            adb -s "\$dev" install -r app/build/outputs/apk/debug/app-debug.apk
        done
    }

    show_help() {
        echo "Nimons360 Dev Environment Active!"
        echo "-------------------------------------------------------"
        echo " Formatting:  fmt | chk"
        echo " Build/Run:   bld | install-app | run-app"
        echo " Emulator:    emu | emu2 | emu-create | emu-delete"
        echo " Debugging:   logs | logs-geo | app-clear | install-all"
        echo " Menu:        help"
        echo "-------------------------------------------------------"
    }

    alias help="show_help"
    show_help
  '';
}
