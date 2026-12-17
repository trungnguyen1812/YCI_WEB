-- =============================================================
-- Migration: Tách role ra bảng riêng
-- Chạy script này 1 lần trên database hiện có
-- =============================================================

-- 1. Tạo bảng roles
CREATE TABLE IF NOT EXISTS roles (
    id_role     BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_name   VARCHAR(50)  NOT NULL UNIQUE,
    description VARCHAR(255)
);

-- 2. Seed 3 role mặc định
INSERT IGNORE INTO roles (role_name, description) VALUES
    ('ADMIN',    'Quản trị viên hệ thống'),
    ('STAFF',    'Nhân viên xử lý đơn thuê'),
    ('CUSTOMER', 'Khách hàng');

-- 3. Tạo bảng trung gian user_roles (many-to-many)
CREATE TABLE IF NOT EXISTS user_roles (
    id_user BIGINT NOT NULL,
    id_role BIGINT NOT NULL,
    PRIMARY KEY (id_user, id_role),
    CONSTRAINT fk_ur_user FOREIGN KEY (id_user) REFERENCES users (id_user) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (id_role) REFERENCES roles (id_role) ON DELETE CASCADE
);

-- 4. Migrate dữ liệu từ cột users.role sang bảng user_roles
--    0 = ADMIN, 1 = CUSTOMER, 2 = STAFF
INSERT IGNORE INTO user_roles (id_user, id_role)
SELECT u.id_user, r.id_role
FROM   users u
JOIN   roles r ON r.role_name = CASE
           WHEN u.role = 0 THEN 'ADMIN'
           WHEN u.role = 2 THEN 'STAFF'
           ELSE 'CUSTOMER'
       END;

-- =============================================================
-- Ghi chú: Cột users.role giữ nguyên để backward-compat.
-- Có thể xóa sau khi toàn bộ code đã dùng bảng roles.
--   ALTER TABLE users DROP COLUMN role;
-- =============================================================
