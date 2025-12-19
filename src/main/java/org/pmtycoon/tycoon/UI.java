package org.pmtycoon.tycoon;

import javax.swing.*;
import java.awt.*;
//import java.io.BufferedReader;
//import java.io.FileNotFoundException;
//import java.io.FileReader;
//import java.io.IOException;
import java.text.DecimalFormat;
import javax.swing.border.EmptyBorder;
import java.util.ArrayList;
import java.util.List;
import java.awt.event.ItemEvent;

// Handles the data for the market
public class UI {
    private JFrame parent;
    private Engine engine;
    // Price Graph
    private PriceGraph priceGraph;
    private static final Dimension PG_DIM = new Dimension(800, 400);

    // Nav Panel
    private NavPanel navPanel;
    private MarketTitlePanel marketTitlePanel;

    // Action Controller
    private ActionController actionController;

    // Data Viewer
    private DataViewer dataViewer;

    // News feed
    private NewsFeedPanel newsFeedPanel;

    // Graph action wrapper
    private JPanel graphNewsPanel;
    private JPanel mainPanel;

    // format
    private final DecimalFormat moneyFormat = new DecimalFormat("$#, ##0.00");
    private final DecimalFormat percentFormat = new DecimalFormat("##.##%");

    // consts
    private static final Color DARK_GREEN = new Color(0, 100, 0);
    private static final int DELAY_MS = 250; // speed at which game is played
    private static final String INSTRUCTIONS_TEXT = """
        This game is a simple simulator of a prediction market,
        where you can buy/sell binary YES and NO contracts.

        Instructions:
        1. Select the market you want to play on
        2. Click 'Start' to start the game
        3. Monitor the news feed. If a new event happens, you will have to react quickly. 
        Note that prices will change at random times relative to when news drops.
        4. If you want to save your game state, just click save and it will automatically save.
        When you run the game again, it will show up as one of the options.
        Note that you need to actually click "Load Game", not just switch the option.
        5. If you want to restart from the start of the simulation, click restart.
        """;

    public UI(Engine engine, JFrame parent) {
        this.parent = parent;
        this.engine = engine;

        priceGraph = new PriceGraph();
        priceGraph.setPreferredSize(PG_DIM);

        actionController = new ActionController();
        dataViewer = new DataViewer(
                new ValueViewer(),
                new PositionsViewer("YES"),
                new PositionsViewer("NO")
        );

        navPanel = new NavPanel(this.parent);
        newsFeedPanel = new NewsFeedPanel();

        graphNewsPanel = new JPanel();
        graphNewsPanel.setLayout(new BoxLayout(graphNewsPanel, BoxLayout.X_AXIS));
        graphNewsPanel.add(priceGraph);
        graphNewsPanel.add(newsFeedPanel);

        marketTitlePanel = new MarketTitlePanel();

        mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.add(marketTitlePanel);
        mainPanel.add(graphNewsPanel);
        mainPanel.add(actionController);
    }

    public NavPanel getNavPanel() {
        return navPanel;
    }

    public DataViewer getDataViewer() {
        return dataViewer;
    }

    public JPanel getMainPanel() {
        return mainPanel;
    }

    public void uiUpdate() {
        marketTitlePanel.updateTitle();
        dataViewer.update();
        newsFeedPanel.clearFeed();
        priceGraph.reset();

        mainPanel.revalidate();
        mainPanel.repaint();
    }

    // ============================== END OF UI ==============================

    // ---------- Market Title Panel -----------
    public class MarketTitlePanel extends JPanel {
        private final JLabel marketTitle;

        public MarketTitlePanel() {
            marketTitle = new JLabel(engine.getCurMarketQuestion());
            marketTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
            add(marketTitle);
        }

        public void updateTitle() {
            marketTitle.setText(engine.getCurMarketQuestion());
        }
    }

    // ---------- Game Settings Class ----------
    public class NavPanel extends JPanel {
        private final JButton startButton;
        private final JButton restartButton;
        private final JButton instructionsButton;
        private final JButton pauseButton;
        private final JPanel gameRunWrapper;

