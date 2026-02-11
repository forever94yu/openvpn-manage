/**
 * 数据访问：定义数据库读写方法。
 */
package vpn.mzzcloud.cn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import vpn.mzzcloud.cn.entity.DownloadToken;
import vpn.mzzcloud.cn.entity.VpnUser;

import java.time.Instant;
import java.util.Optional;

public interface DownloadTokenRepository extends JpaRepository<DownloadToken, Long> {

    /**
     * 查询并返回业务数据。
     *
     * @param tokenHash 令牌哈希值。
     *
     * @return 可选结果数据。
     */
    Optional<DownloadToken> findByTokenHash(String tokenHash);

    /**
     * 清理过期或已使用令牌。
     *
     * @param cutoff 清理截止时间。
     *
     * @return 影响记录数量。
     */
    @Modifying
    @Query("delete from DownloadToken d where d.expiresAt < :cutoff or d.usedAt is not null")
    int cleanupExpired(@Param("cutoff") Instant cutoff);

    @Modifying
    @Query("update DownloadToken d set d.usedAt = :usedAt, d.clientIp = :clientIp " +
            "where d.id = :id and d.usedAt is null and d.expiresAt >= :now")
    /**
     * 原子更新令牌使用状态。
     *
     * @param id 目标标识。
     * @param usedAt 令牌使用时间。
     * @param clientIp 客户端来源地址。
     * @param now 当前时间。
     *
     * @return 影响记录数量。
     */
    int markUsedAtomically(@Param("id") Long id,
                           @Param("usedAt") Instant usedAt,
                           @Param("clientIp") String clientIp,
                           @Param("now") Instant now);

    @Query(value = "select d from DownloadToken d join fetch d.profile p join fetch p.user u join fetch d.createdByAdmin a",
            countQuery = "select count(d) from DownloadToken d")
    /**
     * 分页查询下载记录明细。
     *
     * @param pageable 分页参数。
     *
     * @return 分页查询结果。
     */
    Page<DownloadToken> findAllWithDetails(Pageable pageable);

    @Modifying
    @Query("delete from DownloadToken d where d.profile.id in (select p.id from VpnProfile p where p.user = :user)")
    int deleteByUser(@Param("user") VpnUser user);

}
