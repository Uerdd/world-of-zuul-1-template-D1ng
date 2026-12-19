package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.List;

/**
 * 该类是查看命令的处理器，用于显示当前房间、出口和物品。
 */
final class LookCommand implements GameAction
{
    /** 提供玩家当前所在的房间。 */
    private final GameState state;
    /** 接收房间和物品信息。 */
    private final PrintStream output;

    /**
     * 创建查看命令的处理器。
     *
     * @param state 提供玩家当前位置的游戏状态
     * @param output 玩家消息的输出流
     */
    LookCommand(GameState state, PrintStream output)
    {
        this.state = state;
        this.output = output;
    }

    /** {@inheritDoc} */
    @Override
    public boolean execute(Command command)
    {
        if (!command.getArguments().isEmpty()) {
            output.println("Usage: look");
            return false;
        }

        Room room = state.getCurrentRoom();
        output.println(room.getLongDescription());
        List<Item> items = room.getItems();
        if (items.isEmpty()) {
            output.println("There are no items here.");
        } else {
            output.println("Items:");
            for (Item item : items) {
                output.println("- " + item.getName() + ": " + item.getDescription()
                        + " (" + item.getWeightGrams() + " g)");
            }
        }
        return false;
    }
}
