package dev.proof.web;

import dev.proof.domain.AchievementCategory;
import dev.proof.domain.StudentAccount;
import dev.proof.repository.AchievementRepository;
import dev.proof.service.DashboardService;
import dev.proof.service.DashboardService.AchievementView;
import dev.proof.service.DashboardService.CareerGap;
import dev.proof.service.DashboardService.DashboardData;
import dev.proof.service.DashboardService.GrowthReplay;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.time.Year;
import java.util.List;

@Controller
public class DashboardController {
    private final DashboardService dashboardService;
    private final AchievementRepository achievements;

    public DashboardController(DashboardService dashboardService, AchievementRepository achievements) {
        this.dashboardService = dashboardService;
        this.achievements = achievements;
    }

    @GetMapping("/")
    public String dashboard(@AuthenticationPrincipal StudentAccount student, Model model) {
        DashboardData data = dashboardService.dashboard(student.getId());
        model.addAttribute("student", student);
        model.addAttribute("data", data);
        model.addAttribute("years", dashboardService.availableYears(
                achievements.findAllByStudent_IdOrderByEventDateDescIdDesc(student.getId())));
        model.addAttribute("roleOptions", dashboardService.roleOptions());
        model.addAttribute("selectedRole", "Java Developer");
        model.addAttribute("careerGap", dashboardService.careerGap(data, "Java Developer"));
        return "dashboard";
    }

    @GetMapping("/timeline")
    public String timeline(@AuthenticationPrincipal StudentAccount student,
                           @RequestParam(required = false) Integer year,
                           Model model) {
        int selectedYear = year == null ? Year.now().getValue() : year;
        DashboardData data = dashboardService.yearSummary(student.getId(), selectedYear);
        model.addAttribute("student", student);
        model.addAttribute("data", data);
        model.addAttribute("selectedYear", selectedYear);
        model.addAttribute("years", dashboardService.availableYears(
                achievements.findAllByStudent_IdOrderByEventDateDescIdDesc(student.getId())));
        return "timeline";
    }

    @GetMapping("/records")
    public String records(@AuthenticationPrincipal StudentAccount student,
                          @RequestParam(defaultValue = "all") String section,
                          @RequestParam(required = false) AchievementCategory category,
                          @RequestParam(required = false) String skill,
                          Model model) {
        if (!List.of("all", "skills", "evidence").contains(section)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown records section.");
        }
        String selectedSkill = skill == null ? null : skill.trim();
        if (selectedSkill != null && selectedSkill.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Skill name cannot be blank.");
        }

        DashboardData data = dashboardService.dashboard(student.getId());
        List<AchievementView> records = data.records().stream()
                .filter(record -> category == null || record.category() == category)
                .filter(record -> selectedSkill == null || record.skills().stream()
                        .anyMatch(name -> name.equalsIgnoreCase(selectedSkill)))
                .filter(record -> !section.equals("skills") || !record.skills().isEmpty())
                .filter(record -> !section.equals("evidence") || !record.evidence().isEmpty())
                .toList();

        String title = selectedSkill != null ? "Proof tagged " + selectedSkill
                : category != null ? category.getLabel()
                : section.equals("evidence") ? "Your proof files"
                : section.equals("skills") ? "Moments using your skills"
                : "All saved moments";
        model.addAttribute("student", student);
        model.addAttribute("records", records);
        model.addAttribute("categories", AchievementCategory.values());
        model.addAttribute("selectedCategory", category);
        model.addAttribute("selectedSkill", selectedSkill);
        model.addAttribute("section", section);
        model.addAttribute("title", title);
        model.addAttribute("evidenceCount", records.stream().mapToLong(record -> record.evidence().size()).sum());
        return "records";
    }

    @GetMapping("/insights")
    public String insights(@AuthenticationPrincipal StudentAccount student,
                           @RequestParam(defaultValue = "Java Developer") String role,
                           Model model) {
        DashboardData data = dashboardService.dashboard(student.getId());
        List<String> options = dashboardService.roleOptions();
        String selectedRole = options.contains(role) ? role : options.get(0);
        CareerGap gap = dashboardService.careerGap(data, selectedRole);
        model.addAttribute("student", student);
        model.addAttribute("data", data);
        model.addAttribute("roleOptions", options);
        model.addAttribute("selectedRole", selectedRole);
        model.addAttribute("careerGap", gap);
        return "insights";
    }

    @GetMapping("/growth")
    public String growthReplay(@AuthenticationPrincipal StudentAccount student, Model model) {
        GrowthReplay replay = dashboardService.growthReplay(student.getId());
        model.addAttribute("student", student);
        model.addAttribute("replay", replay);
        return "growth";
    }
}
