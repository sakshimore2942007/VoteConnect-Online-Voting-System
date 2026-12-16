
package com.voteconnect.voteconnect;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class LoginController {

    private final UserService userService;

    public LoginController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String showLoginPage() {
        return "login";
    }

    @PostMapping("/login")
    public String loginUser(
            @RequestParam String email,
            @RequestParam String password,
            HttpServletRequest request,
            Model model) {

        User user = userService.authenticateUser(email, password);

        if (user == null) {
            model.addAttribute(
                    "message",
                    "Invalid email or password!"
            );
            return "login";
        }

        if (!user.hasRole("ADMIN")
                && !user.hasRole("VOTER")
                && !user.hasRole("FAMILY")) {

            model.addAttribute(
                    "message",
                    "Your account role is invalid. Please contact support."
            );

            return "login";
        }

        HttpSession oldSession = request.getSession(false);

        if (oldSession != null) {
            oldSession.invalidate();
        }

        HttpSession newSession = request.getSession(true);

        request.changeSessionId();

        newSession.setAttribute("loggedInUser", user);

        if (user.hasRole("ADMIN")) {
            return "redirect:/admin/dashboard";
        }

        return "redirect:/dashboard";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
}
