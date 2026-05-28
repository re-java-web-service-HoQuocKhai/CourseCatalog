package com.re.coursecatalog.controller;

import com.re.coursecatalog.dto.CoursePatchDTO;
import com.re.coursecatalog.dto.CourseRequestDTO;
import com.re.coursecatalog.dto.CourseResponseDTO;
import com.re.coursecatalog.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST Controller xử lý các request cho tài nguyên /api/courses.
 * <p>
 * Các endpoint được triển khai:
 * <ul>
 *   <li>FR-01: GET    /api/courses        – Lấy danh sách khóa học có phân trang</li>
 *   <li>FR-02: GET    /api/courses/{id}   – Lấy chi tiết khóa học theo ID</li>
 *   <li>FR-03: POST   /api/courses        – Thêm mới khóa học</li>
 *   <li>FR-04: PUT    /api/courses/{id}   – Cập nhật toàn bộ khóa học</li>
 *   <li>FR-05: PATCH  /api/courses/{id}   – Cập nhật một phần khóa học</li>
 *   <li>FR-06: DELETE /api/courses/{id}   – Xóa khóa học (kèm xóa ảnh vật lý)</li>
 *   <li>FR-07: POST   /api/courses/{id}/image – Upload ảnh cho khóa học</li>
 *   <li>FR-08: DELETE /api/courses/{id}/image – Xóa ảnh của khóa học</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    /**
     * FR-01 – Lấy danh sách khóa học có phân trang và sắp xếp.
     * <p>
     * Endpoint: GET /api/courses
     * <p>
     * Query Parameters (tất cả đều có giá trị mặc định):
     * <ul>
     *   <li>{@code page}  – Số trang (bắt đầu từ 0), mặc định: 0</li>
     *   <li>{@code size}  – Số bản ghi mỗi trang, mặc định: 10</li>
     *   <li>{@code sort}  – Sắp xếp theo field, ví dụ: sort=price,desc | sort=name,asc</li>
     * </ul>
     * <p>
     * Ví dụ request:
     * <pre>
     *   GET /api/courses
     *   GET /api/courses?page=0&size=5
     *   GET /api/courses?page=0&size=5&sort=price,desc
     *   GET /api/courses?sort=name,asc
     * </pre>
     * <p>
     * Response thành công (200 OK):
     * <pre>
     * {
     *   "content": [ {...}, {...} ],
     *   "pageable": { "pageNumber": 0, "pageSize": 10, ... },
     *   "totalPages": 3,
     *   "totalElements": 25,
     *   "last": false,
     *   "first": true,
     *   ...
     * }
     * </pre>
     * <p>
     * Response lỗi (400 Bad Request): Khi tham số sort không hợp lệ (field không tồn tại).
     *
     * @param pageable Đối tượng Pageable được Spring MVC tự động bind từ query params.
     *                 Mặc định: page=0, size=10, sort by id ASC.
     * @return {@link ResponseEntity} chứa {@link Page} của {@link CourseResponseDTO}
     */
    @GetMapping
    public ResponseEntity<Page<CourseResponseDTO>> getAllCourses(
            @PageableDefault(page = 0, size = 10, sort = "id", direction = Sort.Direction.ASC)
            Pageable pageable) {

        Page<CourseResponseDTO> coursePage = courseService.getAllCourses(pageable);
        return ResponseEntity.ok(coursePage);
    }

    /**
     * FR-02 – Lấy thông tin chi tiết một khóa học theo ID.
     * <p>
     * Endpoint: GET /api/courses/{id}
     * <p>
     * Path Variable:
     * <ul>
     *   <li>{@code id} – Mã định danh của khóa học (kiểu Long)</li>
     * </ul>
     * <p>
     * Ví dụ request:
     * <pre>
     *   GET /api/courses/1
     *   GET /api/courses/999
     * </pre>
     * <p>
     * Response thành công (200 OK):
     * <pre>
     * {
     *   "id": 1,
     *   "name": "Python cho Data Science",
     *   "description": "...",
     *   "price": 299.0,
     *   "imageUrl": null
     * }
     * </pre>
     * <p>
     * Response lỗi (404 Not Found): Khi không tìm thấy khóa học với id tương ứng.
     *
     * @param id ID của khóa học (path variable, kiểu Long)
     * @return {@link ResponseEntity} chứa {@link CourseResponseDTO} nếu tìm thấy
     */
    @GetMapping("/{id}")
    public ResponseEntity<CourseResponseDTO> getCourseById(@PathVariable Long id) {
        CourseResponseDTO dto = courseService.getCourseById(id);
        return ResponseEntity.ok(dto);
    }

    /**
     * FR-03 – Thêm mới một khóa học.
     * <p>
     * Endpoint: POST /api/courses
     * <p>
     * Request Body (JSON, không bao gồm id và imageUrl):
     * <pre>
     * {
     *   "name": "Lập trình Spring Boot nâng cao",
     *   "description": "Xây dựng REST API, bảo mật, upload file",
     *   "price": 299.0
     * }
     * </pre>
     * <p>
     * Response thành công (201 Created) – trả về object khóa học vừa tạo có id:
     * <pre>
     * {
     *   "id": 5,
     *   "name": "Lập trình Spring Boot nâng cao",
     *   "description": "...",
     *   "price": 299.0,
     *   "imageUrl": null
     * }
     * </pre>
     * <p>
     * Response lỗi (400 Bad Request): Khi thiếu field bắt buộc (name)
     * hoặc giá trị không hợp lệ (price ≤ 0).
     *
     * @param dto Request body được vật hóa từ JSON, được validate tự động qua {@code @Valid}
     * @return {@link ResponseEntity} với HTTP 201 Created và body là {@link CourseResponseDTO}
     */
    @PostMapping
    public ResponseEntity<CourseResponseDTO> createCourse(@Valid @RequestBody CourseRequestDTO dto) {
        CourseResponseDTO created = courseService.createCourse(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * FR-04 – Cập nhật toàn bộ thông tin khóa học theo ID.
     * <p>
     * Endpoint: PUT /api/courses/{id}
     * <p>
     * Cập nhật các trường: name, description, price.
     * <b>imageUrl được giữ nguyên</b> – không bị ghi đè bởi endpoint này.
     * <p>
     * Request Body (JSON, không có id và imageUrl):
     * <pre>
     * {
     *   "name": "Lập trình Spring Boot nâng cao",
     *   "description": "Cập nhật mô tả mới",
     *   "price": 350.0
     * }
     * </pre>
     * <p>
     * Response thành công (200 OK) – trả về object khóa học đã cập nhật.
     * Response lỗi (404 Not Found): Nếu không tìm thấy khóa học.
     * Response lỗi (400 Bad Request): Nếu thiếu field bắt buộc hoặc giá trị không hợp lệ.
     *
     * @param id  ID của khóa học cần cập nhật (path variable)
     * @param dto Request body chứa name, description, price mới
     * @return {@link ResponseEntity} với HTTP 200 OK và body là {@link CourseResponseDTO}
     */
    @PutMapping("/{id}")
    public ResponseEntity<CourseResponseDTO> updateCourse(
            @PathVariable Long id,
            @Valid @RequestBody CourseRequestDTO dto) {
        CourseResponseDTO updated = courseService.updateCourse(id, dto);
        return ResponseEntity.ok(updated);
    }

    /**
     * FR-05 – Cập nhật một phần thông tin khóa học theo ID.
     * <p>
     * Endpoint: PATCH /api/courses/{id}
     * <p>
     * Client chỉ cần gửi các field muốn thay đổi, các field không có giữ nguyên.
     * <p>
     * Ví dụ cập nhật chỉ giá:
     * <pre>
     * { "price": 199.0 }
     * </pre>
     * Ví dụ cập nhật chỉ tên:
     * <pre>
     * { "name": "React JS Mastery" }
     * </pre>
     * Ví dụ cập nhật nhiều field:
     * <pre>
     * { "name": "React JS Mastery", "price": 249.0 }
     * </pre>
     * <p>
     * Response thành công (200 OK) – trả về object khóa học sau khi cập nhật.
     * Response lỗi (404 Not Found): Nếu không tìm thấy khóa học.
     *
     * @param id  ID của khóa học cần cập nhật (path variable)
     * @param dto Request body chỉ chứa các field cần thay đổi (không có validation bắt buộc)
     * @return {@link ResponseEntity} với HTTP 200 OK và body là {@link CourseResponseDTO}
     */
    @PatchMapping("/{id}")
    public ResponseEntity<CourseResponseDTO> patchCourse(
            @PathVariable Long id,
            @RequestBody CoursePatchDTO dto) {
        CourseResponseDTO patched = courseService.patchCourse(id, dto);
        return ResponseEntity.ok(patched);
    }

    /**
     * FR-06 – Xóa khóa học theo ID.
     * <p>
     * Endpoint: DELETE /api/courses/{id}
     * <p>
     * Thực hiện xóa:
     * <ol>
     *   <li>Xóa file ảnh vật lý khỏi thư mục uploads/ (nếu có)</li>
     *   <li>Xóa bản ghi khỏi database</li>
     * </ol>
     * API không yêu cầu request body.
     * <p>
     * Response thành công (204 No Content): Xóa thành công, không có body.
     * Response lỗi (404 Not Found): Nếu không tìm thấy khóa học.
     *
     * @param id ID của khóa học cần xóa (path variable)
     * @return {@link ResponseEntity} với HTTP 204 No Content
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCourse(@PathVariable Long id) {
        courseService.deleteCourse(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * FR-07 – Upload ảnh cho khóa học.
     * <p>
     * Endpoint: POST /api/courses/{id}/image
     * <p>
     * API sử dụng Content-Type: multipart/form-data.
     * Cần đính kèm file với tham số tên là "file".
     * <p>
     * Response thành công (200 OK): Trả về CourseResponseDTO đã được cập nhật imageUrl.
     * Response lỗi (400 Bad Request): File sai định dạng, file trống...
     * Response lỗi (404 Not Found): Không tìm thấy khóa học.
     * Response lỗi (500 Internal Server Error): Lỗi trong quá trình lưu file.
     *
     * @param id   ID của khóa học
     * @param file File ảnh được upload
     * @return {@link ResponseEntity} với HTTP 200 OK và body là {@link CourseResponseDTO}
     */
    @PostMapping(value = "/{id}/image", consumes = "multipart/form-data")
    public ResponseEntity<CourseResponseDTO> uploadCourseImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        CourseResponseDTO updated = courseService.uploadCourseImage(id, file);
        return ResponseEntity.ok(updated);
    }

    /**
     * FR-08 – Xóa ảnh của khóa học.
     * <p>
     * Endpoint: DELETE /api/courses/{id}/image
     * <p>
     * Xóa ảnh vật lý và gán imageUrl = null trong database.
     * <p>
     * Response thành công (204 No Content): Không có body.
     * Response lỗi (404 Not Found): Nếu không tìm thấy khóa học, hoặc khóa học chưa có ảnh.
     *
     * @param id ID của khóa học cần xóa ảnh
     * @return {@link ResponseEntity} với HTTP 204 No Content
     */
    @DeleteMapping("/{id}/image")
    public ResponseEntity<Void> deleteCourseImage(@PathVariable Long id) {
        courseService.deleteCourseImage(id);
        return ResponseEntity.noContent().build();
    }
}
