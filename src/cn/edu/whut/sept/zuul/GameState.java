package cn.edu.whut.sept.zuul;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 该类是当前一局游戏的位置状态，保存玩家位置和成功移动的历史。
 */
final class GameState
{
    /** 玩家当前所在的房间。 */
    private Room currentRoom;
    /** 栈顶保存最近一次成功移动前的位置。 */
    private final Deque<Room> history = new ArrayDeque<>();

    /**
     * 以指定房间初始化玩家位置。
     *
     * @param startingRoom 游戏开始时所在的房间
     */
    GameState(Room startingRoom)
    {
        currentRoom = startingRoom;
    }

    /**
     * 获取玩家当前位置。
     *
     * @return 当前所在的房间
     */
    Room getCurrentRoom()
    {
        return currentRoom;
    }

    /**
     * 记录出发位置，再更新到目标房间的实际落点。
     *
     * @param destination 玩家从出口进入的房间，可能是传送房间
     */
    void moveTo(Room destination)
    {
        Room arrival = destination.resolveArrival();
        // 自动传送和进入传送房间共用同一条移动记录。
        history.push(currentRoom);
        currentRoom = arrival;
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
        currentRoom = previous;
        return true;
    }
}
