package org.example.yci_web.Repository;

import org.example.yci_web.Entity.BookingEntity;
import org.example.yci_web.Entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<BookingEntity, Long> {
    List<BookingEntity> findByUserEntity(UserEntity userEntity);

    /**
     * Tìm booking có thể chuyển sang OVERDUE:
     * - Trạng thái là ACCEPTED (đã xác nhận, chưa bàn giao)
     * - timeStart đã qua ngưỡng cutoff (08:00 ngày nhận)
     */
    @Query("SELECT b FROM BookingEntity b WHERE b.statusEntity.statusCode = 'ACCEPTED' AND b.timeStart < :cutoff")
    List<BookingEntity> findAcceptedBeforeCutoff(@Param("cutoff") LocalDateTime cutoff);

    /**
     * Tìm booking OVERDUE để hiển thị danh sách cần xử lý.
     */
    @Query("SELECT b FROM BookingEntity b WHERE b.statusEntity.statusCode = 'OVERDUE'")
    List<BookingEntity> findAllOverdue();
}
