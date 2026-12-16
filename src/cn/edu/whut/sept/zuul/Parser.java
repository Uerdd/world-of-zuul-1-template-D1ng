package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * 该类是游戏的命令解析器，把一行文字拆分为命令词和参数。
 */
public class Parser
{
    /**
     * 按空白拆分输入，将首词作为命令词，保留余下的所有词。
     *
     * @param line 一行玩家输入
     * @return 解析得到的命令，空白行的命令词为 {@code null}
     */
    public Command parse(String line)
    {
        try (Scanner tokenizer = new Scanner(line)) {
            String word = tokenizer.hasNext() ? tokenizer.next() : null;
            List<String> arguments = new ArrayList<>();
            while (tokenizer.hasNext()) {
                arguments.add(tokenizer.next());
            }
            return new Command(word, arguments);
        }
    }
}
