package org.example.yci_web.Controller;

import org.example.yci_web.Model.DTO.RoleDTO;
import org.example.yci_web.Model.Request.RoleRequest;
import org.example.yci_web.Model.Response.DataResponse;
import org.example.yci_web.Model.Response.MessageResponse;
import org.example.yci_web.Service.RoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/role")
public class RoleController {

    @Autowired
    private RoleService roleService;

    /** Lấy tất cả role (kèm số lượng user) */
    @GetMapping
    public ResponseEntity<Object> getAllRoles() {
        List<RoleDTO> roles = roleService.getAllRoles();
        DataResponse response = new DataResponse();
        response.setMessage("Thành công");
        response.setStatus(HttpStatus.OK);
        response.setData(roles);
        return ResponseEntity.ok(response);
    }

    /** Lấy chi tiết 1 role */
    @GetMapping("/id={idRole}")
    public ResponseEntity<Object> getRoleById(@PathVariable Long idRole) {
        Object result = roleService.getRoleById(idRole);
        if (result instanceof MessageResponse msg) {
            return new ResponseEntity<>(msg, msg.getStatus());
        }
        return ResponseEntity.ok(result);
    }

    /** Tạo role mới */
    @PostMapping
    public ResponseEntity<Object> createRole(@RequestBody RoleRequest request) {
        Object result = roleService.createRole(request);
        if (result instanceof MessageResponse msg) {
            return new ResponseEntity<>(msg, msg.getStatus());
        }
        if (result instanceof DataResponse dr) {
            return new ResponseEntity<>(dr, dr.getStatus());
        }
        return ResponseEntity.ok(result);
    }

    /** Cập nhật tên / mô tả role */
    @PutMapping("/id={idRole}")
    public ResponseEntity<Object> updateRole(@PathVariable Long idRole,
                                             @RequestBody RoleRequest request) {
        MessageResponse response = roleService.updateRole(idRole, request);
        return new ResponseEntity<>(response, response.getStatus());
    }

    /** Xóa role (chỉ được xóa khi không có user nào đang dùng) */
    @DeleteMapping("/id={idRole}")
    public ResponseEntity<Object> deleteRole(@PathVariable Long idRole) {
        MessageResponse response = roleService.deleteRole(idRole);
        return new ResponseEntity<>(response, response.getStatus());
    }
}
