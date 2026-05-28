package com.re.coursecatalog.repository;

import com.re.coursecatalog.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository interface cho entity {@link Course}.
 * <p>
 * Kế thừa {@link JpaRepository} để có sẵn:
 * - CRUD operations (save, findById, findAll, deleteById, ...)
 * - Phân trang và sắp xếp qua {@code findAll(Pageable pageable)}
 * - Các phương thức truy vấn tự động theo tên (derived query methods)
 * <p>
 * Được sử dụng trong FR-01 (phân trang danh sách khóa học).
 */
@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {
    // JpaRepository đã tích hợp PagingAndSortingRepository,
    // nên không cần khai báo thêm phương thức cho FR-01.
    //
    // Phương thức dùng cho FR-01:
    //   Page<Course> findAll(Pageable pageable);  ← có sẵn từ JpaRepository
}
