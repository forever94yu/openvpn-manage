/**
 * 控制器：处理后台接口请求。
 */
package vpn.mzzcloud.cn.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vpn.mzzcloud.cn.dto.common.ApiResponse;
import vpn.mzzcloud.cn.dto.dashboard.DashboardSummaryResponse;
import vpn.mzzcloud.cn.service.DashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    // 服务组件：负责业务能力编排。
    private final DashboardService dashboardService;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param dashboardService 输入参数。
     */
    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * 处理当前业务逻辑。
     *
     * @return 统一接口响应数据。
     */
    @GetMapping("/summary")
    public ApiResponse<DashboardSummaryResponse> summary() {
        return ApiResponse.ok(dashboardService.summary());
    }
}
