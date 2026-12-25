package cn.edu.whut.sept.zuul;

import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Window;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import static cn.edu.whut.sept.zuul.单元测试.check;

/** 该类在桌面环境验证真实庆祝弹窗及通知入口。 */
final class CelebrationIntegrationTest {
    /** 通过静态方法注册用例。 */
    private CelebrationIntegrationTest() { }

    /**
     * 注册完整窗口的用例。
     *
     * @param suite 当前测试套件
     */
    static void run(单元测试 suite) {
        suite.run("I07 celebration opens and dismisses automatically", CelebrationIntegrationTest::dismissesAfterAnimation);
        suite.run("I08 saved task completion is visible in the game and notice history",
                CelebrationIntegrationTest::showsSavedCompletion);
    }

    /**
     * 显示一个真实弹窗，验证动画结束后自动关闭。
     *
     * @throws Exception 切换界面线程或等待窗口失败
     */
    private static void dismissesAfterAnimation() throws Exception {
        CountDownLatch closed = new CountDownLatch(1);
        AchievementDialog dialog = onEdt(() -> {
            AchievementDialog popup = new AchievementDialog(null, "任务完成：与校园向导交谈",
                    new Font(Font.SANS_SERIF, Font.PLAIN, 26));
            popup.showCelebration(closed::countDown);
            return popup;
        });
        long started = System.nanoTime();
        try {
            check(onEdt(dialog::isShowing), "测试弹窗应当可见");
            check(closed.await(8, TimeUnit.SECONDS), "动画结束后应自动关闭");
            check(System.nanoTime() - started >= TimeUnit.MILLISECONDS.toNanos(2500), "弹窗不应立即关闭");
            check(!onEdt(dialog::isShowing), "关闭回调后弹窗应消失");
        } finally {
            SwingUtilities.invokeAndWait(dialog::dispose);
        }
    }

    /**
     * 用临时档案在游戏界面交谈，检查保存后的弹窗与通知记录。
     *
     * @throws Exception 打开窗口或操作临时数据库失败
     */
    private static void showsSavedCompletion() throws Exception {
        Path file = Files.createTempFile("zuul-popup-flow-", ".db");
        JFrame game = null;
        try {
            SqliteGameStore store = new SqliteGameStore(file);
            CampusMap map = new CampusMap();
            GameState state = store.loadPlayer("Preview", map);
            game = onEdt(() -> {
                new SwingGameView(store, map, state, 26).show();
                for (Window window : Window.getWindows()) {
                    if (window instanceof JFrame && window.isShowing()) {
                        return (JFrame) window;
                    }
                }
                throw new AssertionError("游戏窗口应打开");
            });
            JFrame window = game;
            JButton talk = onEdt(() -> button(window, "交谈"));
            SwingUtilities.invokeAndWait(() -> talk.doClick(0));
            awaitDialog(window, dialog -> dialog instanceof AchievementDialog);
            GameState saved = store.loadPlayer("Preview", new CampusMap());
            check(saved.progress().isComplete(ExplorationProgress.Goal.MEET_GUIDE), "弹窗出现时任务应已保存");

            JButton history = onEdt(() -> button(window, "通知记录"));
            SwingUtilities.invokeLater(() -> history.doClick(0));
            JDialog notice = awaitDialog(window, dialog -> "通知记录".equals(dialog.getTitle()));
            String details = onEdt(() -> ((JTextArea) find(notice, JTextArea.class::isInstance)).getText());
            check(details.contains("任务完成：与校园向导交谈"), "通知记录应显示已保存任务");
        } finally {
            if (game != null) {
                SwingUtilities.invokeAndWait(game::dispose);
            }
            Files.deleteIfExists(file);
        }
    }

    /**
     * 等待后台保存和事件派发后出现目标弹窗。
     *
     * @param game 主游戏窗口
     * @param accept 弹窗匹配条件
     * @return 已显示的目标窗口
     * @throws Exception 等待时发生错误
     */
    private static JDialog awaitDialog(JFrame game, Predicate<JDialog> accept) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(6);
        do {
            JDialog dialog = onEdt(() -> {
                for (Window window : game.getOwnedWindows()) {
                    if (window instanceof JDialog && window.isShowing() && accept.test((JDialog) window)) {
                        return (JDialog) window;
                    }
                }
                return null;
            });
            if (dialog != null) {
                return dialog;
            }
            Thread.sleep(25);
        } while (System.nanoTime() < deadline);
        throw new AssertionError("未找到预期的游戏弹窗");
    }

    /**
     * 按文字查找游戏按钮。
     *
     * @param window 游戏主窗口
     * @param title 按钮文字
     * @return 找到的按钮
     */
    private static JButton button(JFrame window, String title) {
        JButton match = (JButton) find(window, child -> child instanceof JButton
                && title.equals(((JButton) child).getText()));
        check(match != null, "缺少按钮 " + title);
        return match;
    }

    /**
     * 在窗口组件树中查找控件。
     *
     * @param root 当前组件
     * @param accept 控件匹配条件
     * @return 找到的控件，未找到时为 {@code null}
     */
    private static Component find(Component root, Predicate<Component> accept) {
        if (accept.test(root)) {
            return root;
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                Component match = find(child, accept);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    /**
     * 在 Swing 事件派发线程上执行带结果的操作。
     *
     * @param <T> 返回值类型
     * @param action 当前操作
     * @return 操作结果
     * @throws Exception 切换线程或执行操作失败
     */
    private static <T> T onEdt(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }
}