        // save / load state
        private final JButton saveStateButton;
        private final JButton loadStateButton;
        private final JLabel selectSnapshotLabel;
        private final JPanel loadStateWrapper;
        private final JComboBox selectSnapshot;
        private List<String> snapshotOptions;
        private String selectedSnapshot;

        // Select market
        private final List<String> marketOptions;
        private final JPanel selectMarketWrapper;
        private final JLabel selectMarketLabel;
        private final JComboBox selectMarket;

        private JFrame parent;

        private final String instructionsMessagePath = "./files/instructions.txt";
        private String instructionsMessage;

        private javax.swing.Timer gameTimer;

        private boolean resolveFlip;

        public NavPanel(JFrame parent) {
            this.resolveFlip = false;
            this.parent = parent;

            setLayout(new FlowLayout());

            instructionsButton = new JButton("Instructions");
            instructionsButton.addActionListener(e -> showInstructions());
            add(instructionsButton);

            loadInstructionsMessage();

            startButton = new JButton("Start");
            startButton.addActionListener(e -> startMarket());
            restartButton = new JButton("Reset");
            restartButton.addActionListener(e -> resetMarket());
            pauseButton = new JButton("Pause");
            pauseButton.addActionListener(e -> togglePause());

            gameRunWrapper = new JPanel();
            gameRunWrapper.setLayout(new BoxLayout(gameRunWrapper, BoxLayout.Y_AXIS));
            gameRunWrapper.add(startButton);
            gameRunWrapper.add(pauseButton);
            gameRunWrapper.add(restartButton);
            add(gameRunWrapper);

            // selection
            selectMarketLabel = new JLabel("Select Market");
            selectMarketLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            selectMarketWrapper = new JPanel();
            selectMarketWrapper.setLayout(new BoxLayout(selectMarketWrapper, BoxLayout.Y_AXIS));
            selectMarketWrapper.add(selectMarketLabel);

            marketOptions = engine.getMarketNames();
            selectMarket = new JComboBox(marketOptions.toArray());
            selectMarket.addItemListener(e -> updateActiveMarket(e));
            selectMarketWrapper.add(selectMarket);

            add(selectMarketWrapper);

            saveStateButton = new JButton("Save Game");
            saveStateButton.addActionListener(e -> saveState());
            add(saveStateButton);

            snapshotOptions = engine.getAvailableSnapshots();
            selectSnapshotLabel = new JLabel("Select Snapshot");
            selectSnapshotLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            selectSnapshot = new JComboBox(parseSnapshots(snapshotOptions));
            selectSnapshot.addItemListener(e -> loadSnapshot(e));
            loadStateWrapper = new JPanel();

            loadStateButton = new JButton("Load Game");
            loadStateButton.addActionListener(e -> loadState());

            loadStateWrapper.setLayout(new BoxLayout(loadStateWrapper, BoxLayout.X_AXIS));
            loadStateWrapper.add(loadStateButton);
            loadStateWrapper.add(selectSnapshot);
            add(loadStateWrapper);

            if (snapshotOptions != null && !snapshotOptions.isEmpty()) {
                selectedSnapshot = snapshotOptions.get(selectSnapshot.getSelectedIndex());
            }
        }

        private static String[] parseSnapshots(List<String> snaps) {
            List<String> parsed = new ArrayList<>();
            for (String snap : snaps) {
                String parsedSnap = snap.split("@")[1].split(".txt")[0];
                parsed.add(parsedSnap);
            }

            return parsed.toArray(new String[0]);
        }

        public void loadSnapshot(ItemEvent e) {
            if (e.getSource() == selectSnapshot) {
                selectedSnapshot = snapshotOptions.get(selectSnapshot.getSelectedIndex());
                gameTimer = null;
            }
        }

        public void saveState() {
            engine.saveSnapshot();

        }

        public void loadState() {
            if (snapshotOptions == null || snapshotOptions.isEmpty()) {
                return;
            }
            if (gameTimer != null && gameTimer.isRunning()) {
                gameTimer.stop();
                pauseButton.setText("Pause");
            }
            engine.loadSnapshot(selectedSnapshot); // already in correct format since taken from
                                                   // options, not parsed options
            uiUpdate();
        }

