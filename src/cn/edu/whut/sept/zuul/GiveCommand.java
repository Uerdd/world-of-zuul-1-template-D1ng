package cn.edu.whut.sept.zuul;

import java.io.PrintStream;

/** 该类是 {@code give} 命令处理器，将实验记录交给任务发布人。 */
final class GiveCommand implements GameAction {
    private final LabQuest quest;
    private final PrintStream output;

    /**
     * 创建任务物品交付命令。
     *
     * @param quest 当前玩家的实验室任务
     * @param output 命令结果的输出流
     */
    GiveCommand(LabQuest quest, PrintStream output) {
        this.quest = quest;
        this.output = output;
    }

    /**
     * 校验笔记名称后尝试交付。
     *
     * @param command 解析后的交付命令
     * @return {@code false}，交付后继续游戏
     */
    @Override
    public boolean execute(Command command) {
        String name = String.join(" ", command.getArguments());
        output.println(LabQuest.NOTEBOOK.equalsIgnoreCase(name) ? quest.deliver() : "用法：give notebook");
        return false;
    }
}
