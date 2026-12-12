package com.voiceguard.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.voiceguard.config.SecurityConfig;
import com.voiceguard.dto.InvestigationNoteResponse;
import com.voiceguard.dto.PagedResponse;
import com.voiceguard.dto.RcaReportResponse;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.RcaStatus;
import com.voiceguard.enums.Severity;
import com.voiceguard.service.RcaService;

@WebMvcTest(RcaController.class)
@Import(SecurityConfig.class)
@WithMockUser(username = "analyst", roles = "ANALYST")
class RcaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RcaService rcaService;

    @Test
    @DisplayName("POST /api/rca/analyze/{callId} should generate RCA report with 201 Created")
    void shouldAnalyzeCall() throws Exception {
        RcaReportResponse resp = sampleReport();
        when(rcaService.analyzeCall("CALL-1001")).thenReturn(resp);

        mockMvc.perform(post("/api/rca/analyze/CALL-1001"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportId").value("RCA-1001"))
                .andExpect(jsonPath("$.failureCategory").value("ASR_FAILURE"));
    }

    @Test
    @DisplayName("GET /api/rca/reports should return paginated RCA reports")
    void shouldListReports() throws Exception {
        PagedResponse<RcaReportResponse> page = new PagedResponse<>(List.of(sampleReport()), 0, 20, 1, 1, true);
        when(rcaService.getAllReports(any(), any(), any())).thenReturn(page);

        mockMvc.perform(get("/api/rca/reports?search=CALL-1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].reportId").value("RCA-1001"));
    }

    @Test
    @DisplayName("PUT /api/rca/reports/{reportId}/status and POST notes should update report")
    void shouldUpdateStatusAndAddNote() throws Exception {
        RcaReportResponse updated = sampleReport();
        updated.setResolutionStatus(RcaStatus.RESOLVED);
        updated.setHumanVerified(true);
        when(rcaService.updateReportStatus(eq("RCA-1001"), any())).thenReturn(updated);

        mockMvc.perform(put("/api/rca/reports/RCA-1001/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "resolutionStatus": "RESOLVED",
                                  "verifiedRootCause": "Confirmed ASR noise mismatch"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolutionStatus").value("RESOLVED"))
                .andExpect(jsonPath("$.humanVerified").value(true));

        InvestigationNoteResponse noteResp = new InvestigationNoteResponse();
        noteResp.setAuthor("analyst");
        noteResp.setNoteContent("Verified with audio trace.");
        noteResp.setVerificationNote(true);
        when(rcaService.addNote(eq("RCA-1001"), any())).thenReturn(noteResp);

        mockMvc.perform(post("/api/rca/reports/RCA-1001/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "author": "analyst",
                                  "noteContent": "Verified with audio trace.",
                                  "verificationNote": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.author").value("analyst"));
    }

    @Test
    @DisplayName("GET /api/rca/reports/{reportId}/pdf should return downloadable PDF bytes")
    void shouldExportPdf() throws Exception {
        when(rcaService.exportReportPdf("RCA-1001")).thenReturn("%PDF-1.4 mock".getBytes());

        mockMvc.perform(get("/api/rca/reports/RCA-1001/pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"voiceguard-rca-RCA-1001.pdf\""));
    }

    private RcaReportResponse sampleReport() {
        RcaReportResponse r = new RcaReportResponse();
        r.setReportId("RCA-1001");
        r.setCallId("CALL-1001");
        r.setAffectedComponent(ComponentType.ASR);
        r.setFailureCategory(FailureCategory.ASR_FAILURE);
        r.setSeverity(Severity.HIGH);
        r.setConfidenceScore(new BigDecimal("90.00"));
        r.setResolutionStatus(RcaStatus.ROOT_CAUSE_IDENTIFIED);
        return r;
    }
}
