package com.fitnessplanner.repository;

import com.fitnessplanner.model.TrainingPlan;

import java.util.List;
import java.util.Optional;

/**
 * 预设计划的读取入口。
 * <p>
 * 面向接口编程：服务层只依赖这个契约，不关心计划是从随包 CSV 读的，
 * 还是 Project 2 换成 Apache Derby 之后从数据库查的。
 */
public interface PlanRepository {

    /** 全部预设计划，顺序与数据文件一致，只读。 */
    List<TrainingPlan> findAll();

    /** 按计划 ID 查找，例如 "BM05"。 */
    Optional<TrainingPlan> findById(String planId);
}
