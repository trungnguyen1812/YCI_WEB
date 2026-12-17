package org.example.yci_web.Service.Implement;

import org.example.yci_web.Entity.RoleEntity;
import org.example.yci_web.Entity.UserEntity;
import org.example.yci_web.Model.DTO.LoginDTO;
import org.example.yci_web.Model.DTO.UserDTO;
import org.example.yci_web.Model.Request.AdminCreateUserRequest;
import org.example.yci_web.Model.Request.RegisterRequest;
import org.example.yci_web.Model.Request.UpdatePasswordRequest;
import org.example.yci_web.Model.Request.UpdateProfileRequest;
import org.example.yci_web.Model.Request.UpdateUserRoleRequest;
import org.example.yci_web.Model.Response.DataResponse;
import org.example.yci_web.Model.Response.MessageResponse;
import org.example.yci_web.Repository.RoleRepository;
import org.example.yci_web.Repository.UserRepository;
import org.example.yci_web.Service.UserService;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    UserRepository userRepository;

    @Autowired
    RoleRepository roleRepository;

    @Autowired
    ModelMapper modelMapper;

    @Autowired
    PasswordEncoder passwordEncoder;

    public static final String ROLE_ADMIN    = "ADMIN";
    public static final String ROLE_STAFF    = "STAFF";
    public static final String ROLE_CUSTOMER = "CUSTOMER";

    // -------------------------------------------------------
    // Normalize alias → tên chuẩn
    // -------------------------------------------------------
    private static String normalizeRoleName(String raw) {
        if (raw == null) return null;
        return switch (raw.trim().toUpperCase()) {
            case "ADMIN", "QUẢN TRỊ", "QUAN TRI", "QUANTRI", "ADMINISTRATOR" -> ROLE_ADMIN;
            case "STAFF", "NHÂN VIÊN", "NHAN VIEN", "NHANVIEN", "EMPLOYEE"   -> ROLE_STAFF;
            case "CUSTOMER", "KHÁCH HÀNG", "KHACH HANG", "KHACHHANG",
                 "CLIENT", "USER", "KHACH"                                    -> ROLE_CUSTOMER;
            default -> null;
        };
    }

    private Set<String> parseRoleNames(Collection<String> raw) {
        if (raw == null || raw.isEmpty()) return Set.of(ROLE_CUSTOMER);
        Set<String> result = new HashSet<>();
        for (String r : raw) {
            String n = normalizeRoleName(r);
            if (n != null) result.add(n);
            else if (r != null && !r.isBlank()) result.add(r.trim().toUpperCase());
        }
        return result.isEmpty() ? Set.of(ROLE_CUSTOMER) : result;
    }

    // -------------------------------------------------------
    // Helper: resolve hoặc tạo RoleEntity theo tên chuẩn
    // -------------------------------------------------------
    private RoleEntity getOrCreateRole(String roleName) {
        return roleRepository.findByRoleName(roleName)
                .orElseGet(() -> {
                    RoleEntity r = new RoleEntity();
                    r.setRoleName(roleName);
                    return roleRepository.save(r);
                });
    }

    // -------------------------------------------------------
    // Map Entity → DTO
    // -------------------------------------------------------
    private UserDTO toDTO(UserEntity user) {
        UserDTO dto = new UserDTO();
        dto.setIdUser(user.getIdUser());
        dto.setFullName(user.getFullName());
        dto.setPhone(user.getPhone());
        dto.setEmail(user.getEmail());
        dto.setCccd(user.getCccd());
        dto.setAddress(user.getAddress());
        dto.setCreatedAt(user.getCreatedAt());
        dto.setUpdatedAt(user.getUpdatedAt());
        if (user.getRoles() != null && !user.getRoles().isEmpty()) {
            dto.setRoles(user.getRoles().stream()
                    .map(RoleEntity::getRoleName)
                    .collect(Collectors.toSet()));
        }
        return dto;
    }

    // -------------------------------------------------------
    // Public API
    // -------------------------------------------------------

    @Override
    @Transactional
    public MessageResponse register(RegisterRequest registerRequest) {
        MessageResponse messageResponse = new MessageResponse();
        if (userRepository.findByEmail(registerRequest.getEmail()) != null) {
            messageResponse.setMessage("Email đã được sử dụng");
            messageResponse.setStatus(HttpStatus.BAD_REQUEST);
            return messageResponse;
        }
        UserEntity existingCccd = userRepository.findByCccd(registerRequest.getCccd());
        if (existingCccd != null && registerRequest.getCccd() != null && !registerRequest.getCccd().isBlank()) {
            messageResponse.setMessage("Số CCCD đã được đăng ký với tài khoản khác");
            messageResponse.setStatus(HttpStatus.BAD_REQUEST);
            return messageResponse;
        }
        UserEntity user = new UserEntity();
        modelMapper.map(registerRequest, user);
        user.setPassword(passwordEncoder.encode(registerRequest.getPassword()));
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        user.getRoles().add(getOrCreateRole(ROLE_CUSTOMER));
        userRepository.save(user);
        messageResponse.setMessage("Đăng ký tài khoản thành công");
        messageResponse.setStatus(HttpStatus.CREATED);
        return messageResponse;
    }

    @Override
    public Object login(String email, String password) {
        MessageResponse messageResponse = new MessageResponse();
        DataResponse dataResponse = new DataResponse();
        UserEntity userEntity = userRepository.findByEmail(email);
        if (userEntity == null) {
            messageResponse.setMessage("Không tìm thấy tài khoản");
            messageResponse.setStatus(HttpStatus.NOT_FOUND);
            return messageResponse;
        }
        if (!isPasswordMatched(password, userEntity.getPassword())) {
            messageResponse.setMessage("Email hoặc mật khẩu không đúng");
            messageResponse.setStatus(HttpStatus.UNAUTHORIZED);
            return messageResponse;
        }
        LoginDTO loginDTO = new LoginDTO();
        loginDTO.setEmail(email);
        loginDTO.setIdUser(userEntity.getIdUser());
        dataResponse.setMessage("Success");
        dataResponse.setStatus(HttpStatus.OK);
        dataResponse.setData(loginDTO);
        return dataResponse;
    }

    @Override
    public MessageResponse updatePassword(UpdatePasswordRequest updatePasswordRequest) {
        MessageResponse messageResponse = new MessageResponse();
        try {
            UserEntity userEntity = userRepository.findByEmail(updatePasswordRequest.getEmail());
            if (userEntity == null) {
                messageResponse.setMessage("Không tìm thấy tài khoản");
                messageResponse.setStatus(HttpStatus.NOT_FOUND);
                return messageResponse;
            }
            if (isPasswordMatched(updatePasswordRequest.getOldPassword(), userEntity.getPassword())) {
                userEntity.setPassword(passwordEncoder.encode(updatePasswordRequest.getNewPassword()));
                userRepository.save(userEntity);
                messageResponse.setMessage("Đổi mật khẩu thành công");
                messageResponse.setStatus(HttpStatus.OK);
            } else {
                messageResponse.setMessage("Mật khẩu cũ không đúng");
                messageResponse.setStatus(HttpStatus.BAD_REQUEST);
            }
        } catch (NoSuchElementException e) {
            messageResponse.setMessage("Không tìm thấy tài khoản");
            messageResponse.setStatus(HttpStatus.NOT_FOUND);
        }
        return messageResponse;
    }

    private boolean isPasswordMatched(String rawPassword, String savedPassword) {
        if (rawPassword == null || savedPassword == null) return false;
        if (savedPassword.startsWith("$2a$") || savedPassword.startsWith("$2b$") || savedPassword.startsWith("$2y$")) {
            return passwordEncoder.matches(rawPassword, savedPassword);
        }
        return savedPassword.equals(rawPassword);
    }

    @Override
    @Transactional
    public MessageResponse updateProfile(UpdateProfileRequest updateProfileRequest) {
        MessageResponse messageResponse = new MessageResponse();
        try {
            UserEntity userEntity = null;
            if (updateProfileRequest.getIdUser() != null) {
                userEntity = userRepository.findById(updateProfileRequest.getIdUser()).orElse(null);
            }
            if (userEntity == null) {
                userEntity = userRepository.findByEmail(updateProfileRequest.getEmail());
            }
            if (userEntity == null) {
                messageResponse.setMessage("Không tìm thấy tài khoản");
                messageResponse.setStatus(HttpStatus.NOT_FOUND);
                return messageResponse;
            }
            modelMapper.map(updateProfileRequest, userEntity);
            userEntity.setUpdatedAt(LocalDateTime.now());
            userRepository.save(userEntity);
            messageResponse.setMessage("Cập nhật thông tin thành công");
            messageResponse.setStatus(HttpStatus.OK);
        } catch (NoSuchElementException e) {
            messageResponse.setMessage("Không tìm thấy tài khoản");
            messageResponse.setStatus(HttpStatus.NOT_FOUND);
        }
        return messageResponse;
    }

    @Override
    @Transactional
    public MessageResponse updateRole(UpdateUserRoleRequest req) {
        MessageResponse messageResponse = new MessageResponse();
        try {
            UserEntity userEntity = userRepository.findById(req.getIdUser())
                    .orElseThrow(NoSuchElementException::new);

            // Resolve danh sách role — ưu tiên req.roles, fallback req.role integer
            Set<String> newRoles;
            if (req.getRoles() != null && !req.getRoles().isEmpty()) {
                newRoles = parseRoleNames(req.getRoles());
            } else if (req.getRole() != null) {
                String name = switch (req.getRole()) {
                    case 0 -> ROLE_ADMIN;
                    case 2 -> ROLE_STAFF;
                    default -> ROLE_CUSTOMER;
                };
                newRoles = Set.of(name);
            } else {
                messageResponse.setMessage("Vai trò không hợp lệ hoặc không được cung cấp");
                messageResponse.setStatus(HttpStatus.BAD_REQUEST);
                return messageResponse;
            }

            userEntity.getRoles().clear();
            for (String roleName : newRoles) {
                userEntity.getRoles().add(getOrCreateRole(roleName));
            }
            userEntity.setUpdatedAt(LocalDateTime.now());
            userRepository.save(userEntity);

            messageResponse.setMessage("Cập nhật phân quyền thành công");
            messageResponse.setStatus(HttpStatus.OK);
        } catch (NoSuchElementException e) {
            messageResponse.setMessage("Không tìm thấy tài khoản");
            messageResponse.setStatus(HttpStatus.NOT_FOUND);
        }
        return messageResponse;
    }

    @Override
    public Object getUserById(Long idUser) {
        MessageResponse messageResponse = new MessageResponse();
        DataResponse dataResponse = new DataResponse();
        try {
            UserEntity userEntity = userRepository.findById(idUser).orElseThrow(NoSuchElementException::new);
            dataResponse.setMessage("Thành công");
            dataResponse.setStatus(HttpStatus.OK);
            dataResponse.setData(toDTO(userEntity));
        } catch (NoSuchElementException e) {
            messageResponse.setMessage("Không tìm thấy tài khoản");
            messageResponse.setStatus(HttpStatus.NOT_FOUND);
            return messageResponse;
        }
        return dataResponse;
    }

    @Override
    public Page<UserDTO> getUsers(Integer page) {
        Pageable pageable = PageRequest.of(page - 1, 10);
        Page<UserEntity> userEntities = userRepository.findAll(pageable);
        List<UserDTO> userDTOS = userEntities.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
        return new PageImpl<>(userDTOS, userEntities.getPageable(), userEntities.getTotalElements());
    }

    @Override
    @Transactional
    public MessageResponse createUser(AdminCreateUserRequest request) {
        MessageResponse messageResponse = new MessageResponse();
        if (userRepository.findByEmail(request.getEmail()) != null) {
            messageResponse.setMessage("Email đã được sử dụng");
            messageResponse.setStatus(HttpStatus.BAD_REQUEST);
            return messageResponse;
        }

        Set<String> roleNames;
        if (request.getRoles() != null && !request.getRoles().isEmpty()) {
            roleNames = parseRoleNames(request.getRoles());
        } else if (request.getRole() != null) {
            String name = switch (request.getRole()) {
                case 0 -> ROLE_ADMIN;
                case 2 -> ROLE_STAFF;
                default -> ROLE_CUSTOMER;
            };
            roleNames = Set.of(name);
        } else {
            roleNames = Set.of(ROLE_CUSTOMER);
        }

        UserEntity user = new UserEntity();
        user.setFullName(request.getFullName());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setAddress(request.getAddress());
        user.setPassword(passwordEncoder.encode(
                request.getPassword() != null && !request.getPassword().isBlank()
                        ? request.getPassword() : "Yci@12345"));
        for (String roleName : roleNames) {
            user.getRoles().add(getOrCreateRole(roleName));
        }
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        messageResponse.setMessage("Tạo tài khoản thành công");
        messageResponse.setStatus(HttpStatus.CREATED);
        return messageResponse;
    }

    @Override
    public MessageResponse deleteUser(Long idUser) {
        MessageResponse messageResponse = new MessageResponse();
        try {
            UserEntity user = userRepository.findById(idUser).orElseThrow(NoSuchElementException::new);
            userRepository.delete(user);
            messageResponse.setMessage("Đã xóa tài khoản");
            messageResponse.setStatus(HttpStatus.OK);
        } catch (NoSuchElementException e) {
            messageResponse.setMessage("Không tìm thấy tài khoản");
            messageResponse.setStatus(HttpStatus.NOT_FOUND);
        }
        return messageResponse;
    }
}
