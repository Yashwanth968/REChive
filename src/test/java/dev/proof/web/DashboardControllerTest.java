package dev.proof.web;

import dev.proof.domain.AchievementCategory;
import dev.proof.domain.StudentAccount;
import dev.proof.repository.AchievementRepository;
import dev.proof.service.DashboardService;
import dev.proof.service.DashboardService.AchievementView;
import dev.proof.service.DashboardService.DashboardData;
import dev.proof.service.DashboardService.EvidenceView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DashboardControllerTest {
    private DashboardService dashboardService;
    private StudentAccount student;
    private DashboardController controller;
    private DashboardData data;

    @BeforeEach
    void setUp() {
        dashboardService = mock(DashboardService.class);
        AchievementRepository achievements = mock(AchievementRepository.class);
        student = mock(StudentAccount.class);
        when(student.getId()).thenReturn(7L);

        AchievementView internship = new AchievementView(1L, "Summer internship",
                AchievementCategory.INTERNSHIP, "Internships", LocalDate.of(2025, 6, 1),
                "Chennai", "Backend intern", "Built an API", "Shipped a feature",
                List.of("Java", "SQL"), List.of(new EvidenceView(11L, "internship.pdf", 2048)));
        AchievementView project = new AchievementView(2L, "Campus app",
                AchievementCategory.PROJECT, "Projects", LocalDate.of(2025, 3, 10),
                null, null, "Created an app", null, List.of("Java"), List.of());
        AchievementView certificate = new AchievementView(3L, "Spring certificate",
                AchievementCategory.CERTIFICATION, "Certifications", LocalDate.of(2024, 9, 2),
                null, null, null, null, List.of("Spring"), List.of(
                new EvidenceView(12L, "spring-certificate.pdf", 4096)));
        data = new DashboardData(List.of(internship, project, certificate), List.of(), Map.of(), 2L,
                LocalDate.of(2025, 6, 1));
        when(dashboardService.dashboard(7L)).thenReturn(data);
        controller = new DashboardController(dashboardService, achievements);
    }

    @Test
    void categoryFilterReturnsInternshipDetailsAndItsProof() {
        ExtendedModelMap model = new ExtendedModelMap();

        String view = controller.records(student, "all", AchievementCategory.INTERNSHIP, null, model);

        @SuppressWarnings("unchecked")
        List<AchievementView> records = (List<AchievementView>) model.get("records");
        assertThat(view).isEqualTo("records");
        assertThat(records).singleElement().satisfies(record -> {
            assertThat(record.title()).isEqualTo("Summer internship");
            assertThat(record.eventDate()).isEqualTo(LocalDate.of(2025, 6, 1));
            assertThat(record.evidence()).extracting(EvidenceView::originalName)
                    .containsExactly("internship.pdf");
        });
    }

    @Test
    void skillFilterIsCaseInsensitiveAndEvidenceSectionExcludesRecordsWithoutFiles() {
        ExtendedModelMap skillModel = new ExtendedModelMap();
        controller.records(student, "all", null, "jAvA", skillModel);

        @SuppressWarnings("unchecked")
        List<AchievementView> skillRecords = (List<AchievementView>) skillModel.get("records");
        assertThat(skillRecords).extracting(AchievementView::title)
                .containsExactly("Summer internship", "Campus app");

        ExtendedModelMap evidenceModel = new ExtendedModelMap();
        controller.records(student, "evidence", null, null, evidenceModel);

        @SuppressWarnings("unchecked")
        List<AchievementView> evidenceRecords = (List<AchievementView>) evidenceModel.get("records");
        assertThat(evidenceRecords).extracting(AchievementView::title)
                .containsExactly("Summer internship", "Spring certificate");
        assertThat(evidenceModel.get("evidenceCount")).isEqualTo(2L);
    }
}
