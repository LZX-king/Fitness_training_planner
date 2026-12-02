package com.fitnessplanner.repository;

import com.fitnessplanner.model.UserProfile;

import java.util.Optional;

/**
 * 用户训练资料的持久化入口。
 * <p>
 * 资料只在选计划时用到，但保存后可以回填表单，
 * 不必每次查看计划都重新填写。
 */
public interface ProfileStore {

    /** 覆盖写入用户资料。 */
    void save(UserProfile profile);

    /**
     * 读取已保存的资料。
     *
     * @return 尚未保存过时返回 empty
     */
    Optional<UserProfile> load();
}
