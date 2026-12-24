package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.Reader;

/**
 * 该类是 World of Zuul 游戏的命令行入口，负责组装一局游戏。
 */
public class Main {
    /**
     * 使用终端的标准输入、标准输出和错误输出启动游戏。
     *
     * @param args 命令行参数，当前版本不使用这些参数
     */
    public static void main(String[] args) {
        int status = run(new InputStreamReader(System.in), System.out, System.err);
        if (status != 0) {
            System.exit(status);
        }
    }

    /**
     * 运行一局校园冒险，并在输入读取失败时报告原因。
     *
     * @param input 玩家命令的来源
     * @param output 游戏消息的输出流
     * @param errors 错误消息的输出流
     * @return 正常结束时返回 {@code 0}，输入读取失败时返回 {@code 1}
     */
    static int run(Reader input, PrintStream output, PrintStream errors) {
        GameState state = new GameState(CampusMap.createStartRoom());
        Game game = new Game(input, output, state, createCommands(state, output));
        try {
            game.play();
            return 0;
        } catch (IOException error) {
            errors.println("Could not read input: " + error.getMessage());
            return 1;
        }
    }

    /**
     * 注册游戏提供的内置命令。
     *
     * @param state 当前一局的游戏状态
     * @param output 玩家消息的输出流
     * @return 包含内置命令的注册表
     */
    static CommandWords createCommands(GameState state, PrintStream output) {
        CommandWords registry = new CommandWords();
        registry.register("go", new GoCommand(state, output));
        registry.register("quit", new QuitCommand(output));
        registry.register("help", new HelpCommand(registry, output));
        registry.register("look", new LookCommand(state, output));
        registry.register("back", new BackCommand(state, output));
        registry.register("take", new TakeCommand(state, output));
        registry.register("drop", new DropCommand(state, output));
        registry.register("items", new ItemsCommand(state, output));
        registry.register("eat", new EatCommand(state, output));
        registry.register("talk", new TalkCommand(state, output));
        registry.register("quests", new QuestsCommand(state, output));
        registry.register("achievements", new AchievementsCommand(state, output));
        registry.register("give", new GiveCommand(state.labQuest(), output));
        return registry;
    }
}
