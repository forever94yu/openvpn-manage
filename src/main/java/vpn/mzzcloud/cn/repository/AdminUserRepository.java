/**
 * 数据访问：定义数据库读写方法。
 */
package vpn.mzzcloud.cn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vpn.mzzcloud.cn.entity.AdminUser;

import java.util.Optional;

public interface AdminUserRepository extends JpaRepository<AdminUser, Long> {

    /**
     * 查询并返回业务数据。
     *
     * @param username 用户名。
     *
     * @return 可选结果数据。
     */
    Optional<AdminUser> findByUsername(String username);
}
