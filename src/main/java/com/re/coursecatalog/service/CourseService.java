package com.re.coursecatalog.service;

import com.re.coursecatalog.dto.CoursePatchDTO;
import com.re.coursecatalog.dto.CourseRequestDTO;
import com.re.coursecatalog.dto.CourseResponseDTO;
import com.re.coursecatalog.entity.Course;
import com.re.coursecatalog.exception.CourseNotFoundException;
import com.re.coursecatalog.repository.CourseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Service xử lý business logic cho tài nguyên Course.
 * <p>
 * Hỗ trợ các chức năng:
 * - FR-01: Lấy danh sách khóa học với phân trang và sắp xếp
 * - FR-02: Lấy thông tin chi tiết một khóa học theo ID
 * - FR-03: Thêm mới một khóa học
 * - FR-04: Cập nhật toàn bộ khóa học theo ID
 * - FR-05: Cập nhật một phần khóa học theo ID
 * - FR-06: Xóa khóa học (kèm xóa file ảnh vật lý)
 * - FR-07: Upload ảnh cho khóa học
 * - FR-08: Xóa ảnh của khóa học
 */
@Service
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;
    private final FileStorageService fileStorageService;

    public CourseService(CourseRepository courseRepository,
                         FileStorageService fileStorageService) {
        this.courseRepository = courseRepository;
        this.fileStorageService = fileStorageService;
    }

    /**
     * FR-01 – Lấy danh sách khóa học có phân trang và sắp xếp.
     * <p>
     * Sử dụng Spring Data Pageable để truyền thông tin page, size, sort
     * xuống database qua JPA/Hibernate (LIMIT + OFFSET + ORDER BY).
     *
     * @param pageable Đối tượng Pageable chứa page index, page size và sort order.
     *                 Được tạo tự động bởi Spring MVC từ query params:
     *                 ?page=0&size=10&sort=price,desc
     * @return Page<CourseResponseDTO> – trang kết quả chứa danh sách DTO và metadata phân trang
     */
    public Page<CourseResponseDTO> getAllCourses(Pageable pageable) {
        // Lấy Page<Course> từ database
        Page<Course> coursePage = courseRepository.findAll(pageable);

        // Chuyển đổi từng Course entity thành CourseResponseDTO
        return coursePage.map(CourseResponseDTO::fromEntity);
    }

    /**
     * FR-02 – Lấy thông tin chi tiết một khóa học theo ID.
     * <p>
     * Tìm kiếm khóa học trong database theo khóa chính (id).
     * Nếu không tìm thấy → ném {@link CourseNotFoundException} (→ HTTP 404).
     *
     * @param id ID của khóa học cần tìm (kiểu Long, truyền qua path variable)
     * @return {@link CourseResponseDTO} chứa thông tin chi tiết của khóa học
     * @throws CourseNotFoundException nếu không tìm thấy khóa học với id tương ứng
     */
    public CourseResponseDTO getCourseById(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException(id));
        return CourseResponseDTO.fromEntity(course);
    }

    /**
     * FR-03 – Thêm mới một khóa học.
     * <p>
     * Nhận {@link CourseRequestDTO} từ request body (JSON), ánh xạ sang entity
     * {@link Course}, lưu vào database và trả về {@link CourseResponseDTO} với id
     * đã được sinh tự động.
     * <p>
     * Lưu ý: imageUrl được để null khi tạo mới – sẽ cập nhật qua FR-07 (upload ảnh).
     * Annotation {@code @Transactional} ghi đè readOnly=true ở class level để cho phép ghi.
     *
     * @param dto DTO chứa name, description, price (không có id, không có imageUrl)
     * @return {@link CourseResponseDTO} của bản ghi vừa tạo, bao gồm id tự tăng
     */
    @Transactional
    public CourseResponseDTO createCourse(CourseRequestDTO dto) {
        // Ánh xạ DTO sang entity (imageUrl = null vì chưa upload)
        Course course = new Course(
                dto.getName(),
                dto.getDescription(),
                dto.getPrice(),
                null
        );

        // Lưu vào database → Hibernate tự sinh id
        Course saved = courseRepository.save(course);

        // Trả về DTO với id đã được sinh
        return CourseResponseDTO.fromEntity(saved);
    }

    /**
     * FR-04 – Cập nhật toàn bộ thông tin khóa học theo ID.
     * <p>
     * Cập nhật các trường: name, description, price.
     * <b>Giữ nguyên imageUrl cũ</b> (không ghi đè dù client có gửi hay không).
     * Nếu không tìm thấy khóa học → ném {@link CourseNotFoundException} (→ HTTP 404).
     *
     * @param id  ID của khóa học cần cập nhật (path variable)
     * @param dto DTO chứa name, description, price mới
     * @return {@link CourseResponseDTO} sau khi cập nhật thành công
     * @throws CourseNotFoundException nếu không tìm thấy khóa học
     */
    @Transactional
    public CourseResponseDTO updateCourse(Long id, CourseRequestDTO dto) {
        // Kiểm tra khóa học tồn tại, nếu không → 404
        Course existing = courseRepository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException(id));

        // Cập nhật các field được phép (không đụng vào imageUrl)
        existing.setName(dto.getName());
        existing.setDescription(dto.getDescription());
        existing.setPrice(dto.getPrice());
        // existing.getImageUrl() giữ nguyên – không đổi

        // Lưu lại (Hibernate dirty-checking tự động phát hiện thay đổi và sinh UPDATE SQL)
        Course updated = courseRepository.save(existing);

        return CourseResponseDTO.fromEntity(updated);
    }

    /**
     * FR-05 – Cập nhật một phần thông tin khóa học theo ID.
     * <p>
     * Chỉ cập nhật các field <b>không null</b> trong {@link CoursePatchDTO}.
     * Các field null được giữ nguyên giá trị cũ trong database.
     * imageUrl luôn được giữ nguyên (không thuộc scope của PATCH này).
     * Nếu không tìm thấy khóa học → ném {@link CourseNotFoundException} (→ HTTP 404).
     *
     * @param id  ID của khóa học cần cập nhật (path variable)
     * @param dto DTO chỉ chứa các field cần thay đổi (null = không đổi)
     * @return {@link CourseResponseDTO} sau khi cập nhật thành công
     * @throws CourseNotFoundException nếu không tìm thấy khóa học
     */
    @Transactional
    public CourseResponseDTO patchCourse(Long id, CoursePatchDTO dto) {
        // Kiểm tra khóa học tồn tại, nếu không → 404
        Course existing = courseRepository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException(id));

        // Chỉ cập nhật field nếu client có gửi (không null)
        if (dto.getName() != null && !dto.getName().isBlank()) {
            existing.setName(dto.getName());
        }
        if (dto.getDescription() != null) {
            existing.setDescription(dto.getDescription());
        }
        if (dto.getPrice() != null && dto.getPrice() > 0) {
            existing.setPrice(dto.getPrice());
        }
        // imageUrl luôn giữ nguyên – chỉ FR-07/FR-08 được đụng vào

        Course updated = courseRepository.save(existing);
        return CourseResponseDTO.fromEntity(updated);
    }

    /**
     * FR-06 – Xóa khóa học theo ID.
     * <p>
     * Trước khi xóa bản ghi trong database, hệ thống
     * <b>xóa file ảnh vật lý</b> khỏi thư mục uploads/ nếu khóa học có ảnh.
     * Nếu không tìm thấy khóa học → ném {@link CourseNotFoundException} (→ HTTP 404).
     *
     * @param id ID của khóa học cần xóa (path variable)
     * @throws CourseNotFoundException nếu không tìm thấy khóa học
     */
    @Transactional
    public void deleteCourse(Long id) {
        // Kiểm tra khóa học tồn tại, nếu không → 404
        Course existing = courseRepository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException(id));

        // Xóa file ảnh vật lý trước (nếu có)
        if (existing.getImageUrl() != null) {
            fileStorageService.deleteFile(existing.getImageUrl());
        }

        // Xóa bản ghi khỏi database
        courseRepository.deleteById(id);
    }

    /**
     * FR-07 – Upload ảnh cho khóa học.
     * <p>
     * Validate định dạng file ảnh (jpg, jpeg, png). 
     * Nếu không hợp lệ → ném {@link IllegalArgumentException} (→ HTTP 400).
     * Tìm khóa học theo ID, nếu không thấy → ném {@link CourseNotFoundException} (→ HTTP 404).
     * Lưu file ảnh mới và xóa file ảnh cũ (nếu có).
     * Nếu lỗi lưu file → ném {@link RuntimeException} (→ HTTP 500).
     * 
     * @param id   ID của khóa học (path variable)
     * @param file File upload (multipart/form-data)
     * @return {@link CourseResponseDTO} sau khi cập nhật imageUrl
     */
    @Transactional
    public CourseResponseDTO uploadCourseImage(Long id, MultipartFile file) {
        // Validate file
        if (!fileStorageService.isValidImageFile(file)) {
            throw new IllegalArgumentException("File không hợp lệ. Chỉ chấp nhận ảnh (jpg, jpeg, png).");
        }

        // Kiểm tra tồn tại khóa học
        Course existing = courseRepository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException(id));

        try {
            // Xóa file cũ (nếu có)
            if (existing.getImageUrl() != null) {
                fileStorageService.deleteFile(existing.getImageUrl());
            }

            // Lưu file mới
            String newImageUrl = fileStorageService.saveFile(file);
            existing.setImageUrl(newImageUrl);

            Course updated = courseRepository.save(existing);
            return CourseResponseDTO.fromEntity(updated);
        } catch (IOException e) {
            throw new RuntimeException("Lỗi trong quá trình lưu file ảnh: " + e.getMessage(), e);
        }
    }

    /**
     * FR-08 – Xóa ảnh của khóa học theo ID.
     * <p>
     * Xóa file ảnh vật lý và set imageUrl = null.
     * Nếu không tìm thấy khóa học hoặc khóa học chưa có ảnh → ném {@link CourseNotFoundException} (→ HTTP 404).
     *
     * @param id ID của khóa học
     */
    @Transactional
    public void deleteCourseImage(Long id) {
        Course existing = courseRepository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException(id));

        if (existing.getImageUrl() == null) {
            // Ném 404 nếu khóa học chưa có ảnh, khớp với yêu cầu SRS
            throw new CourseNotFoundException("Khóa học không có ảnh để xóa");
        }

        // Xóa file vật lý
        fileStorageService.deleteFile(existing.getImageUrl());
        
        // Cập nhật database
        existing.setImageUrl(null);
        courseRepository.save(existing);
    }
}
