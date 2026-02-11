/**
 * 数据访问：定义数据库读写方法。
 */
package vpn.mzzcloud.cn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import vpn.mzzcloud.cn.entity.VpnProfile;
import vpn.mzzcloud.cn.entity.VpnUser;

import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VpnProfileRepository extends JpaRepository<VpnProfile, Long> {

    /**
     * 查询并返回业务数据。
     *
     * @param user 输入参数。
     *
     * @return 可选结果数据。
     */
    Optional<VpnProfile> findByUserAndCurrentTrue(VpnUser user);

    List<VpnProfile> findByUser(VpnUser user);

    @Modifying
    @Query("delete from VpnProfile p where p.user = :user")
    int deleteByUser(@Param("user") VpnUser user);

}
