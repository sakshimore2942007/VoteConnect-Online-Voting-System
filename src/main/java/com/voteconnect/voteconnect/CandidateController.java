
package com.voteconnect.voteconnect;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Controller
public class CandidateController {

    private final CandidateRepository candidateRepository;
    private final ElectionRepository electionRepository;
    private final VoteRepository voteRepository;

    private final Path uploadDirectory =
            Paths.get("src/main/resources/static/uploads/candidate-logos");

    public CandidateController(
            CandidateRepository candidateRepository,
            ElectionRepository electionRepository,
            VoteRepository voteRepository) {

        this.candidateRepository = candidateRepository;
        this.electionRepository = electionRepository;
        this.voteRepository = voteRepository;
    }

    // SHOW CANDIDATE MANAGEMENT PAGE

    @GetMapping("/admin/elections/candidates/add")
    public String showAddCandidatePage(
            @RequestParam Long electionId,
            HttpSession session,
            Model model) {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) {
            return "redirect:/login";
        }

        if (!user.hasRole("ADMIN")) {
            return "redirect:/dashboard?accessDenied";
        }

        Election election =
                electionRepository.findById(electionId).orElse(null);

        if (election == null) {
            return "redirect:/admin/dashboard?electionNotFound";
        }

        preparePageModel(election, model);

