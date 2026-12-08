package com.splitease.backend.service;

import com.splitease.backend.entity.Group;
import com.splitease.backend.entity.User;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromAddress;

    // @Async: runs on a background thread (see AsyncConfig), so the HTTP request that
    // triggered this (e.g. "add member to group") returns immediately without waiting
    // on the SMTP round-trip. If sending fails, we log it rather than letting an
    // email problem break the API call that triggered it - a notification is a nice-to-have,
    // not something that should ever fail the actual business operation.
    @Async
    public void sendGroupInviteEmail(User invitedUser, Group group, User addedBy) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(invitedUser.getEmail());
            message.setSubject("You've been added to \"" + group.getName() + "\" on SplitEase");
            message.setText(
                    "Hi " + invitedUser.getFullName() + ",\n\n" +
                    addedBy.getFullName() + " added you to the group \"" + group.getName() + "\" on SplitEase.\n\n" +
                    "Log in to see shared expenses and your balance.\n\n" +
                    "- SplitEase"
            );
            mailSender.send(message);
            log.info("Sent group-invite email to {}", invitedUser.getEmail());
        } catch (Exception e) {
            log.warn("Failed to send group-invite email to {}: {}", invitedUser.getEmail(), e.getMessage());
        }
    }
}
