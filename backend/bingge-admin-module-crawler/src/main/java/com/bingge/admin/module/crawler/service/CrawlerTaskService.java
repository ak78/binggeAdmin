package com.bingge.admin.module.crawler.service;

import com.bingge.admin.module.crawler.domain.TaskStatus;
import com.bingge.admin.module.crawler.dto.BatchStopRequest;
import com.bingge.admin.module.crawler.dto.CrawlerTaskDetailVO;
import com.bingge.admin.module.crawler.dto.CrawlerTaskFormRequest;
import com.bingge.admin.module.crawler.dto.CrawlerTaskQuery;
import com.bingge.admin.module.crawler.dto.CrawlerTaskVO;
import com.bingge.admin.module.crawler.dto.StartTaskResponse;
import com.bingge.admin.module.crawler.repository.CrawlerTaskRepository;
import com.bingge.admin.module.crawler.schedule.CrawlerScheduleRegistry;
import com.bingge.admin.platform.common.BizException;
import com.bingge.admin.platform.common.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.List;

/**
 * 爬虫任务业务服务。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Service
public class CrawlerTaskService {

    private final CrawlerTaskRepository taskRepository;
    private final CrawlerScheduleRegistry scheduleRegistry;
    private final ResultOrchestrator resultOrchestrator;

    public CrawlerTaskService(CrawlerTaskRepository taskRepository,
                              CrawlerScheduleRegistry scheduleRegistry,
                              ResultOrchestrator resultOrchestrator) {
        this.taskRepository = taskRepository;
        this.scheduleRegistry = scheduleRegistry;
        this.resultOrchestrator = resultOrchestrator;
    }

    @Transactional
    public long create(CrawlerTaskFormRequest request) {
        try {
            long id = taskRepository.insert(
                    request.getName(),
                    request.getType(),
                    request.getTargetUrl(),
                    request.getAuthToken(),
                    request.getCrawlRules(),
                    request.getCronExpr(),
                    Boolean.TRUE.equals(request.getRiskCheckEnabled()),
                    Boolean.TRUE.equals(request.getForceBypassRobots()));
            scheduleRegistry.schedule(id);
            return id;
        } catch (SQLException e) {
            throw new BizException("创建任务失败：" + e.getMessage());
        }
    }

    @Transactional
    public void update(long id, CrawlerTaskFormRequest request) {
        CrawlerTaskDetailVO existing = ensureExists(id);
        try {
            int rows = taskRepository.update(
                    id,
                    request.getName(),
                    request.getType(),
                    request.getTargetUrl(),
                    request.getAuthToken(),
                    request.getCrawlRules(),
                    request.getCronExpr(),
                    Boolean.TRUE.equals(request.getRiskCheckEnabled()),
                    Boolean.TRUE.equals(request.getForceBypassRobots()));
            if (rows == 0) {
                throw new BizException("更新任务失败");
            }
            if (TaskStatus.PAUSED.name().equals(existing.getTaskStatus())) {
                taskRepository.updateTaskStatus(id, TaskStatus.PENDING);
            }
            scheduleRegistry.reschedule(id);
        } catch (SQLException e) {
            throw new BizException("更新任务失败：" + e.getMessage());
        }
    }

    @Transactional
    public void delete(long id) {
        ensureExists(id);
        scheduleRegistry.cancel(id);
        resultOrchestrator.cancelRunning(id, "任务已删除");
        int rows = taskRepository.softDelete(id);
        if (rows == 0) {
            throw new BizException("删除任务失败");
        }
    }

    @Transactional
    public void stop(long id) {
        ensureExists(id);
        scheduleRegistry.cancel(id);
        resultOrchestrator.cancelRunning(id, "用户停止任务");
        taskRepository.updateTaskStatus(id, TaskStatus.PAUSED);
    }

    @Transactional
    public void batchStop(BatchStopRequest request) {
        for (Long taskId : request.getTaskIds()) {
            stop(taskId);
        }
    }

    @Transactional
    public StartTaskResponse start(long id) {
        CrawlerTaskDetailVO task = ensureExists(id);
        if (TaskStatus.PAUSED.name().equals(task.getTaskStatus())) {
            taskRepository.updateTaskStatus(id, TaskStatus.PENDING);
            scheduleRegistry.reschedule(id);
        }
        long resultId = resultOrchestrator.runOnce(id);
        return new StartTaskResponse(resultId);
    }

    public CrawlerTaskDetailVO getById(long id) {
        return ensureExists(id);
    }

    public PageResult<CrawlerTaskVO> page(CrawlerTaskQuery query) {
        List<CrawlerTaskVO> records = taskRepository.findPage(query);
        long total = taskRepository.count(query);
        return PageResult.of(records, total, query);
    }

    public List<String> listDistinctTypes() {
        return taskRepository.findDistinctTypes();
    }

    private CrawlerTaskDetailVO ensureExists(long id) {
        return taskRepository.findDetailById(id)
                .orElseThrow(() -> new BizException("任务不存在"));
    }
}