        return "add-candidate";
    }

    // ADD NEW CANDIDATE

    @PostMapping("/admin/elections/candidates/add")
    public String addCandidate(
            @RequestParam Long electionId,
            @RequestParam String name,
            @RequestParam(required = false) String partyName,
            @RequestParam(required = false) String symbol,
            @RequestParam(required = false) String description,
            @RequestParam(value = "logo", required = false) MultipartFile logo,
            HttpSession session,
            Model model) throws IOException {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) {
            return "redirect:/login";
        }

        if (!user.hasRole("ADMIN")) {
            return "redirect:/dashboard?accessDenied";
        }

        Election election =
                electionRepository.findById(electionId).orElse(null);

        if (election == null) {
            return "redirect:/admin/dashboard?electionNotFound";
        }

        if (hasVotes(electionId)) {
            return redirectToPage(electionId, "managementLocked");
        }

        if (name == null || name.isBlank()) {
            preparePageModel(election, model);
            model.addAttribute("error", "Candidate name is required.");
            return "add-candidate";
        }

        String logoPath = null;

        if (logo != null && !logo.isEmpty()) {
            logoPath = saveLogo(logo);

            if (logoPath == null) {
                preparePageModel(election, model);
                model.addAttribute(
                        "error",
                        "Please upload a PNG or JPG image smaller than 2 MB."
                );
                return "add-candidate";
            }
        }

        Candidate candidate = new Candidate();

        candidate.setName(name.trim());
        candidate.setPartyName(cleanValue(partyName));
        candidate.setSymbol(cleanValue(symbol));
        candidate.setDescription(cleanValue(description));
        candidate.setLogoPath(logoPath);
        candidate.setElection(election);

        candidateRepository.saveAndFlush(candidate);

        return redirectToPage(electionId, "success");
    }

    // EDIT CANDIDATE DETAILS

    @PostMapping("/admin/elections/candidates/update")
    public String updateCandidate(
            @RequestParam Long candidateId,
            @RequestParam String name,
            @RequestParam(required = false) String partyName,
            @RequestParam(required = false) String symbol,
            @RequestParam(required = false) String description,
            HttpSession session,
            Model model) {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) {
            return "redirect:/login";
        }

        if (!user.hasRole("ADMIN")) {
            return "redirect:/dashboard?accessDenied";
        }

        Candidate candidate =
                candidateRepository.findById(candidateId).orElse(null);

        if (candidate == null || candidate.getElection() == null) {
            return "redirect:/admin/dashboard?candidateNotFound";
        }

        Long electionId = candidate.getElection().getId();

        if (hasVotes(electionId)) {
            return redirectToPage(electionId, "managementLocked");
        }

        if (name == null || name.isBlank()) {
            preparePageModel(candidate.getElection(), model);
            model.addAttribute("error", "Candidate name is required.");
            return "add-candidate";
        }

        candidate.setName(name.trim());
        candidate.setPartyName(cleanValue(partyName));
        candidate.setSymbol(cleanValue(symbol));
        candidate.setDescription(cleanValue(description));

        candidateRepository.saveAndFlush(candidate);

        return redirectToPage(electionId, "detailsUpdated");
    }

    // DELETE CANDIDATE

    @PostMapping("/admin/elections/candidates/delete")
    public String deleteCandidate(
            @RequestParam Long candidateId,
            HttpSession session) {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) {
            return "redirect:/login";
        }

        if (!user.hasRole("ADMIN")) {
            return "redirect:/dashboard?accessDenied";
        }

        Candidate candidate =
                candidateRepository.findById(candidateId).orElse(null);

        if (candidate == null || candidate.getElection() == null) {
            return "redirect:/admin/dashboard?candidateNotFound";
        }

        Long electionId = candidate.getElection().getId();

        if (hasVotes(electionId)) {
            return redirectToPage(electionId, "managementLocked");
        }

        candidateRepository.delete(candidate);
        candidateRepository.flush();

        return redirectToPage(electionId, "candidateDeleted");
    }

    // UPDATE CANDIDATE LOGO

    @PostMapping("/admin/elections/candidates/logo")
    public String updateCandidateLogo(
            @RequestParam Long candidateId,
            @RequestParam("logo") MultipartFile logo,
            HttpSession session,
            Model model) throws IOException {

        User user = (User) session.getAttribute("loggedInUser");

        if (user == null) {
            return "redirect:/login";
        }

        if (!user.hasRole("ADMIN")) {
            return "redirect:/dashboard?accessDenied";
        }

        Candidate candidate =
                candidateRepository.findById(candidateId).orElse(null);

        if (candidate == null || candidate.getElection() == null) {
            return "redirect:/admin/dashboard?candidateNotFound";
        }

        Long electionId = candidate.getElection().getId();

        if (hasVotes(electionId)) {
            return redirectToPage(electionId, "managementLocked");
        }

        if (logo == null || logo.isEmpty()) {
            return redirectToPage(electionId, "logoMissing");
        }

        String logoPath = saveLogo(logo);

        if (logoPath == null) {
            preparePageModel(candidate.getElection(), model);
            model.addAttribute(
                    "error",
                    "Please upload a PNG or JPG image smaller than 2 MB."
            );
            return "add-candidate";
        }

        candidate.setLogoPath(logoPath);
        candidateRepository.saveAndFlush(candidate);

        return redirectToPage(electionId, "logoUpdated");
    }

    // HELPER METHODS

    private boolean hasVotes(Long electionId) {
        return voteRepository.countByElection_Id(electionId) > 0;
    }

    private void preparePageModel(Election election, Model model) {

        model.addAttribute("election", election);

        model.addAttribute(
                "candidates",
                candidateRepository.findByElection_Id(election.getId())
        );

        model.addAttribute(
                "managementLocked",
                hasVotes(election.getId())
        );
    }

    private String redirectToPage(Long electionId, String message) {
        return "redirect:/admin/elections/candidates/add?electionId="
                + electionId + "&" + message;
    }

    private String cleanValue(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    // SAVE CANDIDATE LOGO

    private String saveLogo(MultipartFile logo) throws IOException {

        String originalName = logo.getOriginalFilename();

        if (originalName == null || !originalName.contains(".")) {
            return null;
        }

        String extension = originalName.substring(
                originalName.lastIndexOf(".") + 1
        ).toLowerCase();

        if (!extension.matches("png|jpg|jpeg")) {
            return null;
        }

        if (logo.getSize() > 2 * 1024 * 1024) {
            return null;
        }

        Files.createDirectories(uploadDirectory);

        String fileName = UUID.randomUUID() + "." + extension;

        Path filePath = uploadDirectory.resolve(fileName);

        Files.copy(logo.getInputStream(), filePath);

        return "/uploads/candidate-logos/" + fileName;
    }
}
