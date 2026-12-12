package com.voiceguard.dto;

import com.voiceguard.enums.RcaStatus;

import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for updating RCA investigation status and recording human-verified conclusions.
 */
public class RcaStatusUpdateRequest {

    @NotNull(message = "resolutionStatus is required")
    private RcaStatus resolutionStatus;

    private String verifiedRootCause;
    private String verificationResults;
    private Boolean humanVerified;

    public RcaStatusUpdateRequest() {
    }

    public RcaStatus getResolutionStatus() {
        return resolutionStatus;
    }

    public void setResolutionStatus(RcaStatus resolutionStatus) {
        this.resolutionStatus = resolutionStatus;
    }

    public String getVerifiedRootCause() {
        return verifiedRootCause;
    }

    public void setVerifiedRootCause(String verifiedRootCause) {
        this.verifiedRootCause = verifiedRootCause;
    }

    public String getVerificationResults() {
        return verificationResults;
    }

    public void setVerificationResults(String verificationResults) {
        this.verificationResults = verificationResults;
    }

    public Boolean getHumanVerified() {
        return humanVerified;
    }

    public void setHumanVerified(Boolean humanVerified) {
        this.humanVerified = humanVerified;
    }
}
