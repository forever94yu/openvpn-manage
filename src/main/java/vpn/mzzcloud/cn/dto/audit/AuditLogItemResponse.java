/**
 * 数据传输对象：定义请求与响应结构。
 */
package vpn.mzzcloud.cn.dto.audit;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogItemResponse {

    // 主键标识。
    private Long id;
    // 文本字段。
    private String actor;
    // 审计动作类型。
    private String action;
    // 审计目标类型。
    private String targetType;
    // 审计目标标识。
    private String targetId;
    // 客户端地址。
    private String ip;
    // 客户端标识信息。
    private String ua;
    // 审计执行结果。
    private String result;
    // 时间字段。
    private Instant createdAt;
    // 审计扩展信息。
    private String metadataJson;
}
