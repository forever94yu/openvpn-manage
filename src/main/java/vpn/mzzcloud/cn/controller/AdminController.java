/**
 * ?????????????
 */
package vpn.mzzcloud.cn.controller;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import vpn.mzzcloud.cn.dto.admin.UpdateAdminPasswordRequest;
import vpn.mzzcloud.cn.dto.admin.UpdateAdminUsernameRequest;
import vpn.mzzcloud.cn.dto.common.ApiResponse;
import vpn.mzzcloud.cn.entity.AdminUser;
import vpn.mzzcloud.cn.exception.BadRequestException;
import vpn.mzzcloud.cn.exception.NotFoundException;
import vpn.mzzcloud.cn.repository.AdminUserRepository;
import vpn.mzzcloud.cn.service.AuditService;

import java.time.Instant;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AdminController(AdminUserRepository adminUserRepository, PasswordEncoder passwordEncoder, AuditService auditService) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    /**
     * ???????????
     */
    @PutMapping("/me/username")
    public ApiResponse<String> updateUsername(@Valid @RequestBody UpdateAdminUsernameRequest request,
                                              Authentication authentication,
                                              HttpServletRequest httpRequest) {
        AdminUser adminUser = adminUserRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new NotFoundException("Admin not found"));

        String ip = clientIp(httpRequest);
        String ua = httpRequest.getHeader("User-Agent");

        if (!passwordEncoder.matches(request.getCurrentPassword(), adminUser.getPasswordHash())) {
            auditService.log(adminUser.getUsername(), "ADMIN_USERNAME_UPDATE", "ADMIN_USER", String.valueOf(adminUser.getId()), ip, ua, "FAIL", null);
            throw new BadRequestException("Current password incorrect");
        }

        String newUsername = request.getUsername() == null ? "" : request.getUsername().trim();
        if (newUsername.isEmpty()) {
            throw new BadRequestException("Username is required");
        }
        if (newUsername.equals(adminUser.getUsername())) {
            throw new BadRequestException("Username unchanged");
        }
        if (adminUserRepository.findByUsername(newUsername).isPresent()) {
            throw new BadRequestException("Username already exists");
        }

        String oldUsername = adminUser.getUsername();
        adminUser.setUsername(newUsername);
        adminUserRepository.save(adminUser);

        auditService.log(oldUsername, "ADMIN_USERNAME_UPDATE", "ADMIN_USER", String.valueOf(adminUser.getId()), ip, ua, "PASS",
                "{\"newUsername\":\"" + newUsername + "\"}");

        return ApiResponse.ok("Username updated", null);
    }

    /**
     * ??????????
     */
    @PutMapping("/me/password")
    public ApiResponse<String> updatePassword(@Valid @RequestBody UpdateAdminPasswordRequest request,
                                              Authentication authentication,
                                              HttpServletRequest httpRequest) {
        AdminUser adminUser = adminUserRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new NotFoundException("Admin not found"));

        String ip = clientIp(httpRequest);
        String ua = httpRequest.getHeader("User-Agent");

        if (!passwordEncoder.matches(request.getCurrentPassword(), adminUser.getPasswordHash())) {
            auditService.log(adminUser.getUsername(), "ADMIN_PASSWORD_UPDATE", "ADMIN_USER", String.valueOf(adminUser.getId()), ip, ua, "FAIL", null);
            throw new BadRequestException("Current password incorrect");
        }

        String newPassword = request.getNewPassword();
        if (newPassword == null || newPassword.trim().isEmpty()) {
            throw new BadRequestException("New password is required");
        }

        adminUser.setPasswordHash(passwordEncoder.encode(newPassword));
        adminUser.setFailedAttempts(0);
        adminUser.setLockUntil(null);
        adminUser.setLocked(false);
        adminUser.setUpdatedAt(Instant.now());
        adminUserRepository.save(adminUser);

        auditService.log(adminUser.getUsername(), "ADMIN_PASSWORD_UPDATE", "ADMIN_USER", String.valueOf(adminUser.getId()), ip, ua, "PASS", null);
        return ApiResponse.ok("Password updated", null);
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
