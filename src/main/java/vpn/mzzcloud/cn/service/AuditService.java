/**
 * 服务接口：定义业务能力。
 */
package vpn.mzzcloud.cn.service;

public interface AuditService {

    /**
     * 记录管理操作审计信息。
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
    void log(String actor,
             String action,
             String targetType,
             String targetId,
             String ip,
             String ua,
             String result,
             String metadataJson);
}
