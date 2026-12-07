package com.example.management_software;

import com.example.management_software.desktop.DesktopMode;
import com.example.management_software.desktop.StartupFailure;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ManagementSoftwareApplication {

    public static void main(String[] args) {
        if (!DesktopMode.isActive()) {
            SpringApplication.run(ManagementSoftwareApplication.class, args);
            return;
        }
        // запуск з PMSystem.exe
        DesktopMode.prepare();
        try {
            SpringApplication.run(ManagementSoftwareApplication.class, args);
        } catch (RuntimeException | Error e) {
            // показати зрозуміле пояснення замість консольного вікна, що миттєво закривається
            e.printStackTrace();
            StartupFailure.explain(e);
            System.exit(1);
        }
    }

}
