package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/**
 * 该类是游戏的命令解析器，从终端读取玩家输入并将其转换为游戏可处理的命令。
 */
public class Parser
{
    /** 判断输入词是否为有效命令的命令词表。 */
    private CommandWords commands;
    /** 读取标准输入的扫描器。 */
    private Scanner reader;

    /**
     * 创建使用标准输入和游戏命令词表的解析器。
     */
    public Parser()
    {
        commands = new CommandWords();
        reader = new Scanner(System.in);
    }

    /**
     * 打印输入提示并读取一行，最多解析前两个词。
     *
     * @return 解析出的命令，首词缺失或无法识别时返回未知命令
     * @throws java.util.NoSuchElementException 标准输入已结束且没有可读取的行
     */
    public Command getCommand()
    {
        String inputLine;
        String word1 = null;
        String word2 = null;

        System.out.print("> ");

        inputLine = reader.nextLine();

        // 只解析当前行，首词是命令，第二个词是可选参数。
        Scanner tokenizer = new Scanner(inputLine);
        if(tokenizer.hasNext()) {
            word1 = tokenizer.next();   
            if(tokenizer.hasNext()) {
                word2 = tokenizer.next();
            }
        }

        if(commands.isCommand(word1)) {
            return new Command(word1, word2);
        }
        else {
            // 用 null 标记未知命令，供 Game 统一给出提示。
            return new Command(null, word2);
        }
    }

    /**
     * 将命令词表中的所有有效命令显示到终端。
     */
    public void showCommands()
    {
        commands.showAll();
    }
}
