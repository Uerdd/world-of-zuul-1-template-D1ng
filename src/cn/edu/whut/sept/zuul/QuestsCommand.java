package cn.edu.whut.sept.zuul;

import java.io.PrintStream;

/** 该类是 {@code quests} 命令的处理器，显示当前玩家的任务进度。 */
final class QuestsCommand implements GameAction {
    private final GameState state;
    private final PrintStream output;

    /**
     * 创建任务查看命令处理器。
     *
     * @param state 当前玩家的游戏状态
     * @param output 命令结果的输出流
     */
    QuestsCommand(GameState state, PrintStream output) {
        this.state = state;
        this.output = output;
    }

    /**
     * 输出每项校园探索任务的完成情况。
     *
     * @param command 玩家输入的任务命令
     * @return 始终为 {@code false}，命令执行后继续游戏
     */
    @Override
    public boolean execute(Command command) {
        if (!command.getArguments().isEmpty()) {
            output.println("用法：quests");
            return false;
        }
        output.println("校园探索任务 " + state.progress().questSummary());
        state.progress().questLines().forEach(output::println);
        LabQuest quest = state.labQuest();
        output.println("实验室寻访 · " + quest.stage().title + "。当前目标：" + quest.deliveryStatus().hint);
        return false;
    }
}
