package dev.proof.web;

import dev.proof.domain.StudentAccount;
import dev.proof.repository.StudentAccountRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class RegistrationController {
    private final StudentAccountRepository students;
    private final PasswordEncoder passwordEncoder;

    public RegistrationController(StudentAccountRepository students, PasswordEncoder passwordEncoder) {
        this.students = students;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String register(Model model) {
        model.addAttribute("registration", new RegistrationForm());
        return "register";
    }

    @PostMapping("/register")
    public String createAccount(@Valid @ModelAttribute("registration") RegistrationForm form,
                                BindingResult result, Model model) {
        if (form.getDisplayName() == null || form.getDisplayName().isBlank()) {
            result.rejectValue("displayName", "required", "Add your name to create your account.");
        }
        if (form.getPassword() == null || form.getPassword().length() < 8) {
            result.rejectValue("password", "length", "Use at least 8 characters for your password.");
        } else if (form.getPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            result.rejectValue("password", "length", "Use a password of at most 72 UTF-8 bytes.");
        }
        if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "The passwords do not match.");
        }
        if (result.hasErrors()) {
            return "register";
        }

        String email = form.getEmail().trim().toLowerCase(java.util.Locale.ROOT);
        if (students.existsByEmailIgnoreCase(email)) {
            result.rejectValue("email", "duplicate", "An account already exists for that email.");
            return "register";
        }
        try {
            students.save(new StudentAccount(form.getDisplayName().trim(), email,
                    passwordEncoder.encode(form.getPassword())));
        } catch (DataIntegrityViolationException exception) {
            result.rejectValue("email", "duplicate", "An account already exists for that email.");
            return "register";
        }
        return "redirect:/login?registered";
    }

    public static class RegistrationForm {
        @NotBlank
        @Size(max = 80)
        private String displayName;

        @NotBlank
        @Email
        @Size(max = 254)
        private String email;

        @NotBlank
        @Size(min = 8, max = 72)
        private String password;

        @NotBlank
        private String confirmPassword;

        public String getDisplayName() { return displayName; }
        public void setDisplayName(String displayName) { this.displayName = displayName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getConfirmPassword() { return confirmPassword; }
        public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
    }
}
