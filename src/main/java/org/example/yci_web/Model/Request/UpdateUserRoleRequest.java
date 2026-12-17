package org.example.yci_web.Model.Request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class UpdateUserRoleRequest {
    private Long idUser;

    /**
     * Danh sách tên role mới cho user: "ADMIN", "STAFF", "CUSTOMER".
     * Ghi đè toàn bộ role hiện tại.
     */
    private Set<String> roles;

    /**
     * Giữ lại field cũ để tương thích nếu client vẫn gửi integer.
     * Nếu roles != null thì ưu tiên roles, còn không thì dùng role.
     */
    private Integer role;
}
