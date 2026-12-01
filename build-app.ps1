# DAPlayer: App-Image und Installer bauen
$version = "0.6.0"                                                 # <- neue Version
$uuid    = "d8c5b88d-638c-476c-81c9-c96f06a2625a"                  # <- NIE ändern!

# 1. Bauen (Windows-Bibliotheken von FFmpeg)
mvn clean package "-Djavacpp.platform=windows-x86_64"
if ($LASTEXITCODE -ne 0) { Write-Error "Maven-Build fehlgeschlagen"; exit 1 }

# 2. App-Image
jpackage --type app-image `
  --name DAPlayer `
  --app-version $version `
  --vendor "emgeem" `
  --icon src\main\resources\icons\DAPlayer.ico `
  --input target\libs `
  --main-jar "daplayer-$version.jar" `
  --main-class de.emgeem.daplayer.Launcher `
  --java-options "--enable-native-access=ALL-UNNAMED" `
  --add-modules java.base,java.desktop,java.management,java.prefs,java.sql,jdk.jfr,jdk.unsupported,jdk.localedata,java.net.http `
  --jlink-options "--strip-native-commands --strip-debug --no-man-pages --no-header-files --include-locales=de,en --compress=zip-6" `
  --dest target\dist
if ($LASTEXITCODE -ne 0) { Write-Error "App-Image fehlgeschlagen"; exit 1 }

# 3. Installer
jpackage --type msi `
  --app-image target\dist\DAPlayer `
  --name DAPlayer `
  --app-version $version `
  --vendor "emgeem" `
  --description "Desktop-Audioplayer mit Mediathek und Radio" `
  --license-file LICENSE `
  --win-upgrade-uuid $uuid `
  --win-menu `
  --win-menu-group DAPlayer `
  --win-shortcut `
  --win-shortcut-prompt `
  --win-dir-chooser `
  --dest target\installer
if ($LASTEXITCODE -ne 0) { Write-Error "Installer fehlgeschlagen"; exit 1 }

# 4. Portable Version
Compress-Archive -Path target\dist\DAPlayer -DestinationPath "target\DAPlayer-$version-portable.zip" -Force

Write-Host "Fertig: target\installer\DAPlayer-$version.msi und target\DAPlayer-$version-portable.zip"