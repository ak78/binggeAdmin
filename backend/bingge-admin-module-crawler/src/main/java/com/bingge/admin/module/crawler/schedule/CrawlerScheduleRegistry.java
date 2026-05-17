package com.bingge.admin.module.crawler.schedule;

import com.bingge.admin.module.crawler.dto.CrawlerTaskDetailVO;
import com.bingge.admin.module.crawler.domain.TaskStatus;
import com.bingge.admin.module.crawler.repository.CrawlerTaskRepository;
import com.bingge.admin.module.crawler.service.ResultOrchestrator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

/**
 * 爬虫 Cron 调度注册表：每任务维护一个 {@link ScheduledFuture}。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Component
public class CrawlerScheduleRegistry {

    private static final Logger log = LoggerFactory.getLogger(CrawlerScheduleRegistry.class);

    private final ThreadPoolTaskScheduler taskScheduler;
    private final CrawlerTaskRepository taskRepository;
    private final ResultOrchestrator resultOrchestrator;

    private final Map<Long, ScheduledFuture<?>> scheduledFutures = new ConcurrentHashMap<>();

    public CrawlerScheduleRegistry(@Qualifier("crawlerTaskScheduler") ThreadPoolTaskScheduler taskScheduler,
                                   CrawlerTaskRepository taskRepository,
                                   ResultOrchestrator resultOrchestrator) {
        this.taskScheduler = taskScheduler;
        this.taskRepository = taskRepository;
        this.resultOrchestrator = resultOrchestrator;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        List<Long> taskIds = taskRepository.findSchedulableTaskIds();
        log.info("Loading crawler schedules, count={}", taskIds.size());
        taskIds.forEach(this::schedule);
    }

    public void schedule(long taskId) {
        cancel(taskId);
        CrawlerTaskDetailVO task = taskRepository.findDetailById(taskId).orElse(null);
        if (task == null || TaskStatus.PAUSED.name().equals(task.getTaskStatus())) {
            return;
        }
        String cron = task.getCronExpr();
        if (cron == null || cron.isBlank()) {
            return;
        }
        if (!CronExpression.isValidExpression(cron)) {
            log.warn("Invalid cron for task {}: {}", taskId, cron);
            return;
        }
        ScheduledFuture<?> future = taskScheduler.schedule(
                () -> {
                    try {
                        resultOrchestrator.runOnce(taskId);
                    } catch (Exception ex) {
                        log.warn("Scheduled crawl failed for task {}: {}", taskId, ex.getMessage());
                    }
                },
                new CronTrigger(cron));
        scheduledFutures.put(taskId, future);
        log.info("Scheduled task {} with cron {}", taskId, cron);
    }

    public void cancel(long taskId) {
        ScheduledFuture<?> future = scheduledFutures.remove(taskId);
        if (future != null) {
            future.cancel(false);
        }
    }

    public void reschedule(long taskId) {
        schedule(taskId);
    }
}
