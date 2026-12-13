package cn.edu.whut.sept.zuul;

/**
 * 该类是游戏的命令词表，集中保存有效命令词，供输入校验和帮助信息共用。
 */
public class CommandWords
{
    /** 有效命令词，数组顺序也是终端帮助列表的显示顺序。 */
    private static final String[] validCommands = {
            "go", "quit", "help"
    };

    /**
     * 创建可用于查询和显示命令词的对象。
     */
    public CommandWords()
    {
        // nothing to do at the moment...
    }

    /**
     * 检查输入词是否与某个有效命令词完全匹配，区分大小写。
     *
     * @param aString 待检查的词，缺少输入时可以为 {@code null}
     * @return 匹配时返回 {@code true}，否则返回 {@code false}
     */
    public boolean isCommand(String aString)
    {
        for(int i = 0; i < validCommands.length; i++) {
            if(validCommands[i].equals(aString))
                return true;
        }
        return false;
    }

    /**
     * 按命令词表的顺序将有效命令打印在同一行。
     */
    public void showAll()
    {
        for(String command: validCommands) {
            System.out.print(command + "  ");
        }
        System.out.println();
    }
}
