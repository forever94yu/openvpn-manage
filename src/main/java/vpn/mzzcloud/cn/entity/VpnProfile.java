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
@Table(name = "vpn_profile", indexes = {
        @Index(name = "idx_vpn_profile_user_id", columnList = "user_id"),
        @Index(name = "idx_vpn_profile_current", columnList = "is_current")
})
public class VpnProfile extends AbstractAuditableEntity {

    // 主键标识。
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 业务字段数据。
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private VpnUser user;

    // 文本字段。
    @Column(name = "serial_no", nullable = false, length = 64)
    private String serialNo;

    // 文本字段。
    @Column(name = "cert_cn", nullable = false, length = 128)
    private String certCn;

    // 时间字段。
    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    // 到期时间。
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    // 时间字段。
    @Column(name = "revoked_at")
    private Instant revokedAt;

    // 文本字段。
    @Column(name = "revocation_reason", length = 128)
    private String revocationReason;

    // 布尔状态字段。
    @Column(name = "is_current", nullable = false)
    private boolean current = true;
}

