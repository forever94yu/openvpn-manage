/**
 * 服务实现：处理核心业务逻辑。
 */
package vpn.mzzcloud.cn.service.impl;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import vpn.mzzcloud.cn.dto.audit.AuditLogItemResponse;
import vpn.mzzcloud.cn.dto.common.PageResponse;
import vpn.mzzcloud.cn.repository.AuditLogRepository;
import vpn.mzzcloud.cn.service.AuditQueryService;

@Service
public class AuditQueryServiceImpl implements AuditQueryService {

    // 仓储组件：负责数据库查询与持久化。
    private final AuditLogRepository auditLogRepository;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param auditLogRepository 输入参数。
     */
    public AuditQueryServiceImpl(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /**
     * 查询并返回结果。
     *
     * @param pageable 分页参数。
     *
     * @return 分页结果数据。
     */
    @Override
    public PageResponse<AuditLogItemResponse> list(Pageable pageable) {
        return PageResponse.from(auditLogRepository.findAll(pageable).map(log -> new AuditLogItemResponse(
                log.getId(),
                log.getActor(),
                log.getAction(),
                log.getTargetType(),
                log.getTargetId(),
                log.getIp(),
                log.getUa(),
                log.getResult(),
                log.getCreatedAt(),
                log.getMetadataJson()
        )));
    }
}
