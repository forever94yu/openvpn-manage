/**
 * 实体定义：描述数据结构。
 */
package vpn.mzzcloud.cn.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "admin_user")
public class AdminUser extends AbstractAuditableEntity {

    // 主键标识。
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 用户名。
    @Column(nullable = false, unique = true, length = 64)
    private String username;

    // 管理员密码哈希。
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    // 双因子密钥密文。
    @Column(name = "totp_secret_enc", nullable = false, length = 255)
    private String totpSecretEnc;

    // 布尔状态字段。
    @Column(name = "is_locked", nullable = false)
    private boolean locked;

    // 时间字段。
    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    // 数值字段。
    @Column(name = "failed_attempts", nullable = false)
    private Integer failedAttempts = 0;

    // 时间字段。
    @Column(name = "lock_until")
    private Instant lockUntil;
}

