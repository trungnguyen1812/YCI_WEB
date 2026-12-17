package org.example.yci_web.Service.Implement;

import org.example.yci_web.Entity.RoleEntity;
import org.example.yci_web.Model.DTO.RoleDTO;
import org.example.yci_web.Model.Request.RoleRequest;
import org.example.yci_web.Model.Response.DataResponse;
import org.example.yci_web.Model.Response.MessageResponse;
import org.example.yci_web.Repository.RoleRepository;
import org.example.yci_web.Service.RoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Service
public class RoleServiceImpl implements RoleService {

    @Autowired
    private RoleRepository roleRepository;

    private RoleDTO toDTO(RoleEntity entity) {
        RoleDTO dto = new RoleDTO();
        dto.setIdRole(entity.getIdRole());
        dto.setRoleName(entity.getRoleName());
        dto.setDescription(entity.getDescription());
        dto.setUserCount(entity.getUsers() != null ? entity.getUsers().size() : 0);
        return dto;
    }

    @Override
    public List<RoleDTO> getAllRoles() {
        return roleRepository.findAll()
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public Object getRoleById(Long idRole) {
        DataResponse dataResponse = new DataResponse();
        MessageResponse messageResponse = new MessageResponse();
        try {
            RoleEntity entity = roleRepository.findById(idRole).orElseThrow(NoSuchElementException::new);
            dataResponse.setMessage("Thành công");
            dataResponse.setStatus(HttpStatus.OK);
            dataResponse.setData(toDTO(entity));
            return dataResponse;
        } catch (NoSuchElementException e) {
            messageResponse.setMessage("Không tìm thấy role");
            messageResponse.setStatus(HttpStatus.NOT_FOUND);
            return messageResponse;
        }
    }

    @Override
    @Transactional
    public Object createRole(RoleRequest request) {
        MessageResponse messageResponse = new MessageResponse();
        DataResponse dataResponse = new DataResponse();

        if (request.getRoleName() == null || request.getRoleName().isBlank()) {
            messageResponse.setMessage("Tên role không được để trống");
            messageResponse.setStatus(HttpStatus.BAD_REQUEST);
            return messageResponse;
        }

        String normalized = request.getRoleName().trim().toUpperCase();
        if (roleRepository.findByRoleName(normalized).isPresent()) {
            messageResponse.setMessage("Role \"" + normalized + "\" đã tồn tại");
            messageResponse.setStatus(HttpStatus.BAD_REQUEST);
            return messageResponse;
        }

        RoleEntity entity = new RoleEntity();
        entity.setRoleName(normalized);
        entity.setDescription(request.getDescription());
        RoleEntity saved = roleRepository.save(entity);

        dataResponse.setMessage("Tạo role thành công");
        dataResponse.setStatus(HttpStatus.CREATED);
        dataResponse.setData(toDTO(saved));
        return dataResponse;
    }

    @Override
    @Transactional
    public MessageResponse updateRole(Long idRole, RoleRequest request) {
        MessageResponse messageResponse = new MessageResponse();
        try {
            RoleEntity entity = roleRepository.findById(idRole).orElseThrow(NoSuchElementException::new);

            if (request.getRoleName() != null && !request.getRoleName().isBlank()) {
                String normalized = request.getRoleName().trim().toUpperCase();
                // Kiểm tra trùng tên với role khác
                roleRepository.findByRoleName(normalized).ifPresent(existing -> {
                    if (!existing.getIdRole().equals(idRole)) {
                        throw new IllegalArgumentException("Role \"" + normalized + "\" đã tồn tại");
                    }
                });
                entity.setRoleName(normalized);
            }
            if (request.getDescription() != null) {
                entity.setDescription(request.getDescription());
            }
            roleRepository.save(entity);
            messageResponse.setMessage("Cập nhật role thành công");
            messageResponse.setStatus(HttpStatus.OK);
        } catch (NoSuchElementException e) {
            messageResponse.setMessage("Không tìm thấy role");
            messageResponse.setStatus(HttpStatus.NOT_FOUND);
        } catch (IllegalArgumentException e) {
            messageResponse.setMessage(e.getMessage());
            messageResponse.setStatus(HttpStatus.BAD_REQUEST);
        }
        return messageResponse;
    }

    @Override
    @Transactional
    public MessageResponse deleteRole(Long idRole) {
        MessageResponse messageResponse = new MessageResponse();
        try {
            RoleEntity entity = roleRepository.findById(idRole).orElseThrow(NoSuchElementException::new);
            if (entity.getUsers() != null && !entity.getUsers().isEmpty()) {
                messageResponse.setMessage("Không thể xóa role đang được gán cho " + entity.getUsers().size() + " người dùng");
                messageResponse.setStatus(HttpStatus.BAD_REQUEST);
                return messageResponse;
            }
            roleRepository.delete(entity);
            messageResponse.setMessage("Đã xóa role");
            messageResponse.setStatus(HttpStatus.OK);
        } catch (NoSuchElementException e) {
            messageResponse.setMessage("Không tìm thấy role");
            messageResponse.setStatus(HttpStatus.NOT_FOUND);
        }
        return messageResponse;
    }
}
