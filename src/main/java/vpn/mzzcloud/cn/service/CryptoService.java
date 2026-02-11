/**
 * 服务接口：定义业务能力。
 */
package vpn.mzzcloud.cn.service;

public interface CryptoService {

    /**
     * 处理当前业务逻辑。
     *
     * @param plainText 输入参数。
     *
     * @return 字符串结果。
     */
    String encrypt(String plainText);

    /**
     * 处理当前业务逻辑。
     *
     * @param cipherText 输入参数。
     *
     * @return 字符串结果。
     */
    String decrypt(String cipherText);

    /**
     * 处理当前业务逻辑。
     *
     * @param plainText 输入参数。
     *
     * @return 字符串结果。
     */
    String sha256(String plainText);
}
