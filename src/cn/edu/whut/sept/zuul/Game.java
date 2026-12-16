package cn.edu.whut.sept.zuul;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Reader;

/**
 * 该类是 World of Zuul 的游戏控制类，负责运行游戏循环和分派命令。
 *
 * @author Michael Kölling and David J. Barnes
 */
public class Game
{
    /** 逐行读取玩家的命令。 */
    private final BufferedReader input;
    /** 接收欢迎信息、输入提示和分派结果。 */
    private final PrintStream output;
    /** 负责将一行输入解析为命令。 */
    private final Parser parser = new Parser();
    /** 保存命令词与处理器的对应关系。 */
    private final CommandWords registry;
    /** 持有玩家当前位置。 */
    private final GameState state;

    /**
     * 使用指定的输入、输出、状态和命令表创建游戏。
     *
     * @param input 玩家命令的来源
     * @param output 玩家消息的输出流
     * @param state 当前一局的游戏状态
     * @param registry 当前一局可执行的命令
     */
    Game(Reader input, PrintStream output, GameState state, CommandWords registry)
    {
        this.input = new BufferedReader(input);
        this.output = output;
        this.state = state;
        this.registry = registry;
    }

    /**
     * 循环读取并执行命令，直到玩家退出或输入正常结束。
     *
     * @throws IOException 读取玩家输入失败
     */
    public void play() throws IOException
    {
        printWelcome();

        while (true) {
            output.print("> ");
            output.flush();
            // readLine() 用 null 表示输入结束，空行仍会交给解析器。
            String line = input.readLine();
            if (line == null) {
                output.println();
                break;
            }
            if (processCommand(parser.parse(line))) {
                break;
            }
        }
        output.println("Thank you for playing.  Good bye.");
    }

    /**
     * 输出欢迎信息和玩家所在房间。
     */
    private void printWelcome()
    {
        output.println();
        output.println("Welcome to the World of Zuul!");
        output.println("World of Zuul is a new, incredibly boring adventure game.");
        output.println("Type 'help' if you need help.");
        output.println();
        output.println(state.getCurrentRoom().getLongDescription());
    }

    /**
     * 根据命令词查找处理器并执行。
     *
     * @param command 解析得到的命令及参数
     * @return 游戏应退出时返回 {@code true}，否则返回 {@code false}
     */
    private boolean processCommand(Command command)
    {
        GameAction action = registry.find(command.getCommandWord());
        if (action == null) {
            output.println("I don't know what you mean...");
            return false;
        }
        return action.execute(command);
    }
}
