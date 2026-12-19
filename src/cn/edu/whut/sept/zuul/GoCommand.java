package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.List;

/**
 * 该类是移动命令的处理器，负责校验方向参数并更新玩家位置。
 */
final class GoCommand implements GameAction
{
    /** 记录玩家当前位置。 */
    private final GameState state;
    /** 接收移动结果和用法提示。 */
    private final PrintStream output;

    /**
     * 创建移动命令的处理器。
     *
     * @param state 将被移动命令更新的游戏状态
     * @param output 玩家消息的输出流
     */
    GoCommand(GameState state, PrintStream output)
    {
        this.state = state;
        this.output = output;
    }

    /** {@inheritDoc} */
    @Override
    public boolean execute(Command command)
    {
        List<String> arguments = command.getArguments();
        if (arguments.isEmpty()) {
            output.println("Go where?");
            return false;
        }
        if (arguments.size() != 1) {
            output.println("Usage: go <direction>");
            return false;
        }

        Room destination = state.getCurrentRoom().getExit(arguments.get(0));
        if (destination == null) {
            output.println("There is no door!");
            return false;
        }

        // 只有找到可用出口后，才更新玩家位置。
        state.moveTo(destination);
        Room arrival = state.getCurrentRoom();
        if (arrival != destination) {
            output.println("You enter a teleport room and are sent somewhere else.");
        }
        output.println(arrival.getLongDescription());
        return false;
    }
}
