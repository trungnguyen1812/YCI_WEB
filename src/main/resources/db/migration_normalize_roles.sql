-- =============================================================
-- Migration: Chuẩn hóa tên role tiếng Việt → tên kỹ thuật chuẩn
-- Chạy 1 lần nếu DB đang có role_name tiếng Việt
-- =============================================================

-- Bước 1: Đổi tên role tiếng Việt về chuẩn
UPDATE roles SET role_name = 'ADMIN'    WHERE UPPER(role_name) IN ('QUẢN TRỊ', 'QUAN TRI', 'QUANTRI', 'ADMINISTRATOR');
UPDATE roles SET role_name = 'STAFF'    WHERE UPPER(role_name) IN ('NHÂN VIÊN', 'NHAN VIEN', 'NHANVIEN', 'EMPLOYEE');
UPDATE roles SET role_name = 'CUSTOMER' WHERE UPPER(role_name) IN ('KHÁCH HÀNG', 'KHACH HANG', 'KHACHHANG', 'CLIENT');

-- Bước 2: Seed đủ 3 role mặc định nếu chưa có
INSERT IGNORE INTO roles (role_name, description) VALUES ('ADMIN',    'Quản trị viên hệ thống');
INSERT IGNORE INTO roles (role_name, description) VALUES ('STAFF',    'Nhân viên xử lý đơn thuê');
INSERT IGNORE INTO roles (role_name, description) VALUES ('CUSTOMER', 'Khách hàng');

-- Bước 3: Migrate user_roles từ cột users.role (bổ sung các user chưa có)
INSERT IGNORE INTO user_roles (id_user, id_role)
SELECT u.id_user, r.id_role
FROM   users u
JOIN   roles r ON r.role_name = CASE
           WHEN u.role = 0 THEN 'ADMIN'
           WHEN u.role = 2 THEN 'STAFF'
           ELSE 'CUSTOMER'
       END
WHERE NOT EXISTS (
    SELECT 1 FROM user_roles ur WHERE ur.id_user = u.id_user
);
