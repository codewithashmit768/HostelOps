package com.hostelops.gui;

import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;

/** Horizontal bar chart drawn with Java2D (no chart library). */
public class BarChartPanel extends JPanel {

    private Map<String, Integer> data = new LinkedHashMap<>();

    public BarChartPanel() {
        setBackground(Theme.CARD);
        setPreferredSize(new Dimension(380, 260));
    }

    public void setData(Map<String, Integer> data) {
        this.data = data;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(Theme.SMALL);
        FontMetrics fm = g2.getFontMetrics();

        if (data.isEmpty()) {
            g2.setColor(Theme.MUTED);
            g2.drawString("No data yet", 10, 20);
            g2.dispose();
            return;
        }
        int max = data.values().stream().mapToInt(Integer::intValue).max().orElse(1);
        int labelW = 110;
        int barArea = getWidth() - labelW - 40;
        int rowH = Math.min(28, (getHeight() - 10) / data.size());
        int y = 6;
        for (Map.Entry<String, Integer> e : data.entrySet()) {
            String label = e.getKey().replace('_', ' ');
            label = label.charAt(0) + label.substring(1).toLowerCase();
            int w = max == 0 ? 0 : (int) (barArea * (e.getValue() / (double) max));
            g2.setColor(Theme.TEXT);
            g2.drawString(label, 4, y + rowH / 2 + fm.getAscent() / 2 - 2);
            g2.setColor(Theme.PRIMARY_SOFT);
            g2.fillRoundRect(labelW, y + 4, barArea, rowH - 10, 8, 8);
            g2.setColor(Theme.PRIMARY);
            g2.fillRoundRect(labelW, y + 4, Math.max(w, 4), rowH - 10, 8, 8);
            g2.setColor(Theme.TEXT);
            g2.drawString(String.valueOf(e.getValue()), labelW + barArea + 8, y + rowH / 2 + fm.getAscent() / 2 - 2);
            y += rowH;
        }
        g2.dispose();
    }
}
