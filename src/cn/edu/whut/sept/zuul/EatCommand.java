package cn.edu.whut.sept.zuul;

import java.io.PrintStream;

/** 该类是 {@code eat} 命令的处理器。 */
final class EatCommand implements GameAction {
    private final GameState state;
    private final PrintStream output;

    EatCommand(GameState state, PrintStream output) {
        this.state = state;
        this.output = output;
    }

    /** {@inheritDoc} */
    @Override
    public boolean execute(Command command) {
        if (!"cookie".equalsIgnoreCase(String.join(" ", command.getArguments()))) {
            output.println("Usage: eat cookie");
            return false;
        }
        Player player = state.player();
        output.println(player.eatCookie()
                ? "You ate the magic cookie. Carrying limit: " + player.limit() + " g."
                : "You need to take the magic cookie first.");
        return false;
    }
}
