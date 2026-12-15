package poly.duantn.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import poly.duantn.dto.ApiResponse;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.exception.BadRequestException;
import poly.duantn.security.RequirePermission;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * REST Controller tải lên tệp ảnh (chụp màn hình chuyển khoản / biên lai giao hàng)
 * URL: POST /api/v1/files/upload
 */
@RestController
@RequestMapping("/api/v1/files")
@Slf4j
public class FileUploadController {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_FOLDERS = Set.of("receipts", "products", "general");
    private static final long MAX_IMAGE_SIZE_BYTES = 2L * 1024 * 1024; // 2MB

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @PostMapping("/upload")
    @RequirePermission(PermissionCode.FILE_UPLOAD)
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", defaultValue = "receipts") String folder
    ) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Vui lòng chọn tệp ảnh để tải lên");
        }

        if (file.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new BadRequestException("Ảnh tải lên không được vượt quá 2MB");
        }

        String safeFolder = ALLOWED_FOLDERS.contains(folder) ? folder : "receipts";
        String originalFilename = file.getOriginalFilename();
        String extension = extractExtension(originalFilename);

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("Chỉ hỗ trợ định dạng ảnh JPG, JPEG, PNG hoặc WEBP");
        }

        String storedFilename = UUID.randomUUID() + "." + extension;
        Path targetDir = Paths.get(uploadDir, safeFolder).toAbsolutePath().normalize();

        try {
            Files.createDirectories(targetDir);
            Path targetPath = targetDir.resolve(storedFilename).normalize();
            if (!targetPath.startsWith(targetDir)) {
                throw new BadRequestException("Đường dẫn tệp không hợp lệ");
            }
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            log.error("Lỗi khi lưu tệp tải lên: {}", ex.getMessage(), ex);
            throw new BadRequestException("Không thể lưu tệp ảnh lên máy chủ");
        }

        String publicUrl = "/uploads/" + safeFolder + "/" + storedFilename;
        log.info("Đã tải lên ảnh thành công: {}", publicUrl);

        Map<String, String> result = Map.of(
                "url", publicUrl,
                "filename", storedFilename
        );
        return ResponseEntity.ok(ApiResponse.ok(result, "Tải lên ảnh thành công"));
    }

    private String extractExtension(String filename) {
        if (filename == null) return "";
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == filename.length() - 1) return "";
        return filename.substring(dotIndex + 1).trim().toLowerCase();
    }
}
