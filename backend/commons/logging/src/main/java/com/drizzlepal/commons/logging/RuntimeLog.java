package com.drizzlepal.commons.logging;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 运行时日志记录，由 {@code RuntimeLogCollectorAppender} 采集并入缓冲，后由域内调度器批量落库。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RuntimeLog {

    /** 事件发生时刻（本地时间） */
    private LocalDateTime occurredAt;

    /** 日志级别，如 WARN/ERROR */
    private String level;

    /** 链路追踪 ID */
    private String traceId;

    /** 服务标识（spring.application.name） */
    private String service;

    /** 产生日志的 Logger 名称 */
    private String logger;

    /** 产生日志的线程名 */
    private String thread;

    /** 日志消息正文 */
    private String message;

    /** 异常堆栈信息（已按阈值截断） */
    private String exception;

    /** 设备 ID（取自 MDC 的 deviceId 键） */
    private String deviceId;

}
