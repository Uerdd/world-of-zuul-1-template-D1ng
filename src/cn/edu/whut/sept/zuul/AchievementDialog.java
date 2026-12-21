package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/** 该类是在任务或成就完成时播放轻量庆祝动画的弹窗。 */
final class AchievementDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private final CelebrationPanel panel;
    private final Timer animation;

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
        panel = new CelebrationPanel(achievement, interfaceFont);
        setContentPane(panel);
        // 由当前字体的实际文字宽度确定弹窗尺寸。
        pack();
        setLocationRelativeTo(owner);
        animation = new Timer(40, event -> advance());
    }

    private Runnable finished = () -> { };

    /**
     * 显示弹窗并播放星光和奖章动画。
     *
     * @param onFinished 动画播放结束后调用的回调
     */
    void showCelebration(Runnable onFinished) {
        finished = onFinished;
        setVisible(true);
        animation.start();
    }

    /** 推进动画，并在展示结束时关闭当前弹窗。 */
    private void advance() {
        panel.advance();
        if (panel.finished()) {
            animation.stop();
            dispose();
            finished.run();
        }
    }

    /** 该面板绘制奖章、庆祝文字和移动的星光。 */
    private static final class CelebrationPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final MedalPanel medal;
        private float phase;

        /**
         * 创建庆祝弹窗的绘图面板。
         *
         * @param detail 本次达成的任务或成就
         * @param interfaceFont 主界面的基础字体
         */
        CelebrationPanel(String detail, Font interfaceFont) {
            setOpaque(false);
            setLayout(new BorderLayout(6, 0));
            setBorder(new EmptyBorder(16, 22, 24, 42));
            medal = new MedalPanel();
            add(medal, BorderLayout.WEST);
            JPanel words = new JPanel(new GridLayout(2, 1, 0, 8));
            words.setOpaque(false);
            JLabel heading = new JLabel("恭喜！成就已达成。");
            heading.setForeground(new Color(32, 76, 51));
            heading.setFont(interfaceFont.deriveFont(Font.BOLD, interfaceFont.getSize2D() + 6f));
            JLabel title = new JLabel(detail);
            title.setForeground(new Color(80, 101, 82));
            title.setFont(interfaceFont);
            words.add(heading);
            words.add(title);
            JPanel textArea = new JPanel(new GridBagLayout());
            textArea.setOpaque(false);
            GridBagConstraints alignment = new GridBagConstraints();
            alignment.weightx = 1.0;
            alignment.anchor = GridBagConstraints.LINE_START;
            textArea.add(words, alignment);
            add(textArea, BorderLayout.CENTER);
        }

        /** 推进一帧弹窗动画。 */
        void advance() {
            phase = Math.min(1.25f, phase + 0.018f);
            medal.advance(phase);
            repaint();
        }

        /** @return 弹窗庆祝动画播放完毕时返回 {@code true} */
        boolean finished() {
            return phase >= 1.25f;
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
