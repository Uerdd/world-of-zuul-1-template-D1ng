package cn.edu.whut.sept.zuul;

import java.io.PrintStream;

/** 该类是 {@code achievements} 命令的处理器，显示玩家解锁的探索成就。 */
final class AchievementsCommand implements GameAction {
    private final GameState state;
    private final PrintStream output;

    /**
     * 创建成就查看命令处理器。
     *
     * @param state 当前玩家的游戏状态
     * @param output 命令结果的输出流
     */
    AchievementsCommand(GameState state, PrintStream output) {
        this.state = state;
        this.output = output;
    }

    /**
     * 输出玩家已解锁的成就。
     *
     * @param command 玩家输入的成就命令
     * @return 始终为 {@code false}，命令执行后继续游戏
     */
    @Override
    public boolean execute(Command command) {
        if (!command.getArguments().isEmpty()) {
            output.println("用法：achievements");
            return false;
        }
        output.println("探索成就：");
        state.progress().achievementLines().forEach(output::println);
        return false;
    }
}
