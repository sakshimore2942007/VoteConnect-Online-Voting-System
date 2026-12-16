
package com.voteconnect.voteconnect;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Controller
public class ElectionController {

    private final ElectionRepository electionRepository;
    private final CandidateRepository candidateRepository;
    private final VoteRepository voteRepository;

    public ElectionController(
            ElectionRepository electionRepository,
            CandidateRepository candidateRepository,
            VoteRepository voteRepository) {

        this.electionRepository = electionRepository;
        this.candidateRepository = candidateRepository;
        this.voteRepository = voteRepository;
    }

    @GetMapping("/admin/elections/create")
    public String showCreateElectionPage(HttpSession session) {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) return "redirect:/login";

        if (!user.hasRole("ADMIN")) {
            return "redirect:/dashboard?accessDenied";
        }

        return "create-election";
    }

    @PostMapping("/admin/elections/create")
    public String createElection(
            @RequestParam String title,
            @RequestParam String description,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDateTime,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDateTime,
            HttpSession session,
            Model model) {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) return "redirect:/login";

        if (!user.hasRole("ADMIN")) {
            return "redirect:/dashboard?accessDenied";
        }

        if (title == null || title.isBlank()) {
            model.addAttribute("error", "Election title is required.");
            return "create-election";
        }

        if (!endDateTime.isAfter(startDateTime)) {
            model.addAttribute("error",
                    "End date and time must be after start date and time.");
            return "create-election";
        }

        Election election = new Election();

        election.setTitle(title.trim());
        election.setDescription(description);
        election.setStartDateTime(startDateTime);
        election.setEndDateTime(endDateTime);
        election.setStatus("DRAFT");

        electionRepository.save(election);

        return "redirect:/admin/dashboard?electionCreated";
    }

    @PostMapping("/admin/elections/activate")
    public String activateElection(
            @RequestParam Long electionId,
            HttpSession session) {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) return "redirect:/login";

        if (!user.hasRole("ADMIN")) {
            return "redirect:/dashboard?accessDenied";
        }

        Election election = electionRepository
                .findById(electionId)
                .orElse(null);

        if (election == null) {
            return "redirect:/admin/dashboard?electionNotFound";
        }

        if (!"DRAFT".equals(election.getStatus())) {
            return "redirect:/admin/dashboard?invalidStatus";
        }

        if (candidateRepository.findByElection_Id(electionId).size() < 2) {
            return "redirect:/admin/dashboard?needCandidates";
        }

        if (election.getStartDateTime() == null
                || election.getEndDateTime() == null
                || !election.getEndDateTime().isAfter(LocalDateTime.now())) {

            return "redirect:/admin/dashboard?invalidDates";
        }

        election.setStatus("ACTIVE");
        electionRepository.save(election);

        return "redirect:/admin/dashboard?electionActivated";
    }

    @PostMapping("/admin/elections/delete")
    @Transactional
    public String deleteElection(
            @RequestParam Long electionId,
            HttpSession session) {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) return "redirect:/login";

        if (!user.hasRole("ADMIN")) {
            return "redirect:/dashboard?accessDenied";
        }

        Election election = electionRepository
                .findById(electionId)
                .orElse(null);

        if (election == null) {
            return "redirect:/admin/dashboard?electionNotFound";
        }

        String status = election.getStatus();

        if (!"COMPLETED".equals(status) && !"DRAFT".equals(status)) {
            return "redirect:/admin/dashboard?cannotDeleteActive";
        }

        // Delete votes first because they reference candidates and elections.
        voteRepository.deleteByElection_Id(electionId);

        // Delete candidates belonging to this election.
        candidateRepository.deleteByElection_Id(electionId);

        // Finally, delete the election.
        electionRepository.delete(election);

        return "redirect:/admin/dashboard?electionDeleted";
    }
}
