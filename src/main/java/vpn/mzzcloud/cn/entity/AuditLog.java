/**
 * 实体定义：描述数据结构。
 */
package vpn.mzzcloud.cn.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Index;
import javax.persistence.Lob;
import javax.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "audit_log", indexes = {
        @Index(name = "idx_audit_log_actor", columnList = "actor"),
        @Index(name = "idx_audit_log_action", columnList = "action"),
        @Index(name = "idx_audit_log_created", columnList = "created_at")
})
public class AuditLog extends AbstractAuditableEntity {

    // 主键标识。
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 文本字段。
    @Column(nullable = false, length = 64)
    private String actor;

    // 审计动作类型。
    @Column(nullable = false, length = 64)
    private String action;

    // 审计目标类型。
    @Column(name = "target_type", length = 64)
    private String targetType;

    // 审计目标标识。
    @Column(name = "target_id", length = 64)
    private String targetId;

    // 客户端地址。
    @Column(length = 64)
    private String ip;

    // 客户端标识信息。
    @Column(length = 255)
    private String ua;

    // 审计执行结果。
    @Column(length = 32)
    private String result;

    // 审计扩展信息。
    @Lob
    @Column(name = "metadata_json")
    private String metadataJson;
}

