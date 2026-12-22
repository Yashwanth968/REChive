package dev.proof.web;

import dev.proof.domain.StudentAccount;
import dev.proof.repository.StudentAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProfileControllerTest {
    @Test
    void savesTrimmedDisplayNameAndRefreshesTheAuthenticatedPrincipal() {
        StudentAccountRepository students = mock(StudentAccountRepository.class);
        StudentAccount principal = mock(StudentAccount.class);
        StudentAccount storedStudent = mock(StudentAccount.class);
        when(principal.getId()).thenReturn(42L);
        when(students.findById(42L)).thenReturn(Optional.of(storedStudent));

        ProfileController.ProfileForm form = new ProfileController.ProfileForm();
        form.setDisplayName("  Updated Name  ");
        ProfileController controller = new ProfileController(students);
        String view = controller.updateProfile(principal, form,
                new BeanPropertyBindingResult(form, "profile"), new ExtendedModelMap(),
                new RedirectAttributesModelMap());

        assertThat(view).isEqualTo("redirect:/profile");
        verify(storedStudent).setDisplayName("Updated Name");
        verify(students).save(storedStudent);
        verify(principal).setDisplayName("Updated Name");
    }
}
