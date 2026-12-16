
package com.voteconnect.voteconnect;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;

@Controller
public class BallotController {

    private final ElectionRepository electionRepository;
    private final CandidateRepository candidateRepository;
    private final VoteRepository voteRepository;

    public BallotController(
            ElectionRepository electionRepository,
            CandidateRepository candidateRepository,
            VoteRepository voteRepository) {

        this.electionRepository = electionRepository;
        this.candidateRepository = candidateRepository;
        this.voteRepository = voteRepository;
    }

    @GetMapping("/voter/ballot")
    public String showBallot(
            @RequestParam Long electionId,
            HttpSession session,
            Model model) {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) {
            return "redirect:/login";
        }

        // Allow VOTER and VOTER + FAMILY accounts.
        if (!user.hasRole("VOTER")) {
            return "redirect:/dashboard?accessDenied";
        }

        Election election = electionRepository
                .findById(electionId)
                .orElse(null);

        if (election == null || !"ACTIVE".equals(election.getStatus())) {
            return "redirect:/voter/elections";
        }

        LocalDateTime now = LocalDateTime.now();

        if (election.getStartDateTime() == null
                || election.getEndDateTime() == null
                || now.isBefore(election.getStartDateTime())
                || !now.isBefore(election.getEndDateTime())) {

            return "redirect:/voter/elections?notInVotingPeriod";
        }

        if (voteRepository.existsByVoter_IdAndElection_Id(
                user.getId(), electionId)) {

            return "redirect:/voter/elections?alreadyVoted";
        }

        List<Candidate> candidates =
                candidateRepository.findByElection_Id(electionId);

        if (candidates.isEmpty()) {
            return "redirect:/voter/elections?noCandidates";
        }

        model.addAttribute("election", election);
        model.addAttribute("candidates", candidates);

        return "voting-ballot";
    }

    @PostMapping("/voter/vote")
    public String submitVote(
            @RequestParam Long electionId,
            @RequestParam Long candidateId,
            HttpSession session) {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) {
            return "redirect:/login";
        }

        // Only accounts with the VOTER role can submit votes.
        if (!user.hasRole("VOTER")) {
            return "redirect:/dashboard?accessDenied";
        }

        Election election = electionRepository
                .findById(electionId)
                .orElse(null);

        if (election == null || !"ACTIVE".equals(election.getStatus())) {
            return "redirect:/voter/elections";
        }

        LocalDateTime now = LocalDateTime.now();

        if (election.getStartDateTime() == null
                || election.getEndDateTime() == null
                || now.isBefore(election.getStartDateTime())
                || !now.isBefore(election.getEndDateTime())) {

            return "redirect:/voter/elections?notInVotingPeriod";
        }

        Candidate candidate = candidateRepository
                .findById(candidateId)
                .orElse(null);

        if (candidate == null
                || candidate.getElection() == null
                || !candidate.getElection().getId().equals(electionId)) {

            return "redirect:/voter/elections?invalidCandidate";
        }

        // Prevent the same account from voting twice.
        if (voteRepository.existsByVoter_IdAndElection_Id(
                user.getId(), electionId)) {

            return "redirect:/voter/elections?alreadyVoted";
        }

        Vote vote = new Vote();

        // The vote is always linked to the currently logged-in user.
        vote.setVoter(user);
        vote.setElection(election);
        vote.setCandidate(candidate);
        vote.setVotedAt(now);

        try {
            voteRepository.saveAndFlush(vote);

        } catch (org.springframework.dao.DataIntegrityViolationException ex) {

            // Database unique constraint prevents duplicate votes.
            return "redirect:/voter/elections?alreadyVoted";
        }

        return "redirect:/voter/elections?voteSuccess";
    }

    @GetMapping("/voter/vote-success")
    public String showVoteSuccess(HttpSession session) {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) {
            return "redirect:/login";
        }

        if (!user.hasRole("VOTER")) {
            return "redirect:/dashboard?accessDenied";
        }

        return "vote-success";
    }
}
