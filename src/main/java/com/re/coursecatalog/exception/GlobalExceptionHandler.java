package com.re.coursecatalog.exception;

import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Global Exception Handler xử lý tất cả các ngoại lệ trong ứng dụng.
 * <p>
 * Đảm bảo response lỗi luôn ở định dạng JSON chuẩn với thông tin rõ ràng.
 * <p>
 * Xử lý các trường hợp theo SRS:
 * <ul>
 *   <li>400 Bad Request – Validation lỗi (thiếu field, sai kiểu dữ liệu)</li>
 *   <li>400 Bad Request – Sort field không hợp lệ (FR-01)</li>
 *   <li>500 Internal Server Error – Lỗi không xác định</li>
 * </ul>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Xử lý lỗi validation của @Valid / @Validated trên request body.
     * Áp dụng cho FR-03 (POST), FR-04 (PUT).
     * HTTP 400 Bad Request.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationException(
            MethodArgumentNotValidException ex) {

        String errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .collect(Collectors.joining(", "));

        return buildErrorResponse(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ: " + errors);
    }

    /**
     * Xử lý lỗi khi tham số sort chứa field không tồn tại trong entity.
     * Áp dụng cho FR-01 (GET /api/courses?sort=invalidField,asc).
     * HTTP 400 Bad Request.
     */
    @ExceptionHandler(InvalidDataAccessApiUsageException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidSortField(
            InvalidDataAccessApiUsageException ex) {

        return buildErrorResponse(HttpStatus.BAD_REQUEST,
                "Tham số sắp xếp không hợp lệ. Các field hợp lệ: id, name, description, price, imageUrl");
    }

    /**
     * Xử lý lỗi khi tham số path variable sai kiểu (VD: /api/courses/abc).
     * HTTP 400 Bad Request.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex) {

        return buildErrorResponse(HttpStatus.BAD_REQUEST,
                "Tham số '" + ex.getName() + "' không hợp lệ. Kiểu dữ liệu yêu cầu: " +
                        (ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "không xác định"));
    }

    /**
     * Xử lý lỗi tài nguyên không tìm thấy (CourseNotFoundException).
     * HTTP 404 Not Found.
     */
    @ExceptionHandler(CourseNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleCourseNotFound(CourseNotFoundException ex) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Xử lý lỗi file không hợp lệ (hoặc các lỗi argument khác).
     * Áp dụng cho FR-07 khi upload file sai định dạng.
     * HTTP 400 Bad Request.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * Xử lý tất cả các exception không được xử lý cụ thể.
     * HTTP 500 Internal Server Error.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneralException(Exception ex) {
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR,
                "Lỗi hệ thống: " + ex.getMessage());
    }

    /**
     * Helper method tạo cấu trúc response lỗi chuẩn.
     *
     * @param status  HTTP Status Code
     * @param message Thông báo lỗi
     * @return ResponseEntity với body JSON
     */
    private ResponseEntity<Map<String, Object>> buildErrorResponse(HttpStatus status, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}
