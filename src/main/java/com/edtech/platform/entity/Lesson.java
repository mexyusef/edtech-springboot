package com.edtech.platform.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Lesson entity representing individual lessons within courses
 */
@Entity
@Table(name = "lessons", indexes = {
    @Index(name = "idx_lesson_course", columnList = "course_id"),
    @Index(name = "idx_lesson_slug", columnList = "slug"),
    @Index(name = "idx_lesson_type", columnList = "lesson_type")
})
public class Lesson extends BaseEntity {

    @NotNull(message = "Course is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @NotBlank(message = "Lesson title is required")
    @Size(max = 200, message = "Title must not exceed 200 characters")
    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @NotBlank(message = "Lesson slug is required")
    @Size(max = 200, message = "Slug must not exceed 200 characters")
    @Column(name = "slug", nullable = false, length = 200)
    private String slug;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "lesson_type", nullable = false, length = 20)
    private LessonType lessonType = LessonType.VIDEO;

    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    @Column(name = "video_url")
    private String videoUrl;

    @PositiveOrZero(message = "Video duration must be positive or zero")
    @Column(name = "video_duration")
    private Integer videoDuration = 0; // in seconds

    @PositiveOrZero(message = "Duration must be positive or zero")
    @Column(name = "duration_minutes")
    private Integer durationMinutes = 0;

    @Column(name = "resources", columnDefinition = "TEXT")
    private String resources; // JSON string

    @Column(name = "is_preview")
    private Boolean isPreview = false;

    @Column(name = "is_published")
    private Boolean isPublished = true;

    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    // Constructors
    public Lesson() {
        super();
    }

    public Lesson(Course course, String title, String slug, LessonType lessonType) {
        this();
        this.course = course;
        this.title = title;
        this.slug = slug;
        this.lessonType = lessonType;
    }

    // Business methods
    public boolean isVideoLesson() {
        return lessonType == LessonType.VIDEO;
    }

    public boolean isQuizLesson() {
        return lessonType == LessonType.QUIZ;
    }

    public String getDurationFormatted() {
        if (videoDuration != null && videoDuration > 0) {
            int hours = videoDuration / 3600;
            int minutes = (videoDuration % 3600) / 60;
            int seconds = videoDuration % 60;
            
            if (hours > 0) {
                return String.format("%02d:%02d:%02d", hours, minutes, seconds);
            } else {
                return String.format("%02d:%02d", minutes, seconds);
            }
        }
        return "00:00";
    }

    // Getters and Setters
    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LessonType getLessonType() {
        return lessonType;
    }

    public void setLessonType(LessonType lessonType) {
        this.lessonType = lessonType;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getVideoUrl() {
        return videoUrl;
    }

    public void setVideoUrl(String videoUrl) {
        this.videoUrl = videoUrl;
    }

    public Integer getVideoDuration() {
        return videoDuration;
    }

    public void setVideoDuration(Integer videoDuration) {
        this.videoDuration = videoDuration;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public String getResources() {
        return resources;
    }

    public void setResources(String resources) {
        this.resources = resources;
    }

    public Boolean getIsPreview() {
        return isPreview;
    }

    public void setIsPreview(Boolean isPreview) {
        this.isPreview = isPreview;
    }

    public Boolean getIsPublished() {
        return isPublished;
    }

    public void setIsPublished(Boolean isPublished) {
        this.isPublished = isPublished;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    // Lesson types enum
    public enum LessonType {
        VIDEO,
        TEXT,
        QUIZ,
        ASSIGNMENT,
        LIVE,
        RESOURCE
    }
}
