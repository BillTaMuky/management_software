package com.example.management_software.web;

import com.example.management_software.service.NotificationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class NotificationController {

    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping("/notifications")
    public String list(Model model) {
        model.addAttribute("notifications", notifications.mine());
        return "notifications";
    }

    @PostMapping("/notifications/read")
    public String markRead() {
        notifications.markAllRead();
        return "redirect:/notifications";
    }
}
