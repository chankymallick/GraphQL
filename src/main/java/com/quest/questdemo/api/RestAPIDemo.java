package com.quest.questdemo.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.quest.questdemo.helper.AppHelper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class RestAPIDemo {
    
    private static final String UPLOAD_DIR = "C:/SpringDemoApp/";
    
    @GetMapping("/hello")
    public ResponseEntity<Map<String, String>> hello() {
        Map<String, String> response = new HashMap<>();
        response.put("message", "Hello from API!");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "ok");
        response.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/uploadImage")
    public ResponseEntity<Map<String, Object>> uploadImage(@RequestParam("file") MultipartFile file) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Validate file
            if (file.isEmpty()) {
                response.put("error", "File is empty");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Check file type
            String contentType = file.getContentType();
            if (contentType == null || (!contentType.equals("image/png") && !contentType.equals("image/jpeg") && !contentType.equals("image/jpg"))) {
                response.put("error", "Only PNG and JPEG images are allowed");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Create upload directory if it doesn't exist
            Path uploadPath = Paths.get(UPLOAD_DIR);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            // Generate unique filename
            String originalFilename = file.getOriginalFilename();
            String fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            String uniqueFilename = UUID.randomUUID().toString() + fileExtension;
            
            // Determine image format for compression
            String format = contentType.equals("image/png") ? "png" : "jpeg";
            
            // Compress the image using AppHelper
            byte[] compressedImageData = AppHelper.compressImage(file, format);
            long originalSize = file.getSize();
            long compressedSize = compressedImageData.length;
            
            // Save compressed file
            Path filePath = uploadPath.resolve(uniqueFilename);
            Files.write(filePath, compressedImageData);
            
            // Return success response
            response.put("success", true);
            response.put("message", "Image uploaded and compressed successfully");
            response.put("filename", uniqueFilename);
            response.put("originalName", originalFilename);
            response.put("originalSize", originalSize);
            response.put("compressedSize", compressedSize);
            response.put("compressionRatio", String.format("%.2f%%", ((double)(originalSize - compressedSize) / originalSize) * 100));
            response.put("contentType", contentType);
            response.put("uploadPath", filePath.toString());
            
            return ResponseEntity.ok(response);
            
        } catch (IOException e) {
            response.put("error", "Failed to upload image: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}

