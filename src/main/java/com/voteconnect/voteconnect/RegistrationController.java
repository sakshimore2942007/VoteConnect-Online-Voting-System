
package com.voteconnect.voteconnect;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class RegistrationController {

    private final UserService userService;

    public RegistrationController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/register")
    public String showRegistrationPage() {
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(
            @ModelAttribute User user,
            @RequestParam(value = "roles", required = false)
            List<String> roles,
            Model model) {

        if (roles == null || roles.isEmpty()) {
            model.addAttribute(
                    "message",
                    "Please select at least one role."
            );
            return "register";
        }

        user.setEmail(user.getEmail().trim().toLowerCase());

        String result = userService.registerUser(user, roles);

        model.addAttribute("message", result);

        return "register";
    }
}
