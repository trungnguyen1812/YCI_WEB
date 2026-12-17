package org.example.yci_web.Service;

import org.example.yci_web.Model.DTO.BookingDTO;
import org.example.yci_web.Model.DTO.OverdueContactLogDTO;
import org.example.yci_web.Model.Request.OverdueContactRequest;
import org.example.yci_web.Model.Response.MessageResponse;

import java.util.List;

public interface OverdueBookingService {

    /** Scheduler gọi: chuyển ACCEPTED → OVERDUE khi đã qua 08:00 ngày nhận */
    void markOverdueBookings();

    /** Lấy danh sách booking OVERDUE để admin/nhân viên xử lý */
    List<BookingDTO> getOverdueBookings();

    /**
     * Ghi log liên hệ và thực hiện action:
     * - WAIT: lưu log, không hủy, cập nhật giờ nhận mới nếu có
     * - CANCEL: lưu log, hủy booking, giải phóng timeline
     */
    MessageResponse handleOverdueContact(OverdueContactRequest request);

    /** Lấy lịch sử log liên hệ của 1 booking */
    List<OverdueContactLogDTO> getContactLogs(Long bookingId);

    /** Kiểm tra xung đột lịch khi cập nhật giờ nhận mới */
    MessageResponse checkTimeConflict(Long bookingId, java.time.LocalDateTime newPickupTime);
}
