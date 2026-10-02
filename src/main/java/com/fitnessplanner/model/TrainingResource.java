package com.fitnessplanner.model;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.model.enums.ExperienceLevel;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * 一个外部训练资源（目前是 YouTube 频道）。不可变值对象。
 * <p>
 * 只承载频道自身的属性：名称、链接、适合的经验等级。
 * 「为什么推荐给某个训练目标」属于推荐规则，由 TrainingResourceAdvisor 持有，
 * 不放在这里——否则同一个频道会在多个目标下重复构造，且理由会散落各处。
 */
public final class TrainingResource {

    private final String name;
    private final String url;
    private final Set<ExperienceLevel> suitableLevels;

    public TrainingResource(String name, String url, Set<ExperienceLevel> suitableLevels) {
        requireText(name, "Resource name");
        requireText(url, "Resource URL");
        if (suitableLevels == null || suitableLevels.isEmpty()) {
            throw new InvalidInputException("Resource \"" + name + "\" must list at least one suitable level.");
        }

        this.name = name.trim();
        this.url = url.trim();
        // 拷贝一份并冻结，避免调用方之后改动传进来的集合
        this.suitableLevels = Collections.unmodifiableSet(EnumSet.copyOf(suitableLevels));
    }

    public String getName() { return name; }

    public String getUrl() { return url; }

    /** 该资源是否面向这个经验等级，供推荐时筛选。 */
    public boolean supports(ExperienceLevel level) {
        return suitableLevels.contains(level);
    }

    @Override
    public String toString() {
        return name + " (" + url + ")";
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidInputException(field + " must not be blank.");
        }
    }
}
