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
import java.util.Arrays;
import java.util.List;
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

/** 单机探险界面，复用命令会话及存档服务。 */
final class SwingGameView {
    private static final Color PAGE = new Color(237, 243, 238);
    private static final Color PAPER = new Color(253, 253, 247);
    private static final Color INK = new Color(29, 50, 47);
    private static final Color MUTED = new Color(75, 100, 93);
    private static final Color LINE = new Color(202, 219, 209);
    private static final Color TEAL = new Color(12, 91, 75);
    private static final Color WARM = new Color(253, 227, 168);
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
    private final JLabel weight = label("", INK);
    private final JLabel status = label(" ", MUTED);
    private final JProgressBar load = new JProgressBar();
    private final DefaultListModel<Item> nearbyItems = new DefaultListModel<>();
    private final DefaultListModel<Item> carriedItems = new DefaultListModel<>();
    private final JList<Item> nearby = itemList(nearbyItems, "房间物品");
    private final JList<Item> carried = itemList(carriedItems, "背包");
    private final JButton take = button("拾取", true);
    private final JButton drop = button("放下", false);
    private final JButton dropAll = button("全部放下", false);
    private final JButton eat = button("吃饼干", false);
    private final JButton back = button("回退一步", false);
    private final JButton look = button("查看房间", false);
    private final JButton items = button("物品统计", false);
    private final JButton help = button("命令帮助", false);
    private final JButton quit = button("保存并退出", false);
    private final JButton send = button("执行", true);
    private boolean busy;
    private boolean closeRequested;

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

    private JPanel sidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setOpaque(false);
        sidebar.setLayout(new GridBagLayout());

        JPanel place = card("当前位置");
        JPanel details = new JPanel(new GridLayout(0, 1, 0, 4));
        details.setOpaque(false);
        details.add(location);
        details.add(playerName);
        place.add(details, BorderLayout.CENTER);
        place.add(buttonRow(look, items), BorderLayout.SOUTH);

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

    private void bindActions() {
        back.addActionListener(event -> runCommand("back"));
        look.addActionListener(event -> runCommand("look"));
        items.addActionListener(event -> runCommand("items"));
        help.addActionListener(event -> runCommand("help"));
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

    private void runSelected(String verb, JList<Item> list) {
        Item selected = list.getSelectedValue();
        if (selected != null) {
            runCommand(verb + " " + selected.getName());
        }
    }

    /** 执行实际游戏命令并在后台保存，界面使用保存后的结果刷新。 */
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

    private void onSaveFailure(Throwable error) {
        busy = false;
        closeRequested = false;
        status.setForeground(ERROR);
        status.setText("保存失败：" + error.getMessage());
        refreshState();
    }

    private void refreshState() {
        Player player = state.player();
        location.setText(CampusMapPanel.roomName(map.id(player.room())));
        playerName.setText("玩家  " + player.name());
        weight.setText(player.weight() + " / " + player.limit() + " 克");
        load.setMaximum(player.limit());
        load.setValue((int) player.weight());
        setItems(nearby, nearbyItems, player.room().getItems());
        setItems(carried, carriedItems, player.inventory());
        updateControls();
    }

    private void updateControls() {
        campus.updateLocation(state.getCurrentRoom(), !busy);
        input.setEnabled(!busy);
        sizes.setEnabled(!busy);
        nearby.setEnabled(!busy);
        carried.setEnabled(!busy);
        for (JButton button : new JButton[] {look, items, help, quit, send}) {
            button.setEnabled(!busy);
        }
        back.setEnabled(!busy && !state.history().isEmpty());
        take.setEnabled(!busy && nearby.getSelectedValue() != null);
        drop.setEnabled(!busy && carried.getSelectedValue() != null);
        dropAll.setEnabled(!busy && !carriedItems.isEmpty());
        eat.setEnabled(!busy && state.player().inventory().stream().anyMatch(item -> item.capacityBonus() > 0));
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

    private void appendMessages() {
        output.append(new String(messages.toByteArray(), StandardCharsets.UTF_8));
        messages.reset();
        output.setCaretPosition(output.getDocument().getLength());
    }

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

    private static JLabel label(String value, Color foreground) {
        JLabel label = new JLabel(value);
        label.setForeground(foreground);
        return label;
    }

    private static JButton button(String title, boolean primary) {
        JButton button = new JButton(title);
        button.setBackground(primary ? WARM : BUTTON);
        button.setForeground(INK);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                new EmptyBorder(5, 10, 5, 10)));
        return button;
    }

    private static JPanel buttonRow(JButton... buttons) {
        JPanel row = new JPanel(new GridLayout(buttons.length > 2 ? 2 : 1, 0, 6, 6));
        row.setOpaque(false);
        for (JButton button : buttons) {
            row.add(button);
        }
        return row;
    }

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

    private static int closestSize(int size) {
        int closest = GameStore.DEFAULT_FONT_SIZE;
        for (int candidate : new int[] {22, 26, 30, 34, 38}) {
            if (Math.abs(candidate - size) < Math.abs(closest - size)) {
                closest = candidate;
            }
        }
        return closest;
    }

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
