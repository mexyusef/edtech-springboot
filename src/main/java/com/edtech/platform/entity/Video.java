package com.edtech.platform.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Video entity for the learning platform
 * Represents video content including uploaded files, external URLs, and live streams
 */
@Entity
@Table(name = "videos", indexes = {
    @Index(name = "idx_video_instructor", columnList = "instructor_id"),
    @Index(name = "idx_video_course", columnList = "course_id"),
    @Index(name = "idx_video_status", columnList = "status"),
    @Index(name = "idx_video_created", columnList = "created_at")
})
public class Video extends BaseEntity {

    public enum VideoStatus {
        UPLOADING, PROCESSING, PROCESSED, FAILED, ARCHIVED
    }

    public enum VideoSource {
        UPLOAD, YOUTUBE, VIMEO, EXTERNAL, LIVE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @NotBlank(message = "Title is required")
    @Size(max = 200, message = "Title must not exceed 200 characters")
    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Size(max = 200, message = "Slug must not exceed 200 characters")
    @Column(name = "slug", unique = true, length = 200)
    private String slug;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @NotNull(message = "Instructor is required")
    @Column(name = "instructor_id", nullable = false)
    private String instructorId;

    @Column(name = "course_id")
    private String courseId;

    @Column(name = "lesson_id")
    private String lessonId;

    // Video file and metadata
    @Column(name = "file_path")
    private String filePath;

    @Column(name = "external_url")
    private String externalUrl;

    @Column(name = "youtube_id", length = 20)
    private String youtubeId;

    @Column(name = "vimeo_id", length = 20)
    private String vimeoId;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", length = 20)
    private VideoSource source = VideoSource.UPLOAD;

    // Video properties
    @PositiveOrZero(message = "Duration must be positive or zero")
    @Column(name = "duration_seconds")
    private Integer durationSeconds = 0;

    @PositiveOrZero(message = "File size must be positive or zero")
    @Column(name = "file_size_bytes")
    private Long fileSizeBytes = 0L;

    @PositiveOrZero(message = "Width must be positive or zero")
    @Column(name = "width")
    private Integer width = 0;

    @PositiveOrZero(message = "Height must be positive or zero")
    @Column(name = "height")
    private Integer height = 0;

    @DecimalMin(value = "0.0", message = "FPS must be positive or zero")
    @Column(name = "fps", precision = 5, scale = 2)
    private BigDecimal fps = BigDecimal.ZERO;

    @PositiveOrZero(message = "Bitrate must be positive or zero")
    @Column(name = "bitrate")
    private Integer bitrate = 0;

    @Column(name = "codec", length = 50)
    private String codec;

    @Column(name = "format", length = 10)
    private String format;

    @Column(name = "resolution", length = 20)
    private String resolution;

    // URLs and paths
    @Column(name = "thumbnail_url")
    private String thumbnailUrl;

    @Column(name = "preview_gif_url")
    private String previewGifUrl;

    @Column(name = "stream_url")
    private String streamUrl;

    @Column(name = "download_url")
    private String downloadUrl;

    @Column(name = "captions_url")
    private String captionsUrl;

    // Settings and permissions
    @Column(name = "is_public")
    private Boolean isPublic = true;

    @Column(name = "allow_download")
    private Boolean allowDownload = false;

    @Column(name = "auto_transcribe")
    private Boolean autoTranscribe = true;

    @Column(name = "generate_thumbnail")
    private Boolean generateThumbnail = true;

    @Column(name = "enable_comments")
    private Boolean enableComments = true;

    @Column(name = "enable_likes")
    private Boolean enableLikes = true;

    // Processing and status
    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20)
    private VideoStatus status = VideoStatus.UPLOADING;

    @DecimalMin(value = "0.0", message = "Processing progress must be positive or zero")
    @DecimalMax(value = "100.0", message = "Processing progress must not exceed 100")
    @Column(name = "processing_progress", precision = 5, scale = 2)
    private BigDecimal processingProgress = BigDecimal.ZERO;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    // Analytics
    @PositiveOrZero(message = "View count must be positive or zero")
    @Column(name = "view_count")
    private Long viewCount = 0L;

    @PositiveOrZero(message = "Like count must be positive or zero")
    @Column(name = "like_count")
    private Long likeCount = 0L;

