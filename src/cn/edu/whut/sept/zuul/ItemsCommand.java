package cn.edu.whut.sept.zuul;

import java.io.PrintStream;

/** 该类是 {@code items} 命令的处理器。 */
final class ItemsCommand implements GameAction {
    private final GameState state;
    private final PrintStream output;

    ItemsCommand(GameState state, PrintStream output) {
        this.state = state;
        this.output = output;
    }

    /** {@inheritDoc} */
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
