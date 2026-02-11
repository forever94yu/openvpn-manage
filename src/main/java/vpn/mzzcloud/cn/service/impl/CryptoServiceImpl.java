/**
 * 服务实现：处理核心业务逻辑。
 */
package vpn.mzzcloud.cn.service.impl;

import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Service;
import vpn.mzzcloud.cn.config.AppProperties;
import vpn.mzzcloud.cn.service.CryptoService;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class CryptoServiceImpl implements CryptoService {

    private static final String V2_PREFIX = "v2:";
    private static final int GCM_IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;

    // 配置组件：提供系统运行参数。
    private final AppProperties appProperties;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param appProperties 输入参数。
     */
    public CryptoServiceImpl(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    /**
     * 处理当前业务逻辑。
     *
     * @param plainText 输入参数。
     *
     * @return 字符串结果。
     */
    @Override
    public String encrypt(String plainText) {
        try {
            byte[] iv = new byte[GCM_IV_BYTES];
            new SecureRandom().nextBytes(iv);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            SecretKeySpec keySpec = getAesKeySpec();
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            byte[] packed = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, packed, 0, iv.length);
            System.arraycopy(encrypted, 0, packed, iv.length, encrypted.length);
            return V2_PREFIX + Base64.getEncoder().encodeToString(packed);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to encrypt", ex);
        }
    }

    /**
     * 处理当前业务逻辑。
     *
     * @param cipherText 输入参数。
     *
     * @return 字符串结果。
     */
    @Override
    public String decrypt(String cipherText) {
        try {
            if (cipherText != null && cipherText.startsWith(V2_PREFIX)) {
                return decryptV2(cipherText.substring(V2_PREFIX.length()));
            }

            return decryptLegacy(cipherText);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to decrypt", ex);
        }
    }

    private String decryptV2(String base64) throws Exception {
        byte[] packed = Base64.getDecoder().decode(base64);
        if (packed.length <= GCM_IV_BYTES) {
            throw new IllegalArgumentException("Ciphertext too short");
        }

        byte[] iv = new byte[GCM_IV_BYTES];
        byte[] encrypted = new byte[packed.length - GCM_IV_BYTES];
        System.arraycopy(packed, 0, iv, 0, iv.length);
        System.arraycopy(packed, iv.length, encrypted, 0, encrypted.length);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        SecretKeySpec keySpec = getAesKeySpec();
        cipher.init(Cipher.DECRYPT_MODE, keySpec, new GCMParameterSpec(GCM_TAG_BITS, iv));
        byte[] decrypted = cipher.doFinal(encrypted);
        return new String(decrypted, StandardCharsets.UTF_8);
    }

    private String decryptLegacy(String cipherText) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        SecretKeySpec keySpec = getAesKeySpec();
        cipher.init(Cipher.DECRYPT_MODE, keySpec);
        byte[] decoded = Base64.getDecoder().decode(cipherText);
        byte[] decrypted = cipher.doFinal(decoded);
        return new String(decrypted, StandardCharsets.UTF_8);
    }

    /**
     * 处理当前业务逻辑。
     *
     * @param plainText 输入参数。
     *
     * @return 字符串结果。
     */
    @Override
    public String sha256(String plainText) {
        return DigestUtils.sha256Hex(plainText + appProperties.getSecurity().getTokenPepper());
    }

    // 返回对应数据。
    private SecretKeySpec getAesKeySpec() {
        byte[] key = appProperties.getSecurity().getAesKey().getBytes(StandardCharsets.UTF_8);
        byte[] normalized = new byte[32];
        int copyLength = Math.min(key.length, normalized.length);
        System.arraycopy(key, 0, normalized, 0, copyLength);
        return new SecretKeySpec(normalized, "AES");
    }
}
