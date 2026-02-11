/**
 * 配置类：负责系统配置与初始化。
 */
package vpn.mzzcloud.cn.config;

import javax.annotation.PostConstruct;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vpn.mzzcloud.cn.entity.AdminUser;
import vpn.mzzcloud.cn.repository.AdminUserRepository;
import vpn.mzzcloud.cn.service.CryptoService;

@Component
public class BootstrapDataInitializer {

    // 仓储组件：负责数据库查询与持久化。
    private final AdminUserRepository adminUserRepository;
    // 业务字段数据。
    private final PasswordEncoder passwordEncoder;
    // 服务组件：负责业务能力编排。
    private final CryptoService cryptoService;
    // 配置组件：提供系统运行参数。
    private final AppProperties appProperties;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param adminUserRepository 输入参数。
     * @param passwordEncoder 输入参数。
     * @param cryptoService 输入参数。
     * @param appProperties 输入参数。
     */
    public BootstrapDataInitializer(AdminUserRepository adminUserRepository,
                                    PasswordEncoder passwordEncoder,
                                    CryptoService cryptoService,
                                    AppProperties appProperties) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.cryptoService = cryptoService;
        this.appProperties = appProperties;
    }

    /**
     * 处理当前业务逻辑。
     */
    @PostConstruct
    @Transactional
    public void init() {
        if (adminUserRepository.count() > 0) {
            return;
        }

        String username = appProperties.getSecurity().getBootstrapUsername();

        AdminUser adminUser = new AdminUser();
        adminUser.setUsername(username);
        adminUser.setPasswordHash(passwordEncoder.encode(appProperties.getSecurity().getBootstrapPassword()));
        adminUser.setTotpSecretEnc(cryptoService.encrypt(appProperties.getSecurity().getBootstrapTotpSecret()));
        adminUser.setLocked(false);
        adminUserRepository.save(adminUser);
    }
}