        public void loadInstructionsMessage() {
            instructionsMessage = INSTRUCTIONS_TEXT;
            // try {
            // BufferedReader reader = new BufferedReader(new
            // FileReader(instructionsMessagePath));
            // instructionsMessage = "";
            // String line;
            // while ((line = reader.readLine()) != null) {
            // instructionsMessage += line + "\n";
            // }
            // } catch (IOException e) {
            // System.err.println("Error reading file: " + e.getMessage());
            // }
        }

        public void showInstructions() {
            JOptionPane.showMessageDialog(
                    parent, instructionsMessage, "Instructions", JOptionPane.INFORMATION_MESSAGE
            );
        }

        public void updateActiveMarket(ItemEvent e) {
            if (e.getSource() == selectMarket) {
                engine.setActiveMarket(selectMarket.getSelectedIndex()); // assumes index of items
                                                                         // follows market id
                uiUpdate();
                resolveFlip = false;
            }
        }

        public void resetMarket() {
            if (gameTimer != null && gameTimer.isRunning()) {
                gameTimer.stop();
                pauseButton.setText("Pause");
            }

            engine.reset();
            priceGraph.reset();
            dataViewer.update();
            newsFeedPanel.clearFeed();
            resolveFlip = false;
        }

        /**
         * THIS IS THE CORE GAME LOOP.
         */
        public void startMarket() {
            if (gameTimer == null) {
                gameTimer = new javax.swing.Timer(DELAY_MS, e -> {
                    double price = engine.getCurMarketPrice("YES");
                    priceGraph.addPrice(price);
                    String news = engine.getCurMarketNews();
                    if (news != null) {
                        newsFeedPanel.addNewEvent(news);
                    }

                    engine.curMarketStep();
                    dataViewer.update();

                    if (resolveFlip) {
                        gameTimer.stop();
                    }
                    if (engine.curMarketIsResolved()) {
                        resolveFlip = true;
                    }
                });
            }
            if (!gameTimer.isRunning()) {
                gameTimer.start();
                pauseButton.setText("Pause");
            }
        }

        private void togglePause() {
            if (gameTimer == null) {
                return;
            }

            if (gameTimer.isRunning()) {
                gameTimer.stop();
                pauseButton.setText("Resume");
            } else {
                gameTimer.start();
                pauseButton.setText("Pause");
            }
        }

    }

    // ---------- News Feed Class ----------
    public class NewsFeedPanel extends JPanel {
        private DefaultListModel<String> listModel;
        private JList<String> newsList;

        private final Color normalBg;
        private final Color flashBg = new Color(255, 245, 200);
        private Timer flashTimer;
        private int flashTicks = 0;

        public NewsFeedPanel() {
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(10, 10, 10, 10));

            JLabel titleLabel = new JLabel("Market News");
            titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
            titleLabel.setBorder(new EmptyBorder(0, 0, 10, 0)); // buffer
            add(titleLabel, BorderLayout.NORTH);

            // use jlist instead of normal list
            listModel = new DefaultListModel<>();

            newsList = new JList<>(listModel) {
                @Override
                public boolean getScrollableTracksViewportWidth() {
                    return true;
                }
            };
            newsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            newsList.setLayoutOrientation(JList.VERTICAL);
            newsList.setVisibleRowCount(-1);

            // styling
            newsList.setFont(new Font("SansSerif", Font.PLAIN, 12));
            newsList.setFixedCellHeight(-1);

