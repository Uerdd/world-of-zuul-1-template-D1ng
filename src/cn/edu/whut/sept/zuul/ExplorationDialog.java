package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;

/** 该类是探索内容的通用查看窗口，提供统一的布局和关闭操作。 */
final class ExplorationDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    static final Color PAPER = new Color(253, 253, 247);
    static final Color INK = new Color(29, 50, 47);
    private static final Color LINE = new Color(202, 219, 209);

    /**
     * 创建一个只读查看窗口，关闭后返回游戏。
     *
     * @param owner 游戏主窗口
     * @param title 此窗口的标题
     * @param panel 需要展示的只读内容
     * @param font 游戏当前使用的字体
     */
    ExplorationDialog(Window owner, String title, Font font, JComponent panel) {
        super(owner, title, ModalityType.DOCUMENT_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().registerKeyboardAction(event -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        JButton close = GameButtonUI.create("关闭", GameButtonUI.Style.SECONDARY);
        close.setFont(font);
        close.addActionListener(event -> dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(close);
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBackground(PAPER);
        content.setBorder(BorderFactory.createEmptyBorder(18, 20, 14, 20));
        content.add(panel, BorderLayout.CENTER);
        content.add(footer, BorderLayout.SOUTH);
        setContentPane(content);
    }

    /**
     * 创建可换行和滚动的只读文字区。
     *
     * @param text 文字内容
     * @param font 游戏当前使用的字体
     * @return 已配置的文字区
     */
    static JTextArea textBlock(String text, Font font) {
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
    void open() {
        Window owner = getOwner();
        setSize(Math.min(760, owner.getWidth()), Math.min(510, owner.getHeight()));
        setLocationRelativeTo(owner);
        setVisible(true);
    }
}
