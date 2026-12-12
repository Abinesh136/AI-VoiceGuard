package com.voiceguard.dto;

import java.time.LocalDateTime;

/**
 * Response DTO for an analyst investigation note attached to an RCA report.
 */
public class InvestigationNoteResponse {

    private Long id;
    private String author;
    private String noteContent;
    private boolean verificationNote;
    private LocalDateTime createdAt;

    public InvestigationNoteResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
