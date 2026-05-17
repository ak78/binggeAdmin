package com.bingge.admin.platform.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/**
 * 平台级任务调度器配置，供各业务模块注册 Cron 任务。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Configuration
public class SchedulerConfig {

    @Bean
    public ThreadPoolTaskScheduler crawlerTaskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(8);
        scheduler.setThreadNamePrefix("bingge-schedule-");
        scheduler.setWaitForTasksToCompleteOnShutdown(true);
        scheduler.setAwaitTerminationSeconds(30);
        scheduler.initialize();
        return scheduler;
    }
}
