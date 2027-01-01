package com.idea.recon.controller;

import com.idea.recon.dto.ReportDTO;
import com.idea.recon.service.ReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class SchoolReportControllerTest {
    private static final String BY = "contractor@example.com";
    private static final String FOR = "trainee@example.com";

    @Mock ReportService reports;
    @InjectMocks SchoolReportController controller;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void bindsDateRangeAndPassesBearerTokenToSchoolReportLookup() throws Exception {
        when(reports.getSchoolPortalReport(BY, FOR, "school-token",
                LocalDate.of(2026, 5, 4), LocalDate.of(2026, 5, 10)))
                .thenReturn(ReportDTO.builder().reportId(42).title("Progress").isFinalized(true).build());

        mvc.perform(get("/school/get-report").header("Authorization", "Bearer school-token")
                        .param("by", BY).param("for", FOR)
                        .param("weekStart", "2026-05-04").param("weekEnd", "2026-05-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportId").value(42))
                .andExpect(jsonPath("$.title").value("Progress"))
                .andExpect(jsonPath("$.isFinalized").value(true));
    }

    @Test
    void listsWeeksForSelectedYearAndMonth() throws Exception {
        when(reports.getSchoolPortalWeeksContainingReports(BY, FOR, "school-token", 2026, "May"))
                .thenReturn(List.of("2026-05-04", "2026-05-11"));

        mvc.perform(get("/school/report/weeks").header("Authorization", "Bearer school-token")
                        .param("by", BY).param("for", FOR).param("year", "2026").param("month", "May"))
                .andExpect(status().isOk())
                .andExpect(content().json("[\"2026-05-04\", \"2026-05-11\"]", true));
    }

    @Test
    void missingAuthorizationStopsLookup() throws Exception {
        mvc.perform(get("/school/report/years").param("by", BY).param("for", FOR))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(reports);
    }

    @Test
    void invalidDateStopsLookup() throws Exception {
        mvc.perform(get("/school/get-report").header("Authorization", "Bearer school-token")
                        .param("by", BY).param("for", FOR)
                        .param("weekStart", "invalid").param("weekEnd", "2026-05-10"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(reports);
    }
}
