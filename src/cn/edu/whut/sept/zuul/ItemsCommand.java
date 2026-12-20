package cn.edu.whut.sept.zuul;

import java.io.PrintStream;

/** 该类是 {@code items} 命令的处理器。 */
final class ItemsCommand implements GameAction {
    private final GameState state;
    private final PrintStream output;

    /**
     * 创建物品清单命令处理器。
     *
     * @param state 当前玩家的游戏状态
     * @param output 命令结果的输出流
     */
    ItemsCommand(GameState state, PrintStream output) {
        this.state = state;
        this.output = output;
    }

    /**
     * 显示当前房间和玩家背包中的物品，以及背包的总重量。
     *
     * @param command 待执行的 {@code items} 命令，该命令不接收参数
     * @return 始终为 {@code false}，命令执行后继续游戏
     */
    @Override
    public boolean execute(Command command) {
        if (!command.getArguments().isEmpty()) {
            output.println("Usage: items");
            return false;
        }
        Player player = state.player();
        ItemDisplay.print(output, "Room items", player.room().getItems());
        ItemDisplay.print(output, "Carried items (" + player.name() + ")", player.inventory());
        output.println("Carrying: " + player.weight() + " / " + player.limit() + " g.");
        return false;
    }
}
