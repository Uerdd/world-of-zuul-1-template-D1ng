package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.Locale;

/** 该类是 {@code take} 命令的处理器。 */
final class TakeCommand implements GameAction {
    private final GameState state;
    private final PrintStream output;

    /**
     * 创建拾取命令处理器。
     *
     * @param state 当前玩家的游戏状态
     * @param output 命令结果的输出流
     */
    TakeCommand(GameState state, PrintStream output) {
        this.state = state;
        this.output = output;
    }

    /**
     * 尝试拾取指定物品。超重时报告物品重量、剩余容量和需要腾出的重量。
     *
     * @param command 命令词及要拾取的物品名
     * @return 始终为 {@code false}，命令执行后继续游戏
     */
    @Override
    public boolean execute(Command command) {
        if (command.getArguments().isEmpty()) {
            output.println("Usage: take <item>");
            return false;
        }
        Player player = state.player();
        String name = String.join(" ", command.getArguments()).toLowerCase(Locale.ROOT);
        switch (player.take(name)) {
            case SUCCESS:
                state.progress().collect(name);
                output.println("Taken: " + name + ".");
                break;
            case TOO_HEAVY:
                // 超重时物品仍留在房间，按同样的名称查询实际尝试拾取的物品。
                int itemWeight = player.room().findItem(name).getWeightGrams();
                long remaining = player.remainingCapacity();
                output.println("That is too heavy. Carrying limit: " + player.limit() + " g."
                        + " Item weight: " + itemWeight + " g. Free capacity: " + remaining + " g."
                        + " Free up " + (itemWeight - remaining) + " g to take this item.");
                break;
            default:
                output.println("No such item in this room.");
        }
        return false;
    }
}
