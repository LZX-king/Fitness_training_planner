package com.fitnessplanner.repository;

import com.fitnessplanner.model.SelectedPlan;

import java.util.Optional;

/**
 * 用户选定计划的持久化入口。
 * <p>
 * 与 PlanRepository 分开，是因为两者的数据性质不同：
 * 计划是随包分发的只读素材，选定结果是可写的用户数据。
 */
public interface PlanSelectionStore {

    /** 覆盖写入用户当前的选定计划。 */
    void save(SelectedPlan selection);

    /**
     * 读取上次保存的选定计划。
     *
     * @return 尚未保存过时返回 empty
     */
    Optional<SelectedPlan> load();
}
