package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.time.LocalDate;
import java.util.function.Consumer;

/** 该类是一局游戏的命令入口，供终端、服务器和图形界面共同调用。 */
final class GameSession {
    private final Parser parser = new Parser();
    private final CommandWords commands;
    private final GameState state;
    private final PrintStream output;
    private final Consumer<String> celebration;

    /**
     * 组合一局游戏的状态和命令。
     *
     * @param state 当前玩家的会话状态
     * @param commands 此会话的命令注册表
     * @param output 游戏消息的输出流
     */
    GameSession(GameState state, CommandWords commands, PrintStream output) {
        this(state, commands, output, message -> { });
    }

    /**
     * 组合一局游戏的状态、命令和进度提示回调。
     *
     * @param state 当前玩家的会话状态
     * @param commands 此会话的命令注册表
     * @param output 游戏消息的输出流
     * @param celebration 新任务或成就达成时接收提示的回调
     */
    GameSession(GameState state, CommandWords commands, PrintStream output, Consumer<String> celebration) {
        this.state = state;
        this.commands = commands;
        this.output = output;
        this.celebration = celebration;
    }

    /** 按原有规则启动游戏，并显示此玩家当前所在的房间。 */
    void welcome() {
        output.println();
        output.println("Welcome to the World of Zuul!");
        output.println("World of Zuul is a new, incredibly boring adventure game.");
        output.println("Type 'help' if you need help.");
        output.println();
        output.println(state.getCurrentRoom().getLongDescription());
    }

    /**
     * 解析一行命令并调用注册的命令对象。
     *
     * @param line 玩家输入的一行文字
     * @return 该命令是否要求退出会话
     */
    boolean execute(String line) {
        Command command = parser.parse(line);
        GameAction action = commands.find(command.getCommandWord());
        if (action == null) {
            output.println("I don't know what you mean...");
            return false;
        }
        boolean finished = action.execute(command);
        state.completeNewGoals(LocalDate.now(), goal -> {
            String message = goal.category == null ? "任务完成：" + goal.title : "解锁成就：" + goal.title;
            output.println(message);
            if (goal.rewardGrams > 0) {
                output.println("任务奖励：负重上限 +" + goal.rewardGrams + " 克，当前上限 "
                        + state.player().limit() + " 克。");
            }
            celebration.accept(message);
        });
        return finished;
    }

    /** 输出正常离开的提示。 */
    void goodbye() {
        output.println("Thank you for playing.  Good bye.");
    }
}
