package com.re.coursecatalog.dto;

/**
 * DTO dùng cho Request Body của API PATCH /api/courses/{id} (FR-05).
 * <p>
 * Khác với {@link CourseRequestDTO} (dùng cho POST/PUT), tất cả các field ở đây
 * đều là <b>tùy chọn</b> (nullable). Client chỉ cần gửi các field muốn cập nhật.
 * Các field không được gửi (null) sẽ giữ nguyên giá trị cũ trong database.
 * <p>
 * Ví dụ request body hợp lệ:
 * <pre>
 * { "price": 199.0 }
 * </pre>
 * hoặc:
 * <pre>
 * { "name": "React JS Mastery" }
 * </pre>
 * hoặc cập nhật nhiều field cùng lúc:
 * <pre>
 * { "name": "React JS Mastery", "price": 249.0 }
 * </pre>
 */
public class CoursePatchDTO {

    // Tất cả field đều nullable – không dùng @NotBlank hay @Positive
    // vì client chỉ gửi những field cần thay đổi

    private String name;
    private String description;
    private Double price;

    // ============ Constructors ============

    public CoursePatchDTO() {
    }

    // ============ Getters & Setters ============

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Double getPrice() {
        return price;
    }

    public void setPrice(Double price) {
        this.price = price;
    }
}
