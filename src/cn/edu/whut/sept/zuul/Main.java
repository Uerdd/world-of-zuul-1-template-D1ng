package cn.edu.whut.sept.zuul;

/**
 * 该类是 World of Zuul 游戏的命令行入口。
 */
public class Main {

    /**
     * 创建游戏并启动交互循环。
     *
     * @param args 命令行参数，当前版本不使用这些参数
     */
    public static void main(String[] args) {
        Game game = new Game();
        game.play();
    }
}
