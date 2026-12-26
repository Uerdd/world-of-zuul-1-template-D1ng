package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** 该类是单机探险的 Swing 界面，负责连接地图、游戏会话和存档服务。 */
final class SwingGameView {
    private static final Color PAGE = new Color(237, 243, 238);
    private static final Color PAPER = new Color(253, 253, 247);
    private static final Color INK = new Color(29, 50, 47);
    private static final Color MUTED = new Color(75, 100, 93);
    private static final Color LINE = new Color(202, 219, 209);
    private static final Color TEAL = new Color(12, 91, 75);
    private static final Color BUTTON = new Color(225, 238, 229);
    private static final Color ERROR = new Color(155, 53, 35);
    private static final String FONT_FAMILY = chooseFontFamily();

    private final JFrame window = new JFrame("World of Zuul");
    private final GameStore store;
    private final CampusMap map;
    private final GameState state;
    private final GameSession game;
    private final CampusMapPanel campus;
    private final ByteArrayOutputStream messages = new ByteArrayOutputStream();
    private final PrintStream view;
    private final JTextArea output = new JTextArea();
    private final JTextField input = new JTextField();
    private final JComboBox<Integer> sizes = new JComboBox<>(new Integer[] {22, 26, 30, 34, 38});
    private final JLabel title = label("World of Zuul", Color.WHITE);
    private final JLabel location = label("", INK);
    private final JLabel playerName = label("", MUTED);
    private final JLabel localPerson = label("", MUTED);
    private final JLabel weight = label("", INK);
    private final JLabel status = label(" ", MUTED);
    private final JProgressBar load = new JProgressBar();
    private final DefaultListModel<Item> nearbyItems = new DefaultListModel<>();
    private final DefaultListModel<Item> carriedItems = new DefaultListModel<>();
    private final Queue<String> celebrations = new ArrayDeque<>();
    private final JList<Item> nearby = itemList(nearbyItems, "房间物品");
    private final JList<Item> carried = itemList(carriedItems, "背包");
    private final JButton take = button("拾取", true);
    private final JButton drop = button("放下", false);
    private final JButton dropAll = button("全部放下", false);
    private final JButton eat = button("吃饼干", false);
    private final JButton back = button("回退一步", false);
    private final JButton look = button("查看", false);
    private final JButton items = button("统计", false);
    private final JButton help = button("命令帮助", false);
    private final JButton talk = button("交谈", false);
    private final JButton give = button("交付", false);
    private final JButton quests = button("任务", false);
    private final JButton achievements = button("成就", false);
    private final JButton notifications = button("通知记录", false);
    private final JButton quit = button("保存并退出", false);
    private final JButton send = button("执行", true);
    private boolean busy;
    private boolean closeRequested;
    private boolean celebrationVisible;
    private int savedGoalCount;

