/**
 * 服务实现：处理核心业务逻辑。
 */
package vpn.mzzcloud.cn.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vpn.mzzcloud.cn.entity.UserStatus;
import vpn.mzzcloud.cn.entity.VpnProfile;
import vpn.mzzcloud.cn.entity.VpnUser;
import vpn.mzzcloud.cn.repository.DownloadTokenRepository;
import vpn.mzzcloud.cn.repository.VpnProfileRepository;
import vpn.mzzcloud.cn.repository.VpnUserRepository;
import vpn.mzzcloud.cn.service.AuditService;
import vpn.mzzcloud.cn.service.RotationService;
import vpn.mzzcloud.cn.service.VpnCertificateService;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class RotationServiceImpl implements RotationService {

    // 仓储组件：负责数据库查询与持久化。
    private final VpnUserRepository vpnUserRepository;
    // 仓储组件：负责数据库查询与持久化。
    private final VpnProfileRepository vpnProfileRepository;
    // 仓储组件：负责数据库查询与持久化。
    private final DownloadTokenRepository downloadTokenRepository;
    // 服务组件：负责业务能力编排。
    private final VpnCertificateService vpnCertificateService;
    // 服务组件：负责业务能力编排。
    private final AuditService auditService;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param vpnUserRepository 输入参数。
     * @param vpnProfileRepository 输入参数。
     * @param downloadTokenRepository 输入参数。
     * @param vpnCertificateService 输入参数。
     * @param auditService 输入参数。
     */
    public RotationServiceImpl(VpnUserRepository vpnUserRepository,
                               VpnProfileRepository vpnProfileRepository,
                               DownloadTokenRepository downloadTokenRepository,
                               VpnCertificateService vpnCertificateService,
                               AuditService auditService) {
        this.vpnUserRepository = vpnUserRepository;
        this.vpnProfileRepository = vpnProfileRepository;
        this.downloadTokenRepository = downloadTokenRepository;
        this.vpnCertificateService = vpnCertificateService;
        this.auditService = auditService;
    }

    /**
     * 触发定时任务或流程。
     *
     * @return 影响记录数量。
     */
    @Override
    @Transactional
    public int runDailyRotation() {
        int today = Math.min(LocalDate.now().getDayOfMonth(), 28);
        List<VpnUser> users = vpnUserRepository.findByStatusAndRotationDay(UserStatus.ACTIVE, today);
        AtomicInteger rotated = new AtomicInteger(0);

        for (VpnUser user : users) {
            if (user.getExpiresAt().isBefore(Instant.now())) {
                continue;
            }

            vpnProfileRepository.findByUserAndCurrentTrue(user).ifPresent(old -> {
                vpnCertificateService.revokeProfile(old, "AUTO_ROTATE");
                vpnProfileRepository.save(old);
                vpnCertificateService.disconnectByCn(old.getCertCn());
            });

            VpnProfile newProfile = vpnCertificateService.issueProfile(user);
            vpnProfileRepository.save(newProfile);
            user.setLastRotatedAt(Instant.now());
            vpnUserRepository.save(user);
            rotated.incrementAndGet();
            auditService.log("system", "AUTO_ROTATE", "VPN_USER", String.valueOf(user.getId()), null, null, "PASS", null);
        }
        return rotated.get();
    }

    /**
     * 触发定时任务或流程。
     *
     * @return 影响记录数量。
     */
    @Override
    @Transactional
    public int runExpirySweep() {
        List<VpnUser> expired = vpnUserRepository.findByStatusAndExpiresAtBefore(UserStatus.ACTIVE, Instant.now());
        int count = 0;

        for (VpnUser user : expired) {
            user.setStatus(UserStatus.EXPIRED);
            vpnProfileRepository.findByUserAndCurrentTrue(user).ifPresent(profile -> {
                vpnCertificateService.revokeProfile(profile, "AUTO_EXPIRE");
                vpnProfileRepository.save(profile);
                vpnCertificateService.disconnectByCn(profile.getCertCn());
            });
            vpnUserRepository.save(user);
            count++;
            auditService.log("system", "AUTO_EXPIRE", "VPN_USER", String.valueOf(user.getId()), null, null, "PASS", null);
        }
        return count;
    }

    /**
     * 处理当前业务逻辑。
     *
     * @return 影响记录数量。
     */
    @Override
    @Transactional
    public int cleanupDownloadTokens() {
        int cleaned = downloadTokenRepository.cleanupExpired(Instant.now());
        if (cleaned > 0) {
            auditService.log("system", "TOKEN_CLEANUP", "DOWNLOAD_TOKEN", "*", null, null, "PASS", "{\"count\":" + cleaned + "}");
        }
        return cleaned;
    }
}
