package cn.edu.whut.sept.zuul;

import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.List;
import javax.swing.JButton;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 该类验证回退按钮随移动历史刷新提示。 */
final class BackDestinationPreviewTest {
    /**
     * 从大学正门进出阶梯教室，检查两次回退后的地点提示及空历史状态。
     *
     * @throws InterruptedException 等待界面线程时被中断
     * @throws InvocationTargetException 界面线程中的测试失败
     */
    @Test
    void refreshesDestinationAsMovesAreUndone() throws InterruptedException, InvocationTargetException {
        SwingUtilities.invokeAndWait(() -> {
            CampusMap map = new CampusMap();
            GameState state = new GameState(map.start());
            JButton back = new JButton("回退一步");

            state.moveTo(map.room("theater"));
            state.moveTo(map.start());
            SwingGameView.updateBackButton(back, state.backDestination(), false);
            assertTrue(back.isEnabled());
            assertEquals("返回：阶梯教室", back.getToolTipText());

            assertTrue(state.goBack());
            SwingGameView.updateBackButton(back, state.backDestination(), false);
            assertTrue(back.isEnabled());
            assertEquals("返回：大学正门", back.getToolTipText());

            assertTrue(state.goBack());
            SwingGameView.updateBackButton(back, state.backDestination(), false);
            assertFalse(back.isEnabled());
            assertNull(back.getToolTipText());
        });
    }

    /**
     * 恢复存档中的移动记录后，检查忙碌状态和恢复操作时的回退提示。
     *
     * @throws InterruptedException 等待界面线程时被中断
     * @throws InvocationTargetException 界面线程中的测试失败
     */
    @Test
    void keepsTheRestoredDestinationWhileTheViewIsBusy() throws InterruptedException, InvocationTargetException {
        SwingUtilities.invokeAndWait(() -> {
            CampusMap map = new CampusMap();
            GameState state = new GameState(map.room("office"));
            List<Room> savedHistory = Arrays.asList(map.room("lab"), map.start());
            state.restoreHistory(savedHistory);
            JButton back = new JButton("回退一步");

            SwingGameView.updateBackButton(back, state.backDestination(), true);
            assertFalse(back.isEnabled());
            assertEquals("返回：计算机实验室", back.getToolTipText());

            SwingGameView.updateBackButton(back, state.backDestination(), false);
            assertTrue(back.isEnabled());
            assertEquals("返回：计算机实验室", back.getToolTipText());
            assertEquals(savedHistory, state.history());
        });
    }
}