    /**
     * 配置当前玩家的图形界面。
     *
     * @param store 存档服务
     * @param map 当前地图
     * @param state 当前游戏状态
     * @param fontSize 存档中的字号
     */
    SwingGameView(GameStore store, CampusMap map, GameState state, int fontSize) {
        this.store = store;
        this.map = map;
        this.state = state;
        savedGoalCount = state.progress().completedGoals().size();
        try {
            view = new PrintStream(messages, true, "UTF-8");
        } catch (UnsupportedEncodingException impossible) {
            throw new IllegalStateException(impossible);
        }
        game = new GameSession(state, Main.createCommands(state, view), view);
        campus = new CampusMapPanel(map, this::runCommand);

        output.setEditable(false);
        output.setLineWrap(true);
        output.setWrapStyleWord(true);
        output.setBackground(PAPER);
        output.setForeground(INK);
        output.setBorder(new EmptyBorder(4, 4, 8, 12));
        input.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                new EmptyBorder(8, 12, 8, 12)));
        input.setToolTipText("例如 look、go east 或 take campus map");
        input.getAccessibleContext().setAccessibleName("游戏命令");
        load.setForeground(TEAL);
        load.setBackground(BUTTON);
        load.setBorderPainted(false);
        load.setPreferredSize(new Dimension(120, 10));
        sizes.setToolTipText("调整整个窗口的字号");
        sizes.setSelectedItem(fontSize <= 18 ? GameStore.DEFAULT_FONT_SIZE : closestSize(fontSize));
        look.setToolTipText("查看当前房间、出口和物品");
        items.setToolTipText("统计房间物品与背包重量");
        quests.setToolTipText("查看校园探索任务的完成情况");
        achievements.setToolTipText("查看成就墙和每项成就的解锁条件");
        notifications.setToolTipText("查看已完成任务和已解锁成就的通知");

        bindActions();
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(PAGE);
        root.setBorder(new EmptyBorder(18, 22, 16, 22));
        root.add(header(), BorderLayout.NORTH);
        root.add(workspace(), BorderLayout.CENTER);
        root.add(commandBar(), BorderLayout.SOUTH);
        window.setContentPane(root);
        window.getRootPane().setDefaultButton(send);
        window.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                if (busy) {
                    closeRequested = true;
                } else {
                    runCommand("quit");
                }
            }
        });
        applyFont((Integer) sizes.getSelectedItem());

        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        window.setMinimumSize(new Dimension(Math.min(970, screen.width), Math.min(690, screen.height)));
        int width = Math.min(screen.width, Math.max(1080, Math.min(1750, screen.width * 4 / 5)));
        int height = Math.min(screen.height, Math.max(760, Math.min(1150, screen.height * 4 / 5)));
        window.setBounds(screen.x + (screen.width - width) / 2,
                screen.y + (screen.height - height) / 2, width, height);
    }

    /** 展示当前房间、地图和初始日志。 */
    void show() {
        output.append("点击相邻的建筑或地点名称，开始探索校园。\n");
        refreshState();
        window.setVisible(true);
    }

    /** @return 显示游戏名称、玩家和当前位置的窗口顶部区域 */
    private JPanel header() {
        JPanel header = new JPanel(new BorderLayout(24, 0));
        header.setBackground(TEAL);
        header.setBorder(new EmptyBorder(9, 24, 9, 18));
        header.add(title, BorderLayout.WEST);
        JPanel preferences = new JPanel(new BorderLayout(8, 0));
        preferences.setOpaque(false);
        preferences.add(label("界面字号", Color.WHITE), BorderLayout.WEST);
        preferences.add(sizes, BorderLayout.CENTER);
        JPanel controls = new JPanel(new BorderLayout(14, 0));
        controls.setOpaque(false);
        controls.add(preferences, BorderLayout.CENTER);
        controls.add(quit, BorderLayout.EAST);
        header.add(controls, BorderLayout.EAST);
        return header;
    }

    /** @return 包含地图、侧栏、消息日志和命令输入区的主面板 */
    private JPanel workspace() {
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints layout = new GridBagConstraints();
        layout.fill = GridBagConstraints.BOTH;
        layout.weightx = 0.67;
        layout.weighty = 0.80;
        layout.gridx = 0;
        layout.gridy = 0;
        layout.insets = new Insets(0, 0, 14, 14);
        content.add(mapCard(), layout);
        layout.gridy = 1;
        layout.weighty = 0.20;
        layout.insets = new Insets(0, 0, 0, 14);
        JPanel log = card("探索日志");
        JScrollPane history = scroll(output);
        history.setPreferredSize(new Dimension(460, 105));
        log.add(history, BorderLayout.CENTER);
        content.add(log, layout);

        layout.gridx = 1;
        layout.gridy = 0;
        layout.gridheight = 2;
        layout.weightx = 0.33;
        layout.weighty = 1;
        layout.insets = new Insets(0, 0, 0, 0);
        content.add(sidebar(), layout);
        return content;
    }

    /** @return 包含校园地图和移动提示的面板 */
    private JPanel mapCard() {
        JPanel card = card("校园地图");
        card.add(campus, BorderLayout.CENTER);
        JPanel controls = new JPanel(new BorderLayout(10, 0));
        controls.setOpaque(false);
        controls.add(label("点击相邻建筑移动", MUTED), BorderLayout.CENTER);
        controls.add(back, BorderLayout.EAST);
        card.add(controls, BorderLayout.SOUTH);
        return card;
    }

    /** @return 显示附近物品、背包、负重和操作按钮的侧栏 */
    private JPanel sidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setOpaque(false);
        sidebar.setLayout(new GridBagLayout());

        JPanel place = card("当前位置");
        JPanel details = new JPanel(new GridLayout(0, 1, 0, 4));
        details.setOpaque(false);
        details.add(location);
        details.add(playerName);
        details.add(localPerson);
        place.add(details, BorderLayout.CENTER);
        JPanel actions = new JPanel(new GridLayout(3, 1, 0, 6));
        actions.setOpaque(false);
        actions.add(buttonRow(1, talk, look, items));
        actions.add(buttonRow(1, give, quests, achievements));
        actions.add(notifications);
        place.add(actions, BorderLayout.SOUTH);

        JPanel room = card("房间物品");
        room.add(scroll(nearby), BorderLayout.CENTER);
        room.add(buttonRow(take), BorderLayout.SOUTH);

        JPanel bag = card("玩家背包");
        JPanel meter = new JPanel(new BorderLayout(0, 5));
        meter.setOpaque(false);
        meter.add(weight, BorderLayout.CENTER);
        meter.add(load, BorderLayout.SOUTH);
        JPanel inventory = new JPanel(new BorderLayout(0, 8));
        inventory.setOpaque(false);
        inventory.add(meter, BorderLayout.NORTH);
        inventory.add(scroll(carried), BorderLayout.CENTER);
        bag.add(inventory, BorderLayout.CENTER);
        bag.add(buttonRow(drop, dropAll, eat), BorderLayout.SOUTH);

        GridBagConstraints row = new GridBagConstraints();
        row.gridx = 0;
        row.gridy = 0;
        row.weightx = 1;
        row.fill = GridBagConstraints.BOTH;
        row.insets = new Insets(0, 0, 12, 0);
        sidebar.add(place, row);
        row.gridy = 1;
        row.weighty = .45;
        sidebar.add(room, row);
        row.gridy = 2;
        row.weighty = .55;
        row.insets = new Insets(0, 0, 0, 0);
        sidebar.add(bag, row);
        JScrollPane pane = scroll(sidebar);
        pane.setPreferredSize(new Dimension(400, 475));
        pane.setBackground(PAGE);
        pane.getViewport().setBackground(PAGE);
        pane.getVerticalScrollBar().setUnitIncrement(25);
        JPanel container = new JPanel(new BorderLayout());
        container.setOpaque(false);
        container.add(pane);
        return container;
    }

    /** @return 包含命令输入框和发送按钮的面板 */
    private JPanel commandBar() {
        JPanel bar = new JPanel(new BorderLayout(10, 4));
        bar.setOpaque(false);
        JPanel entry = new JPanel(new BorderLayout(10, 0));
        entry.setOpaque(false);
        entry.add(label("命令", INK), BorderLayout.WEST);
        entry.add(input, BorderLayout.CENTER);
        bar.add(entry, BorderLayout.CENTER);
        bar.add(buttonRow(send, help), BorderLayout.EAST);
        bar.add(status, BorderLayout.SOUTH);
        return bar;
    }

    /** 将快捷按钮、命令输入、物品选中和字号选择绑定到对应操作。 */
    private void bindActions() {
        back.addActionListener(event -> runCommand("back"));
        look.addActionListener(event -> runCommand("look"));
        items.addActionListener(event -> runCommand("items"));
        help.addActionListener(event -> runCommand("help"));
        talk.addActionListener(event -> runCommand("talk"));
        give.addActionListener(event -> runCommand("give " + LabQuest.NOTEBOOK));
        quests.addActionListener(event -> new ExplorationDialog(window, "校园探索任务", output.getFont(),
                new QuestPanel(state.progress(), state.labQuest(), output.getFont())).open());
        achievements.addActionListener(event -> new ExplorationDialog(window, "校园成就墙", output.getFont(),
                new AchievementPanel(state.progress(), output.getFont())).open());
        notifications.addActionListener(event -> new ExplorationDialog(window, "通知记录", output.getFont(),
                new NotificationPanel(state.progress(), savedGoalCount, output.getFont())).open());
        quit.addActionListener(event -> runCommand("quit"));
        send.addActionListener(event -> runCommand(input.getText()));
        input.addActionListener(event -> runCommand(input.getText()));
        dropAll.addActionListener(event -> runCommand("drop all"));
        eat.addActionListener(event -> runCommand("eat cookie"));
        take.addActionListener(event -> runSelected("take", nearby));
        drop.addActionListener(event -> runSelected("drop", carried));
        nearby.addListSelectionListener(event -> updateControls());
        carried.addListSelectionListener(event -> updateControls());
        sizes.addActionListener(event -> changeFont());
    }

    /**
     * 针对所选物品提交指定命令。
     *
     * @param verb 物品操作的命令词
     * @param list 提供当前选中物品的列表
     */
    private void runSelected(String verb, JList<Item> list) {
        Item selected = list.getSelectedValue();
        if (selected != null) {
            runCommand(verb + " " + selected.getName());
        }
    }

    /**
     * 执行实际游戏命令并在后台保存，界面在命令执行和保存完成后刷新。
     *
     * @param command 玩家输入或快捷操作生成的完整命令
     */
    private void runCommand(String command) {
        if (busy || command.trim().isEmpty()) {
            return;
        }
        Room origin = state.getCurrentRoom();
        busy = true;
        updateControls();
        status.setForeground(MUTED);
        status.setText("保存中…");
        input.setText("");
        output.append("\n› " + command + "\n");
        // 执行命令及写入数据库放在后台，窗口组件在 done() 中刷新。
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws SQLException {
                boolean finished = game.execute(command);
                store.save(state, map);
                return finished;
            }

            @Override
            protected void done() {
                appendMessages();
                try {
                    if (get()) {
                        view.close();
                        window.dispose();
                        return;
                    }
                    status.setText("进度已保存");
                    busy = false;
                    refreshState();
                    if (state.lastMoveTeleported() && state.getCurrentRoom() != origin) {
                        campus.animateTeleport(origin, state.getCurrentRoom());
                    }
                    queueSavedCelebrations();
                    if (closeRequested) {
                        closeRequested = false;
                        runCommand("quit");
                    }
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    onSaveFailure(error);
                } catch (java.util.concurrent.ExecutionException error) {
                    onSaveFailure(error.getCause());
                }
            }
        }.execute();
    }

    /**
     * 显示保存失败的原因，解除界面的忙碌状态并取消待执行的关闭操作。
     *
     * @param error 保存失败的原因
     */
    private void onSaveFailure(Throwable error) {
        busy = false;
        closeRequested = false;
        status.setForeground(ERROR);
        status.setText("保存失败：" + error.getMessage());
        refreshState();
    }

    /**
     * 保存成功后把新达成的目标加入弹窗队列，失败后重试保存时仍可补上提示。
     */
    private void queueSavedCelebrations() {
        state.progress().completedGoals().stream().skip(savedGoalCount)
                .map(ExplorationProgress.Goal::completionMessage).forEach(celebrations::add);
        savedGoalCount = state.progress().completedGoals().size();
        showNextCelebration();
    }

    /** 按顺序显示尚未展示的庆祝弹窗。 */
    private void showNextCelebration() {
        if (celebrationVisible || celebrations.isEmpty() || !window.isShowing()) {
            return;
        }
        celebrationVisible = true;
        String message = celebrations.remove();
        AchievementDialog popup = new AchievementDialog(window, message, output.getFont());
        popup.showCelebration(() -> {
            celebrationVisible = false;
            showNextCelebration();
        });
    }

    /** 根据当前玩家状态刷新位置、负重和物品列表。 */
    private void refreshState() {
        Player player = state.player();
        location.setText(CampusMapPanel.roomName(map.id(player.room())));
        playerName.setText("玩家  " + player.name());
        CampusPeople.Person person = CampusPeople.at(player.room());
        localPerson.setVisible(person != null);
        localPerson.setText(person == null ? "" : "可交谈  " + person.name);
        talk.setToolTipText(person == null ? "此处没有可交谈人物" : "与" + person.name + "交谈");
        weight.setText(player.weight() + " / " + player.limit() + " 克");
        load.setMaximum(player.limit());
        load.setValue((int) player.weight());
        setItems(nearby, nearbyItems, player.room().getItems());
        setItems(carried, carriedItems, player.inventory());
        updateControls();
    }

    /** 根据保存状态、移动历史及物品选择更新操作是否可用。 */
    private void updateControls() {
        campus.updateLocation(state, !busy);
        input.setEnabled(!busy);
        sizes.setEnabled(!busy);
        nearby.setEnabled(!busy);
        carried.setEnabled(!busy);
        for (JButton button : new JButton[] {look, items, help, quests, achievements, notifications, quit, send}) {
            button.setEnabled(!busy);
        }
        talk.setEnabled(!busy && CampusPeople.at(state.getCurrentRoom()) != null);
        LabQuest.DeliveryStatus delivery = state.labQuest().deliveryStatus();
        give.setEnabled(!busy && delivery == LabQuest.DeliveryStatus.READY);
        give.setToolTipText(delivery.hint);
        updateBackButton(back, state.backDestination(), busy);
        take.setEnabled(!busy && nearby.getSelectedValue() != null);
        drop.setEnabled(!busy && carried.getSelectedValue() != null);
        dropAll.setEnabled(!busy && !carriedItems.isEmpty());
        eat.setEnabled(!busy && state.player().inventory().stream().anyMatch(item -> item.capacityBonus() > 0));
    }

    /**
     * 按下一次回退的目的地更新按钮状态和悬停提示。
     *
     * @param button 回退按钮
     * @param destination 已登记的校园房间，没有历史记录时为 {@code null}
     * @param busy 界面是否正在处理其他操作
     */
    static void updateBackButton(JButton button, Room destination, boolean busy) {
        button.setEnabled(!busy && destination != null);
        button.setToolTipText(destination == null ? null : "返回：" + CampusMapPanel.roomName(destination.campusId()));
    }

    /** 保存字号并同步放大日志、按钮、列表与地图。 */
    private void changeFont() {
        int size = (Integer) sizes.getSelectedItem();
        applyFont(size);
        String name = state.player().name();
        busy = true;
        updateControls();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws SQLException {
                store.saveFontSize(name, size);
                return null;
            }

            @Override
            protected void done() {
                busy = false;
                try {
                    get();
                    status.setForeground(MUTED);
                    status.setText("字号设置已保存");
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    status.setForeground(ERROR);
                    status.setText("未能保存字号");
                } catch (java.util.concurrent.ExecutionException error) {
                    status.setForeground(ERROR);
                    status.setText("未能保存字号");
                }
                updateControls();
                if (closeRequested) {
                    closeRequested = false;
                    runCommand("quit");
                }
            }
        }.execute();
    }

    /**
     * 同步界面字号并更新地图、列表行高和窗口布局。
     *
     * @param size 界面基础字号
     */
    private void applyFont(int size) {
        Font regular = new Font(FONT_FAMILY, Font.PLAIN, size);
        setFonts(window.getContentPane(), regular);
        title.setFont(regular.deriveFont(Font.BOLD, (float) size + 12));
        location.setFont(regular.deriveFont(Font.BOLD, (float) size + 4));
        output.setFont(regular);
        campus.applyFont(regular);
        nearby.setFixedCellHeight(size + 13);
        carried.setFixedCellHeight(size + 13);
        window.revalidate();
        window.repaint();
    }

    /**
     * 遍历组件树应用基础字体，并根据标题标记保留粗体样式。
     *
     * @param component 要更新的组件或容器
     * @param regular 当前界面的基础字体
     */
    private static void setFonts(Component component, Font regular) {
        if (component instanceof JComponent) {
            JComponent widget = (JComponent) component;
            widget.setFont(regular.deriveFont(Boolean.TRUE.equals(widget.getClientProperty("heading"))
                    ? Font.BOLD : Font.PLAIN));
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                setFonts(child, regular);
            }
        }
    }

    /** 将命令输出追加到日志，清空缓冲区并滚动到最新消息。 */
    private void appendMessages() {
        output.append(new String(messages.toByteArray(), StandardCharsets.UTF_8));
        messages.reset();
        output.setCaretPosition(output.getDocument().getLength());
    }

    /**
     * 创建带标题的界面面板。
     *
     * @param heading 显示在面板顶部的标题
     * @return 已设置边框和标题的面板
     */
    private static JPanel card(String heading) {
        JPanel panel = new JPanel(new BorderLayout(0, 9));
        panel.setBackground(PAPER);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                new EmptyBorder(12, 14, 12, 14)));
        JLabel title = label(heading, INK);
        title.putClientProperty("heading", true);
        panel.add(title, BorderLayout.NORTH);
        return panel;
    }

    /**
     * 创建带指定文字颜色的标签。
     *
     * @param value 标签内容
     * @param foreground 文字颜色
     * @return 已设置颜色的文本标签
     */
    private static JLabel label(String value, Color foreground) {
        JLabel label = new JLabel(value);
        label.setForeground(foreground);
        return label;
    }

    /**
     * 创建使用统一界面样式的按钮。
     *
     * @param title 按钮上显示的文字
     * @param primary 是否采用主操作按钮的高亮底色
     * @return 已设置界面样式的按钮
     */
    private static JButton button(String title, boolean primary) {
        JButton button = GameButtonUI.create(title, primary ? GameButtonUI.Style.PRIMARY : GameButtonUI.Style.SECONDARY);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addPropertyChangeListener("enabled", event -> button.setCursor(Cursor.getPredefinedCursor(
                button.isEnabled() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR)));
        return button;
    }

    /**
     * 将操作按钮按数量排列为一行或两行。
     *
     * @param buttons 按显示顺序传入的按钮
     * @return 包含这些按钮的透明面板
     */
    private static JPanel buttonRow(JButton... buttons) {
        return buttonRow(buttons.length > 2 ? 2 : 1, buttons);
    }

    /**
     * 将操作按钮按指定行数排列。
     *
     * @param rows 按钮占用的行数
     * @param buttons 按显示顺序传入的按钮
     * @return 包含操作按钮的透明面板
     */
    private static JPanel buttonRow(int rows, JButton... buttons) {
        JPanel row = new JPanel(new GridLayout(rows, 0, 6, 6));
        row.setOpaque(false);
        for (JButton button : buttons) {
            row.add(button);
        }
        return row;
    }

    /**
     * 给组件添加使用统一配色的纵向滚动区域。
     *
     * @param child 放入滚动区域的内容组件
     * @return 包装内容组件的滚动面板
     */
    private static JScrollPane scroll(Component child) {
        JScrollPane pane = new JScrollPane(child);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pane.getVerticalScrollBar().setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                thumbColor = LINE;
                trackColor = PAPER;
            }
        });
        return pane;
    }

    /**
     * 创建显示物品名称、重量和描述提示的单选列表。
     *
     * @param model 列表的物品数据模型
     * @param accessibleName 辅助技术用于识别列表的名称
     * @return 可供玩家选择物品的列表
     */
    private static JList<Item> itemList(DefaultListModel<Item> model, String accessibleName) {
        JList<Item> list = new JList<>(model);
        list.setBackground(PAPER);
        list.setForeground(INK);
        list.setSelectionBackground(BUTTON);
        list.setSelectionForeground(INK);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setVisibleRowCount(2);
        list.getAccessibleContext().setAccessibleName(accessibleName);
        list.setCellRenderer((component, item, index, selected, focus) -> {
            JLabel row = label(item.getName() + "  ·  " + item.getWeightGrams() + " g", INK);
            row.setFont(component.getFont());
            row.setOpaque(true);
            row.setBackground(selected ? BUTTON : PAPER);
            row.setBorder(new EmptyBorder(0, 8, 0, 6));
            row.setToolTipText(item.getDescription());
            return row;
        });
        return list;
    }

    /**
     * 刷新物品列表。原物品仍存在时保留选中状态，否则选中首项。
     *
     * @param list 显示物品的列表组件
     * @param model 承载列表内容的模型
     * @param items 更新后的物品清单
     */
    private static void setItems(JList<Item> list, DefaultListModel<Item> model, List<Item> items) {
        Item selected = list.getSelectedValue();
        model.clear();
        items.forEach(model::addElement);
        if (selected != null && items.contains(selected)) {
            list.setSelectedValue(selected, true);
        } else if (!items.isEmpty()) {
            list.setSelectedIndex(0);
        }
    }

    /**
     * 将存档字号匹配到界面提供的字号选项。
     *
     * @param size 从存档读取的字号
     * @return 与存档字号最接近的可选字号
     */
    private static int closestSize(int size) {
        int closest = GameStore.DEFAULT_FONT_SIZE;
        for (int candidate : new int[] {22, 26, 30, 34, 38}) {
            if (Math.abs(candidate - size) < Math.abs(closest - size)) {
                closest = candidate;
            }
        }
        return closest;
    }

    /** @return 系统可用的中文界面字体名称，没有首选字体时返回通用无衬线字体 */
    private static String chooseFontFamily() {
        List<String> fonts = Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String candidate : new String[] {"Noto Sans CJK SC", "Microsoft YaHei UI", "Microsoft YaHei"}) {
            if (fonts.contains(candidate)) {
                return candidate;
            }
        }
        return Font.SANS_SERIF;
    }
}
