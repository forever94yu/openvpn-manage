/**
 * 服务接口：定义业务能力。
 */
package vpn.mzzcloud.cn.service;

import org.springframework.data.domain.Pageable;
import vpn.mzzcloud.cn.dto.audit.AuditLogItemResponse;
import vpn.mzzcloud.cn.dto.common.PageResponse;

public interface AuditQueryService {

    /**
     * 查询并返回业务数据。
     *
     * @param pageable 分页参数。
     *
     * @return 分页结果数据。
     */
    PageResponse<AuditLogItemResponse> list(Pageable pageable);
}
