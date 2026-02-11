/**
 * 数据传输对象：定义请求与响应结构。
 */
package vpn.mzzcloud.cn.dto.common;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.domain.Page;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> {

    // 业务字段数据。
    private List<T> content;
    // 数值字段。
    private long totalElements;
    // 数值字段。
    private int totalPages;
    // 数值字段。
    private int page;
    // 数值字段。
    private int size;

    /**
     * 完成对象间数据转换。
     *
     * @param page 页码参数。
     *
     * @return 分页结果数据。
     */
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.getNumber(),
                page.getSize()
        );
    }
}
