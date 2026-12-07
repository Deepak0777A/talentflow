package com.talentflow.auth_service.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.StringUtils;

@Component
class PasswordResetDelivery {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetDelivery.class);
    private final ObjectProvider<JavaMailSender> senders;
    private final String host;
    private final String from;

    PasswordResetDelivery(ObjectProvider<JavaMailSender> senders,
                          @Value("${spring.mail.host:}") String host,
                          @Value("${talentflow.mail.from:}") String from) {
        this.senders = senders;
        this.host = host;
        this.from = from;
    }

    boolean isConfigured() {
        return StringUtils.hasText(host) && StringUtils.hasText(from);
    }

    @TransactionalEventListener
    public void deliver(Request request) {
        JavaMailSender sender = senders.getIfAvailable();
        if (sender == null) {
            log.warn("Password recovery mail is unavailable");
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(request.email());
        message.setSubject("Reset your TalentFlow password");
        message.setText("Enter this code on the TalentFlow password reset screen within 30 minutes.\n\n"
                + request.code() + "\n\nIf you did not request a reset, you can ignore this email.");
        try {
            sender.send(message);
        } catch (MailException ex) {
            log.warn("Password recovery mail delivery failed");
        }
    }

    record Request(String email, String code) {
        @Override
        public String toString() {
            return "PasswordResetDelivery.Request";
        }
    }
}
