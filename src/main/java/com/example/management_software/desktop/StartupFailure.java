package com.example.management_software.desktop;

import javax.swing.JOptionPane;
import javax.swing.UIManager;
import java.net.BindException;
import java.net.ConnectException;
import java.util.Locale;

/**
 * Пояснює причину невдалого старту, коли застосунок запущено як .exe (див. DesktopMode).
 * Без цього консольне вікно закрилося б одразу після стека помилки, і користувач нічого б не побачив.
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
        String settings = "\n\nНалаштування підключення: файл application.properties у папці app поруч з PMSystem.exe.";
        if (has(error, BindException.class) || chain.contains("port") && chain.contains("already in use")) {
            return PORT_BUSY + "\nМабуть, PM System уже запущено – браузер буде відкрито на запущеній копії."
                    + "\nЯкщо порт займає інша програма, змініть server.port." + settings;
        }
        if (chain.contains("password authentication failed")) {
            return "PostgreSQL відхилив логін або пароль.\nПеревірте spring.datasource.username і spring.datasource.password."
                    + settings;
        }
        if (chain.contains("database") && chain.contains("does not exist")) {
            return "У PostgreSQL немає бази pm_system.\nЗапустіть setup-db.bat (або SQL з README) один раз." + settings;
        }
        if (has(error, ConnectException.class) || chain.contains("connection to localhost")
                || chain.contains("connection refused")) {
            return "Не вдалося підключитися до PostgreSQL.\nПереконайтеся, що сервер PostgreSQL встановлено й запущено"
                    + " (служба postgresql-x64-NN) і він слухає порт 5432." + settings;
        }
        if (chain.contains("btree_gist") || chain.contains("permission denied to create extension")) {
            return "Не вдалося створити розширення btree_gist.\nВиконайте в базі pm_system від імені postgres:\n"
                    + "CREATE EXTENSION IF NOT EXISTS btree_gist;" + settings;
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
