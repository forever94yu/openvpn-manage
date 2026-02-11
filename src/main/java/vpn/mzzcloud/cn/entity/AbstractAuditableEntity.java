/**
 * 实体定义：描述数据结构。
 */
package vpn.mzzcloud.cn.entity;

import javax.persistence.Column;
import javax.persistence.MappedSuperclass;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@MappedSuperclass
public abstract class AbstractAuditableEntity {

    // 时间字段。
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // 时间字段。
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // 处理当前业务逻辑。
    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    // 处理当前业务逻辑。
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}

