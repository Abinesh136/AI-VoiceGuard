package com.quickvaani.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 24)
    private String phone;

    @Column(nullable = false, length = 32)
    private String role; // CUSTOMER, PARTNER, SUPERVISOR

    @Column(name = "preferred_language", nullable = false, length = 16)
    private String preferredLanguage = "en-IN";

    @Column(name = "auto_detect_enabled", nullable = false)
    private Boolean autoDetectEnabled = true;

    @Column(name = "avatar_initials", length = 8)
    private String avatarInitials;

    private Double rating = 4.9;

    @Column(name = "vehicle_info", length = 80)
    private String vehicleInfo;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public User() {}

    public User(String name, String phone, String role, String preferredLanguage, Boolean autoDetectEnabled, String avatarInitials, Double rating, String vehicleInfo) {
        this.name = name;
        this.phone = phone;
        this.role = role;
        this.preferredLanguage = preferredLanguage;
        this.autoDetectEnabled = autoDetectEnabled;
        this.avatarInitials = avatarInitials;
        this.rating = rating;
        this.vehicleInfo = vehicleInfo;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getPreferredLanguage() { return preferredLanguage; }
    public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }
    public Boolean getAutoDetectEnabled() { return autoDetectEnabled; }
    public void setAutoDetectEnabled(Boolean autoDetectEnabled) { this.autoDetectEnabled = autoDetectEnabled; }
    public String getAvatarInitials() { return avatarInitials; }
    public void setAvatarInitials(String avatarInitials) { this.avatarInitials = avatarInitials; }
    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }
    public String getVehicleInfo() { return vehicleInfo; }
    public void setVehicleInfo(String vehicleInfo) { this.vehicleInfo = vehicleInfo; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
