package org.example.yci_web.Model.Request;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class OverdueContactRequest {
    /** ID booking đang OVERDUE */
    private Long bookingId;

    /**
     * Kết quả liên hệ:
     * ON_THE_WAY | LATE_PICKUP | UNREACHABLE | CUSTOMER_REFUSED | OTHER
     */
    private String contactResult;

    /** Ghi chú tự do */
    private String note;

    /**
     * Quyết định: WAIT hoặc CANCEL
     */
    private String actionTaken;

    /** Nhân viên xử lý */
    private Long handledBy;

    /** Giờ nhận mới (chỉ dùng khi contactResult = LATE_PICKUP) */
    private LocalDateTime newPickupTime;
}
