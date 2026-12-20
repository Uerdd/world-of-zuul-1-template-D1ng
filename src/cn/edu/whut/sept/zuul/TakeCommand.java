package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.Locale;

/** 该类是 {@code take} 命令的处理器。 */
final class TakeCommand implements GameAction {
    private final GameState state;
    private final PrintStream output;

    TakeCommand(GameState state, PrintStream output) {
        this.state = state;
        this.output = output;
    }

    /** {@inheritDoc} */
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
                output.println("Taken: " + name + ".");
                break;
            case TOO_HEAVY:
                output.println("That is too heavy. Carrying limit: " + player.limit() + " g.");
                break;
            default:
                output.println("No such item in this room.");
        }
        return false;
    }
}
