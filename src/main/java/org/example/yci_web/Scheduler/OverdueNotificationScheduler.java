package org.example.yci_web.Scheduler;

import org.example.yci_web.Entity.BookingEntity;
import org.example.yci_web.Entity.UserEntity;
import org.example.yci_web.Repository.BookingRepository;
import org.example.yci_web.Repository.NotificationRepository;
import org.example.yci_web.Service.NotificationService;
import org.example.yci_web.Service.OverdueBookingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class OverdueNotificationScheduler {

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private OverdueBookingService overdueBookingService;

    /**
     * Chạy mỗi 5 phút.
     * Nhiệm vụ 1: chuyển ACCEPTED → OVERDUE khi đã qua 08:00 ngày nhận.
     * Nhiệm vụ 2: gửi thông báo trả trễ cho đơn RENTING quá timeEnd >= 30 phút.
     */
    @Scheduled(fixedDelay = 300_000) // 5 phút
    public void runScheduledTasks() {
        // 1. Chuyển trạng thái OVERDUE
        overdueBookingService.markOverdueBookings();

        // 2. Thông báo trả trễ (giữ nguyên logic cũ)
        notifyLateReturns();
    }

    private void notifyLateReturns() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime threshold = now.minusMinutes(30);

        List<BookingEntity> overdueBookings = bookingRepository.findAll().stream()
                .filter(b -> b.getStatusEntity() != null
                        && "RENTING".equals(b.getStatusEntity().getStatusCode()))
                .filter(b -> b.getTimeEnd() != null && b.getTimeEnd().isBefore(threshold))
                .toList();

        for (BookingEntity booking : overdueBookings) {
            UserEntity user = booking.getUserEntity();
            if (user == null) continue;

            String displayCode = booking.getBookingCode() != null
                    ? booking.getBookingCode() : ("#" + booking.getIdBooking());

            boolean alreadySent = notificationRepository
                    .existsByUserEntityAndTitleContaining(user, displayCode);
            if (alreadySent) continue;

            long overMinutes = ChronoUnit.MINUTES.between(booking.getTimeEnd(), now);
            notificationService.push(
                    user.getIdUser(),
                    "⚠️ Đơn " + displayCode + " đã quá giờ trả máy",
                    "Đơn thuê " + displayCode + " đã quá thời hạn trả " + overMinutes
                            + " phút. Phí trễ sẽ được tính theo từng giờ.",
                    "WARNING", "/orders"
            );
        }
    }
}
