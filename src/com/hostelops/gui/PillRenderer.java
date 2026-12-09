package com.hostelops.gui;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Draws status / priority values as coloured rounded "pills" in a JTable. */
public class PillRenderer extends DefaultTableCellRenderer {

    private Color pillBg = Color.LIGHT_GRAY;

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                   boolean focus, int row, int col) {
        JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, selected, false, row, col);
        String text = value == null ? "" : value.toString();
        Color[] c = Theme.pillColors(text);
        pillBg = c[0];
        l.setForeground(c[1]);
        l.setText(text.replace('_', ' '));
        l.setFont(Theme.SMALL.deriveFont(java.awt.Font.BOLD));
        l.setHorizontalAlignment(SwingConstants.CENTER);
        l.setOpaque(false);
        return l;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = Math.min(getWidth() - 12, g2.getFontMetrics(getFont()).stringWidth(getText()) + 22);
        int x = (getWidth() - w) / 2;
        g2.setColor(pillBg);
        g2.fillRoundRect(x, 7, w, getHeight() - 14, 14, 14);
        g2.dispose();
        super.paintComponent(g);
    }
}
