package cn.edu.whut.sept.zuul;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import javax.swing.AbstractButton;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;

/** 该类是游戏按钮的 Swing 绘制器，统一显示地图标记与操作按钮的交互状态。 */
final class GameButtonUI extends BasicButtonUI {
    private static final String STYLE_PROPERTY = "zuul.buttonStyle";

    /** 各类按钮的顶色、底色、描边、文字和地图标记配色。 */
    enum Style {
        PRIMARY(0x17765F, 0x105645, 0x104D40, 0xFFFFFF, null),
        SECONDARY(0xFFFFFF, 0xE8F1E9, 0xB4CBBC, 0x214739, null),
        MAP_CURRENT(0xFFF5C9, 0xF6D575, 0xA97828, 0x543C15, new Color(0xA47523)),
        MAP_EXIT(0xFFFFF8, 0xECF5D6, 0x4B7351, 0x213F31, new Color(0x39744F)),
        MAP_CLOSED(0xF0F0DD, 0xDBE2CF, 0x84947F, 0x475A4C, new Color(0x84947F)),
        DISABLED(0xF0F3ED, 0xE4EBE4, 0xC4D0C6, 0x53665B, null);

        final Color top;
        final Color bottom;
        final Color border;
        final Color ink;
        final Color marker;

        /**
         * 定义按钮样式。
         *
         * @param top 顶部填充色的 RGB 值
         * @param bottom 底部填充色的 RGB 值
         * @param border 边框颜色的 RGB 值
         * @param ink 文字颜色的 RGB 值
         * @param marker 地图标记的颜色，普通操作按钮为 {@code null}
         */
        Style(int top, int bottom, int border, int ink, Color marker) {
            this.top = new Color(top);
            this.bottom = new Color(bottom);
            this.border = new Color(border);
            this.ink = new Color(ink);
            this.marker = marker;
        }
    }

    /**
     * 创建一个保留 Swing 键盘操作和可访问性的游戏按钮。
     *
     * @param label 按钮文字
     * @param style 按钮的初始样式
     * @return 已配置绘制器及交互状态的按钮
     */
    static JButton create(String label, Style style) {
        JButton button = new JButton(label);
        button.setUI(new GameButtonUI());
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setRolloverEnabled(true);
        button.setBorder(style.marker == null ? new EmptyBorder(7, 13, 8, 13) : new EmptyBorder(5, 23, 7, 10));
        setStyle(button, style);
        return button;
    }

    /**
     * 切换按钮的配色和地图标记。
     *
     * @param button 待更新的按钮
     * @param style 新样式
     */
    static void setStyle(JButton button, Style style) {
        button.putClientProperty(STYLE_PROPERTY, style);
        button.repaint();
    }

    /**
     * 绘制按钮底色、边框、焦点轮廓和地图状态标记。
     *
     * @param graphics Swing 提供的绘图上下文
     * @param component 正在绘制的按钮组件
     */
    @Override
    public void paint(Graphics graphics, JComponent component) {
        AbstractButton button = (AbstractButton) component;
        Graphics2D art = (Graphics2D) graphics.create();
        try {
            art.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            ButtonModel model = button.getModel();
            Style style = styleOf(button);
            boolean pressed = model.isArmed() && model.isPressed();
            boolean hover = button.isEnabled() && model.isRollover();
            int width = button.getWidth() - 3;
            int height = button.getHeight() - 4;
            int top = pressed ? 2 : 1;
            int radius = style.marker == null ? 15 : Math.min(height, 27);
            Shape face = new RoundRectangle2D.Float(1, top, width, height, radius, radius);
            if (!pressed && style != Style.DISABLED && style != Style.MAP_CLOSED) {
                art.setColor(new Color(32, 61, 45, 43));
                art.fillRoundRect(1, 3, width, height, radius, radius);
            }
            Color start = pressed ? style.bottom.darker() : hover ? style.top.brighter() : style.top;
            Color end = pressed ? style.bottom : hover ? style.bottom.brighter() : style.bottom;
            art.setPaint(new GradientPaint(0, top, start, 0, top + height, end));
            art.fill(face);
            art.setColor(hover ? style.border.darker() : style.border);
            art.draw(face);
            if (button.hasFocus()) {
                art.setColor(style.ink);
                art.drawRoundRect(4, top + 3, width - 6, height - 6, radius - 4, radius - 4);
            }
            if (style.marker != null) {
                art.setColor(style.marker);
                int y = top + height / 2 - 4;
                if (style == Style.MAP_CLOSED) {
                    art.drawOval(9, y, 7, 7);
                } else {
                    art.fillOval(9, y, 8, 8);
                }
            }
            super.paint(art, component);
        } finally {
            art.dispose();
        }
    }

    /**
     * 使用当前按钮状态的文字颜色，保留 Swing 的文字定位和助记键。
     *
     * @param graphics 当前绘图上下文
     * @param button 正在绘制的按钮
     * @param bounds Swing 计算出的文字边界
     * @param text 可见的按钮文字
     */
    @Override
    protected void paintText(Graphics graphics, AbstractButton button, Rectangle bounds, String text) {
        graphics.setColor(styleOf(button).ink);
        javax.swing.plaf.basic.BasicGraphicsUtils.drawStringUnderlineCharAt(graphics, text,
                button.getDisplayedMnemonicIndex(), bounds.x, bounds.y + graphics.getFontMetrics().getAscent());
    }

    /**
     * 选择按钮此刻使用的样式，当前位置始终保留醒目的标记。
     *
     * @param button 正在绘制的按钮
     * @return 与按钮可用状态对应的样式
     */
    private Style styleOf(AbstractButton button) {
        Style style = (Style) button.getClientProperty(STYLE_PROPERTY);
        if (button.isEnabled() || style == Style.MAP_CURRENT) {
            return style;
        }
        return style.marker == null ? Style.DISABLED : Style.MAP_CLOSED;
    }
}