            // custom rendered so text is wrapped
            newsList.setCellRenderer(new ListCellRenderer<String>() {
                @Override
                public Component getListCellRendererComponent(
                        JList<? extends String> list,
                        String value,
                        int index,
                        boolean isSelected,
                        boolean cellHasFocus
                ) {
                    JTextArea textArea = new JTextArea();
                    textArea.setLineWrap(true);
                    textArea.setWrapStyleWord(true);
                    textArea.setOpaque(true);
                    textArea.setBorder(new EmptyBorder(2, 2, 2, 2));
                    textArea.setFont(list.getFont());
                    textArea.setText(value);

                    if (isSelected) {
                        textArea.setBackground(list.getSelectionBackground());
                        textArea.setForeground(list.getSelectionForeground());
                    } else {
                        textArea.setBackground(list.getBackground());
                        textArea.setForeground(list.getForeground());
                    }

                    int width = list.getWidth();
                    if (width > 0) {
                        textArea.setSize(width, Short.MAX_VALUE); // this forces the wrap
                    }
                    Dimension pref = textArea.getPreferredSize();
                    textArea.setPreferredSize(pref);

                    return textArea;
                }
            });

            // wrap --> scroll
            JScrollPane listScroller = new JScrollPane(newsList);
            listScroller.setPreferredSize(new Dimension(250, 80));
            add(listScroller, BorderLayout.CENTER);

