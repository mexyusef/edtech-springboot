package com.edtech.platform.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/videos")
@Tag(name = "Video Management", description = "Video upload, processing, and streaming operations")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:8080"})
public class VideoController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    @Value("${file.max-size:2147483648}") // 2GB
    private long maxFileSize;

    @GetMapping
    @Operation(summary = "Get all videos", description = "Retrieve all videos with optional filtering")
    public ResponseEntity<Map<String, Object>> getAllVideos(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String courseId,
            @RequestParam(required = false) String status) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            StringBuilder sql = new StringBuilder("""
                SELECT v.*, u.username as instructor_name, u.first_name, u.last_name
                FROM videos v 
                LEFT JOIN users u ON v.instructor_id = u.id 
                WHERE 1=1
                """);
            
            List<Object> params = new ArrayList<>();
            
            if (search != null && !search.trim().isEmpty()) {
                sql.append(" AND (v.title LIKE ? OR v.description LIKE ?)");
                params.add("%" + search + "%");
                params.add("%" + search + "%");
            }
            
            if (courseId != null && !courseId.trim().isEmpty()) {
                sql.append(" AND v.course_id = ?");
                params.add(courseId);
            }
            
            if (status != null && !status.trim().isEmpty()) {
                sql.append(" AND v.status = ?");
                params.add(status);
            }
            
            sql.append(" ORDER BY v.created_at DESC LIMIT ? OFFSET ?");
            params.add(size);
            params.add(page * size);
            
            List<Map<String, Object>> videos = jdbcTemplate.queryForList(sql.toString(), params.toArray());
            
            // Get total count
            String countSql = "SELECT COUNT(*) FROM videos v WHERE 1=1";
            if (search != null && !search.trim().isEmpty()) {
                countSql += " AND (v.title LIKE ? OR v.description LIKE ?)";
            }
            if (courseId != null && !courseId.trim().isEmpty()) {
                countSql += " AND v.course_id = ?";
            }
            if (status != null && !status.trim().isEmpty()) {
                countSql += " AND v.status = ?";
            }
            
            List<Object> countParams = new ArrayList<>();
            if (search != null && !search.trim().isEmpty()) {
                countParams.add("%" + search + "%");
                countParams.add("%" + search + "%");
            }
            if (courseId != null && !courseId.trim().isEmpty()) {
                countParams.add(courseId);
            }
            if (status != null && !status.trim().isEmpty()) {
                countParams.add(status);
            }
            
            int totalCount = jdbcTemplate.queryForObject(countSql, countParams.toArray(), Integer.class);
            
            response.put("videos", videos);
            response.put("totalCount", totalCount);
            response.put("page", page);
            response.put("size", size);
            response.put("totalPages", (int) Math.ceil((double) totalCount / size));
            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to retrieve videos: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    @PostMapping("/upload")
    @Operation(summary = "Initiate video upload", description = "Create video record and get upload URL")
    public ResponseEntity<Map<String, Object>> initiateVideoUpload(
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String courseId,
            @RequestParam(required = false) String tags,
            @RequestParam(defaultValue = "true") boolean isPublic,
            @RequestParam(defaultValue = "false") boolean allowDownload,
            @RequestParam(defaultValue = "true") boolean autoTranscribe) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            String videoId = UUID.randomUUID().toString();
            String uploadToken = UUID.randomUUID().toString();
            
            // Create video record
            String sql = """
                INSERT INTO videos (id, title, description, course_id, instructor_id, is_public, 
                                  allow_download, auto_transcribe, tags, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'uploading', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """;
            
            jdbcTemplate.update(sql, videoId, title, description, courseId, 
                              "instructor_1", // Mock instructor ID
                              isPublic, allowDownload, autoTranscribe, tags);
            
            response.put("video_id", videoId);
            response.put("upload_url", "/api/v1/videos/" + videoId + "/upload-file");
            response.put("upload_token", uploadToken);
            response.put("expires_at", LocalDateTime.now().plusHours(1));
            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to initiate upload: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{videoId}/upload-file")
    @Operation(summary = "Upload video file", description = "Upload the actual video file")
    public ResponseEntity<Map<String, Object>> uploadVideoFile(
            @PathVariable String videoId,
            @RequestParam("file") MultipartFile file) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Validate file
            if (file.isEmpty()) {
                response.put("status", "error");
                response.put("message", "File is empty");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (file.getSize() > maxFileSize) {
                response.put("status", "error");
                response.put("message", "File size exceeds maximum limit of 2GB");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Validate file type
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("video/")) {
                response.put("status", "error");
                response.put("message", "Invalid file type. Only video files are allowed");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Create upload directory
            Path uploadPath = Paths.get(uploadDir, "videos");
            Files.createDirectories(uploadPath);
            
            // Save file
            String originalFilename = file.getOriginalFilename();
            String fileExtension = originalFilename != null ? 
                originalFilename.substring(originalFilename.lastIndexOf('.')) : ".mp4";
            String filename = videoId + fileExtension;
            Path filePath = uploadPath.resolve(filename);
            
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            
            // Update video record
            String updateSql = """
                UPDATE videos SET 
                    file_path = ?, 
                    file_size_bytes = ?, 
                    format = ?, 
                    status = 'processing',
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
            
            jdbcTemplate.update(updateSql, filePath.toString(), file.getSize(), 
                              fileExtension.substring(1), videoId);
            
            // Simulate processing completion (in real app, this would be async)
            String processSql = """
                UPDATE videos SET 
                    status = 'processed',
                    stream_url = ?,
                    thumbnail_url = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
            
            jdbcTemplate.update(processSql, 
                              "/api/v1/videos/" + videoId + "/stream",
                              "/api/v1/videos/" + videoId + "/thumbnail",
                              videoId);
            
            response.put("message", "Video uploaded successfully");
            response.put("video_id", videoId);
            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to upload file: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{videoId}")
    @Operation(summary = "Get video details", description = "Retrieve detailed information about a specific video")
    public ResponseEntity<Map<String, Object>> getVideo(@PathVariable String videoId) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String sql = """
                SELECT v.*, u.username as instructor_name, u.first_name, u.last_name
                FROM videos v 
                LEFT JOIN users u ON v.instructor_id = u.id 
                WHERE v.id = ?
                """;
            
            List<Map<String, Object>> videos = jdbcTemplate.queryForList(sql, videoId);
            
            if (videos.isEmpty()) {
                response.put("status", "error");
                response.put("message", "Video not found");
                return ResponseEntity.notFound().build();
            }
            
            response.put("video", videos.get(0));
            response.put("status", "success");
            response.put("timestamp", LocalDateTime.now());
            
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", "Failed to retrieve video: " + e.getMessage());
            response.put("timestamp", LocalDateTime.now());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{videoId}/stream")
    @Operation(summary = "Stream video", description = "Stream video content")
    public ResponseEntity<Resource> streamVideo(@PathVariable String videoId) {
        try {
            // Get video file path from database
            String sql = "SELECT file_path FROM videos WHERE id = ? AND status = 'processed'";
            List<Map<String, Object>> results = jdbcTemplate.queryForList(sql, videoId);
            
            if (results.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            
            String filePath = (String) results.get(0).get("file_path");
            Path path = Paths.get(filePath);
            Resource resource = new UrlResource(path.toUri());
            
            if (resource.exists() && resource.isReadable()) {
                return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("video/mp4"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + videoId + ".mp4\"")
                    .body(resource);
            } else {
                return ResponseEntity.notFound().build();
            }
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
