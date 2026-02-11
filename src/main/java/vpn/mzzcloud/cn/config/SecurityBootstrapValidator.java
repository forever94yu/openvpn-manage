/**
 * 配置类：负责系统配置与初始化。
 */
package vpn.mzzcloud.cn.config;

import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;

@Component
public class SecurityBootstrapValidator {

    private final AppProperties appProperties;

    public SecurityBootstrapValidator(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @PostConstruct
    public void validate() {
        String activeProfiles = System.getProperty("spring.profiles.active", "");
        String envProfiles = System.getenv("SPRING_PROFILES_ACTIVE");
        if (containsProfile(activeProfiles, "dev") || containsProfile(activeProfiles, "test")
                || containsProfile(envProfiles, "dev") || containsProfile(envProfiles, "test")) {
            return;
        }

        List<String> missing = new ArrayList<String>();
        if (isBlank(appProperties.getInternalToken())) {
            missing.add("APP_INTERNAL_TOKEN");
        }

        AppProperties.Security security = appProperties.getSecurity();
        if (security == null) {
            missing.add("APP_JWT_SECRET");
            missing.add("APP_AES_KEY");
            missing.add("APP_TOKEN_PEPPER");
            missing.add("APP_BOOTSTRAP_PASSWORD");
            missing.add("APP_BOOTSTRAP_TOTP_SECRET");
        } else {
            if (isBlank(security.getJwtSecret())) {
                missing.add("APP_JWT_SECRET");
            }
            if (isBlank(security.getAesKey())) {
                missing.add("APP_AES_KEY");
            }
            if (isBlank(security.getTokenPepper())) {
                missing.add("APP_TOKEN_PEPPER");
            }
            if (isBlank(security.getBootstrapPassword())) {
                missing.add("APP_BOOTSTRAP_PASSWORD");
            }
            if (isBlank(security.getBootstrapTotpSecret())) {
                missing.add("APP_BOOTSTRAP_TOTP_SECRET");
            }
        }

        if (!missing.isEmpty()) {
            throw new IllegalStateException("Missing required security environment variables: "
                    + String.join(", ", missing)
                    + ". Please set them in /etc/vpn-admin/backend.env");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static boolean containsProfile(String profiles, String target) {
        if (profiles == null || profiles.trim().isEmpty()) {
            return false;
        }
        String[] parts = profiles.split(",");
        for (String p : parts) {
            if (target.equalsIgnoreCase(p.trim())) {
                return true;
            }
        }
        return false;
    }
}
