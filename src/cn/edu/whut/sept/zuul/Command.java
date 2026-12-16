package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 该类是玩家命令的数据类，保存解析后的命令词和全部参数。
 */
public class Command
{
    /** 输入中的首词，空白行用 {@code null} 表示。 */
    private final String commandWord;
    /** 保持输入顺序的只读参数列表。 */
    private final List<String> arguments;

    /**
     * 保存命令词和参数。
     *
     * @param commandWord 输入中的首词，空白行时为 {@code null}
     * @param arguments 命令词后的全部参数，无参数时为空列表
     */
    public Command(String commandWord, List<String> arguments)
    {
        this.commandWord = commandWord;
        // 保存独立副本，保证解析结果不会随传入的列表改变。
        this.arguments = Collections.unmodifiableList(new ArrayList<>(arguments));
    }

    /**
     * 获取用于分派的命令词。
     *
     * @return 输入中的首词，空白行时返回 {@code null}
     */
    public String getCommandWord()
    {
        return commandWord;
    }

    /**
     * 获取命令的全部参数。
     *
     * @return 按输入顺序排列的只读参数列表
     */
    public List<String> getArguments()
    {
        return arguments;
    }
}
