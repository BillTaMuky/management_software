package com.example.management_software.infrastructure;

import com.example.management_software.domain.notification.NotificationChannel;
import com.example.management_software.domain.notification.NotificationMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

public class EmailChannel implements NotificationChannel {

    private static final Logger log = LoggerFactory.getLogger(EmailChannel.class);

    private final JavaMailSender mail;
    private final String from;

    public EmailChannel(JavaMailSender mail, String from) {
        this.mail = mail;
        this.from = from;
    }

    @Override
    public void deliver(NotificationMessage m) {
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(from);
        msg.setTo(m.recipient().getEmail());
        msg.setSubject("[PM] " + m.subject());
        msg.setText(m.body());
        try {
            mail.send(msg);
        } catch (MailException e) {
            // недоступність SMTP не повинна ламати роботу системи
            log.warn("Лист для {} не надіслано: {}", m.recipient().getEmail(), e.getMessage());
        }
    }
}
