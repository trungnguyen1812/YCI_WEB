-- =============================================================
-- Migration: Overdue booking handling
-- =============================================================

-- 1. Thêm trạng thái OVERDUE vào bảng status (nếu chưa có)
INSERT IGNORE INTO status (status_code) VALUES ('OVERDUE');

-- 2. Tạo bảng lưu log liên hệ khách OVERDUE
CREATE TABLE IF NOT EXISTS overdue_contact_logs (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_booking       BIGINT        NOT NULL,
    contact_result   VARCHAR(50),
    note             VARCHAR(500),
    action_taken     VARCHAR(20),
    handled_by       BIGINT,
    handled_at       DATETIME,
    new_pickup_time  DATETIME,
    CONSTRAINT fk_ocl_booking FOREIGN KEY (id_booking)
        REFERENCES bookings (id_booking) ON DELETE CASCADE
);

-- =============================================================
-- contact_result values:
--   ON_THE_WAY      — Khách đang trên đường đến
--   LATE_PICKUP     — Khách xin nhận muộn
--   UNREACHABLE     — Không liên lạc được
--   CUSTOMER_REFUSED — Khách từ chối thuê
--   OTHER           — Lý do khác
--
-- action_taken values:
--   WAIT   — Tiếp tục chờ, không hủy
--   CANCEL — Hủy booking, giải phóng lịch
-- =============================================================
