/**
 * 数据访问：定义数据库读写方法。
 */
package vpn.mzzcloud.cn.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import vpn.mzzcloud.cn.entity.UserStatus;
import vpn.mzzcloud.cn.entity.VpnUser;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface VpnUserRepository extends JpaRepository<VpnUser, Long> {

    /**
     * 查询并返回业务数据。
     *
     * @param username 用户名。
     *
     * @return 可选结果数据。
     */
    Optional<VpnUser> findByUsername(String username);

    /**
     * 查询并返回业务数据。
     *
     * @param username 用户名。
     * @param status 状态筛选条件。
     * @param pageable 分页参数。
     *
     * @return 分页查询结果。
     */
    Page<VpnUser> findByUsernameContainingIgnoreCaseAndStatus(String username, UserStatus status, Pageable pageable);

    /**
     * 查询并返回业务数据。
     *
     * @param username 用户名。
     * @param pageable 分页参数。
     *
     * @return 分页查询结果。
     */
    Page<VpnUser> findByUsernameContainingIgnoreCase(String username, Pageable pageable);

    /**
     * 查询并返回业务数据。
     *
     * @param status 状态筛选条件。
     * @param rotationDay 输入参数。
     *
     * @return 列表结果数据。
     */
    List<VpnUser> findByStatusAndRotationDay(UserStatus status, Integer rotationDay);

    /**
     * 查询并返回业务数据。
     *
     * @param status 状态筛选条件。
     * @param cutoff 清理截止时间。
     *
     * @return 列表结果数据。
     */
    List<VpnUser> findByStatusAndExpiresAtBefore(UserStatus status, Instant cutoff);

    /**
     * 定义数据访问能力。
     *
     * @param status 状态筛选条件。
     *
     * @return 影响记录数量。
     */
    long countByStatus(UserStatus status);

    /**
     * 定义数据访问能力。
     *
     * @param status 状态筛选条件。
     * @param cutoff 清理截止时间。
     *
     * @return 影响记录数量。
     */
    long countByStatusAndExpiresAtBefore(UserStatus status, Instant cutoff);

    /**
     * 定义数据访问能力。
     *
     * @param status 状态筛选条件。
     * @param start 输入参数。
     * @param end 输入参数。
     *
     * @return 影响记录数量。
     */
    long countByStatusAndExpiresAtBetween(UserStatus status, Instant start, Instant end);
}
