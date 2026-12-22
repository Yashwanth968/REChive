package dev.proof.web;

import dev.proof.domain.AchievementCategory;
import dev.proof.domain.Evidence;
import dev.proof.domain.StudentAccount;
import dev.proof.repository.EvidenceRepository;
import dev.proof.service.AchievementService;
import dev.proof.service.EvidenceStorageService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

@Controller
public class AchievementController {
    private final AchievementService achievementService;
    private final EvidenceRepository evidence;
    private final EvidenceStorageService storage;

    public AchievementController(AchievementService achievementService,
                                 EvidenceRepository evidence,
                                 EvidenceStorageService storage) {
        this.achievementService = achievementService;
        this.evidence = evidence;
        this.storage = storage;
    }

    @GetMapping("/entries/new")
    public String newEntry(@AuthenticationPrincipal StudentAccount student, Model model) {
        if (!model.containsAttribute("entry")) {
            model.addAttribute("entry", new AchievementForm());
        }
        model.addAttribute("student", student);
        model.addAttribute("categories", AchievementCategory.values());
        model.addAttribute("today", LocalDate.now());
        return "entry-form";
    }

    @PostMapping("/entries")
    public String create(@AuthenticationPrincipal StudentAccount student,
                         @ModelAttribute("entry") AchievementForm form,
                         RedirectAttributes redirect) {
        if (form.getTitle() == null || form.getTitle().isBlank()
                || form.getTitle().trim().length() > 120
                || form.getCategory() == null || form.getEventDate() == null) {
            redirect.addFlashAttribute("entryError",
                    "Add a title, category, and date. Keep the title under 120 characters.");
            redirect.addFlashAttribute("entry", form);
            return "redirect:/entries/new";
        }
        if (form.getEventDate().isAfter(LocalDate.now())) {
            redirect.addFlashAttribute("entryError", "Choose a date that has already happened.");
            redirect.addFlashAttribute("entry", form);
            return "redirect:/entries/new";
        }
        if (lengthExceeded(form.getLocation(), 120) || lengthExceeded(form.getRole(), 100)
                || lengthExceeded(form.getDescription(), 2000) || lengthExceeded(form.getOutcome(), 240)
                || lengthExceeded(form.getSkillsCsv(), 800)) {
            redirect.addFlashAttribute("entryError", "One of the text fields is longer than allowed.");
            redirect.addFlashAttribute("entry", form);
            return "redirect:/entries/new";
        }
        try {
            achievementService.create(student, form.getTitle(), form.getCategory(), form.getEventDate(),
                    form.getLocation(), form.getRole(), form.getDescription(), form.getOutcome(),
                    form.getSkillsCsv() == null ? "" : form.getSkillsCsv(), form.getEvidenceFiles());
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("entryError", exception.getMessage());
            redirect.addFlashAttribute("entry", form);
            return "redirect:/entries/new";
        } catch (IOException exception) {
            redirect.addFlashAttribute("entryError", "The evidence upload could not be saved. Please try again.");
            redirect.addFlashAttribute("entry", form);
            return "redirect:/entries/new";
        }
        redirect.addFlashAttribute("successMessage", "Your achievement and evidence are safely in your vault.");
        return "redirect:/";
    }

    @GetMapping("/evidence/{id}")
    public ResponseEntity<InputStreamResource> download(@PathVariable Long id,
            @AuthenticationPrincipal StudentAccount student) throws IOException {
        Evidence file = evidence.findByIdAndAchievement_Student_Id(id, student.getId())
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND));
        var path = storage.resolve(file.getStorageKey());
        if (!Files.isRegularFile(path)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND, "Evidence file is missing.");
        }
        String safeName = StringUtils.cleanPath(file.getOriginalName()).replace("\"", "");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(safeName, StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(file.getFileSize())
                .body(new InputStreamResource(Files.newInputStream(path)));
    }

    private boolean lengthExceeded(String value, int maxLength) {
        return value != null && value.length() > maxLength;
    }

    public static class AchievementForm {
        @NotBlank
        @Size(max = 120)
        private String title;
        private AchievementCategory category;
        private LocalDate eventDate;
        @Size(max = 120)
        private String location;
        @Size(max = 100)
        private String role;
        @Size(max = 2000)
        private String description;
        @Size(max = 240)
        private String outcome;
        @Size(max = 800)
        private String skillsCsv;
        private List<MultipartFile> evidenceFiles = List.of();

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public AchievementCategory getCategory() { return category; }
        public void setCategory(AchievementCategory category) { this.category = category; }
        public LocalDate getEventDate() { return eventDate; }
        public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getOutcome() { return outcome; }
        public void setOutcome(String outcome) { this.outcome = outcome; }
        public String getSkillsCsv() { return skillsCsv; }
        public void setSkillsCsv(String skillsCsv) { this.skillsCsv = skillsCsv; }
        public List<MultipartFile> getEvidenceFiles() { return evidenceFiles; }
        public void setEvidenceFiles(List<MultipartFile> evidenceFiles) { this.evidenceFiles = evidenceFiles; }
    }
}
