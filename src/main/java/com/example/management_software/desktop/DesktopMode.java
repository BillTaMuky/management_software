package com.example.management_software.desktop;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Запуск з PMSystem.exe (зібраного jpackage). Лаунчер передає -Dapp.desktop=true і
 * -Dspring.profiles.active=desktop, а сам задає jpackage.app-path – шлях до .exe.
 */
public final class DesktopMode {

    private DesktopMode() {
    }

    public static boolean isActive() {
        return Boolean.getBoolean("app.desktop");
    }

    /**
     * Дозволяє перевизначати налаштування файлом app/application.properties поруч з .exe,
     * незалежно від того, з якої робочої папки запущено програму (ярлик, Провідник, консоль).
     */
    public static void prepare() {
        String exe = System.getProperty("jpackage.app-path");
        if (exe == null || System.getProperty("spring.config.additional-location") != null) {
            return;
        }
        Path root = Path.of(exe).toAbsolutePath().getParent();
        // Windows: PMSystem\app\ поруч з PMSystem.exe; Linux/macOS: ../lib/app
        Path dir = root;
        for (Path candidate : new Path[]{root.resolve("app"), root.resolveSibling("lib").resolve("app")}) {
            if (Files.isDirectory(candidate)) {
                dir = candidate;
                break;
            }
        }
        // URI каталогу має закінчуватися на "/", тоді Spring шукає в ньому application.properties
        String uri = dir.toUri().toString();
        if (!uri.endsWith("/")) {
            uri += "/";
        }
        System.setProperty("spring.config.additional-location", "optional:" + uri);
    }
}
