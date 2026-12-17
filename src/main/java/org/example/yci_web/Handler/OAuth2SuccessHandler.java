package org.example.yci_web.Handler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.example.yci_web.Entity.RoleEntity;
import org.example.yci_web.Entity.UserEntity;
import org.example.yci_web.Model.DTO.UserDTO;
import org.example.yci_web.Repository.RoleRepository;
import org.example.yci_web.Repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Override
    @Transactional
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        jakarta.servlet.http.HttpServletResponse response,
                                        Authentication authentication) throws IOException {

        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        String email = oAuth2User.getAttribute("email");
        String name  = oAuth2User.getAttribute("name");

        if (email == null || email.isBlank()) {
            response.sendRedirect("/login?error=google_no_email");
            return;
        }

        UserEntity user = userRepository.findByEmail(email);
        if (user == null) {
            RoleEntity customerRole = roleRepository.findByRoleName("CUSTOMER")
                    .orElseGet(() -> {
                        RoleEntity r = new RoleEntity();
                        r.setRoleName("CUSTOMER");
                        return roleRepository.save(r);
                    });

            user = new UserEntity();
            user.setEmail(email);
            user.setFullName(name != null ? name : "Google User");
            user.setPassword("$2a$10$google_oauth2_no_password_needed_");
            user.getRoles().add(customerRole);
            user.setCreatedAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());
            userRepository.save(user);
        }

        UserDTO userDTO = buildDTO(user);
        HttpSession session = request.getSession(true);
        session.setAttribute("currentUser", userDTO);

        if (user.getPhone() == null || user.getPhone().isBlank()) {
            response.sendRedirect("/complete-profile");
            return;
        }

        if (userDTO.isAdmin()) {
            response.sendRedirect("/admin");
        } else if (userDTO.isStaff()) {
            response.sendRedirect("/staff");
        } else {
            response.sendRedirect("/profile");
        }
    }

    private UserDTO buildDTO(UserEntity user) {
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
        } else {
            dto.setRoles(Set.of("CUSTOMER"));
        }
        return dto;
    }
}
