/**
 * 数据传输对象：定义请求与响应结构。
 */
package vpn.mzzcloud.cn.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryResponse {

    // 数值字段。
    private long totalUsers;
    // 数值字段。
    private long activeUsers;
    // 数值字段。
    private long expiresIn7Days;
    // 数值字段。
    private long expiresIn30Days;
    // 数值字段。
    private long todayRotationTasks;
}
