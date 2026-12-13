package cn.edu.whut.sept.zuul;

/**
 * 该类是玩家命令的数据类，用于保存解析后的命令词和可选的第二个词。
 */
public class Command
{
    /** 已识别的命令词，未知命令用 {@code null} 表示。 */
    private String commandWord;
    /** 输入中的第二个词，缺省时为 {@code null}。 */
    private String secondWord;

    /**
     * 保存解析器得到的命令词和可选的第二个词。
     *
     * @param firstWord 已识别的命令词，未识别时为 {@code null}
     * @param secondWord 输入中的第二个词，无第二个词时为 {@code null}
     */
    public Command(String firstWord, String secondWord)
    {
        commandWord = firstWord;
        this.secondWord = secondWord;
    }

    /**
     * 获取用于分派的命令词。
     *
     * @return 命令词，未知命令时为 {@code null}
     */
    public String getCommandWord()
    {
        return commandWord;
    }

    /**
     * 获取跟在命令词后面的第一个参数。
     *
     * @return 输入中的第二个词，没有时返回 {@code null}
     */
    public String getSecondWord()
    {
        return secondWord;
    }

    /**
     * 判断解析器是否识别出了命令词。
     *
     * @return 命令词为 {@code null} 时返回 {@code true}，否则返回 {@code false}
     */
    public boolean isUnknown()
    {
        return (commandWord == null);
    }

    /**
     * 判断输入是否包含第二个词。
     *
     * @return 有第二个词时返回 {@code true}，否则返回 {@code false}
     */
    public boolean hasSecondWord()
    {
        return (secondWord != null);
    }
}
