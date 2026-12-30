import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;

/**
 * The screensaver's control panel: pick which modules run, set the auto-cycle
 * interval, and choose how it spreads across monitors. "Start" saves the
 * settings and hands control to the supplied launch callback.
 */
public final class ConfigDialog extends JFrame {

    private final Config config;
    private final Map<SceneType, JCheckBox> moduleBoxes = new EnumMap<>(SceneType.class);
    private final JCheckBox autoCycle = new JCheckBox("Auto-cycle modules");
    private final JSpinner cycleSeconds =
            new JSpinner(new SpinnerNumberModel(30, 3, 3600, 5));
    private final JCheckBox allScreens = new JCheckBox("Cover all monitors");
    private final JCheckBox sameEverywhere = new JCheckBox("Same module on every screen");

    public ConfigDialog(Config config, Consumer<Config> onStart) {
        this.config = config;

        setTitle("Screensaver — Settings");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        root.setBackground(new Color(24, 26, 32));

        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildBody(), BorderLayout.CENTER);
        root.add(buildButtons(onStart), BorderLayout.SOUTH);

        loadFromConfig();
        wireEnableState();

        setContentPane(root);
        pack();
        setMinimumSize(new Dimension(420, getHeight()));
        setLocationRelativeTo(null);
    }

    private Component buildHeader() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);

        JLabel title = new JLabel("Matrix + After Dark");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        title.setForeground(new Color(120, 230, 150));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        int screens = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getScreenDevices().length;
        JLabel sub = new JLabel(screens + (screens == 1 ? " display detected"
                : " displays detected"));
        sub.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        sub.setForeground(new Color(150, 155, 165));
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        p.add(title);
        p.add(Box.createVerticalStrut(2));
        p.add(sub);
        return p;
    }

    private Component buildBody() {
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        body.add(sectionLabel("Modules"));
        JPanel modules = new JPanel(new GridLayout(0, 2, 8, 4));
        modules.setOpaque(false);
        for (SceneType t : SceneType.values()) {
            JCheckBox cb = new JCheckBox(t.displayName());
            style(cb);
            moduleBoxes.put(t, cb);
            modules.add(cb);
        }
        modules.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(modules);
        body.add(Box.createVerticalStrut(12));

        body.add(sectionLabel("Cycling"));
        style(autoCycle);
        autoCycle.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(autoCycle);
        JPanel cyc = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        cyc.setOpaque(false);
        cyc.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel every = new JLabel("Switch every");
        every.setForeground(new Color(210, 214, 222));
        cyc.add(every);
        cyc.add(cycleSeconds);
        JLabel secs = new JLabel("seconds");
        secs.setForeground(new Color(210, 214, 222));
        cyc.add(secs);
        body.add(cyc);
        body.add(Box.createVerticalStrut(12));

        body.add(sectionLabel("Displays"));
        style(allScreens);
        style(sameEverywhere);
        allScreens.setAlignmentX(Component.LEFT_ALIGNMENT);
        sameEverywhere.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(allScreens);
        body.add(sameEverywhere);

        return body;
    }

    private Component buildButtons(Consumer<Config> onStart) {
        JPanel p = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        p.setOpaque(false);

        JButton quit = new JButton("Quit");
        quit.addActionListener(e -> System.exit(0));

        JButton save = new JButton("Save");
        save.addActionListener(e -> { applyToConfig(); config.save(); });

        JButton start = new JButton("Start ▶");
        start.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        start.addActionListener(e -> {
            applyToConfig();
            config.save();
            dispose();
            onStart.accept(config);
        });
        getRootPane().setDefaultButton(start);

        p.add(quit);
        p.add(save);
        p.add(start);
        return p;
    }

    private JLabel sectionLabel(String text) {
        JLabel l = new JLabel(text.toUpperCase());
        l.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        l.setForeground(new Color(120, 128, 140));
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private void style(JCheckBox cb) {
        cb.setOpaque(false);
        cb.setForeground(new Color(225, 228, 234));
        cb.setFocusPainted(false);
    }

    private void wireEnableState() {
        Runnable sync = () -> {
            boolean cyc = autoCycle.isSelected();
            cycleSeconds.setEnabled(cyc);
            // "Same everywhere" only matters when covering multiple screens.
            int screens = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getScreenDevices().length;
            sameEverywhere.setEnabled(allScreens.isSelected() && screens > 1);
        };
        autoCycle.addActionListener(e -> sync.run());
        allScreens.addActionListener(e -> sync.run());
        sync.run();
    }

    private void loadFromConfig() {
        for (Map.Entry<SceneType, JCheckBox> e : moduleBoxes.entrySet()) {
            e.getValue().setSelected(config.isEnabled(e.getKey()));
        }
        autoCycle.setSelected(config.isAutoCycle());
        cycleSeconds.setValue(config.getCycleSeconds());
        allScreens.setSelected(config.isAllScreens());
        sameEverywhere.setSelected(config.isSameSceneEverywhere());
    }

    private void applyToConfig() {
        for (Map.Entry<SceneType, JCheckBox> e : moduleBoxes.entrySet()) {
            config.setEnabled(e.getKey(), e.getValue().isSelected());
        }
        config.setAutoCycle(autoCycle.isSelected());
        config.setCycleSeconds((Integer) cycleSeconds.getValue());
        config.setAllScreens(allScreens.isSelected());
        config.setSameSceneEverywhere(sameEverywhere.isSelected());
    }
}
