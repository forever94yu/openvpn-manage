/**
 * 配置类：负责系统配置与初始化。
 */
package vpn.mzzcloud.cn.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    // 业务字段数据。
    private Security security = new Security();
    private String internalToken;
    // 业务字段数据。
    private Vpn vpn = new Vpn();

    @Getter
    @Setter
    public static class Security {
        // 文本字段。
        private String jwtSecret;
        // 数值字段。
        private long accessTtlSeconds = 900;
        // 数值字段。
        private long refreshTtlSeconds = 604800;
        // 数值字段。
        private long challengeTtlSeconds = 120;
        // 数值字段。
        private int maxFailedAttempts = 5;
        // 数值字段。
        private long lockMinutes = 15;
        // 文本字段。
        private String aesKey;
        // 文本字段。
        private String tokenPepper;
        // 文本字段。
        private String bootstrapUsername = "admin";
        // 文本字段。
        private String bootstrapPassword;
        // 文本字段。
        private String bootstrapTotpSecret;
    }

    @Getter
    @Setter
    public static class Vpn {
        // 布尔状态字段。
        private boolean mockPki = true;
        // 文本字段。
        private String serverHost = "vpn.example.com";
        // 数值字段。
        private int serverPort = 1194;
        // 文本字段。
        private String protocol = "udp";
        // 文本字段。
        private String easyRsaDir = "/opt/vpn-admin/pki/easy-rsa";
        // 文本字段。
        private String pkiDir = "/opt/vpn-admin/pki/easy-rsa/pki";
        // 文本字段。
        private String openvpnDir = "/etc/openvpn/server";
        // 文本字段。
        private String clientTemplatePath = "/opt/vpn-admin/backend/templates/client.ovpn.tpl";
        // 文本字段。
        private String tlsCryptKeyPath = "/etc/openvpn/server/tls-crypt.key";
        // 文本字段。
        private String disconnectCommandTemplate = "";
        // 文本字段。
        private String downloadBaseUrl = "https://admin.example.com";
    }
}
