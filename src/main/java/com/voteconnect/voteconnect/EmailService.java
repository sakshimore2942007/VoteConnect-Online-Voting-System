package com.voteconnect.voteconnect;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendOtpEmail(String recipient, String otp) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(recipient);
        message.setSubject("VoteConnect - Password Reset OTP");

        message.setText(
                "Hello,\n\n" +
                        "Your VoteConnect password reset OTP is: " + otp +
                        "\n\nThis OTP is valid for 5 minutes." +
                        "\n\nPlease do not share this OTP with anyone." +
                        "\n\nRegards,\nVoteConnect Team"
        );

        mailSender.send(message);
    }
}