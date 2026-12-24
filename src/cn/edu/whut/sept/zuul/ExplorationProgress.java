package cn.edu.whut.sept.zuul;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** 该类是玩家的探索进度，根据到访、对话和拾取记录判定任务与成就。 */
final class ExplorationProgress {
    /** 探索记录的存档类别。 */
    enum Activity { VISIT, TALK, COLLECT, QUEST }

    /** 成就墙使用的分类及其显示顺序。 */
    enum Category {
        EXPLORATION("探索"), COLLECTION("收集"), CONVERSATION("对话");

        final String title;

        /**
         * 设置分类的界面名称。
         *
         * @param title 分类名称
         */
        Category(String title) {
            this.title = title;
        }
    }

    /** 任务与成就的目录，枚举项名称同时作为持久化编号。 */
    enum Goal {
        VISIT_LAB("参观计算机实验室", 25, progress -> progress.has(Activity.VISIT, "lab")),
        COLLECT_MAP("拾取校园地图", 25, progress -> progress.has(Activity.COLLECT, "campus map")),
        MEET_GUIDE("与校园向导交谈", 25, progress -> progress.has(Activity.TALK, "guide")),
        VISIT_TELEPORT("从实验室进入传送室", 25, progress -> progress.has(Activity.VISIT, "teleport")),
        LAB_VISIT("实验室寻访", 25, LabQuest::isCompleted),
        FIRST_STEP("迈出第一步", Category.EXPLORATION, "从大学正门到达另一个地点。",
                "在地图上点击一个可前往的地点。", progress -> progress.records.get(Activity.VISIT).size() > 1),
        CAMPUS_SCOUT("校园探索者", Category.COLLECTION, "拾取校园地图，并与校园向导交谈。",
                "地图和向导都在大学正门。", progress -> progress.isComplete(COLLECT_MAP)
                        && progress.isComplete(MEET_GUIDE)),
        MASTER_EXPLORER("校园探险家", Category.EXPLORATION, "完成实验室参观、地图拾取、向导交谈和传送室探索。",
                "打开任务面板查看这四项任务。", progress -> progress.isComplete(VISIT_LAB)
                        && progress.isComplete(COLLECT_MAP) && progress.isComplete(MEET_GUIDE)
                        && progress.isComplete(VISIT_TELEPORT)),
        CAMPUS_FRIEND("校园新朋友", Category.CONVERSATION, "与校园向导、图书管理员和实验室老师都交谈过。",
                "分别前往大学正门、阶梯教室和计算机实验室。", progress -> progress.has(Activity.TALK, "guide")
                        && progress.has(Activity.TALK, "librarian") && progress.has(Activity.TALK, "professor")),
        EXHIBIT_VISITOR("初访展览室", Category.EXPLORATION, "首次进入校园展览室。",
                "完成实验室寻访后，从实验室向南前往。", progress -> progress.has(Activity.VISIT, LabQuest.EXHIBIT));

        final String title;
        final int rewardGrams;
        final Category category;
        final String requirement;
        final String hint;
        private final Predicate<ExplorationProgress> condition;

        /**
         * 定义带负重奖励的任务。
         *
         * @param title 目标名称
         * @param rewardGrams 完成后增加的负重上限
         * @param condition 完成或解锁的条件
         */
        Goal(String title, int rewardGrams, Predicate<ExplorationProgress> condition) {
            this(title, rewardGrams, null, "", "", condition);
        }

        /**
         * 定义成就及其详情。
         *
         * @param title 成就名称
         * @param category 成就类别
         * @param requirement 解锁条件说明
         * @param hint 游戏内提示
         * @param condition 解锁成就的条件
         */
        Goal(String title, Category category, String requirement, String hint,
                Predicate<ExplorationProgress> condition) {
            this(title, 0, category, requirement, hint, condition);
        }

        /**
         * 保存任务和成就的共同属性。
         *
         * @param title 目标名称
         * @param rewardGrams 任务奖励的克数
         * @param category 成就类别，任务为 {@code null}
         * @param requirement 解锁条件说明
         * @param hint 游戏内提示
         * @param condition 完成条件
         */
        Goal(String title, int rewardGrams, Category category, String requirement, String hint,
                Predicate<ExplorationProgress> condition) {
            this.title = title;
            this.rewardGrams = rewardGrams;
            this.category = category;
            this.requirement = requirement;
            this.hint = hint;
            this.condition = condition;
        }

