mvn clean package "-Djavacpp.platform=windows-x86_64"

jpackage --type app-image `
  --name DAPlayer `
  --app-version 0.5.0 `
  --vendor "emgeem" `
  --icon src\main\resources\icons\DAPlayer.ico `
  --input target\libs `
  --main-jar daplayer-0.5.0.jar `
  --main-class de.emgeem.daplayer.Launcher `
  --java-options "--enable-native-access=ALL-UNNAMED" `
  --add-modules java.base,java.desktop,java.management,java.prefs,java.sql,jdk.jfr,jdk.unsupported,jdk.localedata `
  --jlink-options "--strip-native-commands --strip-debug --no-man-pages --no-header-files --include-locales=de,en --compress=zip-6" `
  --dest target\dist

  jpackage --type msi `
  --app-image target\dist\DAPlayer `
  --name DAPlayer `
  --app-version 0.5.0 `
  --vendor "emgeem" `
  --description "Desktop-Audioplayer mit Mediathek" `
  --license-file LICENSE `
  --win-upgrade-uuid d8c5b88d-638c-476c-81c9-c96f06a2625a `
  --win-menu `
  --win-menu-group DAPlayer `
  --win-shortcut `
  --win-shortcut-prompt `
  --win-dir-chooser `
  --dest target\installer