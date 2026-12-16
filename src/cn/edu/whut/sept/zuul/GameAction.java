package cn.edu.whut.sept.zuul;

/**
 * 该接口定义游戏命令处理器的统一执行方式。
 */
@FunctionalInterface
interface GameAction
{
    /**
     * 按当前命令的规则检查参数并执行操作。
     *
     * @param command 玩家输入的命令及其参数
     * @return 游戏应退出时返回 {@code true}，否则返回 {@code false}
     */
    boolean execute(Command command);
}
