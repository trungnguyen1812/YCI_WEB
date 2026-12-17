package org.example.yci_web.Repository;

import org.example.yci_web.Entity.BookingEntity;
import org.example.yci_web.Entity.OverdueContactLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OverdueContactLogRepository extends JpaRepository<OverdueContactLogEntity, Long> {
    List<OverdueContactLogEntity> findByBookingEntityOrderByHandledAtDesc(BookingEntity booking);
}
