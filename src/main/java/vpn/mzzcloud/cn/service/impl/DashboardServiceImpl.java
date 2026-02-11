/**
 * 服务实现：处理核心业务逻辑。
 */
package vpn.mzzcloud.cn.service.impl;

import org.springframework.stereotype.Service;
import vpn.mzzcloud.cn.dto.dashboard.DashboardSummaryResponse;
import vpn.mzzcloud.cn.entity.UserStatus;
import vpn.mzzcloud.cn.repository.VpnUserRepository;
import vpn.mzzcloud.cn.service.DashboardService;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class DashboardServiceImpl implements DashboardService {

    // 仓储组件：负责数据库查询与持久化。
    private final VpnUserRepository vpnUserRepository;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param vpnUserRepository 输入参数。
     */
    public DashboardServiceImpl(VpnUserRepository vpnUserRepository) {
        this.vpnUserRepository = vpnUserRepository;
    }

    /**
     * 处理当前业务逻辑。
     *
     * @return 处理结果对象。
     */
    @Override
    public DashboardSummaryResponse summary() {
        Instant now = Instant.now();
        Instant day7 = now.plus(7, ChronoUnit.DAYS);
        Instant day30 = now.plus(30, ChronoUnit.DAYS);
        int today = java.time.LocalDate.now().getDayOfMonth();
        int rotationDay = Math.min(today, 28);

        long total = vpnUserRepository.count();
        long active = vpnUserRepository.countByStatus(UserStatus.ACTIVE);
        long exp7 = vpnUserRepository.countByStatusAndExpiresAtBetween(UserStatus.ACTIVE, now, day7);
        long exp30 = vpnUserRepository.countByStatusAndExpiresAtBetween(UserStatus.ACTIVE, now, day30);
        long rotate = vpnUserRepository.findByStatusAndRotationDay(UserStatus.ACTIVE, rotationDay).size();

        return new DashboardSummaryResponse(total, active, exp7, exp30, rotate);
    }
}
