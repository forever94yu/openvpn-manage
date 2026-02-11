/**
 * 服务实现：处理核心业务逻辑。
 */
package vpn.mzzcloud.cn.service.impl;

import org.springframework.stereotype.Service;
import vpn.mzzcloud.cn.service.TotpService;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.time.Instant;
import java.util.Base64;

@Service
public class TotpServiceImpl implements TotpService {

    /**
     * 处理鉴权相关逻辑。
     *
     * @param base32Secret 输入参数。
     * @param code 输入参数。
     * @param allowedWindow 输入参数。
     *
     * @return 处理是否成功。
     */
    @Override
    public boolean verify(String base32Secret, String code, int allowedWindow) {
        long currentStep = Instant.now().getEpochSecond() / 30;
        for (int offset = -allowedWindow; offset <= allowedWindow; offset++) {
            String generated = generateTotp(base32Secret, currentStep + offset);
            if (generated.equals(code)) {
                return true;
            }
        }
        return false;
    }

    // 创建并返回处理结果。
    private String generateTotp(String base32Secret, long timestep) {
        try {
            byte[] key = decodeBase32(base32Secret);
            byte[] data = ByteBuffer.allocate(8).putLong(timestep).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);

            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);

            int otp = binary % 1_000_000;
            return String.format("%06d", otp);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate TOTP", ex);
        }
    }

    // 处理当前业务逻辑。
    private byte[] decodeBase32(String value) {
        String normalized = value.replace("=", "").toUpperCase();
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
        int outputLength = normalized.length() * 5 / 8;
        byte[] result = new byte[outputLength];

        int buffer = 0;
        int bitsLeft = 0;
        int index = 0;
        for (char c : normalized.toCharArray()) {
            int val = alphabet.indexOf(c);
            if (val < 0) {
                throw new IllegalArgumentException("Invalid Base32 secret");
            }
            buffer <<= 5;
            buffer |= val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                result[index++] = (byte) ((buffer >> (bitsLeft - 8)) & 0xFF);
                bitsLeft -= 8;
                if (index == outputLength) {
                    break;
                }
            }
        }
        return result;
    }
}
