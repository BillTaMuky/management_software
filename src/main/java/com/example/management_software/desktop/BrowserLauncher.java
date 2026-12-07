package com.example.management_software.desktop;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Locale;

/**
 * Після повного старту відкриває застосунок у браузері за замовчуванням.
 * Увімкнено лише у профілі desktop (запуск з .exe), під час розробки браузер не відкривається.
 */
@Component
public class BrowserLauncher {

    private static final Logger log = LoggerFactory.getLogger(BrowserLauncher.class);

    private final Environment env;
    private final boolean enabled;

    public BrowserLauncher(Environment env, @Value("${app.open-browser:false}") boolean enabled) {
        this.env = env;
        this.enabled = enabled;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        String url = "http://localhost:" + env.getProperty("local.server.port", env.getProperty("server.port", "8080"));
        log.info("PM System is running: {} (close this window to stop the server)", url);
        if (enabled) {
            open(url);
        }
    }

    public static void open(String url) {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        ProcessBuilder pb;
        if (os.contains("win")) {
            pb = new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url);
        } else if (os.contains("mac")) {
            pb = new ProcessBuilder("open", url);
        } else {
            pb = new ProcessBuilder("xdg-open", url);
        }
        try {
            pb.start();
        } catch (IOException e) {
            log.warn("Cannot open browser, open {} manually: {}", url, e.getMessage());
        }
    }
}
