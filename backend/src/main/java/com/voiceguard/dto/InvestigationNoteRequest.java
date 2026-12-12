package com.voiceguard.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request DTO for adding an investigation note to an RCA report.
 */
public class InvestigationNoteRequest {

    @NotBlank(message = "author is required")
    private String author;

    @NotBlank(message = "noteContent is required")
    private String noteContent;

    private boolean verificationNote = false;

    public InvestigationNoteRequest() {
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getNoteContent() {
        return noteContent;
    }

    public void setNoteContent(String noteContent) {
        this.noteContent = noteContent;
    }

    public boolean isVerificationNote() {
        return verificationNote;
    }

    public void setVerificationNote(boolean verificationNote) {
        this.verificationNote = verificationNote;
    }
}
