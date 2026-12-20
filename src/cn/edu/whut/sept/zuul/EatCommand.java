package cn.edu.whut.sept.zuul;

import java.io.PrintStream;

/** 该类是 {@code eat} 命令的处理器。 */
final class EatCommand implements GameAction {
    private final GameState state;
    private final PrintStream output;

    /**
     * 创建食用命令处理器。
     *
     * @param state 当前玩家的游戏状态
     * @param output 命令结果的输出流
     */
    EatCommand(GameState state, PrintStream output) {
        this.state = state;
        this.output = output;
    }

    /**
     * 食用已放入背包的魔法饼干，并报告负重上限。
     *
     * @param command 命令词及要食用的 {@code cookie} 参数
     * @return 始终为 {@code false}，命令执行后继续游戏
     */
    @Override
    public boolean execute(Command command) {
        if (!"cookie".equalsIgnoreCase(String.join(" ", command.getArguments()))) {
            output.println("Usage: eat cookie");
            return false;
        }
        Player player = state.player();
        output.println(player.eatCookie()
                ? "You ate the magic cookie. Carrying limit: " + player.limit() + " g."
                : "You need to take the magic cookie first.");
        return false;
    }
}
