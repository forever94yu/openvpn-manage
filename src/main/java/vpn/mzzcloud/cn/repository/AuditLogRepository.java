/**
 * 数据访问：定义数据库读写方法。
 */
package vpn.mzzcloud.cn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vpn.mzzcloud.cn.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
