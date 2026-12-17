package org.example.yci_web.Entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "overdue_contact_logs")
public class OverdueContactLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Booking bị OVERDUE */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_booking", nullable = false)
    private BookingEntity bookingEntity;

    /**
     * Kết quả liên hệ:
     * ON_THE_WAY | LATE_PICKUP | UNREACHABLE | CUSTOMER_REFUSED | OTHER
     */
    @Column(name = "contact_result", length = 50)
    private String contactResult;

    @Column(name = "note", length = 500)
    private String note;

    /**
     * Quyết định xử lý:
     * WAIT — tiếp tục chờ khách
     * CANCEL — hủy lịch
     */
    @Column(name = "action_taken", length = 20)
    private String actionTaken;

    /** Nhân viên xử lý (idUser) */
    @Column(name = "handled_by")
    private Long handledBy;

    @Column(name = "handled_at")
    private LocalDateTime handledAt;

    /** Giờ nhận mới (khi khách xin nhận muộn) */
    @Column(name = "new_pickup_time")
    private LocalDateTime newPickupTime;
}
