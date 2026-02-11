/**
 * 服务实现：处理核心业务逻辑。
 */
package vpn.mzzcloud.cn.service.impl;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vpn.mzzcloud.cn.config.AppProperties;
import vpn.mzzcloud.cn.dto.common.PageResponse;
import vpn.mzzcloud.cn.dto.user.CreateUserRequest;
import vpn.mzzcloud.cn.dto.user.CreateUserResponse;
import vpn.mzzcloud.cn.dto.user.DownloadContent;
import vpn.mzzcloud.cn.dto.user.DownloadTokenResponse;
import vpn.mzzcloud.cn.dto.user.UpdateUserRequest;
import vpn.mzzcloud.cn.dto.user.UserItemResponse;
import vpn.mzzcloud.cn.entity.AdminUser;
import vpn.mzzcloud.cn.entity.DownloadToken;
import vpn.mzzcloud.cn.entity.UserStatus;
import vpn.mzzcloud.cn.entity.VpnProfile;
import vpn.mzzcloud.cn.entity.VpnUser;
import vpn.mzzcloud.cn.exception.BadRequestException;
import vpn.mzzcloud.cn.exception.NotFoundException;
import vpn.mzzcloud.cn.repository.AdminUserRepository;
import vpn.mzzcloud.cn.repository.DownloadTokenRepository;
import vpn.mzzcloud.cn.repository.VpnProfileRepository;
import vpn.mzzcloud.cn.repository.VpnUserRepository;
import vpn.mzzcloud.cn.service.AuditService;
import vpn.mzzcloud.cn.service.CryptoService;
import vpn.mzzcloud.cn.service.VpnCertificateService;
import vpn.mzzcloud.cn.service.VpnUserService;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class VpnUserServiceImpl implements VpnUserService {

    // 仓储组件：负责数据库查询与持久化。
    private final VpnUserRepository vpnUserRepository;
    // 仓储组件：负责数据库查询与持久化。
    private final VpnProfileRepository vpnProfileRepository;
    // 仓储组件：负责数据库查询与持久化。
    private final DownloadTokenRepository downloadTokenRepository;
    // 仓储组件：负责数据库查询与持久化。
    private final AdminUserRepository adminUserRepository;
    // 服务组件：负责业务能力编排。
    private final VpnCertificateService vpnCertificateService;
    // 服务组件：负责业务能力编排。
    private final AuditService auditService;
    // 服务组件：负责业务能力编排。
    private final CryptoService cryptoService;
    // 配置组件：提供系统运行参数。
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param vpnUserRepository 输入参数。
     * @param vpnProfileRepository 输入参数。
     * @param downloadTokenRepository 输入参数。
     * @param adminUserRepository 输入参数。
     * @param vpnCertificateService 输入参数。
     * @param auditService 输入参数。
     * @param cryptoService 输入参数。
     * @param appProperties 输入参数。
     */
    public VpnUserServiceImpl(VpnUserRepository vpnUserRepository,
                              VpnProfileRepository vpnProfileRepository,
                              DownloadTokenRepository downloadTokenRepository,
                              AdminUserRepository adminUserRepository,
                              VpnCertificateService vpnCertificateService,
                              AuditService auditService,
                              CryptoService cryptoService,
                              AppProperties appProperties,
                              ObjectMapper objectMapper) {
        this.vpnUserRepository = vpnUserRepository;
        this.vpnProfileRepository = vpnProfileRepository;
        this.downloadTokenRepository = downloadTokenRepository;
        this.adminUserRepository = adminUserRepository;
        this.vpnCertificateService = vpnCertificateService;
        this.auditService = auditService;
        this.cryptoService = cryptoService;
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
    }

    /**
     * 查询并返回结果。
     *
     * @param keyword 查询关键字。
     * @param status 状态筛选条件。
     * @param pageable 分页参数。
     *
     * @return 分页结果数据。
     */
    @Override
    public PageResponse<UserItemResponse> listUsers(String keyword, UserStatus status, Pageable pageable) {
        String q = keyword == null ? "" : keyword.trim();
        Page<VpnUser> page;
        if (status == null) {
            page = vpnUserRepository.findByUsernameContainingIgnoreCase(q, pageable);
        } else {
            page = vpnUserRepository.findByUsernameContainingIgnoreCaseAndStatus(q, status, pageable);
        }
        return PageResponse.from(page.map(this::toUserItem));
    }

    /**
     * 创建并返回结果。
     *
     * @param request 请求参数对象。
     * @param actor 操作人标识。
     * @param ip 客户端地址。
     * @param ua 客户端标识信息。
     *
     * @return 处理结果对象。
     */
    @Override
    @Transactional
    public CreateUserResponse createUser(CreateUserRequest request, String actor, String ip, String ua) {
        if (vpnUserRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new BadRequestException("Username already exists");
        }

        VpnUser user = new VpnUser();
        user.setUsername(request.getUsername());
        user.setDisplayName(request.getDisplayName());
        user.setStatus(UserStatus.ACTIVE);
        user.setExpiresAt(request.getExpiresAt());
        Integer rotationDay = request.getRotationDay();
        if (rotationDay == null || rotationDay < 1 || rotationDay > 28) {
            rotationDay = Math.min(java.time.LocalDate.now().getDayOfMonth(), 28);
        }
        user.setRotationDay(rotationDay);
        user.setRemark(request.getRemark());
        user = vpnUserRepository.save(user);

        VpnProfile profile = vpnCertificateService.issueProfile(user);
        profile = vpnProfileRepository.save(profile);

        auditService.log(actor, "USER_CREATE", "VPN_USER", String.valueOf(user.getId()), ip, ua, "PASS", "{\"username\":\"" + user.getUsername() + "\"}");
        return new CreateUserResponse(
                user.getId(),
                user.getUsername(),
                profile.getId(),
                profile.getSerialNo(),
                profile.getCertCn(),
                profile.getExpiresAt()
        );
    }

    /**
     * 更新目标数据。
     *
     * @param id 目标标识。
     * @param request 请求参数对象。
     * @param actor 操作人标识。
     * @param ip 客户端地址。
     * @param ua 客户端标识信息。
     *
     * @return 处理结果对象。
     */
    @Override
    @Transactional
    public UserItemResponse updateUser(Long id, UpdateUserRequest request, String actor, String ip, String ua) {
        VpnUser user = vpnUserRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));

        boolean immediateRevoke = false;
        UserStatus finalStatus = user.getStatus();

        if (request.getExpiresAt() != null) {
            user.setExpiresAt(request.getExpiresAt());
            if (request.getExpiresAt().isBefore(Instant.now())) {
                immediateRevoke = true;
                finalStatus = UserStatus.EXPIRED;
            }
        }
        if (request.getRemark() != null) {
            user.setRemark(request.getRemark());
        }
        if (request.getStatus() != null) {
            user.setStatus(request.getStatus());
            finalStatus = request.getStatus();
            if (request.getStatus() == UserStatus.EXPIRED || request.getStatus() == UserStatus.REVOKED) {
                immediateRevoke = true;
            }
        }

        if (immediateRevoke) {
            user.setStatus(finalStatus);
            revokeCurrentProfileAndDisconnect(user, "STATUS_CHANGED");
        }

        vpnUserRepository.save(user);
        auditService.log(actor, "USER_UPDATE", "VPN_USER", String.valueOf(user.getId()), ip, ua, "PASS", null);
        return toUserItem(user);
    }

    /**
     * 删除或失效目标数据。
     *
     * @param id 目标标识。
     * @param reason 操作原因说明。
     * @param actor 操作人标识。
     * @param ip 客户端地址。
     * @param ua 客户端标识信息。
     */
    @Override
    @Transactional
    public void revokeUser(Long id, String reason, String actor, String ip, String ua) {
        VpnUser user = vpnUserRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));

        String effectiveReason = reason == null ? "MANUAL_REVOKE" : reason;
        user.setStatus(UserStatus.REVOKED);
        revokeCurrentProfileAndDisconnect(user, effectiveReason);
        vpnUserRepository.save(user);

        Map<String, Object> metadata = new LinkedHashMap<String, Object>();
        metadata.put("reason", effectiveReason);
        String metadataJson;
        try {
            metadataJson = objectMapper.writeValueAsString(metadata);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize audit metadata", ex);
        }

        auditService.log(actor, "USER_REVOKE", "VPN_USER", String.valueOf(user.getId()), ip, ua, "PASS", metadataJson);
    }

    /**
     * 执行证书轮换处理。
     *
     * @param id 目标标识。
     * @param actor 操作人标识。
     * @param ip 客户端地址。
     * @param ua 客户端标识信息。
     */
    @Override
    @Transactional
    public void rotateUser(Long id, String actor, String ip, String ua) {
        VpnUser user = vpnUserRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BadRequestException("Only active users can rotate");
        }

        vpnProfileRepository.findByUserAndCurrentTrue(user).ifPresent(profile -> {
            vpnCertificateService.revokeProfile(profile, "MANUAL_ROTATE");
            vpnProfileRepository.save(profile);
            vpnCertificateService.disconnectByCn(profile.getCertCn());
        });

        VpnProfile newProfile = vpnCertificateService.issueProfile(user);
        vpnProfileRepository.save(newProfile);

        user.setLastRotatedAt(Instant.now());
        vpnUserRepository.save(user);

        auditService.log(actor, "USER_ROTATE", "VPN_USER", String.valueOf(user.getId()), ip, ua, "PASS", null);
    }

    /**
     * ????????????????????
     *
     * @param id ?????
     * @param actor ??????
     * @param ip ??????
     * @param ua ????????
     */
    @Override
    @Transactional
    public void deleteUser(Long id, String actor, String ip, String ua) {
        VpnUser user = vpnUserRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));

        List<VpnProfile> profiles = vpnProfileRepository.findByUser(user);
        for (VpnProfile profile : profiles) {
            if (profile.getRevokedAt() == null) {
                vpnCertificateService.revokeProfile(profile, "DELETE_USER");
                vpnProfileRepository.save(profile);
                vpnCertificateService.disconnectByCn(profile.getCertCn());
            }
        }

        int tokensDeleted = downloadTokenRepository.deleteByUser(user);
        int profilesDeleted = vpnProfileRepository.deleteByUser(user);
        vpnUserRepository.delete(user);

        auditService.log(actor, "USER_DELETE", "VPN_USER", String.valueOf(id), ip, ua, "PASS",
                "{\"profilesDeleted\":" + profilesDeleted + ",\"tokensDeleted\":" + tokensDeleted + "}");
    }

    /**
     * 创建并返回结果。
     *
     * @param userId 用户标识。
     * @param actor 操作人标识。
     * @param ip 客户端地址。
     * @param ua 客户端标识信息。
     *
     * @return 处理结果对象。
     */
    @Override
    @Transactional
    public DownloadTokenResponse createDownloadToken(Long userId, String actor, String ip, String ua) {
        VpnUser user = vpnUserRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        VpnProfile profile = vpnProfileRepository.findByUserAndCurrentTrue(user)
                .orElseThrow(() -> new BadRequestException("Current profile not found"));

        AdminUser admin = adminUserRepository.findByUsername(actor)
                .orElseThrow(() -> new NotFoundException("Admin not found"));

        String rawToken = UUID.randomUUID().toString() + UUID.randomUUID().toString();
        String tokenHash = cryptoService.sha256(rawToken);

        DownloadToken token = new DownloadToken();
        token.setTokenHash(tokenHash);
        token.setProfile(profile);
        token.setCreatedByAdmin(admin);
        token.setExpiresAt(Instant.now().plusSeconds(60));
        downloadTokenRepository.save(token);

        auditService.log(actor, "DOWNLOAD_TOKEN_CREATE", "VPN_PROFILE", String.valueOf(profile.getId()), ip, ua, "PASS", "{\"userId\":" + userId + "}");

        String url = appProperties.getVpn().getDownloadBaseUrl() + "/api/download/" + rawToken;
        return new DownloadTokenResponse(rawToken, url, token.getExpiresAt());
    }

    /**
     * 校验并处理输入数据。
     *
     * @param token 下载令牌。
     * @param clientIp 客户端来源地址。
     *
     * @return 二进制结果内容。
     */
    @Override
    @Transactional
    public DownloadContent consumeDownloadToken(String token, String clientIp) {
        String hash = cryptoService.sha256(token);
        DownloadToken downloadToken = downloadTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new NotFoundException("Download token invalid"));

        Instant now = Instant.now();
        if (downloadToken.getExpiresAt().isBefore(now)) {
            throw new BadRequestException("Download token expired");
        }

        VpnProfile profile = downloadToken.getProfile();
        if (!profile.isCurrent() || profile.getRevokedAt() != null || profile.getExpiresAt().isBefore(now)) {
            throw new BadRequestException("Profile invalid");
        }

        int affected = downloadTokenRepository.markUsedAtomically(
                downloadToken.getId(),
                now,
                clientIp,
                now
        );
        if (affected == 0) {
            throw new BadRequestException("Download token already used or expired");
        }

        String ovpn = vpnCertificateService.renderOvpnProfile(profile);

        auditService.log(downloadToken.getCreatedByAdmin().getUsername(), "DOWNLOAD_TOKEN_CONSUME", "VPN_PROFILE", String.valueOf(profile.getId()), clientIp, null, "PASS", null);

        VpnUser user = profile.getUser();
        String filename;
        if (user != null && user.getUsername() != null && !user.getUsername().trim().isEmpty()) {
            filename = user.getUsername().trim() + ".ovpn";
        } else {
            filename = "client.ovpn";
        }

        return new DownloadContent(filename, ovpn.getBytes(StandardCharsets.UTF_8));
    }

    // 把用户实体转换为列表项。
    private UserItemResponse toUserItem(VpnUser user) {
        return new UserItemResponse(
                user.getId(),
                user.getUsername(),
                user.getDisplayName(),
                user.getStatus(),
                user.getCreatedAt(),
                user.getExpiresAt(),
                user.getRotationDay(),
                user.getLastRotatedAt(),
                user.getRemark()
        );
    }

    // 删除或失效目标数据。
    private void revokeCurrentProfileAndDisconnect(VpnUser user, String reason) {
        vpnProfileRepository.findByUserAndCurrentTrue(user).ifPresent(profile -> {
            vpnCertificateService.revokeProfile(profile, reason);
            vpnProfileRepository.save(profile);
            vpnCertificateService.disconnectByCn(profile.getCertCn());
        });
    }
}
