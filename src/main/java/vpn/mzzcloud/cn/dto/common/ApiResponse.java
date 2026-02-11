/**
 * 数据传输对象：定义请求与响应结构。
 */
package vpn.mzzcloud.cn.dto.common;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {

    // 接口是否成功。
    private boolean success;
    // 接口提示信息。
    private String message;
    // 接口返回数据。
    private T data;
    // 响应时间戳。
    private Instant timestamp;

    /**
     * 处理当前业务逻辑。
     *
     * @param data 输入参数。
     *
     * @return 统一接口响应数据。
     */
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "OK", data, Instant.now());
    }

    /**
     * 处理当前业务逻辑。
     *
     * @param message 输入参数。
     * @param data 输入参数。
     *
     * @return 统一接口响应数据。
     */
    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, Instant.now());
    }

    /**
     * 处理当前业务逻辑。
     *
     * @param message 输入参数。
     *
     * @return 统一接口响应数据。
     */
    public static <T> ApiResponse<T> fail(String message) {
        return new ApiResponse<>(false, message, null, Instant.now());
    }
}
