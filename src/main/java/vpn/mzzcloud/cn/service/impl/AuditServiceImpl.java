/**
 * 服务实现：处理核心业务逻辑。
 */
package vpn.mzzcloud.cn.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vpn.mzzcloud.cn.entity.AuditLog;
import vpn.mzzcloud.cn.repository.AuditLogRepository;
import vpn.mzzcloud.cn.service.AuditService;

@Service
public class AuditServiceImpl implements AuditService {

    // 仓储组件：负责数据库查询与持久化。
    private final AuditLogRepository auditLogRepository;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param auditLogRepository 输入参数。
     */
    public AuditServiceImpl(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /**
     * 处理当前业务逻辑。
     *
     * @param actor 操作人标识。
     * @param action 输入参数。
     * @param targetType 输入参数。
     * @param targetId 业务标识。
     * @param ip 客户端地址。
     * @param ua 客户端标识信息。
     * @param result 输入参数。
     * @param metadataJson 输入参数。
     */
    @Override
    @Transactional
    public void log(String actor,
                    String action,
                    String targetType,
                    String targetId,
                    String ip,
                    String ua,
                    String result,
                    String metadataJson) {
        AuditLog log = new AuditLog();
        log.setActor(actor);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setIp(ip);
        log.setUa(ua);
        log.setResult(result);
        log.setMetadataJson(metadataJson);
        auditLogRepository.save(log);
    }
}
