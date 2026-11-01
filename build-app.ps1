mvn clean package "-Djavacpp.platform=windows-x86_64"

jpackage --type app-image `
  --name DAPlayer `
  --app-version 0.4.2 `
  --vendor "Markus Müller" `
  --icon src\main\resources\icons\DAPlayer.ico `
  --input target\libs `
  --main-jar daplayer-0.4.2.jar `
  --main-class de.emgeem.daplayer.Launcher `
  --java-options "--enable-native-access=ALL-UNNAMED" `
  --add-modules java.base,java.desktop,java.management,java.prefs,java.sql,jdk.jfr,jdk.unsupported,jdk.localedata `
  --jlink-options "--strip-native-commands --strip-debug --no-man-pages --no-header-files --include-locales=de,en --compress=zip-6" `
  --dest target\dist