        /** @return 该目标首次达成时显示的提示 */
        String completionMessage() {
            return (category == null ? "任务完成：" : "解锁成就：") + title;
        }
    }

    private final EnumMap<Activity, Set<String>> records = new EnumMap<>(Activity.class);
    /** 按达成顺序记录目标及日期，旧存档中无法确定的日期为 {@code null}。 */
    private final Map<Goal, LocalDate> completed = new LinkedHashMap<>();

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
     * 根据已记录的行为判定任务和成就，只处理首次完成的目标。
     *
     * @param date 完成日期，旧存档无法确定原始日期时为 {@code null}
     * @param onComplete 处理本次新完成目标的回调
     */
    void refresh(LocalDate date, Consumer<Goal> onComplete) {
        // 任务排在成就之前，同一次行动可以完成任务并立即解锁相应成就。
        for (Goal goal : Goal.values()) {
            if (!isComplete(goal) && goal.condition.test(this)) {
                onComplete.accept(goal);
                completed.put(goal, date);
            }
        }
    }

    /**
     * 恢复已经结算过的目标，后续检查时不会再次发放奖励。
     *
     * @param goal 已完成的目标
     * @param date 存档中的日期，未知时为 {@code null}
     */
    void restoreCompleted(Goal goal, LocalDate date) {
        completed.put(goal, date);
    }

    /**
     * 查询目标状态。
     *
     * @param goal 待查询目标
     * @return 已完成任务或已解锁成就时返回 {@code true}
     */
    boolean isComplete(Goal goal) {
        return completed.containsKey(goal);
    }

    /**
     * 查询目标达成日期。
     *
     * @param goal 待查询的目标
     * @return 存档中的日期，未达成或无法确定时为 {@code null}
     */
    LocalDate completionDate(Goal goal) {
        return completed.get(goal);
    }

    /** @return 按达成顺序排列的目标，供存档和通知记录共用 */
    Set<Goal> completedGoals() {
        return Collections.unmodifiableSet(completed.keySet());
    }

    /**
     * 统计校园任务数量。
     *
     * @param completedOnly 是否只统计已完成的任务
     * @return 符合条件的任务数量
     */
    int questCount(boolean completedOnly) {
        int count = 0;
        for (Goal goal : Goal.values()) {
            if (goal.category == null && (!completedOnly || isComplete(goal))) {
                count++;
            }
        }
        return count;
    }

    /** @return 已完成任务的数量和百分比 */
    String questSummary() {
        int count = questCount(true);
        int total = questCount(false);
        return count + " / " + total + "（" + count * 100 / total + "%）";
    }

    /** @return 按目录顺序列出的全部任务及其完成状态 */
    List<String> questLines() {
        List<String> lines = new ArrayList<>();
        for (Goal goal : Goal.values()) {
            if (goal.category == null) {
                boolean done = isComplete(goal);
                lines.add((done ? "【完成】" : "【进行中】") + goal.title
                        + "　" + (done ? "已获奖励" : "完成奖励") + " +" + goal.rewardGrams + " 克");
            }
        }
        return lines;
    }

    /**
     * 获取指定分类的所有成就。
     *
     * @param category 成就分类
     * @return 按目录顺序列出的成就
     */
    List<Goal> achievements(Category category) {
        List<Goal> goals = new ArrayList<>();
        for (Goal goal : Goal.values()) {
            if (goal.category == category) {
                goals.add(goal);
            }
        }
        return goals;
    }

    /**
     * 显示成就的完成条件、日期及提示。
     *
     * @param goal 待查看的成就
     * @return 用于终端和成就墙的详情
     */
    String achievementDetails(Goal goal) {
        LocalDate date = completionDate(goal);
        String status = isComplete(goal) ? (date == null ? "已解锁（日期未记录）" : date.toString()) : "尚未解锁";
        return "完成条件：" + goal.requirement + "\n解锁日期：" + status + "\n提示：" + goal.hint;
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
