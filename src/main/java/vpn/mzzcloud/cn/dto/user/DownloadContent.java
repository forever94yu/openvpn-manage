/**
 * 数据传输对象：定义请求与响应结构。
 */
package vpn.mzzcloud.cn.dto.user;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DownloadContent {

    // 文件名。
    private final String filename;
    // 二进制内容。
    private final byte[] content;
}

