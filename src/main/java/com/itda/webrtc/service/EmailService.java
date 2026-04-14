package com.itda.webrtc.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    @Autowired(required = false)
    private JavaMailSender emailSender;

    public void sendInviteEmail(String to, String roomName, String inviteUrl) {
        String subject = "You are invited to join the room: " + roomName;
        String text = "Please click the link below to join the video conference:\n\n" + inviteUrl;

        try {
            if (emailSender != null) {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(to);
                message.setSubject(subject);
                message.setText(text);
                // emailSender.send(message); // Uncomment if real SMTP configuration is provided
                logger.info("MOCK EMAIL SENT. To: {}, Subject: {}, Text: {}", to, subject, text);
            } else {
                logger.info("MOCK EMAIL SENT (JavaMailSender not configured). To: {}, Subject: {}, Text: {}", to, subject, text);
            }
        } catch (Exception e) {
            logger.error("Failed to send email to {}", to, e);
        }
    }
}
