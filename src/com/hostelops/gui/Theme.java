package com.hostelops.gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;

/** Shared colours, fonts and small widget factories (same palette as the website). */
public final class Theme {

    public static final Color SIDEBAR = new Color(0x1E1537);
    public static final Color SIDEBAR_ACTIVE = new Color(0x6D4AFF);
    public static final Color PRIMARY = new Color(0x6D4AFF);
    public static final Color PRIMARY_SOFT = new Color(0xEFEBFF);
    public static final Color BG = new Color(0xF6F5FB);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(0xE6E3F0);
    public static final Color TEXT = new Color(0x1F1A33);
    public static final Color MUTED = new Color(0x7A7590);

    public static final Color GREEN = new Color(0x1F9D63);
    public static final Color GREEN_SOFT = new Color(0xE3F6EC);
    public static final Color AMBER = new Color(0xB7791F);
    public static final Color AMBER_SOFT = new Color(0xFFF4DE);
    public static final Color RED = new Color(0xD64545);
    public static final Color RED_SOFT = new Color(0xFDE8E8);
    public static final Color BLUE = new Color(0x2F6FDE);
    public static final Color BLUE_SOFT = new Color(0xE6EFFD);

    public static final Font TITLE = new Font("SansSerif", Font.BOLD, 20);
    public static final Font H2 = new Font("SansSerif", Font.BOLD, 15);
    public static final Font BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font SMALL = new Font("SansSerif", Font.PLAIN, 11);
    public static final Font BIG_NUMBER = new Font("SansSerif", Font.BOLD, 26);

    private Theme() {
    }

    public static JButton primaryButton(String text) {
        return button(text, PRIMARY, Color.WHITE);
    }

    public static JButton secondaryButton(String text) {
        return button(text, PRIMARY_SOFT, PRIMARY);
    }

    public static JButton dangerButton(String text) {
        return button(text, RED_SOFT, RED);
    }

    private static JButton button(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setFont(BODY.deriveFont(Font.BOLD));
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        return b;
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(TITLE);
        l.setForeground(TEXT);
        return l;
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(14, 16, 14, 16));
    }

    public static void styleTable(JTable table) {
        table.setFont(BODY);
        table.setRowHeight(34);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER);
        table.setSelectionBackground(PRIMARY_SOFT);
        table.setSelectionForeground(TEXT);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        JTableHeader h = table.getTableHeader();
        h.setFont(SMALL.deriveFont(Font.BOLD));
        h.setBackground(BG);
        h.setForeground(MUTED);
        h.setPreferredSize(new Dimension(h.getPreferredSize().width, 32));
    }

    /** Background/foreground pair for a status or priority value. */
    public static Color[] pillColors(String value) {
        return switch (value) {
            case "URGENT", "REJECTED", "CANCELLED" -> new Color[]{RED_SOFT, RED};
            case "HIGH", "ASSIGNED", "PICKED_UP" -> new Color[]{AMBER_SOFT, AMBER};
            case "OPEN", "BOOKED", "MEDIUM" -> new Color[]{BLUE_SOFT, BLUE};
            case "IN_PROGRESS" -> new Color[]{PRIMARY_SOFT, PRIMARY};
            case "RESOLVED", "CLOSED", "LOW", "DELIVERED", "COMPLETED" -> new Color[]{GREEN_SOFT, GREEN};
            default -> new Color[]{new Color(0xF0EFF5), MUTED};
        };
    }
}
