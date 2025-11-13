package com.edtech.platform.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Enrollment entity representing student enrollment in courses
 */
@Entity
@Table(name = "enrollments", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "course_id"}),
       indexes = {
           @Index(name = "idx_enrollment_student", columnList = "student_id"),
           @Index(name = "idx_enrollment_course", columnList = "course_id"),
           @Index(name = "idx_enrollment_active", columnList = "is_active")
       })
public class Enrollment extends BaseEntity {

    @NotNull(message = "Student is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @NotNull(message = "Course is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(name = "enrolled_at", nullable = false)
    private LocalDateTime enrolledAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @PositiveOrZero(message = "Progress percentage must be positive or zero")
    @Column(name = "progress_percentage", precision = 5, scale = 2)
    private BigDecimal progressPercentage = BigDecimal.ZERO;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "certificate_issued")
    private Boolean certificateIssued = false;

    @Column(name = "certificate_url")
    private String certificateUrl;

    @Column(name = "last_accessed")
    private LocalDateTime lastAccessed;

    @PositiveOrZero(message = "Total time spent must be positive or zero")
    @Column(name = "total_time_spent")
    private Integer totalTimeSpent = 0; // in minutes

    // Constructors
    public Enrollment() {
        super();
        this.enrolledAt = LocalDateTime.now();
    }

    public Enrollment(User student, Course course) {
        this();
        this.student = student;
        this.course = course;
    }

    // Business methods
    public boolean isCompleted() {
        return progressPercentage != null && 
               progressPercentage.compareTo(new BigDecimal("100.00")) >= 0;
    }

    public void complete() {
        this.completedAt = LocalDateTime.now();
        this.progressPercentage = new BigDecimal("100.00");
    }

    public void updateProgress(BigDecimal progress) {
        this.progressPercentage = progress;
        this.lastAccessed = LocalDateTime.now();
        
        if (progress.compareTo(new BigDecimal("100.00")) >= 0 && completedAt == null) {
            complete();
        }
    }

    public void addTimeSpent(int minutes) {
        this.totalTimeSpent += minutes;
        this.lastAccessed = LocalDateTime.now();
    }

    public String getTimeSpentFormatted() {
        if (totalTimeSpent == null || totalTimeSpent == 0) {
            return "0h 0m";
        }
        
        int hours = totalTimeSpent / 60;
        int minutes = totalTimeSpent % 60;
        return String.format("%dh %dm", hours, minutes);
    }

    // Getters and Setters
    public User getStudent() {
        return student;
    }

    public void setStudent(User student) {
        this.student = student;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public LocalDateTime getEnrolledAt() {
        return enrolledAt;
    }

    public void setEnrolledAt(LocalDateTime enrolledAt) {
        this.enrolledAt = enrolledAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public BigDecimal getProgressPercentage() {
        return progressPercentage;
    }

    public void setProgressPercentage(BigDecimal progressPercentage) {
        this.progressPercentage = progressPercentage;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public Boolean getCertificateIssued() {
        return certificateIssued;
    }

    public void setCertificateIssued(Boolean certificateIssued) {
        this.certificateIssued = certificateIssued;
    }

    public String getCertificateUrl() {
        return certificateUrl;
    }

    public void setCertificateUrl(String certificateUrl) {
        this.certificateUrl = certificateUrl;
    }

    public LocalDateTime getLastAccessed() {
        return lastAccessed;
    }

    public void setLastAccessed(LocalDateTime lastAccessed) {
        this.lastAccessed = lastAccessed;
    }

    public Integer getTotalTimeSpent() {
        return totalTimeSpent;
    }

    public void setTotalTimeSpent(Integer totalTimeSpent) {
        this.totalTimeSpent = totalTimeSpent;
    }
}
