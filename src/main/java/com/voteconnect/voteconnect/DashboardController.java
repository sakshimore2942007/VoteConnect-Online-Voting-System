
package com.voteconnect.voteconnect;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.security.crypto.password.PasswordEncoder;

@Controller
public class DashboardController {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public DashboardController(UserService userService,
                               PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    // Check whether the user is logged in
    private User getLoggedInUser(HttpSession session) {
        return (User) session.getAttribute("loggedInUser");
    }

    // Allow VOTER, FAMILY, and users having both roles
    private boolean hasValidRole(User user) {
        return user != null &&
                (user.hasRole("VOTER") || user.hasRole("FAMILY"));
    }

    @GetMapping("/dashboard")
    public String showDashboard(HttpSession session, Model model) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        if (!hasValidRole(user)) {
            session.invalidate();
            return "redirect:/login";
        }

        model.addAttribute("user", user);
        return "dashboard";
    }

    @GetMapping("/profile")
    public String showProfile(HttpSession session, Model model) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        if (!hasValidRole(user)) {
            return "redirect:/dashboard?accessDenied";
        }

        model.addAttribute("user", user);
        return "profile";
    }

    @GetMapping("/voter-info")
    public String showVoterInfo(HttpSession session, Model model) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        if (!hasValidRole(user)) {
            return "redirect:/dashboard?accessDenied";
        }

        model.addAttribute("user", user);
        return "voter-info";
    }

    @GetMapping("/polling-station")
    public String showPollingStation(HttpSession session, Model model) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        if (!hasValidRole(user)) {
            return "redirect:/dashboard?accessDenied";
        }

        model.addAttribute("user", user);
        return "polling-station";
    }

    @GetMapping("/assistance")
    public String showAssistance(HttpSession session, Model model) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        if (!hasValidRole(user)) {
            return "redirect:/dashboard?accessDenied";
        }

        model.addAttribute("user", user);
        return "assistance";
    }

    @GetMapping("/edit-profile")
    public String showEditProfile(HttpSession session, Model model) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        if (!hasValidRole(user)) {
            return "redirect:/dashboard?accessDenied";
        }

        model.addAttribute("user", user);
        return "edit-profile";
    }

    @PostMapping("/edit-profile")
    public String updateProfile(
            @RequestParam String fullName,
            @RequestParam String mobile,
            HttpSession session,
            Model model) {

        User loggedInUser = getLoggedInUser(session);

        if (loggedInUser == null) {
            return "redirect:/login";
        }

        if (!hasValidRole(loggedInUser)) {
            return "redirect:/dashboard?accessDenied";
        }

        if (fullName.trim().isEmpty() || mobile.trim().isEmpty()) {
            model.addAttribute("user", loggedInUser);
            model.addAttribute("message", "Please fill in all fields.");
            return "edit-profile";
        }

        User updatedUser = userService.updateProfile(
                loggedInUser.getId(),
                fullName.trim(),
                mobile.trim()
        );

        if (updatedUser == null) {
            session.invalidate();
            return "redirect:/login";
        }

        session.setAttribute("loggedInUser", updatedUser);

        return "redirect:/profile?updated";
    }

    @GetMapping("/change-password")
    public String showChangePassword(HttpSession session) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        if (!hasValidRole(user)) {
            return "redirect:/dashboard?accessDenied";
        }

        return "change-password";
    }

    @PostMapping("/change-password")
    public String changePassword(
            @RequestParam String currentPassword,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            HttpSession session,
            Model model) {

        User user = getLoggedInUser(session);

        if (user == null) {
            return "redirect:/login";
        }

        if (!hasValidRole(user)) {
            return "redirect:/dashboard?accessDenied";
        }

        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("message", "New passwords do not match!");
            return "change-password";
        }

        if (newPassword.length() < 8) {
            model.addAttribute("message",
                    "New password must contain at least 8 characters!");
            return "change-password";
        }

        User authenticatedUser = userService.authenticateUser(
                user.getEmail(), currentPassword
        );

        if (authenticatedUser == null) {
            model.addAttribute("message", "Current password is incorrect!");
            return "change-password";
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userService.updatePassword(user);

        model.addAttribute("message", "Password changed successfully!");

        return "change-password";
    }
}
