package cn.edu.whut.sept.zuul;

import java.io.PrintStream;

/** 该类是 {@code achievements} 命令的处理器，显示分类成就和指定成就的详情。 */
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
     * 按分类列出成就，提供名称时显示该成就的详情。
     *
     * @param command 玩家输入的成就命令
     * @return 始终为 {@code false}，命令执行后继续游戏
     */
    @Override
    public boolean execute(Command command) {
        ExplorationProgress progress = state.progress();
        String name = String.join(" ", command.getArguments());
        if (name.isEmpty()) {
            output.println("探索成就：");
        }
        for (ExplorationProgress.Category category : ExplorationProgress.Category.values()) {
            if (name.isEmpty()) {
                output.println("「" + category.title + "」");
            }
            for (ExplorationProgress.Goal goal : progress.achievements(category)) {
                String status = progress.isComplete(goal) ? "【已解锁】" : "【未解锁】";
                if (name.isEmpty()) {
                    output.println(status + goal.title);
                } else if (goal.title.equals(name) || goal.name().equalsIgnoreCase(name)) {
                    output.println(status + goal.title);
                    output.println(progress.achievementDetails(goal));
                    return false;
                }
            }
        }
        if (!name.isEmpty()) {
            output.println("找不到该成就。用法：achievements [成就名称]");
        }
        return false;
    }
}
