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
    /** 接收终端提示。 */
    private final PrintStream output;
    /** 与其他界面共享的游戏会话。 */
    private final GameSession session;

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
        this.session = new GameSession(state, registry, output);
    }

    /**
     * 循环读取并执行命令，直到玩家退出或输入正常结束。
     *
     * @throws IOException 读取玩家输入失败
     */
    public void play() throws IOException
    {
        session.welcome();

        while (true) {
            output.print("> ");
            output.flush();
            // readLine() 用 null 表示输入结束，空行仍会交给解析器。
            String line = input.readLine();
            if (line == null) {
                output.println();
                break;
            }
            if (session.execute(line)) {
                break;
            }
        }
        session.goodbye();
    }
}
