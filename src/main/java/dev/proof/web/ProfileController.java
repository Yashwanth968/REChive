package dev.proof.web;

import dev.proof.domain.StudentAccount;
import dev.proof.repository.StudentAccountRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ProfileController {
    private final StudentAccountRepository students;

    public ProfileController(StudentAccountRepository students) {
        this.students = students;
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal StudentAccount student, Model model) {
        if (!model.containsAttribute("profile")) {
            ProfileForm form = new ProfileForm();
            form.setDisplayName(student.getDisplayName());
            model.addAttribute("profile", form);
        }
        model.addAttribute("student", student);
        return "profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@AuthenticationPrincipal StudentAccount student,
                                @Valid @ModelAttribute("profile") ProfileForm form,
                                BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("student", student);
            return "profile";
        }

        StudentAccount updatedStudent = students.findById(student.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String displayName = form.getDisplayName().trim();
        updatedStudent.setDisplayName(displayName);
        students.save(updatedStudent);
        student.setDisplayName(displayName);

        redirect.addFlashAttribute("profileSuccess", "Your display name has been updated.");
        return "redirect:/profile";
    }

    public static class ProfileForm {
        @NotBlank(message = "Enter a name.")
        @Size(max = 80, message = "Your name must be 80 characters or fewer.")
        private String displayName;

        public String getDisplayName() {
            return displayName;
        }

        public void setDisplayName(String displayName) {
            this.displayName = displayName;
        }
    }
}
