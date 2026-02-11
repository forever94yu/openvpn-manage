/**
 * 实体定义：描述数据结构。
 */
package vpn.mzzcloud.cn.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Index;
import javax.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "vpn_user", indexes = {
        @Index(name = "idx_vpn_user_status", columnList = "status"),
        @Index(name = "idx_vpn_user_rotation_day", columnList = "rotation_day")
})
public class VpnUser extends AbstractAuditableEntity {

    // 主键标识。
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 用户名。
    @Column(nullable = false, unique = true, length = 64)
    private String username;

    // 显示名称。
    @Column(name = "display_name", nullable = false, length = 128)
    private String displayName;

    // 当前状态。
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private UserStatus status = UserStatus.ACTIVE;

    // 到期时间。
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    // 每月轮换日。
    @Column(name = "rotation_day", nullable = false)
    private Integer rotationDay;

    // 最近轮换时间。
    @Column(name = "last_rotated_at")
    private Instant lastRotatedAt;

    // 备注信息。
    @Column(name = "remark", length = 255)
    private String remark;
}

