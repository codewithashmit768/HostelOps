package com.hostelops.gui;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Rounded card with a label and a big number (custom painting). */
public class StatCard extends JPanel {

    private final JLabel value = new JLabel("0");
    private final Color accent;

    public StatCard(String label, Color accent) {
        this.accent = accent;
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setPreferredSize(new Dimension(160, 88));

        JLabel name = new JLabel(label);
        name.setFont(Theme.SMALL);
        name.setForeground(Theme.MUTED);
        value.setFont(Theme.BIG_NUMBER);
        value.setForeground(Theme.TEXT);
        add(name);
        add(value);
    }

    public void setValue(Object v) {
        value.setText(String.valueOf(v));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Theme.CARD);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
        g2.setColor(Theme.BORDER);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
        g2.setColor(accent);
        g2.fillRoundRect(0, 12, 4, getHeight() - 24, 4, 4);
        g2.dispose();
        super.paintComponent(g);
    }
}