            newsList.addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override
                public void componentResized(java.awt.event.ComponentEvent e) {
                    newsList.revalidate();
                    newsList.repaint();
                }
            });

            // original
            normalBg = newsList.getBackground();
        }

        public void addNewEvent(String headline) {
            listModel.add(0, "> " + headline);
            triggerFlash();
        }

        public void clearFeed() {
            listModel.clear();
        }

        private void triggerFlash() {
            if (flashTimer != null && flashTimer.isRunning()) {
                flashTimer.stop();
                newsList.setBackground(normalBg);
            }

            flashTicks = 0;

            flashTimer = new Timer(200, e -> {
                if (flashTicks % 2 == 0) {
                    newsList.setBackground(flashBg);
                } else {
                    newsList.setBackground(normalBg);
                }

                flashTicks++;

                if (flashTicks >= 8) {
                    newsList.setBackground(normalBg);
                    flashTimer.stop();
                }
            });

            flashTimer.setInitialDelay(0);
            flashTimer.start();
        }
    }

    // ---------- Value Viewer Class ----------
    public class ValueViewer extends JPanel {
        private final JLabel cashValueLabel;
        private final JLabel unrealizedValueLabel;
        private final JLabel totalValueLabel;

        public ValueViewer() {
            setBorder(BorderFactory.createTitledBorder("Portfolio Value"));
            setLayout(new GridLayout(3, 2, 10, 5));

            add(new JLabel("Cash:"));
            cashValueLabel = new JLabel();
            add(cashValueLabel);

            add(new JLabel("Positions:"));
            unrealizedValueLabel = new JLabel();
            add(unrealizedValueLabel);

            add(new JLabel("Total:"));
            totalValueLabel = new JLabel();
            add(totalValueLabel);
        }

        public void updateData() {
            double cash = engine.getCash();
            double unrealized = engine.getUnrealizedAssetsValue();
            double total = engine.getTotalValue();

            cashValueLabel.setText(moneyFormat.format(cash));
            unrealizedValueLabel.setText(moneyFormat.format(unrealized));
            totalValueLabel.setText(
                    moneyFormat.format(total) + " ("
                            + percentFormat.format((total - 1000.0) / 1000.0) + ")"
            );
            if (total > 1000.0) {
                totalValueLabel.setForeground(DARK_GREEN);
            } else if (total < 1000.0) {
                totalValueLabel.setForeground(Color.RED);
            } else {
                totalValueLabel.setForeground(Color.DARK_GRAY);
            }

            revalidate();
            repaint();
        }

    }

    // ---------- PositionsViewer Class ----------
    public class PositionsViewer extends JPanel {
        private final String positionType;
        private final JLabel sharesQuantityLabel;
        private final JLabel sharesAvgPriceLabel;
        private final JLabel sharesCurPriceLabel;
        private final JLabel sharesUnrealizedReturnLabel;

        private String formatUR(double[] ur) {
            return moneyFormat.format(ur[0]) + " (" + percentFormat.format(ur[1]) + ")";
        }

        public PositionsViewer(String positionType) {
            this.positionType = positionType;

            setBorder(BorderFactory.createTitledBorder(this.positionType + " Positions"));
            setLayout(new GridLayout(4, 2, 5, 5));

            add(new JLabel(this.positionType + " Shares:"));
            sharesQuantityLabel = new JLabel();
            add(sharesQuantityLabel);

            add(new JLabel("Avg Price:"));
            sharesAvgPriceLabel = new JLabel();
            add(sharesAvgPriceLabel);

            add(new JLabel("Cur Price:"));
            sharesCurPriceLabel = new JLabel();
            add(sharesCurPriceLabel);

            add(new JLabel("Return:"));
            sharesUnrealizedReturnLabel = new JLabel();
            add(sharesUnrealizedReturnLabel);

        }

        public void updateData() {
            int numShares = engine.getCurMarketShares(positionType);
            double avgPrice = engine.getCurMarketAvgPrice(positionType);
            double curPrice = engine.getCurMarketPrice(positionType);
            double[] unrealizedReturn = engine.getCurMarketUnrealizedReturn(positionType);

            sharesQuantityLabel.setText(Integer.toString(numShares));
            sharesAvgPriceLabel.setText(moneyFormat.format(avgPrice));
            sharesCurPriceLabel.setText(moneyFormat.format(curPrice));
            sharesUnrealizedReturnLabel.setText(formatUR(unrealizedReturn));

            if (unrealizedReturn[0] < 0) {
                sharesUnrealizedReturnLabel.setForeground(Color.RED);
            } else if (unrealizedReturn[0] > 0) {
                sharesUnrealizedReturnLabel.setForeground(DARK_GREEN);
            } else {
                sharesUnrealizedReturnLabel.setForeground(Color.DARK_GRAY);
            }
        }

    }

    // ---------- DataViewer Class ----------
    // Wraps value viewer and position viewer
    public class DataViewer extends JPanel {
        private final ValueViewer valueViewer;
        private final PositionsViewer yesPositionsViewer;
        private final PositionsViewer noPositionsViewer;

        public DataViewer(
                ValueViewer valueViewer,
                PositionsViewer yesPositionsViewer,
                PositionsViewer noPositionsViewer
        ) {
            this.valueViewer = valueViewer;
            this.yesPositionsViewer = yesPositionsViewer;
            this.noPositionsViewer = noPositionsViewer;

            setBorder(BorderFactory.createRaisedBevelBorder());
            setLayout(new GridLayout(1, 3, 10, 5));

            add(this.valueViewer);
            add(this.yesPositionsViewer);
            add(this.noPositionsViewer);
        }

        public void update() {
            valueViewer.updateData();
            yesPositionsViewer.updateData();
            noPositionsViewer.updateData();
        }
    }

    public class ActionController extends JPanel {
        private final JButton buyYesButton;
        private final JButton buyNoButton;
        private final JButton sellYesButton;
        private final JButton sellNoButton;

        public ActionController() {
            setLayout(new FlowLayout());

            buyYesButton = new JButton("Buy YES");
            buyYesButton.addActionListener(e -> buyYesHandler());
            add(buyYesButton);

            sellYesButton = new JButton("Sell YES");
            sellYesButton.addActionListener(e -> sellYesHandler());
            add(sellYesButton);

            buyNoButton = new JButton("Buy NO");
            buyNoButton.addActionListener(e -> buyNoHandler());
            add(buyNoButton);

            sellNoButton = new JButton("Sell NO");
            sellNoButton.addActionListener(e -> sellNoHandler());
            add(sellNoButton);
        }

        public void buyYesHandler() {
            engine.placeMarketBuyOrder(engine.getCurMarketId(), 1, "YES");
            dataViewer.update();
        }

        public void buyNoHandler() {
            engine.placeMarketBuyOrder(engine.getCurMarketId(), 1, "NO");
            dataViewer.update();
        }

        public void sellYesHandler() {
            engine.placeMarketSellOrder(engine.getCurMarketId(), 1, "YES");
            dataViewer.update();

        }

        public void sellNoHandler() {
            engine.placeMarketSellOrder(engine.getCurMarketId(), 1, "NO");
            dataViewer.update();
        }
    }
}
