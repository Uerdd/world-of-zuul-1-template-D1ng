package cn.edu.whut.sept.zuul;

import java.awt.Font;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** 该类是任务与成就的通知记录面板，按最近达成的目标优先显示。 */
final class NotificationPanel extends JScrollPane {
    private static final long serialVersionUID = 1L;

    /**
     * 显示当前玩家的任务、成就和达成日期。
     *
     * @param progress 当前玩家的探索进度
     * @param savedGoalCount 已保存的目标数量
     * @param font 游戏当前使用的字体
     */
    NotificationPanel(ExplorationProgress progress, int savedGoalCount, Font font) {
        List<ExplorationProgress.Goal> goals = new ArrayList<>();
        progress.completedGoals().stream().limit(savedGoalCount).forEach(goals::add);
        Collections.reverse(goals);
        List<String> entries = new ArrayList<>();
        for (ExplorationProgress.Goal goal : goals) {
            LocalDate date = progress.completionDate(goal);
            String stamp = date == null ? "日期未记录" : date.toString();
            entries.add(goal.completionMessage() + "\n" + stamp);
        }
        String text = entries.isEmpty() ? "暂无任务或成就通知。" : String.join("\n\n", entries);
        JTextArea history = ExplorationDialog.textBlock(text, font);
        history.getAccessibleContext().setAccessibleName("任务和成就通知记录");
        setViewportView(history);
    }
}
