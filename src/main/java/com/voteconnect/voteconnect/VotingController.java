
package com.voteconnect.voteconnect;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class VotingController {

    private final ElectionRepository electionRepository;

    public VotingController(ElectionRepository electionRepository) {
        this.electionRepository = electionRepository;
    }

    @GetMapping("/voter/elections")
    public String showAvailableElections(
            HttpSession session,
            Model model) {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) {
            return "redirect:/login";
        }

        // Allow users with VOTER role, including VOTER + FAMILY
        if (!user.hasRole("VOTER")) {
            return "redirect:/dashboard?accessDenied";
        }

        List<Election> elections = electionRepository.findAll()
                .stream()
                .filter(election -> "ACTIVE".equals(election.getStatus()))
                .toList();

        model.addAttribute("elections", elections);

        return "voter-elections";
    }
}
