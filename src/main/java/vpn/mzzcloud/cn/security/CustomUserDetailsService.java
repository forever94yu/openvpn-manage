/**
 * 安全组件：处理认证与鉴权逻辑。
 */
package vpn.mzzcloud.cn.security;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import vpn.mzzcloud.cn.entity.AdminUser;
import vpn.mzzcloud.cn.repository.AdminUserRepository;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    // 仓储组件：负责数据库查询与持久化。
    private final AdminUserRepository adminUserRepository;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param adminUserRepository 输入参数。
     */
    public CustomUserDetailsService(AdminUserRepository adminUserRepository) {
        this.adminUserRepository = adminUserRepository;
    }

    /**
     * 查询并返回业务数据。
     *
     * @param username 用户名。
     *
     * @return 处理结果对象。
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AdminUser adminUser = adminUserRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Admin not found"));

        boolean accountLocked = adminUser.isLocked();
        if (adminUser.getLockUntil() != null && adminUser.getLockUntil().isAfter(Instant.now())) {
            accountLocked = true;
        }

        return User.withUsername(adminUser.getUsername())
                .password(adminUser.getPasswordHash())
                .authorities(Collections.<SimpleGrantedAuthority>singletonList(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .accountLocked(accountLocked)
                .disabled(false)
                .build();
    }
}
