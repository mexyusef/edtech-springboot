package com.edtech.platform.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

/**
 * Course review entity for student reviews and ratings
 */
@Entity
@Table(name = "course_reviews", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"course_id", "student_id"}),
       indexes = {
           @Index(name = "idx_review_course", columnList = "course_id"),
           @Index(name = "idx_review_student", columnList = "student_id"),
           @Index(name = "idx_review_rating", columnList = "rating")
       })
public class CourseReview extends BaseEntity {

    @NotNull(message = "Course is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @NotNull(message = "Student is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @NotNull(message = "Rating is required")
    @Min(value = 1, message = "Rating must be at least 1")
    @Max(value = 5, message = "Rating must be at most 5")
    @Column(name = "rating", nullable = false)
    private Integer rating;

    @Size(max = 200, message = "Title must not exceed 200 characters")
    @Column(name = "title", length = 200)
    private String title;

    @NotBlank(message = "Review text is required")
    @Column(name = "review", nullable = false, columnDefinition = "TEXT")
    private String review;

    @Column(name = "is_approved")
    private Boolean isApproved = true;

    @Column(name = "is_featured")
    private Boolean isFeatured = false;

    @PositiveOrZero(message = "Helpful count must be positive or zero")
    @Column(name = "helpful_count")
    private Integer helpfulCount = 0;

    // Constructors
    public CourseReview() {
        super();
    }

    public CourseReview(Course course, User student, Integer rating, String review) {
        this();
        this.course = course;
        this.student = student;
        this.rating = rating;
        this.review = review;
    }

    // Business methods
    public void markAsFeatured() {
        this.isFeatured = true;
    }

    public void unmarkAsFeatured() {
        this.isFeatured = false;
    }

    public void approve() {
        this.isApproved = true;
    }

    public void reject() {
        this.isApproved = false;
    }

    public void incrementHelpfulCount() {
        this.helpfulCount++;
    }

    public boolean isPositiveReview() {
        return rating != null && rating >= 4;
    }

    // Getters and Setters
    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public User getStudent() {
        return student;
    }

    public void setStudent(User student) {
        this.student = student;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getReview() {
        return review;
    }

    public void setReview(String review) {
        this.review = review;
    }

    public Boolean getIsApproved() {
        return isApproved;
    }

    public void setIsApproved(Boolean isApproved) {
        this.isApproved = isApproved;
    }

    public Boolean getIsFeatured() {
        return isFeatured;
    }

    public void setIsFeatured(Boolean isFeatured) {
        this.isFeatured = isFeatured;
    }

    public Integer getHelpfulCount() {
        return helpfulCount;
    }

    public void setHelpfulCount(Integer helpfulCount) {
        this.helpfulCount = helpfulCount;
    }
}
