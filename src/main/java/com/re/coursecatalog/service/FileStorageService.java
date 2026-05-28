package com.re.coursecatalog.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Service xử lý các thao tác liên quan đến file ảnh trên hệ thống.
 * <p>
 * Được sử dụng trong:
 * <ul>
 *   <li>FR-06: Xóa file ảnh khi xóa khóa học</li>
 *   <li>FR-07: Lưu file ảnh upload lên cho khóa học</li>
 *   <li>FR-08: Xóa file ảnh của khóa học</li>
 * </ul>
 * <p>
 * Thư mục lưu file được cấu hình qua {@code file.upload-dir} trong application.properties.
 * Mặc định: {@code ./uploads}
 */
@Service
public class FileStorageService {

    private final Path uploadDir;

    /**
     * Khởi tạo FileStorageService và tạo thư mục upload nếu chưa tồn tại.
     *
     * @param uploadDirPath Đường dẫn thư mục upload, inject từ application.properties
     */
    public FileStorageService(@Value("${file.upload-dir:./uploads}") String uploadDirPath) {
        this.uploadDir = Paths.get(uploadDirPath).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadDir);
        } catch (IOException e) {
            throw new RuntimeException("Không thể tạo thư mục upload: " + this.uploadDir, e);
        }
    }

    /**
     * Lưu file ảnh vào thư mục upload với tên file duy nhất (UUID).
     * <p>
     * Giữ nguyên phần mở rộng gốc của file (jpg, jpeg, png).
     * Dùng cho FR-07 – Upload ảnh khóa học.
     *
     * @param file MultipartFile nhận từ request
     * @return Đường dẫn tương đối dạng {@code /uploads/uuid.ext} để lưu vào database
     * @throws IOException nếu xảy ra lỗi khi ghi file
     */
    public String saveFile(MultipartFile file) throws IOException {
        // Lấy phần mở rộng từ tên file gốc (vd: .jpg, .png)
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }

        // Tạo tên file duy nhất bằng UUID để tránh trùng lặp
        String uniqueFilename = UUID.randomUUID().toString() + extension;
        Path targetPath = this.uploadDir.resolve(uniqueFilename);

        // Ghi file vào thư mục (ghi đè nếu trùng – thực tế UUID đảm bảo không trùng)
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        // Trả về đường dẫn tương đối để lưu vào cột imageUrl trong database
        return "/uploads/" + uniqueFilename;
    }

    /**
     * Xóa file ảnh vật lý khỏi thư mục upload dựa vào imageUrl.
     * <p>
     * Dùng cho FR-06 (xóa khóa học) và FR-07 (thay ảnh mới – xóa ảnh cũ trước),
     * FR-08 (xóa ảnh của khóa học).
     * <p>
     * Không throw exception nếu file không tồn tại (silent delete).
     *
     * @param imageUrl Đường dẫn tương đối lưu trong database, dạng {@code /uploads/uuid.ext}
     *                 Nếu null hoặc rỗng thì bỏ qua.
     */
    public void deleteFile(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return;
        }

        try {
            // Lấy tên file từ đường dẫn (vd: /uploads/uuid.jpg → uuid.jpg)
            String filename = Paths.get(imageUrl).getFileName().toString();
            Path filePath = this.uploadDir.resolve(filename).normalize();

            // Chỉ xóa nếu file thực sự tồn tại
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            // Log lỗi nhưng không throw – không để việc xóa file ảnh ảnh hưởng tới luồng chính
            System.err.println("Cảnh báo: Không thể xóa file ảnh: " + imageUrl + " – " + e.getMessage());
        }
    }

    /**
     * Kiểm tra xem file ảnh có phải định dạng cho phép không (jpg, jpeg, png).
     * Dùng cho FR-07 trước khi lưu file.
     *
     * @param file MultipartFile cần kiểm tra
     * @return {@code true} nếu file hợp lệ, {@code false} nếu sai định dạng
     */
    public boolean isValidImageFile(MultipartFile file) {
        String contentType = file.getContentType();
        return contentType != null && (
                contentType.equals("image/jpeg") ||
                contentType.equals("image/jpg") ||
                contentType.equals("image/png")
        );
    }
}
