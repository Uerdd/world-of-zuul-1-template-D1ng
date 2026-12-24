package cn.edu.whut.sept.zuul;

import java.io.PrintStream;

/** 该类是 {@code talk} 命令的处理器，显示当前地点人物的对话。 */
final class TalkCommand implements GameAction {
    private final GameState state;
    private final PrintStream output;

    /**
     * 创建人物交谈命令处理器。
     *
     * @param state 当前玩家的游戏状态
     * @param output 命令结果的输出流
     */
    TalkCommand(GameState state, PrintStream output) {
        this.state = state;
        this.output = output;
    }

    /**
     * 与当前地点的人物交谈，可用人物编号或称呼指定对象。
     *
     * @param command 玩家输入的交谈命令
     * @return 始终为 {@code false}，命令执行后继续游戏
     */
    @Override
    public boolean execute(Command command) {
        CampusPeople.Person localPerson = CampusPeople.at(state.getCurrentRoom());
        if (localPerson == null) {
            output.println("这里没有可以交谈的人。");
            return false;
        }
        String name = String.join(" ", command.getArguments());
        if (!name.isEmpty() && !localPerson.id.equalsIgnoreCase(name) && !localPerson.name.equalsIgnoreCase(name)) {
            output.println("这里没有名为 " + name + " 的人物。");
            return false;
        }
        state.progress().talk(localPerson.id);
        output.println(localPerson.name + "：" + state.labQuest().dialogue(localPerson));
        return false;
    }
}
