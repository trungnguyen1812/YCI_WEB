package org.example.yci_web.Service;

import org.example.yci_web.Model.DTO.RoleDTO;
import org.example.yci_web.Model.Request.RoleRequest;
import org.example.yci_web.Model.Response.MessageResponse;

import java.util.List;

public interface RoleService {
    List<RoleDTO> getAllRoles();
    Object getRoleById(Long idRole);
    Object createRole(RoleRequest request);
    MessageResponse updateRole(Long idRole, RoleRequest request);
    MessageResponse deleteRole(Long idRole);
}
