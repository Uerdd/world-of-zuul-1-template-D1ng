package cn.edu.whut.sept.zuul;

/** 该类是「实验室寻访」任务，负责阶段转换、人物对话和笔记交付。 */
final class LabQuest {
    static final String NOTEBOOK = "notebook";
    static final String EXHIBIT = "exhibit";
    private static final String ACCEPTED = "lab_visit_accepted";
    private static final String DELIVERED = "lab_visit_delivered";

    /** 该枚举描述任务当前阶段和玩家下一步的目标。 */
    enum Stage {
        NOT_STARTED("等待接取"),
        SEARCHING("寻找笔记"),
        RETURNING("交还笔记"),
        COMPLETED("已完成");

        final String title;

        /**
         * 定义一个任务阶段。
         *
         * @param title 阶段名称
         */
        Stage(String title) {
            this.title = title;
        }
    }

    /** 该枚举是交付条件的判断结果，为按钮提示、任务面板和命令提供同一段说明。 */
    enum DeliveryStatus {
        NOT_ACCEPTED("请先与计算机实验室的老师交谈，接取「实验室寻访」任务。"),
        MISSING_NOTEBOOK("你的背包里没有笔记。请到阶梯教室寻找 notebook，或询问图书管理员。"),
        WRONG_LOCATION("你已带上笔记。请到计算机实验室交付。"),
        READY("可以把笔记交给实验室老师。点击「交付」或输入 give notebook。"),
        COMPLETED("笔记已经交付。可以从计算机实验室向南进入校园展览室。");

        final String hint;

        /**
         * 定义该状态下玩家看到的说明。
         *
         * @param hint 当前状态和下一步操作
         */
        DeliveryStatus(String hint) {
            this.hint = hint;
        }
    }

    private final Player player;
    private final ExplorationProgress progress;

    /**
     * 为当前玩家建立任务规则。
     *
     * @param player 当前玩家，提供位置和背包
     * @param progress 当前玩家的探索记录
     */
    LabQuest(Player player, ExplorationProgress progress) {
        this.player = player;
        this.progress = progress;
    }

    /** @return 根据接取记录和当前背包计算的任务阶段 */
    Stage stage() {
        if (isCompleted(progress)) {
            return Stage.COMPLETED;
        }
        if (!progress.records(ExplorationProgress.Activity.QUEST).contains(ACCEPTED)) {
            return Stage.NOT_STARTED;
        }
        // 放下笔记后重新显示寻找目标，拾取后再提示交付。
        return player.carries(NOTEBOOK) ? Stage.RETURNING : Stage.SEARCHING;
    }

    /**
     * 获取此次交谈的台词，初次与实验室老师交谈时接取任务。
     *
     * @param person 当前地点的交谈对象
     * @return 当前任务阶段对应的台词
     */
    String dialogue(CampusPeople.Person person) {
        if ("professor".equals(person.id)) {
            switch (stage()) {
                case NOT_STARTED:
                    progress.record(ExplorationProgress.Activity.QUEST, ACCEPTED);
                    return "我把实验记录落在阶梯教室了。能把那本 notebook 交还给我吗？";
                case SEARCHING:
                    return "从大学正门向东就是阶梯教室。可以请那里的图书管理员帮忙。";
                case RETURNING:
                    return "你带来了笔记。点击「交付」或输入 give notebook，就能交给我。";
                default:
                    return "谢谢你归还笔记。实验室南边的校园展览室已经向你开放。";
            }
        }
        // 多人共用教室物品，原本的笔记被拿走时，管理员可以借出一份副本。
        if ("librarian".equals(person.id) && stage() == Stage.SEARCHING
                && player.room().findItem(NOTEBOOK) == null) {
            if (player.carry(new Item(NOTEBOOK, "A copy of the laboratory notebook.", 250))) {
                progress.collect(NOTEBOOK);
                return "原本的笔记不在教室，我把一份副本放进了你的背包。";
            }
            return "我有一份笔记副本。背包需要留出 250 克的空间才能借给你。";
        }
        return person.dialogue;
    }

    /** @return 结合任务阶段和当前位置得出的交付状态 */
    DeliveryStatus deliveryStatus() {
        switch (stage()) {
            case NOT_STARTED:
                return DeliveryStatus.NOT_ACCEPTED;
            case SEARCHING:
                return DeliveryStatus.MISSING_NOTEBOOK;
            case RETURNING:
                return "lab".equals(player.room().campusId()) ? DeliveryStatus.READY : DeliveryStatus.WRONG_LOCATION;
            default:
                return DeliveryStatus.COMPLETED;
        }
    }

    /**
     * 检查交付条件，成功时从背包移除笔记并记录任务完成。
     *
     * @return 交付结果和下一步提示
     */
    String deliver() {
        DeliveryStatus status = deliveryStatus();
        if (status != DeliveryStatus.READY) {
            return status.hint;
        }
        player.removeCarried(NOTEBOOK);
        // 交付记录与背包一起保存，重新读取时不会再次消耗物品。
        progress.record(ExplorationProgress.Activity.QUEST, DELIVERED);
        return "实验室老师收下了笔记。校园展览室已开放，从这里向南即可到达。";
    }

    /**
     * 检查任务是否已经交付。
     *
     * @param progress 待检查的玩家进度
     * @return 已交付时返回 {@code true}
     */
    static boolean isCompleted(ExplorationProgress progress) {
        return progress.records(ExplorationProgress.Activity.QUEST).contains(DELIVERED);
    }
}
