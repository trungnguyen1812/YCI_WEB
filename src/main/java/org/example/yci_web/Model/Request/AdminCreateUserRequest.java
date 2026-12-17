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
public class AdminCreateUserRequest {
    private String fullName;
    private String phone;
    private String password;
    private String email;
    private String address;

    /**
     * Danh sách tên role: "ADMIN", "STAFF", "CUSTOMER".
     * Nếu null/rỗng sẽ mặc định gán CUSTOMER.
     */
    private Set<String> roles;

    /**
     * Giữ lại field role integer để tương thích với client cũ (0=admin, 1=customer, 2=staff).
     */
    private Integer role;
}
