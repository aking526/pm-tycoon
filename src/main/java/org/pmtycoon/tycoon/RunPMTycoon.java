package org.pmtycoon.tycoon;

import java.awt.*;
import javax.swing.*;

// Code adapted from RunMushroomOfDoom.java
public class RunPMTycoon implements Runnable {
    static final String TOP_LEVEL_NAME = "Prediction Market Tycoon";
    static final int X_OFFSET = 500;
    static final int Y_OFFSET = 500;

    static final int WIDTH = 1000;
    static final int HEIGHT = 1000;

    public void run() {
        // Graphics setup
        final JFrame frame = new JFrame(TOP_LEVEL_NAME);
        frame.setLocation(X_OFFSET, Y_OFFSET);

        // init
        Engine engine = new Engine();
        UI ui = new UI(engine, frame);

        // add components to frame
        frame.add(ui.getNavPanel(), BorderLayout.NORTH);
        frame.add(ui.getDataViewer(), BorderLayout.SOUTH);
        frame.add(ui.getMainPanel(), BorderLayout.CENTER);

        frame.setPreferredSize(new Dimension(WIDTH, HEIGHT));
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);
    }
}
