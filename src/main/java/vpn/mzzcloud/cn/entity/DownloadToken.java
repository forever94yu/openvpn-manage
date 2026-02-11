/**
 * 实体定义：描述数据结构。
 */
package vpn.mzzcloud.cn.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Index;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "download_token", indexes = {
        @Index(name = "idx_download_token_hash", columnList = "token_hash", unique = true),
        @Index(name = "idx_download_token_exp", columnList = "expires_at")
})
public class DownloadToken extends AbstractAuditableEntity {

    // 主键标识。
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 下载令牌哈希值。
    @Column(name = "token_hash", nullable = false, unique = true, length = 128)
    private String tokenHash;

    // 关联证书配置。
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private VpnProfile profile;

    // 令牌创建管理员。
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_admin", nullable = false)
    private AdminUser createdByAdmin;

    // 到期时间。
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    // 令牌实际使用时间。
    @Column(name = "used_at")
    private Instant usedAt;

    // 客户端来源地址。
    @Column(name = "client_ip", length = 64)
    private String clientIp;
}

