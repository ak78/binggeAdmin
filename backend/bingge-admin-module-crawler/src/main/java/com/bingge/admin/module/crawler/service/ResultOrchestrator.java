package com.bingge.admin.module.crawler.service;

import com.bingge.admin.module.crawler.domain.TaskStatus;
import com.bingge.admin.module.crawler.dto.CrawlerTaskDetailVO;
import com.bingge.admin.module.crawler.engine.CrawlerEngine;
import com.bingge.admin.module.crawler.repository.CrawlerJobResultRepository;
import com.bingge.admin.module.crawler.repository.CrawlerTaskRepository;
import com.bingge.admin.module.crawler.risk.RiskControlException;
import com.bingge.admin.module.crawler.risk.RiskControlService;
import com.bingge.admin.platform.common.BizException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;

/**
 * 爬虫执行编排：创建 result、异步执行、取消与任务状态同步。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Service
public class ResultOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(ResultOrchestrator.class);

    private final CrawlerTaskRepository taskRepository;
    private final CrawlerJobResultRepository resultRepository;
    private final RiskControlService riskControlService;
    private final CrawlerEngine crawlerEngine;
    private final ThreadPoolTaskExecutor crawlExecutor;

    private final Map<Long, Future<?>> runningByTaskId = new ConcurrentHashMap<>();

    public ResultOrchestrator(CrawlerTaskRepository taskRepository,
                              CrawlerJobResultRepository resultRepository,
                              RiskControlService riskControlService,
                              CrawlerEngine crawlerEngine,
                              @Qualifier("crawlerCrawlExecutor") ThreadPoolTaskExecutor crawlExecutor) {
        this.taskRepository = taskRepository;
        this.resultRepository = resultRepository;
        this.riskControlService = riskControlService;
        this.crawlerEngine = crawlerEngine;
        this.crawlExecutor = crawlExecutor;
    }

    /**
     * 触发单次执行（异步）。
     */
    public long runOnce(long taskId) {
        CrawlerTaskDetailVO task = taskRepository.findDetailById(taskId)
                .orElseThrow(() -> new BizException("任务不存在"));
        if (TaskStatus.PAUSED.name().equals(task.getTaskStatus())) {
            throw new BizException("任务已暂停，请先恢复或编辑任务");
        }
        if (resultRepository.hasActiveExecution(taskId)) {
            throw new BizException("任务正在执行中");
        }
        long resultId = resultRepository.insertQueued(taskId);
        Future<?> future = crawlExecutor.submit(() -> executeInternal(taskId, resultId));
        runningByTaskId.put(taskId, future);
        return resultId;
    }

    /**
     * 取消任务进行中的执行。
     */
    public void cancelRunning(long taskId, String reason) {
        Future<?> future = runningByTaskId.remove(taskId);
        if (future != null) {
            future.cancel(true);
        }
        resultRepository.cancelRunningByTaskId(taskId, reason);
    }

    private void executeInternal(long taskId, long resultId) {
        long startMs = System.currentTimeMillis();
        try {
            CrawlerTaskDetailVO task = taskRepository.findDetailById(taskId)
                    .orElseThrow(() -> new IllegalStateException("task missing"));
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException("cancelled before start");
            }
            resultRepository.markRunning(resultId);
            taskRepository.updateTaskStatus(taskId, TaskStatus.RUNNING);

            riskControlService.preCheck(task);
            resultRepository.updateProgress(resultId, 30);

            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException("cancelled during crawl");
            }
            CrawlerEngine.CrawlOutcome outcome = crawlerEngine.crawl(task, resultId);
            resultRepository.updateProgress(resultId, 80);

            long duration = System.currentTimeMillis() - startMs;
            resultRepository.finishSuccess(resultId, outcome.resultPath(), outcome.preview(), duration);
            taskRepository.updateTaskStatus(taskId, TaskStatus.COMPLETED);
        } catch (InterruptedException ex) {
            handleCancelled(taskId, resultId, startMs);
            Thread.currentThread().interrupt();
        } catch (RiskControlException ex) {
            fail(taskId, resultId, startMs, ex.getMessage());
        } catch (Exception ex) {
            log.error("Crawl failed taskId={} resultId={}", taskId, resultId, ex);
            fail(taskId, resultId, startMs, ex.getMessage());
        } finally {
            runningByTaskId.remove(taskId);
        }
    }

    private void handleCancelled(long taskId, long resultId, long startMs) {
        long duration = System.currentTimeMillis() - startMs;
        resultRepository.cancelRunningByTaskId(taskId, "执行已取消");
        log.info("Crawl cancelled taskId={} resultId={} durationMs={}", taskId, resultId, duration);
    }

    private void fail(long taskId, long resultId, long startMs, String reason) {
        long duration = System.currentTimeMillis() - startMs;
        resultRepository.finishFailed(resultId, truncate(reason, 1000), duration);
        taskRepository.updateTaskStatus(taskId, TaskStatus.FAILED);
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
