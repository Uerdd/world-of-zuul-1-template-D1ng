package cn.edu.whut.sept.zuul;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.QuadCurve2D;
import java.util.Random;

/** 该类是校园场景的 Java2D 绘制工具，负责绘制建筑、步道和背包探险者。 */
final class CampusArtwork {
    private static final Color INK = color(58, 72, 57);
    private static final Route[] ROUTES = {
        new Route("pub", "entrance", 214, 416, 303, 245, 542, 245),
        new Route("entrance", "theater", 542, 245, 700, 281, 864, 249),
        new Route("entrance", "lab", 542, 245, 453, 368, 553, 510),
        new Route("lab", "office", 553, 510, 730, 464, 903, 501),
        new Route("lab", "teleport", 553, 510, 365, 488, 198, 548),
        new Route("lab", LabQuest.EXHIBIT, 553, 510, 604, 572, 725, 570)
    };

    /** 该绘图工具仅通过静态方法使用。 */
    private CampusArtwork() { }

    /**
     * 绘制静态场景。
     *
     * @param g 校园背景的绘图上下文
     */
    static void paintLandscape(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 10, color(221, 239, 178), 900, 610, color(149, 197, 142)));
        g.fillRect(0, 0, 1120, 610);
        grassBank(g, color(185, 220, 156), 50, -52, 320, 281, 650, 101, 1160, -12);
        grassBank(g, color(192, 222, 157), -100, 441, 290, 332, 522, 583, 1120, 662);
        grassBank(g, color(215, 233, 173), 45, 77, 270, 103, 490, 48, 1080, 218);
        grassBank(g, color(171, 208, 149), -30, 616, 160, 517, 775, 610, 1140, 420);
        scatterGrass(g);

        // 小河和校园水池借色块区分，让小路在俯视图中保持清晰。
        pond(g, 327, 379);
        path(g, new QuadCurve2D.Double(542, 245, 580, 142, 542, -20), true);
        for (Route route : ROUTES) path(g, route.curve, false);
        for (Route route : ROUTES) {
            oval(g, color(233, 210, 151), route.curve.x1 - 47, route.curve.y1 - 21, 94, 42);
            oval(g, color(241, 220, 168), route.curve.x2 - 47, route.curve.y2 - 20, 94, 40);
        }

        tree(g, 77, 143, 1.33, false);
        tree(g, 123, 162, 1.05, true);
        tree(g, 254, 119, 1.27, false);
        tree(g, 367, 167, .92, false);
        tree(g, 695, 139, 1.25, true);
        tree(g, 1024, 175, 1.23, false);
        tree(g, 1072, 226, 1.04, false);
        tree(g, 75, 470, 1.13, true);
        tree(g, 97, 517, .83, false);
        tree(g, 749, 392, .92, false);
        tree(g, 1019, 487, 1.15, true);
        tree(g, 1076, 536, 1.2, false);

        manor(g, 864, 205, 1.18, color(232, 169, 114), color(162, 84, 77), 3, true);
        gate(g, 542, 205);
        manor(g, 214, 371, .96, color(242, 203, 135), color(139, 84, 62), 2, false);
        lab(g, 553, 469);
        manor(g, 903, 458, .93, color(241, 211, 155), color(158, 105, 65), 2, true);
        manor(g, 725, 565, .62, color(233, 203, 145), color(72, 109, 112), 3, true);
        portal(g, 198, 516);

        flowers(g, 293, 282);
        flowers(g, 416, 553);
        flowers(g, 659, 291);
        flowers(g, 991, 288);
        flowers(g, 105, 574);
        flowers(g, 806, 550);
        tree(g, 46, 588, 1.28, false);
        tree(g, 1073, 626, 1.32, true);
    }

    /**
     * 以三次贝塞尔曲线为上边界绘制一块草地。
     *
     * @param g 场景的绘图上下文
     * @param shade 草地填充色
     * @param x0 曲线起点的横坐标
     * @param y0 曲线起点的纵坐标
     * @param x1 第一控制点的横坐标
     * @param y1 第一控制点的纵坐标
     * @param x2 第二控制点的横坐标
     * @param y2 第二控制点的纵坐标
     * @param x3 曲线终点的横坐标
     * @param y3 曲线终点的纵坐标
     */
    private static void grassBank(Graphics2D g, Color shade, double x0, double y0, double x1, double y1,
            double x2, double y2, double x3, double y3) {
        Path2D.Double bank = new Path2D.Double();
        bank.moveTo(x0, y0);
        bank.curveTo(x1, y1, x2, y2, x3, y3);
        bank.curveTo(x3 - 67, y3 + 70, x1 - 20, y1 + 93, x0, y0 + 42);
        bank.closePath();
        g.setColor(shade);
        g.fill(bank);
    }

    /**
     * 用固定种子生成草地纹理，使每次绘制的分布一致。
     *
     * @param g 场景的绘图上下文
     */
    private static void scatterGrass(Graphics2D g) {
        Random dots = new Random(74);
        for (int index = 0; index < 380; index++) {
            int x = dots.nextInt(1120);
            int y = dots.nextInt(610);
            g.setColor(index % 3 == 0 ? new Color(250, 251, 193, 124) : new Color(86, 148, 100, 73));
            g.fillOval(x, y, 4 + dots.nextInt(7), 2 + dots.nextInt(4));
            if (index % 17 == 0) {
                g.drawLine(x, y, x - 3, y - 5);
                g.drawLine(x + 2, y, x + 5, y - 4);
            }
        }
    }

    /**
     * 在基准点附近绘制池塘、水纹和睡莲。
     *
     * @param g 场景的绘图上下文
     * @param x 绘制基准点的横坐标
     * @param y 绘制基准点的纵坐标
     */
    private static void pond(Graphics2D g, int x, int y) {
        oval(g, color(128, 171, 123), x - 75, y - 37, 155, 88);
        oval(g, color(224, 223, 156), x - 77, y - 45, 151, 86);
        oval(g, color(67, 159, 151), x - 69, y - 37, 135, 70);
        oval(g, color(112, 193, 174), x - 58, y - 31, 106, 49);
        line(g, color(185, 230, 199), 2, x - 40, y - 17, x - 12, y - 17);
        line(g, color(185, 230, 199), 2, x + 17, y + 10, x + 37, y + 10);
        oval(g, color(81, 147, 96), x - 42, y + 6, 17, 10);
        oval(g, color(255, 187, 166), x - 36, y + 4, 7, 6);
    }

    /**
     * 沿既定路线绘制小径、边缘阴影和石块。
     *
     * @param g 场景的绘图上下文
     * @param curve 描述小径中心线的二次贝塞尔曲线
     * @param outer 是否使用较宽的外侧小径样式
     */
    private static void path(Graphics2D g, QuadCurve2D.Double curve, boolean outer) {
        g.setColor(new Color(117, 151, 102, 95));
        g.setStroke(new BasicStroke(outer ? 62 : 54, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(AffineTransform.getTranslateInstance(2, 5).createTransformedShape(curve));
        g.setColor(color(190, 162, 110));
        g.setStroke(new BasicStroke(outer ? 60 : 52, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(curve);
        g.setColor(color(244, 224, 171));
        g.setStroke(new BasicStroke(outer ? 54 : 46, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(curve);
        for (int index = 1; index < 13; index++) {
            Point2D.Double stone = point(curve, index / 13.0);
            oval(g, new Color(206, 177, 122, 110), stone.x + (index % 3 - 1) * 12, stone.y, 8, 4);
        }
    }

    /**
     * 绘制以入口位置为基准的大学正门。
     *
     * @param g 场景的绘图上下文
     * @param x 绘制基准点的横坐标
     * @param y 绘制基准点的纵坐标
     */
    private static void gate(Graphics2D g, int x, int y) {
        oval(g, new Color(56, 88, 57, 63), x - 110, y - 2, 218, 25);
        rect(g, color(169, 140, 112), x - 104, y - 52, 30, 62);
        rect(g, color(192, 163, 123), x + 75, y - 59, 31, 63);
        rect(g, color(233, 211, 167), x - 73, y - 101, 31, 111);
        rect(g, color(231, 202, 156), x + 42, y - 99, 31, 108);
        rect(g, color(170, 132, 96), x - 80, y + 2, 44, 8);
        rect(g, color(170, 132, 96), x + 36, y + 2, 44, 8);
        rect(g, color(220, 193, 147), x - 80, y - 96, 160, 18);
        poly(g, color(55, 109, 94), x - 99, y - 98, x - 63, y - 127, x + 64, y - 127, x + 99, y - 98);
        line(g, color(166, 214, 174), 3, x - 66, y - 120, x + 66, y - 120);
        rect(g, color(57, 109, 93), x - 32, y - 94, 64, 13);
        for (int i = -2; i <= 2; i++) {
            rect(g, color(244, 219, 159), x + i * 10 - 2, y - 91, 5, 6);
        }
        for (int sign : new int[] {-1, 1}) {
            line(g, color(126, 139, 106), 3, x + sign * 38, y - 83, x + sign * 38, y - 65);
            oval(g, color(190, 100, 78), x + sign * 38 - 8, y - 69, 16, 20);
            line(g, color(252, 183, 105), 2, x + sign * 38, y - 66, x + sign * 38, y - 53);
        }
    }

    /**
     * 使用可配置的配色和比例绘制校园建筑。
     *
     * @param g 场景的绘图上下文
     * @param x 绘制基准点的横坐标
     * @param y 绘制基准点的纵坐标
     * @param size 建筑相对于原始造型的缩放比例
     * @param wall 墙面主色
     * @param roof 屋顶主色
     * @param windows 正面一排窗户的数量
     * @param stone 是否绘制砖石细节
     */
    private static void manor(Graphics2D g, int x, int y, double size, Color wall, Color roof, int windows,
            boolean stone) {
        AffineTransform saved = g.getTransform();
        g.translate(x, y);
        g.scale(size, size);
        oval(g, new Color(49, 74, 54, 65), -107, -9, 210, 33);
        poly(g, wall.darker(), 76, -79, 99, -96, 99, -15, 76, 7);
        rect(g, wall, -79, -81, 156, 87);
        rect(g, wall.darker(), -84, -10, 167, 15);
        if (stone) {
            for (int row = 0; row < 3; row++) {
                line(g, new Color(255, 237, 180, 130), 2, -77, -64 + row * 15, 75, -64 + row * 15);
            }
        }
        poly(g, roof.darker(), 5, -144, 51, -143, 111, -88, 95, -74, 13, -113, -91, -76);
        poly(g, roof, -96, -77, 0, -141, 95, -77);
        for (int row = 0; row < 4; row++) {
            g.setColor(new Color(255, 224, 158, 95));
            g.fillRoundRect(-15 - row * 15, -127 + row * 12, 30 + row * 30, 3, 2, 2);
        }
        line(g, color(245, 215, 160), 5, -90, -76, 90, -76);
        for (int index = 0; index < windows; index++) {
            int px = windows == 2 ? -58 + index * 97 : -57 + index * 48;
            window(g, px, -59, 20, 23);
        }
        g.setColor(color(106, 88, 69));
        g.fillRoundRect(-16, -40, 31, 44, 13, 13);
        rect(g, color(203, 159, 93), -9, -33, 17, 37);
        oval(g, color(255, 231, 150), 2, -18, 4, 4);
        rect(g, color(246, 223, 171), -24, 4, 49, 5);
        if (!stone) {
            for (int index = 0; index < 5; index++) {
                rect(g, index % 2 == 0 ? color(189, 99, 68) : color(255, 230, 165), -31 + index * 12, -45, 12, 8);
            }
        }
        g.setTransform(saved);
    }

    /**
     * 绘制计算机实验室。
     *
     * @param g 场景的绘图上下文
     * @param x 绘制基准点的横坐标
     * @param y 绘制基准点的纵坐标
     */
    private static void lab(Graphics2D g, int x, int y) {
        oval(g, new Color(45, 80, 58, 64), x - 110, y - 8, 225, 29);
        poly(g, color(102, 137, 115), x + 88, y - 91, x + 115, y - 115, x + 115, y - 25, x + 88, y + 5);
        rect(g, color(197, 213, 172), x - 92, y - 91, 180, 96);
        poly(g, color(83, 125, 107), x - 104, y - 89, x - 73, y - 124, x + 113, y - 124, x + 91, y - 89);
        for (int i = 0; i < 3; i++) {
            int left = x - 59 + i * 43;
            poly(g, color(110, 163, 155), left, y - 100, left + 13, y - 115,
                    left + 37, y - 115, left + 24, y - 100);
            line(g, color(183, 216, 189), 2, left + 4, y - 106, left + 30, y - 106);
        }
        for (int i = 0; i < 4; i++) {
            window(g, x - 76 + i * 40, y - 71, 28, 22);
        }
        rect(g, color(101, 139, 115), x - 91, y - 36, 178, 5);
        rect(g, color(70, 123, 102), x - 22, y - 31, 42, 36);
        rect(g, color(127, 183, 166), x - 17, y - 26, 32, 26);
        line(g, color(64, 116, 98), 3, x - 1, y - 28, x - 1, y + 2);
        rect(g, color(227, 226, 171), x - 28, y + 5, 53, 6);
    }

    /**
     * 绘制传送室和入口光效。
     *
     * @param g 场景的绘图上下文
     * @param x 绘制基准点的横坐标
     * @param y 绘制基准点的纵坐标
     */
    private static void portal(Graphics2D g, int x, int y) {
        oval(g, new Color(48, 93, 72, 82), x - 59, y - 6, 117, 28);
        oval(g, color(101, 148, 133), x - 53, y - 21, 106, 35);
        oval(g, color(197, 227, 171), x - 44, y - 21, 90, 20);
        oval(g, color(55, 106, 97), x - 32, y - 88, 64, 78);
        oval(g, color(94, 174, 163), x - 27, y - 83, 54, 68);
        oval(g, color(160, 230, 204), x - 20, y - 78, 40, 57);
        oval(g, color(200, 244, 212), x - 12, y - 69, 23, 39);
        for (int i = 0; i < 4; i++) {
            int dx = (i % 2 == 0 ? -1 : 1) * (39 + i * 4);
            int dy = -49 - i * 11;
            line(g, color(255, 244, 179), 2, x + dx - 4, y + dy, x + dx + 4, y + dy);
            line(g, color(255, 244, 179), 2, x + dx, y + dy - 4, x + dx, y + dy + 4);
        }
    }

    /**
     * 绘制建筑窗户的边框、玻璃和分隔线。
     *
     * @param g 场景的绘图上下文
     * @param x 窗户左上角的横坐标
     * @param y 窗户左上角的纵坐标
     * @param w 窗户宽度
     * @param h 窗户高度
     */
    private static void window(Graphics2D g, int x, int y, int w, int h) {
        rect(g, color(107, 104, 79), x - 2, y - 2, w + 4, h + 5);
        rect(g, color(111, 164, 161), x, y, w, h);
        rect(g, color(163, 207, 185), x + 2, y + 2, w - 4, h / 2);
        line(g, color(249, 223, 161), 2, x + w / 2, y, x + w / 2, y + h);
        rect(g, color(247, 227, 177), x - 4, y + h, w + 8, 4);
    }

    /**
     * 绘制树干、树冠和树下阴影。
     *
     * @param g 场景的绘图上下文
     * @param x 绘制基准点的横坐标
     * @param y 绘制基准点的纵坐标
     * @param size 树木的缩放比例
     * @param yellow 是否使用偏黄的树冠配色
     */
    private static void tree(Graphics2D g, int x, int y, double size, boolean yellow) {
        AffineTransform saved = g.getTransform();
        g.translate(x, y);
        g.scale(size, size);
        oval(g, new Color(44, 92, 65, 74), -35, -7, 94, 28);
        poly(g, color(116, 110, 72), -6, 6, -2, -48, 4, -62, 10, 6);
        line(g, color(185, 159, 99), 2, 3, -8, 5, -30);
        Color shade = yellow ? color(157, 159, 79) : color(82, 139, 89);
        Color leaf = yellow ? color(202, 198, 103) : color(115, 173, 102);
        oval(g, shade, -41, -84, 81, 68);
        oval(g, shade, -30, -101, 66, 76);
        oval(g, leaf, -39, -89, 63, 59);
        oval(g, leaf.brighter(), -24, -98, 54, 42);
        oval(g, leaf, -2, -89, 39, 46);
        for (int i = 0; i < 6; i++) {
            oval(g, new Color(236, 246, 188, 128), -25 + i * 8, -75 + (i % 3) * 10, 9, 5);
        }
        g.setTransform(saved);
    }

    /**
     * 在指定位置附近绘制一簇花朵。
     *
     * @param g 场景的绘图上下文
     * @param x 绘制基准点的横坐标
     * @param y 绘制基准点的纵坐标
     */
    private static void flowers(Graphics2D g, int x, int y) {
        for (int i = 0; i < 8; i++) {
            int px = x + i * 5;
            int py = y + (i * 13 % 17);
            line(g, color(82, 142, 93), 2, px, py + 7, px, py);
            oval(g, i % 3 == 0 ? color(241, 157, 147) : color(250, 237, 159), px - 3, py - 4, 7, 7);
        }
    }

    /**
     * 用椭圆标记玩家所在的地点。
     *
     * @param g 场景的绘图上下文
     * @param x 绘制基准点的横坐标
     * @param y 绘制基准点的纵坐标
     */
    static void marker(Graphics2D g, double x, double y) {
        oval(g, new Color(255, 232, 147, 193), x - 30, y - 7, 60, 16);
        g.setColor(new Color(255, 248, 209, 227));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(new Ellipse2D.Double(x - 30, y - 7, 60, 16));
    }

    /**
     * 绘制一个有帽子、背包和步态的探险者。
     *
     * @param g 场景的绘图上下文
     * @param x 绘制基准点的横坐标
     * @param y 绘制基准点的纵坐标
     * @param step 当前帧的步态摆动值，零表示站立
     */
    static void traveler(Graphics2D g, double x, double y, double step) {
        AffineTransform saved = g.getTransform();
        g.translate(x, y);
        g.scale(1.12, 1.12);
        oval(g, new Color(49, 71, 48, 110), -24, -6, 48, 12);
        g.translate(0, -Math.abs(step) * 2.5);
        int swing = (int) (step * 6);
        line(g, color(47, 74, 75), 9, -7, -23, -9 + swing, -6);
        line(g, color(47, 74, 75), 9, 7, -23, 9 - swing, -6);
        oval(g, color(68, 52, 49), -17 + swing, -10, 16, 8);
        oval(g, color(68, 52, 49), 2 - swing, -10, 16, 8);
        oval(g, color(124, 80, 51), -23, -53, 34, 32);
        oval(g, color(188, 125, 65), -23, -50, 30, 23);
        poly(g, INK, -19, -42, -12, -57, 13, -57, 20, -43, 12, -21, -14, -21);
        poly(g, color(46, 130, 110), -16, -43, -10, -54, 11, -54, 17, -42, 10, -24, -12, -24);
        line(g, color(234, 181, 100), 4, -11, -53, -8, -29);
        line(g, color(234, 181, 100), 4, 11, -53, 10, -31);
        line(g, color(39, 101, 88), 7, -15, -43, -21 - swing / 2, -29);
        line(g, color(39, 101, 88), 7, 15, -43, 20 + swing / 2, -29);
        oval(g, color(247, 194, 140), -25 - swing / 2, -33, 9, 10);
        oval(g, color(247, 194, 140), 16 + swing / 2, -33, 9, 10);
        oval(g, color(112, 76, 54), -21, -89, 43, 40);
        oval(g, color(250, 198, 146), -17, -83, 35, 33);
        oval(g, color(252, 217, 167), -15, -83, 30, 27);
        oval(g, color(49, 65, 54), -8, -72, 4, 6);
        oval(g, color(49, 65, 54), 7, -72, 4, 6);
        oval(g, color(225, 139, 111), -14, -65, 7, 4);
        oval(g, color(225, 139, 111), 11, -65, 7, 4);
        line(g, color(142, 84, 67), 2, -1, -61, 5, -61);
        oval(g, color(147, 103, 67), -27, -91, 54, 16);
        oval(g, color(247, 202, 105), -26, -93, 52, 12);
        oval(g, color(145, 104, 69), -20, -105, 40, 21);
        oval(g, color(239, 186, 95), -18, -106, 36, 19);
        oval(g, color(255, 222, 134), -12, -104, 25, 10);
        line(g, color(100, 119, 79), 3, -17, -92, 17, -92);
        g.setTransform(saved);
    }

    /**
     * 绘制传送落点的短暂光圈。
     *
     * @param g 场景的绘图上下文
     * @param x 绘制基准点的横坐标
     * @param y 绘制基准点的纵坐标
     * @param intensity 光圈强度，绘制时限制为零到一
     */
    static void arrivalGlow(Graphics2D g, double x, double y, double intensity) {
        int alpha = (int) (Math.max(0, Math.min(1, intensity)) * 145);
        oval(g, new Color(223, 255, 204, alpha), x - 54, y - 110, 108, 131);
        g.setColor(new Color(255, 247, 190, alpha));
        g.setStroke(new BasicStroke(4));
        g.draw(new Ellipse2D.Double(x - 47, y - 25, 94, 33));
    }

    /**
     * 计算探险者在当前帧应显示的位置。
     *
     * @param from 起始地点编号
     * @param to 目标地点编号
     * @param start 用于直线路径的起点坐标
     * @param end 用于直线路径的终点坐标
     * @param progress 归一化的移动进度，从零到一
     * @return 对应的步道坐标，没有预设步道时返回直线插值坐标
     */
    static Point2D.Double walkPoint(String from, String to, Point2D.Double start, Point2D.Double end,
            double progress) {
        for (Route route : ROUTES) {
            if (route.from.equals(from) && route.to.equals(to)) return point(route.curve, progress);
            if (route.to.equals(from) && route.from.equals(to)) return point(route.curve, 1 - progress);
        }
        return new Point2D.Double(start.x + (end.x - start.x) * progress, start.y + (end.y - start.y) * progress);
    }

    /**
     * 计算二次贝塞尔曲线上的一点。
     *
     * @param c 需要采样的曲线
     * @param t 从起点到终点的归一化参数
     * @return 对应参数的曲线坐标
     */
    private static Point2D.Double point(QuadCurve2D.Double c, double t) {
        double u = 1 - t;
        return new Point2D.Double(u * u * c.x1 + 2 * u * t * c.ctrlx + t * t * c.x2,
                u * u * c.y1 + 2 * u * t * c.ctrly + t * t * c.y2);
    }

    /**
     * 在指定的外接矩形内绘制填充椭圆。
     *
     * @param g 场景的绘图上下文
     * @param fill 椭圆填充色
     * @param x 外接矩形左上角的横坐标
     * @param y 外接矩形左上角的纵坐标
     * @param width 外接矩形宽度
     * @param height 外接矩形高度
     */
    private static void oval(Graphics2D g, Color fill, double x, double y, double width, double height) {
        g.setColor(fill);
        g.fill(new Ellipse2D.Double(x, y, width, height));
    }

    /**
     * 绘制填充矩形。
     *
     * @param g 场景的绘图上下文
     * @param fill 矩形填充色
     * @param x 矩形左上角的横坐标
     * @param y 矩形左上角的纵坐标
     * @param width 矩形宽度
     * @param height 矩形高度
     */
    private static void rect(Graphics2D g, Color fill, int x, int y, int width, int height) {
        g.setColor(fill);
        g.fillRect(x, y, width, height);
    }

    /**
     * 绘制带圆形端点的线段。
     *
     * @param g 场景的绘图上下文
     * @param stroke 线段颜色
     * @param width 线段宽度
     * @param x1 起点的横坐标
     * @param y1 起点的纵坐标
     * @param x2 终点的横坐标
     * @param y2 终点的纵坐标
     */
    private static void line(Graphics2D g, Color stroke, float width, int x1, int y1, int x2, int y2) {
        g.setColor(stroke);
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(x1, y1, x2, y2);
    }

    /**
     * 按顶点顺序连接并填充多边形。
     *
     * @param g 场景的绘图上下文
     * @param fill 多边形填充色
     * @param points 按横坐标、纵坐标交替排列的顶点坐标
     */
    private static void poly(Graphics2D g, Color fill, int... points) {
        Path2D.Double polygon = new Path2D.Double();
        polygon.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) polygon.lineTo(points[i], points[i + 1]);
        polygon.closePath();
        g.setColor(fill);
        g.fill(polygon);
    }

    /**
     * 由 RGB 分量创建不透明颜色。
     *
     * @param red 红色分量，范围为 0 至 255
     * @param green 绿色分量，范围为 0 至 255
     * @param blue 蓝色分量，范围为 0 至 255
     * @return 对应的颜色
     */
    private static Color color(int red, int green, int blue) { return new Color(red, green, blue); }

    /** 该类是一条预设校园步道，记录两个地点编号和移动所沿的曲线。 */
    private static final class Route {
        final String from;
        final String to;
        final QuadCurve2D.Double curve;

        /**
         * 建立两处地点间的弯曲步道。
         *
         * @param from 起始地点编号
         * @param to 目标地点编号
         * @param x1 起点的横坐标
         * @param y1 起点的纵坐标
         * @param cx 曲线控制点的横坐标
         * @param cy 曲线控制点的纵坐标
         * @param x2 终点的横坐标
         * @param y2 终点的纵坐标
         */
        Route(String from, String to, int x1, int y1, int cx, int cy, int x2, int y2) {
            this.from = from;
            this.to = to;
            curve = new QuadCurve2D.Double(x1, y1, cx, cy, x2, y2);
        }
    }
}
