/**
 * 定时任务：执行周期性处理逻辑。
 */
package vpn.mzzcloud.cn.task;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vpn.mzzcloud.cn.service.RotationService;

@Slf4j
@Component
public class RotationTasks {

    // 服务组件：负责业务能力编排。
    private final RotationService rotationService;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param rotationService 输入参数。
     */
    public RotationTasks(RotationService rotationService) {
        this.rotationService = rotationService;
    }

    /**
     * 处理当前业务逻辑。
     */
    @Scheduled(cron = "0 5 0 * * *")
    public void dailyRotation() {
        int count = rotationService.runDailyRotation();
        log.info("Daily rotation finished, rotated users={}", count);
    }

    /**
     * 处理当前业务逻辑。
     */
    @Scheduled(cron = "0 */5 * * * *")
    public void expirySweep() {
        int count = rotationService.runExpirySweep();
        if (count > 0) {
            log.info("Expiry sweep done, expired users={}", count);
        }
    }

    /**
     * 处理当前业务逻辑。
     */
    @Scheduled(cron = "0 */2 * * * *")
    public void cleanupTokens() {
        int count = rotationService.cleanupDownloadTokens();
        if (count > 0) {
            log.info("Cleaned used/expired download tokens={}", count);
        }
    }
}
