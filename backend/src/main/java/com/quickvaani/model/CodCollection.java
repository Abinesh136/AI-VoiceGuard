package com.quickvaani.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "cod_collections")
public class CodCollection {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false, unique = true)
    private Long orderId;

    @Column(name = "order_code", nullable = false, length = 32)
    private String orderCode;

    @Column(name = "customer_name", length = 120)
    private String customerName;

    @Column(name = "partner_name", length = 120)
    private String partnerName;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "payment_status", nullable = false, length = 32)
    private String paymentStatus = "PENDING"; // PENDING, UPI_LINK_SENT, PTP_SCHEDULED, PAID, DISPUTED

    @Column(name = "upi_link")
    private String upiLink;

    @Column(name = "ptp_time", length = 80)
    private String ptpTime;

    @Column(name = "polite_greeting_verified")
    private Boolean politeGreetingVerified = false;

    @Column(name = "amount_disclosed_verified")
    private Boolean amountDisclosedVerified = false;

    @Column(name = "upi_or_receipt_offered")
    private Boolean upiOrReceiptOffered = false;

    @Column(name = "ptp_or_payment_logged")
    private Boolean ptpOrPaymentLogged = false;

    @Column(name = "compliance_violations")
    private Integer complianceViolations = 0;

    @Column(name = "compliance_score")
    private Integer complianceScore = 100;

    @Column(name = "dispute_reason")
    private String disputeReason;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public String getOrderCode() { return orderCode; }
    public void setOrderCode(String orderCode) { this.orderCode = orderCode; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getPartnerName() { return partnerName; }
    public void setPartnerName(String partnerName) { this.partnerName = partnerName; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getUpiLink() { return upiLink; }
    public void setUpiLink(String upiLink) { this.upiLink = upiLink; }
    public String getPtpTime() { return ptpTime; }
    public void setPtpTime(String ptpTime) { this.ptpTime = ptpTime; }
    public Boolean getPoliteGreetingVerified() { return politeGreetingVerified; }
    public void setPoliteGreetingVerified(Boolean politeGreetingVerified) { this.politeGreetingVerified = politeGreetingVerified; }
    public Boolean getAmountDisclosedVerified() { return amountDisclosedVerified; }
    public void setAmountDisclosedVerified(Boolean amountDisclosedVerified) { this.amountDisclosedVerified = amountDisclosedVerified; }
    public Boolean getUpiOrReceiptOffered() { return upiOrReceiptOffered; }
    public void setUpiOrReceiptOffered(Boolean upiOrReceiptOffered) { this.upiOrReceiptOffered = upiOrReceiptOffered; }
    public Boolean getPtpOrPaymentLogged() { return ptpOrPaymentLogged; }
    public void setPtpOrPaymentLogged(Boolean ptpOrPaymentLogged) { this.ptpOrPaymentLogged = ptpOrPaymentLogged; }
    public Integer getComplianceViolations() { return complianceViolations; }
    public void setComplianceViolations(Integer complianceViolations) { this.complianceViolations = complianceViolations; }
    public Integer getComplianceScore() { return complianceScore; }
    public void setComplianceScore(Integer complianceScore) { this.complianceScore = complianceScore; }
    public String getDisputeReason() { return disputeReason; }
    public void setDisputeReason(String disputeReason) { this.disputeReason = disputeReason; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
