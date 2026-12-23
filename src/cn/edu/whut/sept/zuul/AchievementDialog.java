package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsConfiguration;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/** 该类是在任务或成就完成时播放轻量庆祝动画的弹窗。 */
final class AchievementDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final int FRAME_MILLIS = 25;
    private static final long DURATION_NANOS = 3_000_000_000L;
    private final CelebrationPanel panel;
    private final Timer animation;
    private long startedAt;
    private Runnable finished = () -> { };

    /**
     * 创建无标题栏的游戏内庆祝弹窗。
     *
     * @param owner 游戏主窗口
     * @param achievement 已完成目标的日志说明
     * @param interfaceFont 主界面当前使用的中文字体及字号
     */
    AchievementDialog(Window owner, String achievement, Font interfaceFont) {
        super(owner, Dialog.ModalityType.MODELESS);
        setUndecorated(true);
        setFocusableWindowState(false);
        setTitle("恭喜！成就已达成。");
        GraphicsConfiguration display = getGraphicsConfiguration();
        Insets screenInsets = Toolkit.getDefaultToolkit().getScreenInsets(display);
        int screenWidth = display.getBounds().width - screenInsets.left - screenInsets.right;
        int availableWidth = owner == null ? screenWidth : Math.min(screenWidth, owner.getWidth());
        panel = new CelebrationPanel(achievement, interfaceFont, availableWidth - 24);
        setContentPane(panel);
        // 文本按可用宽度换行，pack() 将换行后的高度计入弹窗尺寸。
        pack();
        setLocationRelativeTo(owner);
        animation = new Timer(FRAME_MILLIS, event -> advance());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                animation.stop();
                finished.run();
            }
        });
    }

    /**
     * 显示弹窗并播放星光和奖章动画。
     *
     * @param onFinished 动画播放结束后调用的回调
     */
    void showCelebration(Runnable onFinished) {
        finished = onFinished;
        setVisible(true);
        startedAt = System.nanoTime();
        animation.start();
    }

    /** 推进动画，并在展示结束时关闭当前弹窗。 */
    private void advance() {
        // 使用实际经过的时间，避免重绘繁忙时延长弹窗停留时间。
        double elapsed = (System.nanoTime() - startedAt) / (double) DURATION_NANOS;
        if (elapsed >= 1) {
            animation.stop();
            dispose();
        } else {
            panel.advance((float) (elapsed * 1.25));
        }
    }

    /** 该面板绘制奖章、庆祝文字和移动的星光。 */
    private static final class CelebrationPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final MedalPanel medal;

        /**
         * 创建庆祝弹窗的绘图面板。
         *
         * @param detail 本次达成的任务或成就
         * @param interfaceFont 主界面的基础字体
         * @param maximumWidth 弹窗可用的最大宽度
         */
        CelebrationPanel(String detail, Font interfaceFont, int maximumWidth) {
            setOpaque(false);
            int size = interfaceFont.getSize();
            int gap = Math.max(6, size / 4);
            Insets padding = new Insets(size / 2 + 5, size / 2 + 10, size / 2 + 14, size / 2 + 24);
            setLayout(new BorderLayout(gap, 0));
            setBorder(new EmptyBorder(padding));
            medal = new MedalPanel();
            add(medal, BorderLayout.WEST);
            JPanel words = new JPanel(new BorderLayout(0, Math.max(6, size / 3)));
            words.setOpaque(false);
            int textWidth = Math.max(1, maximumWidth - padding.left - padding.right
                    - medal.getPreferredSize().width - gap);
            words.add(wrappingText("恭喜！成就已达成。", interfaceFont.deriveFont(Font.BOLD, size + 6f),
                    new Color(32, 76, 51), textWidth), BorderLayout.NORTH);
            words.add(wrappingText(detail, interfaceFont, new Color(80, 101, 82), textWidth), BorderLayout.CENTER);
            JPanel textArea = new JPanel(new GridBagLayout());
            textArea.setOpaque(false);
            GridBagConstraints alignment = new GridBagConstraints();
            alignment.weightx = 1.0;
            alignment.anchor = GridBagConstraints.LINE_START;
            textArea.add(words, alignment);
            add(textArea, BorderLayout.CENTER);
        }

        /**
         * 更新奖章和星点的显示。
         *
         * @param phase 此刻的动画进度
         */
        void advance(float phase) {
            medal.advance(phase);
        }

        /**
         * 使用当前字体测量文字，在空间不足时自动换行。
         *
         * @param text 要显示的文字
         * @param font 文字使用的字体
         * @param color 文字颜色
         * @param maximumWidth 文字区可用的最大宽度
         * @return 已按实际行数确定首选高度的文字区
         */
        private JTextArea wrappingText(String text, Font font, Color color, int maximumWidth) {
            JTextArea area = new JTextArea(text);
            area.setFont(font);
            area.setForeground(color);
            area.setOpaque(false);
            area.setEditable(false);
            area.setFocusable(false);
            int width = Math.min(maximumWidth, area.getPreferredSize().width);
            area.setLineWrap(true);
            area.setSize(width, Integer.MAX_VALUE);
            area.setPreferredSize(new Dimension(width, area.getPreferredSize().height));
            return area;
        }

        /**
         * 绘制弹窗底板、奖章、祝贺文字和星光动画。
         *
         * @param graphics Swing 提供的绘图上下文
         */
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D art = (Graphics2D) graphics.create();
            try {
                art.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                art.setColor(new Color(22, 49, 38, 48));
                art.fillRoundRect(10, 12, getWidth() - 20, getHeight() - 20, 28, 28);
                art.setPaint(new GradientPaint(10, 8, Color.WHITE, getWidth() - 15, getHeight(),
                        new Color(233, 246, 228)));
                art.fill(new RoundRectangle2D.Float(5, 4, getWidth() - 15, getHeight() - 22, 26, 26));
                art.setColor(new Color(170, 129, 47));
                art.draw(new RoundRectangle2D.Float(5, 4, getWidth() - 15, getHeight() - 22, 26, 26));
            } finally {
                art.dispose();
            }
        }
    }

    /** 奖章随弹窗周期性放大缩小，强调目标达成。 */
    private static final class MedalPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private float phase;

        /** 创建弹窗左侧的动画奖章。 */
        MedalPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(156, 160));
        }

        /**
         * 更新奖章的缩放动画进度。
         *
         * @param phase 庆祝弹窗的动画进度
         */
        void advance(float phase) {
            this.phase = phase;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D art = (Graphics2D) graphics.create();
            try {
                art.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                double pulse = 1 + Math.sin(phase * 9) * .06;
                art.translate(getWidth() / 2.0, getHeight() / 2.0);
                paintSparkles(art);
                art.scale(pulse, pulse);
                art.setColor(new Color(247, 211, 117));
                art.fillOval(-42, -42, 84, 84);
                art.setColor(new Color(177, 126, 37));
                art.drawOval(-42, -42, 84, 84);
                art.setColor(new Color(255, 250, 219));
                art.fillOval(-31, -31, 62, 62);
                art.setColor(new Color(189, 139, 47));
                art.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 43));
                art.drawString("★", -21, 13);
            } finally {
                art.dispose();
            }
        }

        /**
         * 让金色和绿色星点沿奖章向外扩散。
         *
         * @param art 已移至奖章中心的绘图上下文
         */
        private void paintSparkles(Graphics2D art) {
            for (int index = 0; index < 12; index++) {
                double angle = index * Math.PI / 6 + phase * 3;
                double distance = 49 + (phase * 63) % 21;
                int x = (int) (Math.cos(angle) * distance);
                int y = (int) (Math.sin(angle) * distance);
                int size = index % 3 == 0 ? 8 : 5;
                art.setColor(index % 2 == 0 ? new Color(196, 147, 36, 220) : new Color(60, 132, 82, 205));
                art.fillOval(x, y, size, size);
            }
        }
    }
}
