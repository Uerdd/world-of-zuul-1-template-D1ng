package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;

/** 该类是分类成就墙，负责显示成就列表和选中成就的详情。 */
final class AchievementPanel extends JTabbedPane {
    private static final long serialVersionUID = 1L;

    /**
     * 按成就类别创建标签页。
     *
     * @param progress 当前玩家的探索进度
     * @param font 游戏当前使用的字体
     */
    AchievementPanel(ExplorationProgress progress, Font font) {
        setFont(font);
        for (ExplorationProgress.Category category : ExplorationProgress.Category.values()) {
            addTab(category.title, achievementTab(progress, category, font));
        }
    }

    /**
     * 构建一个分类的可选成就清单和详情区。
     *
     * @param progress 当前玩家的探索进度
     * @param category 成就分类
     * @param font 游戏当前使用的字体
     * @return 可通过键盘或鼠标选择成就的面板
     */
    private JPanel achievementTab(ExplorationProgress progress, ExplorationProgress.Category category, Font font) {
        JList<ExplorationProgress.Goal> list = new JList<>(
                progress.achievements(category).toArray(new ExplorationProgress.Goal[0]));
        list.setFont(font);
        list.setFixedCellHeight(font.getSize() + 14);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setBackground(ExplorationDialog.PAPER);
        list.getAccessibleContext().setAccessibleName(category.title + "成就");
        list.setCellRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> source, Object value, int index,
                    boolean selected, boolean focused) {
                ExplorationProgress.Goal goal = (ExplorationProgress.Goal) value;
                String status = progress.isComplete(goal) ? "【已解锁】" : "【未解锁】";
                return super.getListCellRendererComponent(source, status + goal.title, index, selected, focused);
            }
        });
        JTextArea details = ExplorationDialog.textBlock("", font);
        details.getAccessibleContext().setAccessibleName("成就详情");
        list.addListSelectionListener(event -> {
            ExplorationProgress.Goal selected = list.getSelectedValue();
            if (!event.getValueIsAdjusting() && selected != null) {
                details.setText(progress.achievementDetails(selected));
                details.setCaretPosition(0);
            }
        });
        list.setSelectedIndex(0);
        JScrollPane choices = new JScrollPane(list);
        choices.setPreferredSize(new Dimension(0, list.getFixedCellHeight() * 2 + 4));
        JPanel tab = new JPanel(new BorderLayout(0, 10));
        tab.setBackground(ExplorationDialog.PAPER);
        tab.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        tab.add(choices, BorderLayout.NORTH);
        tab.add(new JScrollPane(details), BorderLayout.CENTER);
        return tab;
    }
}
