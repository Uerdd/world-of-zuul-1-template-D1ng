package cn.edu.whut.sept.zuul;

import java.io.PrintStream;

/**
 * 该类是返回命令的处理器，每次执行时回退一步。
 */
final class BackCommand implements GameAction
{
    /** 保存玩家位置和可以回退的路线。 */
    private final GameState state;
    /** 接收返回结果和用法提示。 */
    private final PrintStream output;

    /**
     * 创建返回命令的处理器。
     *
     * @param state 保存位置和移动历史的游戏状态
     * @param output 玩家消息的输出流
     */
    BackCommand(GameState state, PrintStream output)
    {
        this.state = state;
        this.output = output;
    }

    /** {@inheritDoc} */
    @Override
    public boolean execute(Command command)
    {
        if (!command.getArguments().isEmpty()) {
            output.println("Usage: back");
            return false;
        }
        if (!state.goBack()) {
            output.println("There is nowhere to go back to.");
            return false;
        }
        output.println(state.getCurrentRoom().getLongDescription());
        return false;
    }
}
