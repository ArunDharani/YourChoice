package com.ecommerce.YourChoice.ServiceImp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class OtpDeliveryService {
    private static final Logger log = LoggerFactory.getLogger(OtpDeliveryService.class);

    private final ObjectProvider<JavaMailSender> mailSenders;
    private final String mailHost;
    private final String fromAddress;

    public OtpDeliveryService(
            ObjectProvider<JavaMailSender> mailSenders,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${spring.mail.username:YourChoice Local}") String fromAddress) {
        this.mailSenders = mailSenders;
        this.mailHost = mailHost;
        this.fromAddress = fromAddress;
    }

    public void deliver(String recipient, String code) {
        if (mailHost.isBlank()) {
            log.info("Local verification code for {}: {}", recipient, code);
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Your YourChoice sign-in code");
        message.setText("Your sign-in verification code is " + code + ". It expires in 5 minutes.");
        JavaMailSender mailSender = mailSenders.getIfAvailable();
        if (mailSender == null) {
            throw new IllegalStateException("Mail is configured but no JavaMailSender is available");
        }
        mailSender.send(message);
    }
}