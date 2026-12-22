package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyEvent;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;

/** 该类是校园任务与成就的查看窗口，显示进度、奖励与成就详情。 */
final class ExplorationDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final Color PAPER = new Color(253, 253, 247);
    private static final Color INK = new Color(29, 50, 47);
    private static final Color TEAL = new Color(12, 91, 75);
    private static final Color LINE = new Color(202, 219, 209);

    /**
     * 创建一个只读查看窗口，关闭后返回游戏。
     *
     * @param owner 游戏主窗口
     * @param title 此窗口的标题
     * @param font 游戏当前使用的字体
     */
    ExplorationDialog(Window owner, String title, Font font) {
        super(owner, title, ModalityType.DOCUMENT_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().registerKeyboardAction(event -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        JButton close = GameButtonUI.create("关闭", GameButtonUI.Style.SECONDARY);
        close.setFont(font);
        close.addActionListener(event -> dispose());
        JPanel footer = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(close);
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBackground(PAPER);
        content.setBorder(BorderFactory.createEmptyBorder(18, 20, 14, 20));
        content.add(footer, BorderLayout.SOUTH);
        setContentPane(content);
    }

    /**
     * 显示任务进度条、完成数量以及各项任务奖励。
     *
     * @param progress 当前玩家的探索进度
     * @param font 游戏当前使用的字体
     */
    void showQuests(ExplorationProgress progress, Font font) {
        JPanel summary = new JPanel(new BorderLayout(0, 8));
        summary.setOpaque(false);
        JLabel label = new JLabel("已完成 " + progress.questSummary());
        label.setFont(font.deriveFont(Font.BOLD));
        label.setForeground(INK);
        JProgressBar bar = new JProgressBar(0, progress.questCount(false));
        bar.setValue(progress.questCount(true));
        bar.setForeground(TEAL);
        bar.setPreferredSize(new Dimension(0, 12));
        bar.getAccessibleContext().setAccessibleName(label.getText());
        summary.add(label, BorderLayout.NORTH);
        summary.add(bar, BorderLayout.CENTER);
        getContentPane().add(summary, BorderLayout.NORTH);
        getContentPane().add(new JScrollPane(textBlock(String.join("\n\n", progress.questLines()), font)),
                BorderLayout.CENTER);
        open();
    }

    /**
     * 按类别显示成就墙，选中成就后显示其详情。
     *
     * @param progress 当前玩家的探索进度
     * @param font 游戏当前使用的字体
     */
    void showAchievements(ExplorationProgress progress, Font font) {
        JTabbedPane categories = new JTabbedPane();
        categories.setFont(font);
        for (ExplorationProgress.Category category : ExplorationProgress.Category.values()) {
            categories.addTab(category.title, achievementTab(progress, category, font));
        }
        getContentPane().add(categories, BorderLayout.CENTER);
        open();
    }

    /**
     * 构建单个分类的成就列表和详情区。
     *
     * @param progress 当前玩家的探索进度
     * @param category 当前分类
     * @param font 游戏当前使用的字体
     * @return 可通过键盘或鼠标选择成就的面板
     */
    private JPanel achievementTab(ExplorationProgress progress, ExplorationProgress.Category category, Font font) {
        JList<ExplorationProgress.Goal> list = new JList<>(
                progress.achievements(category).toArray(new ExplorationProgress.Goal[0]));
        list.setFont(font);
        list.setFixedCellHeight(font.getSize() + 14);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setBackground(PAPER);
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
        JTextArea details = textBlock("", font);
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
        tab.setBackground(PAPER);
        tab.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        tab.add(choices, BorderLayout.NORTH);
        tab.add(new JScrollPane(details), BorderLayout.CENTER);
        return tab;
    }

    /**
     * 创建可换行和滚动的只读文字区。
     *
     * @param text 文字内容
     * @param font 游戏当前使用的字体
     * @return 已配置的文字区
     */
    private JTextArea textBlock(String text, Font font) {
        JTextArea area = new JTextArea(text);
        area.setFont(font);
        area.setForeground(INK);
        area.setBackground(Color.WHITE);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 3, 0, 0, LINE),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        area.setCaretPosition(0);
        return area;
    }

    /** 根据游戏窗口尺寸设置查看窗口，并在主窗口中居中。 */
    private void open() {
        Window owner = getOwner();
        setSize(Math.min(760, owner.getWidth()), Math.min(510, owner.getHeight()));
        setLocationRelativeTo(owner);
        setVisible(true);
    }
}
