package cn.edu.whut.sept.zuul;

import java.io.PrintStream;

/** 该类是 {@code drop} 命令的处理器。 */
final class DropCommand implements GameAction {
    private final GameState state;
    private final PrintStream output;

    DropCommand(GameState state, PrintStream output) {
        this.state = state;
        this.output = output;
    }

    /** {@inheritDoc} */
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
