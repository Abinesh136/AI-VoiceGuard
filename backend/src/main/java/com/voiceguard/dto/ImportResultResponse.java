package com.voiceguard.dto;

import java.util.List;

/**
 * Summary response returned after bulk JSON or CSV call record imports.
 */
public class ImportResultResponse {

    private int totalReceived;
    private int importedCount;
    private int skippedCount;
    private String dataOriginLabel;
    private List<String> errors;

    public ImportResultResponse() {
    }

    public ImportResultResponse(
            int totalReceived,
            int importedCount,
            int skippedCount,
            String dataOriginLabel,
            List<String> errors) {
        this.totalReceived = totalReceived;
        this.importedCount = importedCount;
        this.skippedCount = skippedCount;
        this.dataOriginLabel = dataOriginLabel;
        this.errors = errors;
    }

    public int getTotalReceived() {
        return totalReceived;
    }

    public void setTotalReceived(int totalReceived) {
        this.totalReceived = totalReceived;
    }

    public int getImportedCount() {
        return importedCount;
    }

    public void setImportedCount(int importedCount) {
        this.importedCount = importedCount;
    }

    public int getSkippedCount() {
        return skippedCount;
    }

    public void setSkippedCount(int skippedCount) {
        this.skippedCount = skippedCount;
    }

    public String getDataOriginLabel() {
        return dataOriginLabel;
    }

    public void setDataOriginLabel(String dataOriginLabel) {
        this.dataOriginLabel = dataOriginLabel;
    }

    public List<String> getErrors() {
        return errors;
    }

    public void setErrors(List<String> errors) {
        this.errors = errors;
    }
}
