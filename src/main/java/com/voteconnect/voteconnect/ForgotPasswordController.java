
package com.voteconnect.voteconnect;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.security.crypto.password.PasswordEncoder;

@Controller
public class ForgotPasswordController {

    private final UserRepository userRepository;
    private final OtpService otpService;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    public ForgotPasswordController(
            UserRepository userRepository,
            OtpService otpService,
            EmailService emailService,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.otpService = otpService;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/forgot-password")
    public String showForgotPasswordPage() {
        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String sendOtp(
            @RequestParam String email,
            Model model,
            HttpSession session) {

        String normalizedEmail = email.trim().toLowerCase();

        if (!userRepository.existsByEmail(normalizedEmail)) {
            model.addAttribute(
                    "message",
                    "If the account exists, an OTP will be sent."
            );
            return "forgot-password";
        }

        String otp = otpService.generateOtp(normalizedEmail);

        try {
            emailService.sendOtpEmail(normalizedEmail, otp);
            otpService.recordOtpSent(normalizedEmail);

            session.setAttribute("otpEmail", normalizedEmail);
            model.addAttribute("email", normalizedEmail);

            return "verify-otp";

        } catch (Exception e) {
            e.printStackTrace();
            otpService.removeOtp(normalizedEmail);

            model.addAttribute(
                    "message",
                    "Unable to send OTP. Please try again later."
            );

            return "forgot-password";
        }
    }

    @PostMapping("/resend-otp")
    public String resendOtp(
            HttpSession session,
            Model model) {

        String email = (String) session.getAttribute("otpEmail");

        if (email == null) {
            return "redirect:/forgot-password";
        }

        if (!otpService.canResendOtp(email)) {
            model.addAttribute("email", email);
            model.addAttribute(
                    "message",
                    "Please wait 60 seconds before requesting another OTP."
            );
            return "verify-otp";
        }

        String otp = otpService.generateOtp(email);

        try {
            emailService.sendOtpEmail(email, otp);
            otpService.recordOtpSent(email);

            model.addAttribute("email", email);
            model.addAttribute(
                    "message",
                    "A new OTP has been sent to your email."
            );

            return "verify-otp";

        } catch (Exception e) {
            e.printStackTrace();
            otpService.removeOtp(email);

            model.addAttribute("email", email);
            model.addAttribute(
                    "message",
                    "Unable to resend OTP. Please try again."
            );

            return "verify-otp";
        }
    }

    @PostMapping("/verify-otp")
    public String verifyOtp(
            @RequestParam String email,
            @RequestParam String otp,
            HttpServletRequest request,
            Model model) {

        String normalizedEmail = email.trim().toLowerCase();

        HttpSession session = request.getSession(false);

        if (session == null) {
            return "redirect:/forgot-password";
        }

        String sessionEmail =
                (String) session.getAttribute("otpEmail");

        if (sessionEmail == null ||
                !sessionEmail.equals(normalizedEmail)) {

            model.addAttribute(
                    "message",
                    "Invalid session. Please request a new OTP."
            );

            return "forgot-password";
        }

        boolean valid = otpService.verifyOtp(normalizedEmail, otp);

        if (!valid) {
            model.addAttribute("email", normalizedEmail);
            model.addAttribute(
                    "message",
                    "Invalid or expired OTP. Please try again."
            );

            return "verify-otp";
        }

        request.changeSessionId();

        session.removeAttribute("otpEmail");
        session.setAttribute("resetEmail", normalizedEmail);

        model.addAttribute("email", normalizedEmail);

        return "reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            HttpSession session,
            Model model) {

        String email = (String) session.getAttribute("resetEmail");

        if (email == null) {
            model.addAttribute(
                    "message",
                    "Your session has expired. Please verify OTP again."
            );

            return "forgot-password";
        }

        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute(
                    "message",
                    "New passwords do not match!"
            );

            return "reset-password";
        }

        if (newPassword.length() < 8) {
            model.addAttribute(
                    "message",
                    "Password must contain at least 8 characters!"
            );

            return "reset-password";
        }

        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null) {
            session.invalidate();
            return "redirect:/forgot-password";
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        session.invalidate();

        return "redirect:/login?resetSuccess";
    }
}
