package cn.edu.whut.sept.zuul;

import java.io.PrintStream;

/** 该类是 {@code drop} 命令的处理器。 */
final class DropCommand implements GameAction {
    private final GameState state;
    private final PrintStream output;

    /**
     * 创建丢弃命令处理器。
     *
     * @param state 当前玩家的游戏状态
     * @param output 命令结果的输出流
     */
    DropCommand(GameState state, PrintStream output) {
        this.state = state;
        this.output = output;
    }

    /**
     * 把指定物品或整个背包中的物品放回当前房间。
     *
     * @param command 命令词及要丢弃的物品名，或表示全部物品的 {@code all}
     * @return 始终为 {@code false}，命令执行后继续游戏
     */
    @Override
    public boolean execute(Command command) {
        if (command.getArguments().isEmpty()) {
            output.println("Usage: drop <item|all>");
            return false;
        }
        String name = String.join(" ", command.getArguments());
        Player player = state.player();
        if ("all".equalsIgnoreCase(name)) {
            output.println(player.dropAll() == Player.TransferResult.SUCCESS
                    ? "Dropped all items." : "Your inventory is empty.");
        } else {
            output.println(player.drop(name) == Player.TransferResult.SUCCESS
                    ? "Dropped: " + name + "." : "You are not carrying that item.");
        }
        return false;
    }
}
