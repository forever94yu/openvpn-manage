/**
 * 控制器：处理后台接口请求。
 */
package vpn.mzzcloud.cn.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vpn.mzzcloud.cn.dto.common.ApiResponse;
import vpn.mzzcloud.cn.service.RotationService;

import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/internal/tasks")
public class InternalTaskController {

    // 服务组件：负责业务能力编排。
    private final RotationService rotationService;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param rotationService 输入参数。
     */
    public InternalTaskController(RotationService rotationService) {
        this.rotationService = rotationService;
    }

    // 处理当前业务逻辑。
    @PostMapping("/rotate")
    public ApiResponse<Map<String, Integer>> rotate() {
        int count = rotationService.runDailyRotation();
        return ApiResponse.ok(Collections.singletonMap("rotated", count));
    }

    // 处理当前业务逻辑。
    @PostMapping("/expiry")
    public ApiResponse<Map<String, Integer>> expiry() {
        int count = rotationService.runExpirySweep();
        return ApiResponse.ok(Collections.singletonMap("expired", count));
    }

    // 处理当前业务逻辑。
    @PostMapping("/token-cleanup")
    public ApiResponse<Map<String, Integer>> cleanup() {
        int count = rotationService.cleanupDownloadTokens();
        return ApiResponse.ok(Collections.singletonMap("cleaned", count));
    }
}
