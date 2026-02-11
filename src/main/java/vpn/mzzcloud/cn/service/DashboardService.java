/**
 * 服务接口：定义业务能力。
 */
package vpn.mzzcloud.cn.service;

import vpn.mzzcloud.cn.dto.dashboard.DashboardSummaryResponse;

public interface DashboardService {

    /**
     * 处理当前业务逻辑。
     *
     * @return 处理结果对象。
     */
    DashboardSummaryResponse summary();
}
