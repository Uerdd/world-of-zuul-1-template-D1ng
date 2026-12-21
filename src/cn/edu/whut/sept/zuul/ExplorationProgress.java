package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** 该类是玩家的探索进度，根据到访、对话和拾取记录判定任务与成就。 */
final class ExplorationProgress {
    /** 探索记录的存档类别。 */
    enum Activity { VISIT, TALK, COLLECT }

    /** 校园探索任务与成就的名称、完成条件及显示顺序。 */
    private enum Goal {
        VISIT_LAB("参观计算机实验室", false, progress -> progress.has(Activity.VISIT, "lab")),
        COLLECT_MAP("拾取校园地图", false, progress -> progress.has(Activity.COLLECT, "campus map")),
        MEET_GUIDE("与校园向导交谈", false, progress -> progress.has(Activity.TALK, "guide")),
        VISIT_TELEPORT("从实验室进入传送室", false, progress -> progress.has(Activity.VISIT, "teleport")),
        FIRST_STEP("迈出第一步", true, progress -> progress.records.get(Activity.VISIT).size() > 1),
        CAMPUS_SCOUT("校园探索者", true, progress -> progress.completed.contains(COLLECT_MAP)
                && progress.completed.contains(MEET_GUIDE)),
        MASTER_EXPLORER("校园探险家", true, progress -> progress.completed.contains(VISIT_LAB)
                && progress.completed.contains(COLLECT_MAP) && progress.completed.contains(MEET_GUIDE)
                && progress.completed.contains(VISIT_TELEPORT));

        final String title;
        final boolean achievement;
        final Predicate<ExplorationProgress> condition;

        /**
         * 定义一个探索目标。
         *
         * @param title 目标名称
         * @param achievement 是否为成就
         * @param condition 完成或解锁的条件
         */
        Goal(String title, boolean achievement, Predicate<ExplorationProgress> condition) {
            this.title = title;
            this.achievement = achievement;
            this.condition = condition;
        }
    }

    private final EnumMap<Activity, Set<String>> records = new EnumMap<>(Activity.class);
    private final Set<Goal> completed = EnumSet.noneOf(Goal.class);

    /**
     * 为玩家建立探索档案，并记录当前位置。
     *
     * @param start 玩家开始或恢复游戏时所在的房间
     */
    ExplorationProgress(Room start) {
        for (Activity activity : Activity.values()) {
            records.put(activity, new LinkedHashSet<>());
        }
        visit(start);
    }

    /**
     * 记录玩家到达的校园地点。
     *
     * @param room 玩家到达的房间
     */
    void visit(Room room) {
        if (room.campusId() != null) {
            record(Activity.VISIT, room.campusId());
        }
    }

    /**
     * 记录玩家与人物的交谈。
     *
     * @param personId 校园人物编号
     */
    void talk(String personId) {
        record(Activity.TALK, personId);
    }

    /**
     * 记录成功拾取的物品，物品放下后依然保留收集记录。
     *
     * @param itemName 被拾取的物品名称
     */
    void collect(String itemName) {
        record(Activity.COLLECT, itemName.toLowerCase(Locale.ROOT));
    }

    /**
     * 根据已记录的行为判定任务和成就，只提示首次完成的目标。
     *
     * @param notice 接收新完成目标的提示
     */
    void refresh(Consumer<String> notice) {
        // 任务排在成就之前，同一次行动可以完成任务并立即解锁相应成就。
        for (Goal goal : Goal.values()) {
            if (goal.condition.test(this) && completed.add(goal)) {
                notice.accept((goal.achievement ? "解锁成就：" : "任务完成：") + goal.title);
            }
        }
    }

    /** @return 按目录顺序列出的全部任务及其完成状态 */
    List<String> questLines() {
        List<String> lines = new ArrayList<>();
        for (Goal goal : Goal.values()) {
            if (!goal.achievement) {
                lines.add((completed.contains(goal) ? "【完成】" : "【进行中】") + goal.title);
            }
        }
        return lines;
    }

    /** @return 已解锁的成就名称，暂无成就时返回一条提示 */
    List<String> achievementLines() {
        List<String> lines = new ArrayList<>();
        for (Goal goal : Goal.values()) {
            if (goal.achievement && completed.contains(goal)) {
                lines.add("【已解锁】" + goal.title);
            }
        }
        if (lines.isEmpty()) {
            lines.add("暂未解锁成就。");
        }
        return lines;
    }

    /**
     * 记录游戏产生或存档恢复的一条探索行为。
     *
     * @param activity 探索行为的类别
     * @param key 房间编号、人物编号或物品名称
     */
    void record(Activity activity, String key) {
        records.get(activity).add(key);
    }

    /**
     * 获取某一类别的探索记录。
     *
     * @param activity 探索行为的类别
     * @return 用于存档的只读记录
     */
    Set<String> records(Activity activity) {
        return Collections.unmodifiableSet(records.get(activity));
    }

    /**
     * 检查探索档案中是否已有指定行为。
     *
     * @param activity 探索行为的类别
     * @param key 要匹配的记录
     * @return 已记录该行为时返回 {@code true}
     */
    private boolean has(Activity activity, String key) {
        return records.get(activity).contains(key);
    }
}
