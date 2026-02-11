/**
 * 异常类型：表示特定业务错误。
 */
package vpn.mzzcloud.cn.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class BadRequestException extends RuntimeException {

    /**
     * 初始化当前对象所需依赖。
     *
     * @param message 输入参数。
     */
    public BadRequestException(String message) {
        super(message);
    }
}
