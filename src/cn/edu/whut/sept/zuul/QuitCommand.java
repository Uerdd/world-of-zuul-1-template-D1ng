package cn.edu.whut.sept.zuul;

import java.io.PrintStream;

/**
 * 该类是退出命令的处理器，只有无参数的退出命令才会结束游戏。
 */
final class QuitCommand implements GameAction
{
    /** 接收错误参数的提示。 */
    private final PrintStream output;

    /**
     * 创建退出命令的处理器。
     *
     * @param output 玩家消息的输出流
     */
    QuitCommand(PrintStream output)
    {
        this.output = output;
    }

    /** {@inheritDoc} */
    @Override
    public boolean execute(Command command)
    {
        if (!command.getArguments().isEmpty()) {
            output.println("Quit what?");
            return false;
        }
        return true;
    }
}
