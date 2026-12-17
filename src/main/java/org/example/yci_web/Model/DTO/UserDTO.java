package org.example.yci_web.Model.DTO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class UserDTO {
    private Long idUser;
    private String fullName;
    private String phone;
    private String email;
    private String cccd;
    private String address;

    /** Danh sách tên role từ bảng roles (ADMIN, STAFF, CUSTOMER, ...). */
    private Set<String> roles = new HashSet<>();

    @DateTimeFormat(pattern = "dd-MM-yyyy HH:mm:ss")
    private LocalDateTime createdAt;
    @DateTimeFormat(pattern = "dd-MM-yyyy HH:mm:ss")
    private LocalDateTime updatedAt;

    // ---- helpers ----
    public boolean hasRole(String roleName) {
        return roles != null && roles.contains(roleName.toUpperCase());
    }
    public boolean isAdmin()    { return hasRole("ADMIN"); }
    public boolean isStaff()    { return hasRole("STAFF"); }
    public boolean isCustomer() { return hasRole("CUSTOMER"); }
}
