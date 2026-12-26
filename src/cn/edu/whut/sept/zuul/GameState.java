package cn.edu.whut.sept.zuul;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * 该类是当前一局游戏的状态，保存玩家位置、移动历史和探索进度。
 */
final class GameState
{
    /** 当前会话的玩家。 */
    private final Player player;
    /** 当前玩家的校园探索记录。 */
    private final ExplorationProgress progress;
    /** 当前玩家的多阶段任务。 */
    private final LabQuest labQuest;
    /** 栈顶保存最近一次成功移动前的位置。 */
    private final Deque<Room> history = new ArrayDeque<>();
    /** 最近一次位置变化是否由传送房间触发。 */
    private boolean teleported;

    /**
     * 以指定房间初始化玩家位置。
     *
     * @param startingRoom 游戏开始时所在的房间
     */
    GameState(Room startingRoom)
    {
        this(new Player("Traveler", startingRoom));
    }

    /**
     * 建立此玩家的移动会话。
     *
     * @param player 当前玩家
     */
    GameState(Player player)
    {
        this.player = player;
        progress = new ExplorationProgress(player.room());
        labQuest = new LabQuest(player, progress);
    }

    /** @return 当前玩家 */
    Player player() { return player; }
    /** @return 当前玩家的校园探索记录 */
    ExplorationProgress progress() { return progress; }
    /** @return 当前玩家的实验室寻访任务 */
    LabQuest labQuest() { return labQuest; }

    /**
     * 查询玩家可以使用的出口，共享地图中的任务地点按个人进度开放。
     *
     * @param direction 玩家选择的方向
     * @return 可达房间，出口不存在或未解锁时为 {@code null}
     */
    Room exit(String direction)
    {
        Room room = getCurrentRoom().getExit(direction);
        if (room != null && LabQuest.EXHIBIT.equals(room.campusId()) && !LabQuest.isCompleted(progress)) {
            return null;
        }
        return room;
    }

    /** @return 当前位置中此玩家可以使用的出口方向 */
    Set<String> availableDirections()
    {
        Set<String> directions = new LinkedHashSet<>();
        for (String direction : getCurrentRoom().exitDirections()) {
            if (exit(direction) != null) {
                directions.add(direction);
            }
        }
        return directions;
    }

    /** @return 当前位置和玩家可以使用的出口说明 */
    String locationDescription()
    {
        return getCurrentRoom().getLongDescription(availableDirections());
    }

    /**
     * 结算已满足条件的目标，并发放相应任务奖励。
     *
     * @param date 达成日期，恢复旧进度时为 {@code null}
     * @param onComplete 接收新完成目标的回调
     */
    void completeNewGoals(LocalDate date, Consumer<ExplorationProgress.Goal> onComplete)
    {
        progress.refresh(date, goal -> {
            if (goal.rewardGrams > 0) {
                player.increaseLimit(goal.rewardGrams);
            }
            onComplete.accept(goal);
        });
    }

    /** @return 从最近到最早排列的回退记录副本 */
    List<Room> history() { return new ArrayList<>(history); }

    /** @return 下一次回退的目的地，无回退记录时返回 {@code null} */
    Room backDestination() { return history.peekFirst(); }

    /**
     * 恢复从最近到最早排列的回退记录。
     *
     * @param rooms 存档中的历史房间
     */
    void restoreHistory(List<Room> rooms)
    {
        history.clear();
        history.addAll(rooms);
    }

    /**
     * 获取玩家当前位置。
     *
     * @return 当前所在的房间
     */
    Room getCurrentRoom()
    {
        return player.room();
    }

    /** @return 最近一次位置变化是否触发了传送 */
    boolean lastMoveTeleported()
    {
        return teleported;
    }

    /**
     * 记录出发位置，再更新到目标房间的实际落点。
     *
     * @param destination 玩家从出口进入的房间，可能是传送房间
     */
    void moveTo(Room destination)
    {
        Room arrival = destination.resolveArrival();
        teleported = arrival != destination;
        // 自动传送和进入传送房间共用同一条移动记录。
        history.push(player.room());
        player.enter(arrival);
        // 传送室入口也算探索过，玩家的实际位置仍然是传送落点。
        progress.visit(destination);
        progress.visit(arrival);
    }

    /**
     * 回到上一次成功移动前的位置，并消耗该条历史。
     *
     * @return 已回退时返回 {@code true}，没有历史时返回 {@code false}
     */
    boolean goBack()
    {
        Room previous = history.pollFirst();
        if (previous == null) {
            return false;
        }
        teleported = false;
        player.enter(previous);
        progress.visit(previous);
        return true;
    }
}
