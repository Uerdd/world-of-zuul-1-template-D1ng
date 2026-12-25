package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;

/** 该类是探索任务面板，展示完成比例和各项任务的奖励。 */
final class QuestPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Color TEAL = new Color(12, 91, 75);

    /**
     * 构建任务进度条和可滚动的任务清单。
     *
     * @param progress 当前玩家的探索进度
     * @param quest 玩家当前的实验室寻访任务
     * @param font 游戏当前使用的字体
     */
    QuestPanel(ExplorationProgress progress, LabQuest quest, Font font) {
        super(new BorderLayout(0, 12));
        setOpaque(false);
        JPanel summary = new JPanel(new BorderLayout(0, 8));
        summary.setOpaque(false);
        JLabel label = new JLabel("已完成 " + progress.questSummary());
        label.setFont(font.deriveFont(Font.BOLD));
        label.setForeground(ExplorationDialog.INK);
        JProgressBar bar = new JProgressBar(0, progress.questCount(false));
        bar.setValue(progress.questCount(true));
        bar.setForeground(TEAL);
        bar.setPreferredSize(new Dimension(0, 12));
        bar.getAccessibleContext().setAccessibleName(label.getText());
        summary.add(label, BorderLayout.NORTH);
        summary.add(bar, BorderLayout.CENTER);
        add(summary, BorderLayout.NORTH);
        String details = "实验室寻访 · " + quest.stage().title + "\n当前目标：" + quest.deliveryStatus().hint
                + "\n\n" + String.join("\n\n", progress.questLines());
        add(new JScrollPane(ExplorationDialog.textBlock(details, font)),
                BorderLayout.CENTER);
    }
}