    @PositiveOrZero(message = "Comment count must be positive or zero")
    @Column(name = "comment_count")
    private Long commentCount = 0L;

    @DecimalMin(value = "0.0", message = "Average rating must be positive or zero")
    @DecimalMax(value = "5.0", message = "Average rating must not exceed 5.0")
    @Column(name = "average_rating", precision = 3, scale = 2)
    private BigDecimal averageRating = BigDecimal.ZERO;

    // Content and metadata
    @Column(name = "tags", columnDefinition = "TEXT")
    private String tags; // JSON string

    @Column(name = "transcript", columnDefinition = "TEXT")
    private String transcript;

    @Column(name = "chapters", columnDefinition = "TEXT")
    private String chapters; // JSON string

    @Column(name = "learning_objectives", columnDefinition = "TEXT")
    private String learningObjectives; // JSON string

    // Timestamps
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    // Constructors
    public Video() {
        super();
    }

    public Video(String title, String instructorId) {
        this();
        this.title = title;
        this.instructorId = instructorId;
        this.slug = generateSlug(title);
    }

    // Business methods
    public boolean isProcessed() {
        return status == VideoStatus.PROCESSED;
    }

    public boolean isPublished() {
        return publishedAt != null && isProcessed() && isPublic;
    }

    public boolean canBeDownloaded() {
        return allowDownload && isProcessed();
    }

    public String getDisplayDuration() {
        if (durationSeconds == null || durationSeconds == 0) {
            return "0:00";
        }
        
        int hours = durationSeconds / 3600;
        int minutes = (durationSeconds % 3600) / 60;
        int seconds = durationSeconds % 60;
        
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        } else {
            return String.format("%d:%02d", minutes, seconds);
        }
    }

    public String getFormattedFileSize() {
        if (fileSizeBytes == null || fileSizeBytes == 0) {
            return "0 B";
        }
        
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        int unitIndex = 0;
        double size = fileSizeBytes.doubleValue();
        
        while (size >= 1024 && unitIndex < units.length - 1) {
            size /= 1024;
            unitIndex++;
        }
        
        return String.format("%.1f %s", size, units[unitIndex]);
    }

    private String generateSlug(String title) {
        if (title == null) return null;
        return title.toLowerCase()
                   .replaceAll("[^a-z0-9\\s-]", "")
                   .replaceAll("\\s+", "-")
                   .replaceAll("-+", "-")
                   .replaceAll("^-|-$", "");
    }

    // Getters and Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { 
        this.title = title;
        this.slug = generateSlug(title);
    }

    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getInstructorId() { return instructorId; }
    public void setInstructorId(String instructorId) { this.instructorId = instructorId; }

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }

    public String getLessonId() { return lessonId; }
    public void setLessonId(String lessonId) { this.lessonId = lessonId; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public String getExternalUrl() { return externalUrl; }
    public void setExternalUrl(String externalUrl) { this.externalUrl = externalUrl; }

    public VideoSource getSource() { return source; }
    public void setSource(VideoSource source) { this.source = source; }

    public Integer getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(Integer durationSeconds) { this.durationSeconds = durationSeconds; }

    public Long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(Long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }

    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }

    public String getResolution() { return resolution; }
    public void setResolution(String resolution) { this.resolution = resolution; }

    public Boolean getIsPublic() { return isPublic; }
    public void setIsPublic(Boolean isPublic) { this.isPublic = isPublic; }

    public Boolean getAllowDownload() { return allowDownload; }
    public void setAllowDownload(Boolean allowDownload) { this.allowDownload = allowDownload; }

    public Boolean getAutoTranscribe() { return autoTranscribe; }
    public void setAutoTranscribe(Boolean autoTranscribe) { this.autoTranscribe = autoTranscribe; }

    public VideoStatus getStatus() { return status; }
    public void setStatus(VideoStatus status) { this.status = status; }

    public String getStreamUrl() { return streamUrl; }
    public void setStreamUrl(String streamUrl) { this.streamUrl = streamUrl; }

    public String getThumbnailUrl() { return thumbnailUrl; }
    public void setThumbnailUrl(String thumbnailUrl) { this.thumbnailUrl = thumbnailUrl; }

    public Long getViewCount() { return viewCount; }
    public void setViewCount(Long viewCount) { this.viewCount = viewCount; }

    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
