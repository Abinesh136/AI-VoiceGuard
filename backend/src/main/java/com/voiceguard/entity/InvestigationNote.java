package com.voiceguard.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * JPA entity representing an analyst's investigation note attached to an RCA report.
 */
@Entity
@Table(
    name = "investigation_notes",
    indexes = {
        @Index(name = "idx_notes_rca_report_id", columnList = "rca_report_id")
    }
)
public class InvestigationNote extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rca_report_id", nullable = false)
    private RcaReport rcaReport;

    @Column(name = "author", nullable = false, length = 64)
    private String author;

    @Column(name = "note_content", nullable = false, columnDefinition = "TEXT")
    private String noteContent;

    @Column(name = "is_verification_note", nullable = false)
    private boolean verificationNote = false;

    public InvestigationNote() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public RcaReport getRcaReport() {
        return rcaReport;
    }

    public void setRcaReport(RcaReport rcaReport) {
        this.rcaReport = rcaReport;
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
