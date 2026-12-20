package cn.edu.whut.sept.zuul;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;

/** 该类是可交互的校园地图面板，复用游戏命令移动玩家，并按实际落点播放动画。 */
final class CampusMapPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int SCENE_WIDTH = 1120;
    private static final int SCENE_HEIGHT = 610;

    /** 该枚举记录各地点的固定编号、显示名称与门前站立坐标。 */
    private enum Place {
        PUB("pub", "校园酒吧", 214, 416),
        ENTRANCE("entrance", "大学正门", 542, 245),
        THEATER("theater", "阶梯教室", 864, 249),
        LAB("lab", "计算机实验室", 553, 510),
        OFFICE("office", "管理办公室", 903, 501),
        TELEPORT("teleport", "传送室", 198, 548);

        final String id;
        final String label;
        final int x;
        final int y;

        /**
         * 定义地点在校园插画中的位置。
         *
         * @param id 地图使用的固定房间编号
         * @param label 地图上显示的地点名称
         * @param x 门前站立位置的横坐标
         * @param y 门前站立位置的纵坐标
         */
        Place(String id, String label, int x, int y) {
            this.id = id;
            this.label = label;
            this.x = x;
            this.y = y;
        }

        /** @return 门前站立位置的坐标 */
        Point2D.Double position() { return new Point2D.Double(x, y); }

        /**
         * 根据房间编号查找对应的场景地点。
         *
         * @param id 地图使用的固定房间编号
         * @return 与编号对应的场景地点
         * @throws IllegalArgumentException 插画中没有为该编号定义地点
         */
        static Place forId(String id) {
            for (Place place : values()) {
                if (place.id.equals(id)) return place;
            }
            throw new IllegalArgumentException("No scene position for " + id);
        }
    }

    private final CampusMap map;
    private final Consumer<String> navigate;
    private final Map<Place, JButton> labels = new LinkedHashMap<>();
    private final Map<Place, String> exits = new LinkedHashMap<>();
    private final BufferedImage landscape = createLandscape();
    private final Timer animation = new Timer(1000 / 60, event -> tick());
    private Font labelFont = new Font(Font.SANS_SERIF, Font.BOLD, 20);
    private Place current;
    private Place animationStart;
    private Place portal;
    private boolean enabled;
    private long startedAt;
    private int elapsed;

    /**
     * 创建校园地图的插画、建筑标签和移动交互。
     *
     * @param map 当前会话使用的校园地图
     * @param navigate 用于提交移动命令的回调
     */
    CampusMapPanel(CampusMap map, Consumer<String> navigate) {
        super(null);
        this.map = map;
        this.navigate = navigate;
        setPreferredSize(new Dimension(870, 455));
        setMinimumSize(new Dimension(450, 265));
        setBackground(new Color(203, 222, 174));
        setFocusable(true);
        getAccessibleContext().setAccessibleName("校园地图，点击地点或按方向键移动");
        for (Place place : Place.values()) {
            JButton pin = new JButton(place.label);
            pin.setName(place.id);
            pin.setUI(new BasicButtonUI() {
                @Override
                protected void paintText(Graphics graphics, JComponent component,
                        java.awt.Rectangle bounds, String text) {
                    graphics.setColor(component.getForeground());
                    graphics.drawString(text, bounds.x, bounds.y + graphics.getFontMetrics().getAscent());
                }
            });
            pin.setBorder(new EmptyBorder(5, 9, 5, 9));
            pin.addActionListener(event -> walk(exits.get(place)));
            labels.put(place, pin);
            add(pin);
        }
        bindDirection("LEFT", "west");
        bindDirection("RIGHT", "east");
        bindDirection("UP", "north");
        bindDirection("DOWN", "south");
        bindDirection("PAGE_UP", "up");
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                if (!javax.swing.SwingUtilities.isLeftMouseButton(event)) {
                    return;
                }
                requestFocusInWindow();
                Place place = buildingAt(event.getX(), event.getY());
                if (place != null) {
                    walk(exits.get(place));
                }
            }
        });
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                boolean canWalk = enabled && exits.containsKey(buildingAt(event.getX(), event.getY()));
                setCursor(Cursor.getPredefinedCursor(canWalk ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        });
    }

    /**
     * 将面板上的点击坐标换算为插画坐标，并判断点中了哪个建筑。
     *
     * @param pixelX 相对于面板左侧的横向像素位置
     * @param pixelY 相对于面板顶部的纵向像素位置
     * @return 命中的建筑，点击在建筑范围之外时返回 {@code null}
     */
    private Place buildingAt(int pixelX, int pixelY) {
        double x = pixelX * (double) SCENE_WIDTH / getWidth();
        double y = pixelY * (double) SCENE_HEIGHT / getHeight();
        for (Place place : Place.values()) {
            int halfWidth = place == Place.TELEPORT ? 60 : 104;
            int height = place == Place.THEATER ? 215 : 166;
            if (Math.abs(x - place.x) <= halfWidth && y >= place.y - height && y <= place.y + 14) {
                return place;
            }
        }
        return null;
    }

    /**
     * 预先绘制固定背景，供每一帧动画复用。
     *
     * @return 按场景原始尺寸绘制的校园背景
     */
    private static BufferedImage createLandscape() {
        BufferedImage scene = new BufferedImage(SCENE_WIDTH, SCENE_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D art = scene.createGraphics();
        try {
            art.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            CampusArtwork.paintLandscape(art);
        } finally {
            art.dispose();
        }
        return scene;
    }

    /**
     * 给地图绑定方向键，当前房间有对应出口时才提交移动命令。
     *
     * @param key Swing 使用的按键名称
     * @param direction 游戏命令使用的方向词
     */
    private void bindDirection(String key, String direction) {
        getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key), direction);
        getActionMap().put(direction, new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) {
                if (exits.containsValue(direction)) walk(direction);
            }
        });
    }

    /**
     * 面板可交互且有可用方向时提交移动命令。
     *
     * @param direction 出口方向，无法移动时为 {@code null}
     */
    private void walk(String direction) {
        if (enabled && direction != null) {
            requestFocusInWindow();
            navigate.accept("go " + direction);
        }
    }

    /**
     * 同步当前位置及可用出口，仅在实际房间变化时播放动画。
     *
     * @param room 玩家当前所在的房间
     * @param interactive 是否允许通过面板继续移动
     */
    void updateLocation(Room room, boolean interactive) {
        Place next = Place.forId(map.id(room));
        if (current != null && current != next) {
            animateFrom(current, next, null);
        }
        current = next;
        enabled = interactive;
        exits.clear();
        for (String direction : room.exitDirections()) {
            Room destination = room.getExit(direction);
            if (destination != null) {
                exits.put(Place.forId(map.id(destination)), direction);
            }
        }
        labels.forEach((place, pin) -> {
            boolean here = place == current;
            boolean reachable = exits.containsKey(place);
            pin.setEnabled(enabled && reachable);
            pin.setForeground(here || reachable ? new Color(51, 61, 46) : new Color(78, 90, 69));
            pin.setBackground(here ? new Color(255, 222, 135)
                    : reachable ? new Color(255, 247, 216) : new Color(232, 234, 206));
            pin.setCursor(Cursor.getPredefinedCursor(reachable ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            pin.setToolTipText(here ? "当前位置" : reachable ? "前往" + place.label : place.label);
            pin.getAccessibleContext().setAccessibleName(place.label + (here ? "，当前位置" : ""));
        });
        repaint();
    }

    /**
     * 衔接传送室入口和真实落点的动画，保留实际房间作为最终位置。
     *
     * @param from 玩家进入传送室之前所在的房间
     * @param arrival 本次随机传送实际到达的房间
     */
    void animateTeleport(Room from, Room arrival) {
        animateFrom(Place.forId(map.id(from)), Place.forId(map.id(arrival)), Place.TELEPORT);
    }

    /**
     * 记录本次移动路径并启动动画计时器。
     *
     * @param from 起始地点
     * @param to 玩家实际到达的地点
     * @param via 传送动画经过的传送室，普通移动时为 {@code null}
     */
    private void animateFrom(Place from, Place to, Place via) {
        animationStart = from;
        current = to;
        portal = via;
        startedAt = System.nanoTime();
        elapsed = 0;
        animation.restart();
    }

    /** 按已耗费时间推进动画，到达结束时刻后清理动画状态。 */
    private void tick() {
        elapsed = (int) ((System.nanoTime() - startedAt) / 1_000_000);
        if (elapsed >= (portal == null ? 640 : 1040)) {
            animation.stop();
            animationStart = null;
            portal = null;
        }
        repaint();
    }

    /**
     * 使用统一的界面字号，标签按可用宽度适当收窄。
     *
     * @param font 游戏窗口当前使用的基础字体
     */
    void applyFont(Font font) {
        labelFont = font.deriveFont(Font.BOLD);
        revalidate();
        repaint();
    }

    /** 根据面板尺寸重新计算标签的像素坐标和字号。 */
    @Override
    public void doLayout() {
        for (Place place : Place.values()) {
            JButton label = labels.get(place);
            float fontSize = Math.max(12, Math.min(labelFont.getSize(), getWidth() / 40f));
            label.setFont(labelFont.deriveFont(fontSize));
            Dimension size = label.getPreferredSize();
            int labelX = place.x + (place == Place.PUB ? 94 : 0);
            int x = (int) ((double) labelX * getWidth() / SCENE_WIDTH);
            int y = (int) ((place.y + 17d) * getHeight() / SCENE_HEIGHT);
            label.setBounds(x - size.width / 2, Math.max(0, Math.min(y, getHeight() - size.height - 5)),
                    size.width, size.height);
        }
    }

    /**
     * 绘制静态校园背景、当前位置和探险者的当前动画帧。
     *
     * @param graphics Swing 提供的绘图上下文
     */
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D art = (Graphics2D) graphics.create();
        try {
            art.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            art.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            art.scale(getWidth() / (double) SCENE_WIDTH, getHeight() / (double) SCENE_HEIGHT);
            art.drawImage(landscape, 0, 0, null);
            if (current != null) {
                CampusArtwork.marker(art, current.x, current.y);
                Point2D.Double position = current.position();
                double step = 0;
                boolean walking = animationStart != null;
                if (walking) {
                    Place target = portal == null ? current : portal;
                    double progress = Math.min(1, elapsed / 640.0);
                    double smooth = progress * progress * (3 - 2 * progress);
                    position = CampusArtwork.walkPoint(animationStart.id, target.id,
                            animationStart.position(), target.position(), smooth);
                    step = Math.sin(elapsed / 45.0) * Math.min(1, 7 * (1 - progress));
                    // 探险者走到传送室入口后直接出现在实际落点，再绘制落地光圈。
                    if (portal != null && elapsed >= 640) {
                        position = current.position();
                        CampusArtwork.arrivalGlow(art, position.x, position.y, 1 - (elapsed - 640) / 400.0);
                    }
                }
                CampusArtwork.traveler(art, position.x, position.y, step);
            }
        } finally {
            art.dispose();
        }
    }

    /** 面板移出容器时停止动画计时器。 */
    @Override
    public void removeNotify() {
        animation.stop();
        super.removeNotify();
    }

    /**
     * 查找地图界面显示的地点名称。
     *
     * @param id 地图使用的固定房间编号
     * @return 当前地图使用的房间显示名称
     * @throws IllegalArgumentException 插画中没有为该编号定义地点
     */
    static String roomName(String id) {
        return Place.forId(id).label;
    }
}
