package com.fitnessplanner.exception;

/**
 * 预设计划数据（resources/data 下的 CSV）缺失、列数不符或字段无法解析时抛出。
 * 这类问题属于随包资源损坏，不是用户输入错误，因此与 InvalidInputException 分开。
 * CUI 层捕获后给出一句可读提示，不让堆栈信息漏到用户面前。
 */
public class PlanDataException extends RuntimeException {

    public PlanDataException(String message) {
        super(message);
    }

    public PlanDataException(String message, Throwable cause) {
        super(message, cause);
    }
}
