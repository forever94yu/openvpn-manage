/**
 * 服务接口：定义业务能力。
 */
package vpn.mzzcloud.cn.service;

import vpn.mzzcloud.cn.entity.VpnProfile;
import vpn.mzzcloud.cn.entity.VpnUser;

public interface VpnCertificateService {

    /**
     * 创建并返回处理结果。
     *
     * @param user 输入参数。
     *
     * @return 处理结果对象。
     */
    VpnProfile issueProfile(VpnUser user);

    /**
     * 吊销或失效目标数据。
     *
     * @param profile 输入参数。
     * @param reason 操作原因说明。
     */
    void revokeProfile(VpnProfile profile, String reason);

    /**
     * 创建并返回处理结果。
     *
     * @param profile 输入参数。
     *
     * @return 字符串结果。
     */
    String renderOvpnProfile(VpnProfile profile);

    /**
     * 处理当前业务逻辑。
     *
     * @param certCn 输入参数。
     */
    void disconnectByCn(String certCn);
}
