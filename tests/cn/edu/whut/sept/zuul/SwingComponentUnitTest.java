package cn.edu.whut.sept.zuul;

import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JProgressBar;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import cn.edu.whut.sept.zuul.ExplorationProgress.Goal;

import static cn.edu.whut.sept.zuul.单元测试.check;
import static cn.edu.whut.sept.zuul.单元测试.equal;

/** 该类是 Swing 探索组件的单元测试，通过事件派发线程访问控件。 */
final class SwingComponentUnitTest {
    private static final Font FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 26);
    private static final LocalDate TEST_DATE = LocalDate.of(2026, 1, 15);

    /** 测试用例通过静态方法注册。 */
    private SwingComponentUnitTest() {
    }

    /**
     * 注册可在无显示器模式运行的组件用例。
     *
     * @param suite 当前测试套件
     */
    static void run(单元测试 suite) {
        suite.run("U01 quest panel renders progress and the current stage",
                () -> onEdt(SwingComponentUnitTest::showsQuestProgress));
        suite.run("U02 achievement selection updates details",
                () -> onEdt(SwingComponentUnitTest::showsSelectedAchievement));
        suite.run("U03 notification panel shows saved goals newest first",
                () -> onEdt(SwingComponentUnitTest::showsSavedNotifications));
        suite.run("U04 exhibit pin sends a command only after unlock",
                () -> onEdt(SwingComponentUnitTest::checksExhibitPin));
        suite.run("U05 button painting reflects hover, press and disabled states",
                () -> onEdt(SwingComponentUnitTest::rendersButtonStates));
        suite.run("U06 popup content wraps across all five font sizes",
                () -> onEdt(SwingComponentUnitTest::wrapsCelebrationText));
        suite.run("U07 walking artwork follows the route in both directions", SwingComponentUnitTest::followsRoute);
        suite.run("U08 quest panel shows the same delivery guidance as the command",
                () -> onEdt(SwingComponentUnitTest::showsDeliveryGuidance));
        suite.run("U09 reopening the quest panel reflects dropping and retaking the notebook",
                () -> onEdt(SwingComponentUnitTest::updatesGuidanceAfterDroppingNotebook));
    }

    /** 使用固定的探索状态验证任务文本和进度条。 */
    private static void showsQuestProgress() {
        GameState state = new GameState(new CampusMap().room("lab"));
        state.labQuest().dialogue(CampusPeople.at(state.getCurrentRoom()));
        ExplorationProgress progress = state.progress();
        progress.restoreCompleted(Goal.MEET_GUIDE, TEST_DATE);
        QuestPanel panel = new QuestPanel(progress, state.labQuest(), FONT);
        JProgressBar bar = (JProgressBar) find(panel, JProgressBar.class::isInstance);
        equal(1, bar.getValue());
        equal(5, bar.getMaximum());
        String details = ((JTextArea) find(panel, JTextArea.class::isInstance)).getText();
        check(details.contains("当前目标") && details.contains("寻找笔记") && details.contains("已获奖励 +25 克"),
                "应显示寻访阶段、目标与已发放奖励");
    }

    /** 持笔记离开和返回实验室时，任务面板应显示对应的交付提示。 */
    private static void showsDeliveryGuidance() {
        CampusMap map = new CampusMap();
        GameState state = new GameState(map.room("lab"));
        LabQuest quest = state.labQuest();
        quest.dialogue(CampusPeople.at(state.getCurrentRoom()));
        check(state.player().carry(new Item("notebook", "Notes.", 250)), "应能放入笔记");
        state.moveTo(map.start());
        QuestPanel away = new QuestPanel(state.progress(), quest, FONT);
        JTextArea awayText = (JTextArea) find(away, JTextArea.class::isInstance);
        check(awayText.getText().contains(quest.deliver()), "任务面板应显示命令给出的地点提示");
        state.moveTo(map.room("lab"));
        QuestPanel ready = new QuestPanel(state.progress(), quest, FONT);
        JTextArea readyText = (JTextArea) find(ready, JTextArea.class::isInstance);
        check(readyText.getText().contains("点击「交付」或输入 give notebook"), "回到实验室后应显示可交付提示");
    }

    /** 在实验室放下并重新拾取笔记，检查每次重新打开面板时的当前目标。 */
    private static void updatesGuidanceAfterDroppingNotebook() {
        GameState state = new GameState(new CampusMap().room("lab"));
        state.labQuest().dialogue(CampusPeople.at(state.getCurrentRoom()));
        check(state.player().carry(new Item("notebook", "Notes.", 250)), "测试背包应能放入笔记");
        String readyHint = "当前目标：可以把笔记交给实验室老师。点击「交付」或输入 give notebook";
        check(questPanelText(state).contains(readyHint), "持笔记时应提示可以交付");

        equal(Player.TransferResult.SUCCESS, state.player().drop("notebook"));
        String afterDrop = questPanelText(state);
        check(afterDrop.contains("当前目标：你的背包里没有笔记"), "放下笔记后应恢复寻找笔记的提示");
        check(!afterDrop.contains("点击「交付」或输入 give notebook"), "放下笔记后应清除可交付提示");

        equal(Player.TransferResult.SUCCESS, state.player().take("notebook"));
        check(questPanelText(state).contains(readyHint), "重新拾取后应恢复可交付提示");
    }

    /**
     * 重新构造任务面板并读取文本，模拟玩家再次打开任务面板。
     *
     * @param state 当前游戏状态
     * @return 面板的任务文本
     */
    private static String questPanelText(GameState state) {
        QuestPanel panel = new QuestPanel(state.progress(), state.labQuest(), FONT);
        return ((JTextArea) find(panel, JTextArea.class::isInstance)).getText();
    }

    /** 选中探索分类中的已解锁成就和锁定成就，验证详情跟随选择。 */
    private static void showsSelectedAchievement() {
        ExplorationProgress progress = new ExplorationProgress(new CampusMap().start());
        progress.restoreCompleted(Goal.FIRST_STEP, TEST_DATE);
        AchievementPanel wall = new AchievementPanel(progress, FONT);
        equal(3, wall.getTabCount());
        equal("探索", wall.getTitleAt(0));
        equal("收集", wall.getTitleAt(1));
        equal("对话", wall.getTitleAt(2));
        Container tab = (Container) wall.getSelectedComponent();
        JList<?> goals = (JList<?>) find(tab, JList.class::isInstance);
        JTextArea details = (JTextArea) find(tab, JTextArea.class::isInstance);
        equal(Goal.FIRST_STEP, goals.getSelectedValue());
        check(details.getText().contains(TEST_DATE.toString()), "已解锁成就应显示已存日期");
        goals.setSelectedIndex(1);
        equal(Goal.MASTER_EXPLORER, goals.getSelectedValue());
        check(details.getText().contains("尚未解锁"), "选择锁定成就后应刷新详情");
    }

    /** 通知列表只显示交给面板的已保存范围，较新的记录排在前面。 */
    private static void showsSavedNotifications() {
        ExplorationProgress progress = new ExplorationProgress(new CampusMap().start());
        progress.restoreCompleted(Goal.MEET_GUIDE, null);
        progress.restoreCompleted(Goal.FIRST_STEP, TEST_DATE);
        progress.restoreCompleted(Goal.CAMPUS_SCOUT, TEST_DATE);
        NotificationPanel panel = new NotificationPanel(progress, 2, FONT);
        String text = ((JTextArea) panel.getViewport().getView()).getText();
        check(text.startsWith("解锁成就：迈出第一步"), "已保存的最新通知应排在最前");
        check(text.contains("任务完成：与校园向导交谈\n日期未记录"), "早期记录应显示未知日期提示");
        check(!text.contains("校园探索者"), "未完成保存的通知不应出现在记录中");
    }

    /** 点击锁定地点不应产生指令，解锁后沿用正常的移动命令。 */
    private static void checksExhibitPin() {
        CampusMap map = new CampusMap();
        GameState state = new GameState(map.room("lab"));
        List<String> commands = new ArrayList<>();
        CampusMapPanel panel = new CampusMapPanel(map, commands::add);
        try {
            panel.updateLocation(state, true);
            JButton exhibit = (JButton) find(panel, component -> "exhibit".equals(component.getName()));
            check(!exhibit.isEnabled(), "未完成任务时展览室按钮应禁用");
            exhibit.doClick(0);
            check(commands.isEmpty(), "锁定地点不应发送移动命令");
            state.labQuest().dialogue(CampusPeople.at(state.getCurrentRoom()));
            check(state.player().carry(new Item("notebook", "Notes.", 250)), "测试背包应能放入笔记");
            state.labQuest().deliver();
            panel.updateLocation(state, true);
            check(exhibit.isEnabled(), "交付后展览室按钮应可用");
            exhibit.doClick(0);
            equal(Collections.singletonList("go south"), commands);
        } finally {
            // 即使断言失败，也会停止地图面板持有的 Swing 定时器。
            panel.removeNotify();
        }
    }

    /** 单独绘制无文字按钮，检查不同交互状态是否改变背景。 */
    private static void rendersButtonStates() {
        JButton button = GameButtonUI.create("", GameButtonUI.Style.PRIMARY);
        button.setSize(120, 42);
        int normal = sampleButton(button);
        button.getModel().setRollover(true);
        check(sampleButton(button) != normal, "悬停应改变按钮配色");
        button.getModel().setRollover(false);
        button.getModel().setArmed(true);
        button.getModel().setPressed(true);
        check(sampleButton(button) != normal, "按下应改变按钮配色");
        button.setEnabled(false);
        int disabled = sampleButton(button);
        check(disabled != normal, "禁用应改变按钮配色");
        GameButtonUI.setStyle(button, GameButtonUI.Style.MAP_CURRENT);
        check(sampleButton(button) != disabled, "当前位置在禁用时也应保留独立配色");
    }

    /**
     * 将按钮绘制到内存，读取背景中心的颜色。
     *
     * @param button 正在测试的按钮
     * @return 中心像素的颜色值
     */
    private static int sampleButton(JButton button) {
        BufferedImage image = new BufferedImage(button.getWidth(), button.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            button.paint(graphics);
            return image.getRGB(button.getWidth() / 2, button.getHeight() / 2);
        } finally {
            graphics.dispose();
        }
    }

    /** 不创建窗口，检查窄布局下五档字号的庆祝文字和换行高度。 */
    private static void wrapsCelebrationText() {
        String message = "任务完成：从实验室进入传送室";
        for (int size : new int[] {22, 26, 30, 34, 38}) {
            AchievementDialog.CelebrationPanel panel = new AchievementDialog.CelebrationPanel(
                    message, FONT.deriveFont((float) size), 456);
            check(panel.getPreferredSize().width <= 456, "内容应适应宽度限制");
            panel.setSize(panel.getPreferredSize());
            layOut(panel);
            JTextArea heading = (JTextArea) find(panel, child -> child instanceof JTextArea
                    && ((JTextArea) child).getText().equals("恭喜！成就已达成。"));
            JTextArea body = (JTextArea) find(panel, child -> child instanceof JTextArea
                    && ((JTextArea) child).getText().equals(message));
            equal(size + 6, heading.getFont().getSize());
            equal(size, body.getFont().getSize());
            check(heading.getHeight() >= heading.getPreferredSize().height
                    && body.getHeight() >= body.getPreferredSize().height, "标题和正文应容纳全部文字");
            if (size == 38) {
                check(body.getHeight() > body.getFontMetrics(body.getFont()).getHeight(), "大字号正文应自动换行");
            }
        }
    }

    /**
     * 递归布局内存中的 Swing 容器。
     *
     * @param root 待布局的容器
     */
    private static void layOut(Container root) {
        root.doLayout();
        for (Component child : root.getComponents()) {
            if (child instanceof Container) {
                layOut((Container) child);
            }
        }
    }

    /** 验证展览室步道的起点、终点和正反方向的中点。 */
    private static void followsRoute() {
        Point2D.Double lab = new Point2D.Double(553, 510);
        Point2D.Double exhibit = new Point2D.Double(725, 570);
        equal(lab, CampusArtwork.walkPoint("lab", "exhibit", lab, exhibit, 0));
        equal(exhibit, CampusArtwork.walkPoint("lab", "exhibit", lab, exhibit, 1));
        Point2D.Double fromLab = CampusArtwork.walkPoint("lab", "exhibit", lab, exhibit, 0.5);
        equal(fromLab, CampusArtwork.walkPoint("exhibit", "lab", exhibit, lab, 0.5));
        check(fromLab.y != (lab.y + exhibit.y) / 2, "展览室路线应沿绘制的曲线移动");
    }

    /**
     * 在组件树中查找满足条件的控件。
     *
     * @param root 查找起点
     * @param match 控件匹配条件
     * @return 找到的控件，未找到时为 {@code null}
     */
    private static Component find(Component root, Predicate<Component> match) {
        if (match.test(root)) {
            return root;
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                Component result = find(child, match);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    /**
     * 按 Swing 的线程要求执行组件测试，并保留失败原因。
     *
     * @param test 要执行的测试动作
     */
    private static void onEdt(Runnable test) {
        try {
            SwingUtilities.invokeAndWait(test);
        } catch (InvocationTargetException failure) {
            throw new AssertionError("Swing 组件测试失败", failure.getCause());
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Swing 组件测试被中断", failure);
        }
    }
}
