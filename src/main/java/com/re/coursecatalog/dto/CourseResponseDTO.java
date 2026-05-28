package com.re.coursecatalog.dto;

import com.re.coursecatalog.entity.Course;

/**
 * DTO dùng cho Response Body của tất cả các API trả về thông tin khóa học.
 * <p>
 * Ánh xạ từ entity {@link Course} sang định dạng JSON phản hồi cho client.
 * Cấu trúc JSON mẫu:
 * <pre>
 * {
 *   "id": 12,
 *   "name": "Python cho Data Science",
 *   "description": "Pandas, NumPy, Matplotlib...",
 *   "price": 299.0,
 *   "imageUrl": "/uploads/python-ds-xyz123.png"
 * }
 * </pre>
 */
public class CourseResponseDTO {

    private Long id;
    private String name;
    private String description;
    private Double price;
    private String imageUrl;

    // ============ Constructors ============

    public CourseResponseDTO() {
    }

    public CourseResponseDTO(Long id, String name, String description, Double price, String imageUrl) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.imageUrl = imageUrl;
    }

    /**
     * Static factory method: Tạo CourseResponseDTO từ entity Course.
     *
     * @param course Entity Course
     * @return CourseResponseDTO tương ứng
     */
    public static CourseResponseDTO fromEntity(Course course) {
        return new CourseResponseDTO(
                course.getId(),
                course.getName(),
                course.getDescription(),
                course.getPrice(),
                course.getImageUrl()
        );
    }

    // ============ Getters & Setters ============

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
}
