package com.re.coursecatalog.exception;

/**
 * Custom exception được throw khi không tìm thấy khóa học theo ID.
 * <p>
 * Sử dụng trong:
 * <ul>
 *   <li>FR-02: GET /api/courses/{id} – Trả về 404 nếu không tìm thấy</li>
 *   <li>FR-04: PUT /api/courses/{id} – Trả về 404 nếu không tìm thấy</li>
 *   <li>FR-05: PATCH /api/courses/{id} – Trả về 404 nếu không tìm thấy</li>
 *   <li>FR-06: DELETE /api/courses/{id} – Trả về 404 nếu không tìm thấy</li>
 *   <li>FR-07: UPLOAD ảnh – Trả về 404 nếu không tìm thấy khóa học</li>
 *   <li>FR-08: DELETE ảnh – Trả về 404 nếu không tìm thấy hoặc không có ảnh</li>
 * </ul>
 * <p>
 * Được xử lý bởi {@link GlobalExceptionHandler#handleCourseNotFound(CourseNotFoundException)}.
 */
public class CourseNotFoundException extends RuntimeException {

    public CourseNotFoundException(Long id) {
        super("Không tìm thấy khóa học với ID: " + id);
    }

    public CourseNotFoundException(String message) {
        super(message);
    }
}
