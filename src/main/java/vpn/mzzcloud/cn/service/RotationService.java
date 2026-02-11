/**
 * 服务接口：定义业务能力。
 */
package vpn.mzzcloud.cn.service;

public interface RotationService {

    /**
     * 触发定时任务或流程。
     *
     * @return 影响记录数量。
     */
    int runDailyRotation();

    /**
     * 触发定时任务或流程。
     *
     * @return 影响记录数量。
     */
    int runExpirySweep();

    /**
     * 处理当前业务逻辑。
     *
     * @return 影响记录数量。
     */
    int cleanupDownloadTokens();
}
