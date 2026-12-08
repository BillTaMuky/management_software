package com.example.management_software.desktop;

import java.nio.file.Path;

/**
  Запуск з PMSystem.exe (зібраного jpackage). Лаунчер передає -Dapp.desktop=true і
  -Dspring.profiles.active=desktop, а сам задає jpackage.app-path – шлях до .exe.
 */
public final class DesktopMode {

    private DesktopMode() {
    }

    public static boolean isActive() {
        return Boolean.getBoolean("app.desktop");
    }

    /**
      Задає app.home (папка з .exe) і дозволяє перевизначати налаштування файлом app/application.properties,
      незалежно від того, з якої робочої папки запущено програму (ярлик, Провідник, консоль).
     */
    public static void prepare() {
        String exe = System.getProperty("jpackage.app-path");
        if (exe == null || System.getProperty("spring.config.additional-location") != null) {
            return;
        }
        Path root = Path.of(exe).toAbsolutePath().getParent();
        // папка з PMSystem.exe: у ній data\ з базою, файлами й журналом (див. application-desktop.properties)
        System.setProperty("app.home", root.toString());
        // jpackage кладе jar і application.properties у PMSystem\app\
        Path dir = root.resolve("app");
        // URI каталогу має закінчуватися на "/", тоді Spring шукає в ньому application.properties
        String uri = dir.toUri().toString();
        if (!uri.endsWith("/")) {
            uri += "/";
        }
        System.setProperty("spring.config.additional-location", "optional:" + uri);
    }
}
