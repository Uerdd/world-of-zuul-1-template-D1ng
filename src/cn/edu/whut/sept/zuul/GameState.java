package cn.edu.whut.sept.zuul;

/**
 * 该类是当前一局游戏的位置状态，供游戏循环和移动命令共享。
 */
final class GameState
{
    /** 玩家当前所在的房间。 */
    private Room currentRoom;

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
     * 将玩家位置更新为已找到的目标房间。
     *
     * @param destination 玩家要进入的房间
     */
    void moveTo(Room destination)
    {
        currentRoom = destination;
    }
}
