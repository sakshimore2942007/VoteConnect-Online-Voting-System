
package com.voteconnect.voteconnect;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class AdminResultsController {

    private final ElectionRepository electionRepository;
    private final CandidateRepository candidateRepository;
    private final VoteRepository voteRepository;

    public AdminResultsController(
            ElectionRepository electionRepository,
            CandidateRepository candidateRepository,
            VoteRepository voteRepository) {
        this.electionRepository = electionRepository;
        this.candidateRepository = candidateRepository;
        this.voteRepository = voteRepository;
    }

    @GetMapping("/admin/elections/results")
    public String showElectionResults(
            @RequestParam Long electionId,
            HttpSession session,
            Model model) {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) return "redirect:/login";

        if (!"ADMIN".equals(user.getRole())) {
            return "redirect:/dashboard?accessDenied";
        }

        Election election = electionRepository.findById(electionId).orElse(null);

        if (election == null) {
            return "redirect:/admin/dashboard?electionNotFound";
        }

        boolean resultsAvailable =
                "ACTIVE".equals(election.getStatus())
                        && election.getEndDateTime() != null
                        && !LocalDateTime.now().isBefore(election.getEndDateTime());

        model.addAttribute("election", election);
        model.addAttribute("resultsAvailable", resultsAvailable);

        if (!resultsAvailable) {
            return "admin-election-results";
        }

        List<Candidate> candidates =
                candidateRepository.findByElection_Id(electionId);

        long totalVotes = voteRepository.countByElection_Id(electionId);

        List<Map<String, Object>> results = new ArrayList<>();
        List<Candidate> winners = new ArrayList<>();
        Map<Long, Long> winnerVoteCounts = new LinkedHashMap<>();

        long maxVotes = 0;

        for (Candidate candidate : candidates) {

            long candidateVotes =
                    voteRepository.countByCandidate_Id(candidate.getId());

            maxVotes = Math.max(maxVotes, candidateVotes);

            double percentage = totalVotes == 0
                    ? 0
                    : (candidateVotes * 100.0) / totalVotes;

            Map<String, Object> row = new LinkedHashMap<>();

            row.put("id", candidate.getId());
            row.put("name", candidate.getName());
            row.put("partyName", candidate.getPartyName());
            row.put("symbol", candidate.getSymbol());
            row.put("logoPath", candidate.getLogoPath());
            row.put("votes", candidateVotes);
            row.put("percentage", String.format("%.2f", percentage));

            results.add(row);
        }

        if (totalVotes > 0) {

            for (Candidate candidate : candidates) {

                long candidateVotes =
                        voteRepository.countByCandidate_Id(candidate.getId());

                if (candidateVotes == maxVotes) {
                    winners.add(candidate);
                    winnerVoteCounts.put(candidate.getId(), candidateVotes);
                }
            }
        }

        model.addAttribute("totalVotes", totalVotes);
        model.addAttribute("results", results);
        model.addAttribute("winners", winners);
        model.addAttribute("winnerVoteCounts", winnerVoteCounts);
        model.addAttribute("isTie", winners.size() > 1);
        model.addAttribute("noVotes", totalVotes == 0);

        return "admin-election-results";
    }
}
