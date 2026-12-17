package org.example.yci_web.Service.Implement;

import org.example.yci_web.Entity.*;
import org.example.yci_web.Model.DTO.BookingDTO;
import org.example.yci_web.Model.DTO.OverdueContactLogDTO;
import org.example.yci_web.Model.Request.OverdueContactRequest;
import org.example.yci_web.Model.Response.MessageResponse;
import org.example.yci_web.Repository.*;
import org.example.yci_web.Service.NotificationService;
import org.example.yci_web.Service.OverdueBookingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OverdueBookingServiceImpl implements OverdueBookingService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int OVERDUE_HOUR = 8; // 08:00 sáng

    @Autowired private BookingRepository bookingRepository;
    @Autowired private StatusRepository statusRepository;
    @Autowired private OverdueContactLogRepository contactLogRepository;
    @Autowired private NotificationService notificationService;
    @Autowired private UserRepository userRepository;
    @Autowired private BookingServiceImpl bookingServiceImpl; // dùng toBookingDTO

    // ----------------------------------------------------------------
    // Scheduler entry-point
    // ----------------------------------------------------------------

    @Override
    @Transactional
    public void markOverdueBookings() {
        // Thời điểm hiện tại theo múi giờ VN
        ZonedDateTime nowVn   = ZonedDateTime.now(VN_ZONE);
        LocalDateTime nowLocal = nowVn.toLocalDateTime();

        // Ngưỡng: 08:00 sáng ngày hiện tại theo VN
        LocalDateTime cutoff  = nowLocal.toLocalDate().atTime(OVERDUE_HOUR, 0);

        // Chỉ áp dụng sau 08:00
        if (nowLocal.isBefore(cutoff)) return;

        List<BookingEntity> candidates = bookingRepository.findAcceptedBeforeCutoff(cutoff);

        StatusEntity overdueStatus = findOrCreateStatus("OVERDUE");

        for (BookingEntity booking : candidates) {
            // Bảo vệ: nếu timeStart chưa đến ngày hôm nay thì bỏ qua
            // (chỉ OVERDUE khi timeStart.date <= today)
            if (booking.getTimeStart().toLocalDate().isAfter(nowLocal.toLocalDate())) {
                continue;
            }

            booking.setStatusEntity(overdueStatus);
            bookingRepository.save(booking);

            // Thông báo admin/nhân viên
            String code = booking.getBookingCode() != null
                    ? booking.getBookingCode() : ("#" + booking.getIdBooking());
            String customerName = booking.getUserEntity() != null
                    ? booking.getUserEntity().getFullName() : "Khách hàng";
            String phone = booking.getUserEntity() != null
                    ? booking.getUserEntity().getPhone() : "";

            pushToStaff(
                    "⚠️ Quá hạn nhận máy: " + code,
                    "Khách " + customerName + " (" + phone + ") chưa đến nhận thiết bị."
                            + " Vui lòng liên hệ xử lý.",
                    "WARNING", "/admin/bookings"
            );

            // Thông báo khách
            if (booking.getUserEntity() != null) {
                notificationService.push(
                        booking.getUserEntity().getIdUser(),
                        "⚠️ Nhắc lịch nhận máy: " + code,
                        "Đơn thuê " + code + " đã đến giờ nhận nhưng chúng tôi chưa gặp bạn."
                                + " Vui lòng liên hệ cửa hàng sớm để tránh ảnh hưởng lịch thuê.",
                        "WARNING", "/orders"
                );
            }
        }
    }

    // ----------------------------------------------------------------
    // Admin queries
    // ----------------------------------------------------------------

    @Override
    public List<BookingDTO> getOverdueBookings() {
        return bookingRepository.findAllOverdue()
                .stream()
                .map(bookingServiceImpl::toBookingDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<OverdueContactLogDTO> getContactLogs(Long bookingId) {
        BookingEntity booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy booking"));
        return contactLogRepository
                .findByBookingEntityOrderByHandledAtDesc(booking)
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    // Handle contact + action
    // ----------------------------------------------------------------

    @Override
    @Transactional
    public MessageResponse handleOverdueContact(OverdueContactRequest req) {
        MessageResponse response = new MessageResponse();

        BookingEntity booking = bookingRepository.findById(req.getBookingId()).orElse(null);
        if (booking == null) {
            response.setMessage("Không tìm thấy đơn thuê");
            response.setStatus(HttpStatus.NOT_FOUND);
            return response;
        }

        String currentStatus = booking.getStatusEntity() == null ? ""
                : booking.getStatusEntity().getStatusCode();
        if (!"OVERDUE".equals(currentStatus)) {
            response.setMessage("Đơn thuê không ở trạng thái OVERDUE");
            response.setStatus(HttpStatus.BAD_REQUEST);
            return response;
        }

        // Lưu log liên hệ
        OverdueContactLogEntity log = new OverdueContactLogEntity();
        log.setBookingEntity(booking);
        log.setContactResult(req.getContactResult());
        log.setNote(req.getNote());
        log.setActionTaken(req.getActionTaken());
        log.setHandledBy(req.getHandledBy());
        log.setHandledAt(LocalDateTime.now(VN_ZONE));

        String code = booking.getBookingCode() != null
                ? booking.getBookingCode() : ("#" + booking.getIdBooking());

        if ("CANCEL".equalsIgnoreCase(req.getActionTaken())) {
            // Hủy booking, giải phóng timeline
            booking.setStatusEntity(findOrCreateStatus("CANCELLED"));
            // Giải phóng sản phẩm về AVAILABLE
            StatusEntity availableStatus = findOrCreateStatus("AVAILABLE");
            for (BookingDetailEntity detail : booking.getBookingDetailEntities()) {
                if (detail.getProductEntity() != null) {
                    detail.getProductEntity().setStatusEntity(availableStatus);
                }
            }
            bookingRepository.save(booking);
            log.setActionTaken("CANCEL");
            contactLogRepository.save(log);

            // Thông báo khách
            if (booking.getUserEntity() != null) {
                notificationService.push(
                        booking.getUserEntity().getIdUser(),
                        "Đơn thuê " + code + " đã bị hủy",
                        "Do bạn không đến nhận thiết bị đúng hạn, đơn thuê "
                                + code + " đã được hủy. Liên hệ cửa hàng nếu cần hỗ trợ.",
                        "ERROR", "/orders"
                );
            }
            response.setMessage("Đã hủy đơn thuê và giải phóng lịch thiết bị");
            response.setStatus(HttpStatus.OK);

        } else {
            // WAIT — giữ OVERDUE, cập nhật giờ nhận mới nếu có
            if (req.getNewPickupTime() != null) {
                log.setNewPickupTime(req.getNewPickupTime());
                booking.setTimeStart(req.getNewPickupTime());
                bookingRepository.save(booking);
            }
            contactLogRepository.save(log);
            response.setMessage("Đã ghi nhận kết quả liên hệ. Đơn vẫn đang chờ khách.");
            response.setStatus(HttpStatus.OK);
        }

        return response;
    }

    // ----------------------------------------------------------------
    // Kiểm tra xung đột lịch khi cập nhật giờ nhận mới
    // ----------------------------------------------------------------

    @Override
    public MessageResponse checkTimeConflict(Long bookingId, java.time.LocalDateTime newPickupTime) {
        MessageResponse response = new MessageResponse();
        BookingEntity target = bookingRepository.findById(bookingId).orElse(null);
        if (target == null) {
            response.setMessage("Không tìm thấy đơn thuê");
            response.setStatus(HttpStatus.NOT_FOUND);
            return response;
        }

        // Thời gian mới: pickup mới → vẫn giữ duration cũ
        Duration duration = Duration.between(target.getTimeStart(), target.getTimeEnd());
        java.time.LocalDateTime newEnd = newPickupTime.plus(duration);

        // IDs thiết bị trong đơn này
        java.util.Set<Long> productIds = target.getBookingDetailEntities()
                .stream()
                .filter(d -> d.getProductEntity() != null)
                .map(d -> d.getProductEntity().getIdProduct())
                .collect(java.util.stream.Collectors.toSet());

        for (BookingEntity other : bookingRepository.findAll()) {
            if (other.getIdBooking().equals(bookingId)) continue;
            String sc = other.getStatusEntity() == null ? "" : other.getStatusEntity().getStatusCode();
            if (sc.contains("CANCEL") || sc.contains("COMPLETED") || sc.contains("RETURNED")) continue;

            boolean overlap = newPickupTime.isBefore(other.getTimeEnd())
                    && newEnd.isAfter(other.getTimeStart());
            if (!overlap) continue;

            for (BookingDetailEntity detail : other.getBookingDetailEntities()) {
                if (detail.getProductEntity() != null
                        && productIds.contains(detail.getProductEntity().getIdProduct())) {
                    response.setMessage("Thiết bị " + detail.getProductEntity().getNameProduct()
                            + " đã có lịch thuê trong khoảng thời gian mới. Vui lòng chọn giờ khác.");
                    response.setStatus(HttpStatus.CONFLICT);
                    return response;
                }
            }
        }

        response.setMessage("Không có xung đột lịch");
        response.setStatus(HttpStatus.OK);
        return response;
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------

    private StatusEntity findOrCreateStatus(String code) {
        StatusEntity s = statusRepository.findByStatusCode(code);
        if (s != null) return s;
        s = new StatusEntity();
        s.setStatusCode(code);
        return statusRepository.save(s);
    }

    private void pushToStaff(String title, String message, String type, String link) {
        userRepository.findAll().forEach(u -> {
            if (u.getRoles() == null) return;
            boolean isStaffOrAdmin = u.getRoles().stream()
                    .anyMatch(r -> "ADMIN".equals(r.getRoleName()) || "STAFF".equals(r.getRoleName()));
            if (isStaffOrAdmin) {
                notificationService.push(u.getIdUser(), title, message, type, link);
            }
        });
    }

    public BookingDTO toBookingDTOPublic(BookingEntity b) {
        return bookingServiceImpl.toBookingDTO(b);
    }

    private OverdueContactLogDTO toDTO(OverdueContactLogEntity e) {
        OverdueContactLogDTO dto = new OverdueContactLogDTO();
        dto.setId(e.getId());
        dto.setBookingId(e.getBookingEntity().getIdBooking());
        dto.setContactResult(e.getContactResult());
        dto.setNote(e.getNote());
        dto.setActionTaken(e.getActionTaken());
        dto.setHandledBy(e.getHandledBy());
        dto.setHandledAt(e.getHandledAt());
        dto.setNewPickupTime(e.getNewPickupTime());
        return dto;
    }
}
