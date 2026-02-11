/**
 * 服务接口：定义业务能力。
 */
package vpn.mzzcloud.cn.service;

public interface TotpService {

    /**
     * 校验并处理输入数据。
     *
     * @param base32Secret 输入参数。
     * @param code 输入参数。
     * @param allowedWindow 输入参数。
     *
     * @return 处理是否成功。
     */
    boolean verify(String base32Secret, String code, int allowedWindow);
}
