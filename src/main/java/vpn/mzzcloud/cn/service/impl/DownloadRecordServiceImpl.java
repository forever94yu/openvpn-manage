/**
 * 服务实现：处理核心业务逻辑。
 */
package vpn.mzzcloud.cn.service.impl;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import vpn.mzzcloud.cn.dto.common.PageResponse;
import vpn.mzzcloud.cn.dto.user.DownloadRecordItemResponse;
import vpn.mzzcloud.cn.entity.DownloadToken;
import vpn.mzzcloud.cn.repository.DownloadTokenRepository;
import vpn.mzzcloud.cn.service.DownloadRecordService;

import java.time.Instant;

@Service
public class DownloadRecordServiceImpl implements DownloadRecordService {

    // 仓储组件：负责数据库查询与持久化。
    private final DownloadTokenRepository downloadTokenRepository;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param downloadTokenRepository 输入参数。
     */
    public DownloadRecordServiceImpl(DownloadTokenRepository downloadTokenRepository) {
        this.downloadTokenRepository = downloadTokenRepository;
    }

    /**
     * 查询并返回结果。
     *
     * @param pageable 分页参数。
     *
     * @return 分页结果数据。
     */
    @Override
    public PageResponse<DownloadRecordItemResponse> list(Pageable pageable) {
        return PageResponse.from(downloadTokenRepository.findAllWithDetails(pageable)
                .map(this::toItem));
    }

    // 完成对象间数据转换。
    private DownloadRecordItemResponse toItem(DownloadToken token) {
        String status = "UNUSED";
        if (token.getUsedAt() != null) {
            status = "USED";
        } else if (token.getExpiresAt() != null && token.getExpiresAt().isBefore(Instant.now())) {
            status = "EXPIRED";
        }

        return new DownloadRecordItemResponse(
                token.getId(),
                token.getProfile().getUser().getId(),
                token.getProfile().getUser().getUsername(),
                token.getProfile().getId(),
                token.getProfile().getCertCn(),
                token.getCreatedByAdmin().getUsername(),
                token.getCreatedAt(),
                token.getExpiresAt(),
                token.getUsedAt(),
                token.getClientIp(),
                status
        );
    }
}
