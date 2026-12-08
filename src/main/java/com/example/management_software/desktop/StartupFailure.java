package com.example.management_software.desktop;

import javax.swing.JOptionPane;
import javax.swing.UIManager;
import java.net.BindException;
import java.util.Locale;

/**
  Пояснює причину невдалого старту, коли застосунок запущено як .exe (див. DesktopMode).
  Без цього консольне вікно закрилося б одразу після стека помилки, і користувач нічого б не побачив.
 */
public final class StartupFailure {

    private StartupFailure() {
    }

    public static void explain(Throwable error) {
        String message = describe(error);
        // Spring Boot вмикає headless-режим; для діалогу його треба вимкнути (AWT ще не ініціалізовано)
        System.setProperty("java.awt.headless", "false");
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            JOptionPane.showMessageDialog(null, message, "PM System – помилка запуску", JOptionPane.ERROR_MESSAGE);
        } catch (Throwable dialogFailed) {
            System.err.println(message);
        }
        if (message.startsWith(PORT_BUSY)) {
            BrowserLauncher.open("http://localhost:" + System.getProperty("server.port", "8081"));
        }
    }

    private static final String PORT_BUSY = "Порт сервера вже зайнятий.";

    static String describe(Throwable error) {
        String chain = chainText(error);
        String settings = "\n\nНалаштування: файл application.properties у папці app поруч з PMSystem.exe."
                + "\nЖурнал: data\\pm-system.log.";
        if (has(error, BindException.class) || chain.contains("port") && chain.contains("already in use")) {
            return PORT_BUSY + "\nМабуть, PM System уже запущено – браузер буде відкрито на запущеній копії."
                    + "\nЯкщо порт займає інша програма, змініть server.port." + settings;
        }
        if (chain.contains("embeddedpostgres")) {
            return "Не вдалося запустити вбудовану базу даних PostgreSQL.\nМожливі причини:"
                    + "\n– PM System уже запущено з цієї папки;"
                    + "\n– порт бази зайнятий іншою програмою (змініть app.embedded-db.port);"
                    + "\n– не встановлено Microsoft Visual C++ Redistributable (x64)." + settings;
        }
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return "Застосунок не запустився.\n\n" + root.getClass().getSimpleName() + ": " + root.getMessage()
                + "\n\nПовний текст помилки є в консольному вікні." + settings;
    }

    private static boolean has(Throwable e, Class<? extends Throwable> type) {
        for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
            if (type.isInstance(t)) {
                return true;
            }
        }
        return false;
    }

    private static String chainText(Throwable e) {
        StringBuilder sb = new StringBuilder();
        for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
            sb.append(t.getClass().getName()).append(": ").append(t.getMessage()).append('\n');
        }
        return sb.toString().toLowerCase(Locale.ROOT);
    }
}
