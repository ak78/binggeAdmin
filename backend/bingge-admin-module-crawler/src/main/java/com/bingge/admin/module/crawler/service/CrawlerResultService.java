package com.bingge.admin.module.crawler.service;

import com.bingge.admin.module.crawler.dto.CrawlerResultQuery;
import com.bingge.admin.module.crawler.dto.CrawlerResultVO;
import com.bingge.admin.module.crawler.repository.CrawlerJobResultRepository;
import com.bingge.admin.module.crawler.repository.CrawlerTaskRepository;
import com.bingge.admin.platform.common.BizException;
import com.bingge.admin.platform.common.PageQuery;
import com.bingge.admin.platform.common.PageResult;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 爬虫执行结果业务服务。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Service
public class CrawlerResultService {

    private final CrawlerJobResultRepository resultRepository;
    private final CrawlerTaskRepository taskRepository;

    public CrawlerResultService(CrawlerJobResultRepository resultRepository,
                                CrawlerTaskRepository taskRepository) {
        this.resultRepository = resultRepository;
        this.taskRepository = taskRepository;
    }

    public CrawlerResultVO getById(long id) {
        return resultRepository.findById(id)
                .orElseThrow(() -> new BizException("结果记录不存在"));
    }

    public PageResult<CrawlerResultVO> page(CrawlerResultQuery query) {
        List<CrawlerResultVO> records = resultRepository.findPage(query);
        long total = resultRepository.count(query);
        return PageResult.of(records, total, query);
    }

    public PageResult<CrawlerResultVO> pageByTaskId(long taskId, PageQuery query) {
        taskRepository.findDetailById(taskId).orElseThrow(() -> new BizException("任务不存在"));
        List<CrawlerResultVO> records = resultRepository.findByTaskId(taskId, query.getSize(), query.offset());
        long total = resultRepository.countByTaskId(taskId);
        return PageResult.of(records, total, query);
    }
}
