/**
 * 控制器：处理后台接口请求。
 */
package vpn.mzzcloud.cn.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vpn.mzzcloud.cn.dto.common.ApiResponse;
import vpn.mzzcloud.cn.dto.common.PageResponse;
import vpn.mzzcloud.cn.dto.user.DownloadRecordItemResponse;
import vpn.mzzcloud.cn.service.DownloadRecordService;

@RestController
@RequestMapping("/api/download-records")
public class DownloadRecordController {

    // 服务组件：负责业务能力编排。
    private final DownloadRecordService downloadRecordService;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param downloadRecordService 输入参数。
     */
    public DownloadRecordController(DownloadRecordService downloadRecordService) {
        this.downloadRecordService = downloadRecordService;
    }

    // 查询并返回结果。
    @GetMapping
    public ApiResponse<PageResponse<DownloadRecordItemResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        return ApiResponse.ok(downloadRecordService.list(pageable));
    }
}
