
package com.voteconnect.voteconnect;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OtpService {

    private final Map<String, String> otpStorage =
            new ConcurrentHashMap<>();

    private final Map<String, LocalDateTime> expiryStorage =
            new ConcurrentHashMap<>();

    private final Map<String, Integer> attemptsStorage =
            new ConcurrentHashMap<>();

    private final Map<String, LocalDateTime> resendStorage =
            new ConcurrentHashMap<>();

    private final SecureRandom random = new SecureRandom();

    private static final int MAX_ATTEMPTS = 5;
    private static final int OTP_EXPIRY_MINUTES = 5;
    private static final int RESEND_COOLDOWN_SECONDS = 60;

    // Generate a 6-digit OTP
    public String generateOtp(String email) {

        String otp = String.format("%06d",
                random.nextInt(1000000));

        otpStorage.put(email, otp);

        expiryStorage.put(
                email,
                LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES)
        );

        attemptsStorage.put(email, 0);

        return otp;
    }

    // Verify OTP
    public boolean verifyOtp(String email, String enteredOtp) {

        String storedOtp = otpStorage.get(email);
        LocalDateTime expiry = expiryStorage.get(email);

        if (storedOtp == null || expiry == null) {
            return false;
        }

        if (LocalDateTime.now().isAfter(expiry)) {
            removeOtp(email);
            return false;
        }

        int attempts = attemptsStorage.getOrDefault(email, 0);

        if (attempts >= MAX_ATTEMPTS) {
            removeOtp(email);
            return false;
        }

        if (storedOtp.equals(enteredOtp)) {
            removeOtp(email);
            return true;
        }

        attemptsStorage.put(email, attempts + 1);

        if (attempts + 1 >= MAX_ATTEMPTS) {
            removeOtp(email);
        }

        return false;
    }

    // Check whether OTP can be resent
    public boolean canResendOtp(String email) {

        LocalDateTime lastSent = resendStorage.get(email);

        if (lastSent == null) {
            return true;
        }

        return !LocalDateTime.now().isBefore(
                lastSent.plusSeconds(RESEND_COOLDOWN_SECONDS)
        );
    }

    // Record OTP sending time
    public void recordOtpSent(String email) {

        resendStorage.put(email, LocalDateTime.now());
    }

    // Remove OTP data
    public void removeOtp(String email) {

        otpStorage.remove(email);
        expiryStorage.remove(email);
        attemptsStorage.remove(email);
    }
}
