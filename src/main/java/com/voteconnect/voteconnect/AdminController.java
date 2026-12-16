
package com.voteconnect.voteconnect;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminController {

    private final UserRepository userRepository;
    private final ElectionRepository electionRepository;

    public AdminController(
            UserRepository userRepository,
            ElectionRepository electionRepository) {

        this.userRepository = userRepository;
        this.electionRepository = electionRepository;
    }

    @GetMapping("/admin/dashboard")
    public String showAdminDashboard(
            HttpSession session,
            Model model) {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) {
            return "redirect:/login";
        }

        if (!"ADMIN".equals(user.getRole())) {
            return "redirect:/dashboard?accessDenied";
        }

        model.addAttribute("admin", user);
        model.addAttribute("totalUsers", userRepository.count());

        model.addAttribute(
                "elections",
                electionRepository.findAll()
        );

        return "admin-dashboard";
    }
}
