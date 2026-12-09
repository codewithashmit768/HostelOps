package com.hostelops.gui;

import com.hostelops.HostelApp;
import com.hostelops.exception.HostelException;
import com.hostelops.model.Announcement;
import com.hostelops.model.Complaint;
import com.hostelops.model.ComplaintUpdate;
import com.hostelops.model.LaundryBooking;
import com.hostelops.model.User;
import com.hostelops.model.enums.AnnouncementType;
import com.hostelops.model.enums.Category;
import com.hostelops.model.enums.ComplaintStatus;
import com.hostelops.model.enums.Priority;
import com.hostelops.model.enums.Role;
import com.hostelops.util.ActivityLogger;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Swing desktop console for the warden. Uses the same services (and the
 * same MySQL database) as the website, so a complaint raised on the
 * website appears here within seconds.
 */
public class WardenConsole extends JFrame {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd MMM, hh:mm a");
    private static final String ALL = "All";

    private final HostelApp app;
    private final User warden;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, JButton> nav = new LinkedHashMap<>();
    private final JLabel statusBar = new JLabel(" ");

    // dashboard widgets
    private final StatCard cTotal = new StatCard("Total complaints", Theme.PRIMARY);
    private final StatCard cPending = new StatCard("Pending", Theme.BLUE);
    private final StatCard cEscalated = new StatCard("Escalated", Theme.RED);
    private final StatCard cOverdue = new StatCard("Overdue", Theme.AMBER);
    private final StatCard cResolved = new StatCard("Resolved / closed", Theme.GREEN);
    private final StatCard cRating = new StatCard("Avg rating", Theme.AMBER);
    private final BarChartPanel chart = new BarChartPanel();
    private final DefaultListModel<String> activity = new DefaultListModel<>();

    // tables (each keeps the objects shown, so a selected row maps to an object)
    private final ReadOnlyModel complaintModel = new ReadOnlyModel("ID", "Title", "Room", "Student", "Category",
            "Priority", "Status", "Assigned to", "Raised");
    private final JTable complaintTable = new JTable(complaintModel);
    private List<Complaint> complaintRows = new ArrayList<>();
    private final JComboBox<String> statusFilter = new JComboBox<>();
    private final JComboBox<String> categoryFilter = new JComboBox<>();
    private final JTextField search = new JTextField(14);

    private final ReadOnlyModel queueModel = new ReadOnlyModel("#", "ID", "Title", "Room", "Priority", "Status",
            "Due by", "Escalated");
    private final JTable queueTable = new JTable(queueModel);
    private List<Complaint> queueRows = new ArrayList<>();

    private final ReadOnlyModel annModel = new ReadOnlyModel("ID", "Title", "Type", "Pinned", "Posted");
    private final JTable annTable = new JTable(annModel);
    private List<Announcement> annRows = new ArrayList<>();

    private final ReadOnlyModel laundryModel = new ReadOnlyModel("ID", "Date", "Slot", "Student", "Room",
            "Service", "Status");
    private final JTable laundryTable = new JTable(laundryModel);
    private List<LaundryBooking> laundryRows = new ArrayList<>();

    private final ReadOnlyModel staffModel = new ReadOnlyModel("ID", "Name", "Specialisation", "Phone",
            "Active tasks", "Completed", "Avg rating");
    private final JTable staffTable = new JTable(staffModel);

    /** Table model whose cells cannot be edited by double-click. */
    private static class ReadOnlyModel extends DefaultTableModel {
        ReadOnlyModel(String... columns) {
            super(columns, 0);
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    }

    /** Everything one refresh loads, built off the Swing thread. */
    private record Snapshot(Map<String, Object> stats, List<Complaint> complaints, List<Complaint> queue,
                            List<Announcement> announcements, List<LaundryBooking> laundry,
                            List<String> log) { }

    // =================================================================

    public static void launch(HostelApp app, boolean exitOnClose) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
                // default look and feel is fine
            }
            User user = new LoginDialog(app).showAndWait();
            if (user == null) {
                if (exitOnClose) {
                    System.exit(0);
                }
                return;
            }
            new WardenConsole(app, user, exitOnClose).setVisible(true);
        });
    }

    public WardenConsole(HostelApp app, User warden, boolean exitOnClose) {
        super("HostelOps - Warden Console");
        this.app = app;
        this.warden = warden;
        setDefaultCloseOperation(exitOnClose ? EXIT_ON_CLOSE : DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 720));
        setLayout(new BorderLayout());

        add(buildSidebar(), BorderLayout.WEST);
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.BG);
        main.add(buildTopBar(), BorderLayout.NORTH);
        content.setBackground(Theme.BG);
        content.add(buildDashboard(), "Dashboard");
        content.add(buildComplaints(), "Complaints");
        content.add(buildQueue(), "Priority queue");
        content.add(buildLaundry(), "Laundry");
        content.add(buildAnnouncements(), "Announcements");
        content.add(buildStaff(), "Staff");
        main.add(content, BorderLayout.CENTER);
        statusBar.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));
        statusBar.setFont(Theme.SMALL);
        statusBar.setForeground(Theme.MUTED);
        main.add(statusBar, BorderLayout.SOUTH);
        add(main, BorderLayout.CENTER);

        show("Dashboard");
        refresh();
        // auto refresh so changes made on the website show up here too
        new Timer(15_000, e -> refresh()).start();
        pack();
        setLocationRelativeTo(null);
    }

    // =================================================================  layout

    private JComponent buildSidebar() {
        JPanel side = new JPanel();
        side.setBackground(Theme.SIDEBAR);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setPreferredSize(new Dimension(210, 0));
        side.setBorder(BorderFactory.createEmptyBorder(22, 14, 18, 14));

        JLabel brand = new JLabel("HostelOps");
        brand.setFont(new Font("SansSerif", Font.BOLD, 22));
        brand.setForeground(Color.WHITE);
        brand.setAlignmentX(LEFT_ALIGNMENT);
        side.add(brand);
        JLabel tag = new JLabel("Warden console");
        tag.setForeground(new Color(0xA79CD6));
        tag.setFont(Theme.SMALL);
        side.add(tag);
        side.add(Box.createVerticalStrut(26));

        for (String name : List.of("Dashboard", "Complaints", "Priority queue", "Laundry", "Announcements", "Staff")) {
            JButton b = new JButton(name);
            b.setAlignmentX(LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            b.setHorizontalAlignment(JButton.LEFT);
            b.setFont(Theme.BODY.deriveFont(Font.BOLD));
            b.setForeground(new Color(0xD8D2F0));
            b.setBackground(Theme.SIDEBAR);
            b.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
            b.setFocusPainted(false);
            b.setOpaque(true);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addActionListener(e -> show(name));
            nav.put(name, b);
            side.add(b);
            side.add(Box.createVerticalStrut(4));
        }
        side.add(Box.createVerticalGlue());
        JLabel who = new JLabel("<html><b>" + warden.getName() + "</b><br>" + warden.getEmail() + "</html>");
        who.setForeground(new Color(0xD8D2F0));
        who.setFont(Theme.SMALL);
        side.add(who);
        return side;
    }

    private JComponent buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(12, 20, 12, 20)));
        JLabel storage = new JLabel("Storage: " + app.dao().describe());
        storage.setFont(Theme.SMALL);
        storage.setForeground(Theme.MUTED);
        bar.add(storage, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton escalate = Theme.secondaryButton("Run escalation check");
        escalate.addActionListener(e -> {
            int n = app.escalation().checkNow();
            info(n == 0 ? "No overdue complaints right now." : n + " complaint(s) escalated.");
            refresh();
        });
        JButton reload = Theme.primaryButton("Refresh");
        reload.addActionListener(e -> refresh());
        actions.add(escalate);
        actions.add(reload);
        bar.add(actions, BorderLayout.EAST);
        return bar;
    }

    private JPanel page(String title, JComponent toolbar, JComponent body) {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBackground(Theme.BG);
        p.setBorder(BorderFactory.createEmptyBorder(20, 22, 12, 22));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Theme.title(title), BorderLayout.WEST);
        if (toolbar != null) {
            head.add(toolbar, BorderLayout.EAST);
        }
        p.add(head, BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    private JScrollPane tableScroll(JTable t) {
        Theme.styleTable(t);
        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    private JPanel card(String title, JComponent body) {
        JPanel c = new JPanel(new BorderLayout(0, 10));
        c.setBackground(Theme.CARD);
        c.setBorder(Theme.cardBorder());
        JLabel l = new JLabel(title);
        l.setFont(Theme.H2);
        c.add(l, BorderLayout.NORTH);
        c.add(body, BorderLayout.CENTER);
        return c;
    }

    // ----------------------------------------------------------------- dashboard

    private JComponent buildDashboard() {
        JPanel stats = new JPanel(new GridLayout(1, 6, 12, 0));
        stats.setOpaque(false);
        for (StatCard c : List.of(cTotal, cPending, cEscalated, cOverdue, cResolved, cRating)) {
            stats.add(c);
        }
        JList<String> log = new JList<>(activity);
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        JScrollPane logScroll = new JScrollPane(log);
        logScroll.setBorder(null);

        JPanel lower = new JPanel(new GridLayout(1, 2, 14, 0));
        lower.setOpaque(false);
        lower.add(card("Complaints by category", chart));
        lower.add(card("Recent activity (logs/activity.log)", logScroll));

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(stats, BorderLayout.NORTH);
        body.add(lower, BorderLayout.CENTER);
        return page("Dashboard", null, body);
    }

    // ----------------------------------------------------------------- complaints

    private JComponent buildComplaints() {
        statusFilter.addItem(ALL);
        for (ComplaintStatus s : ComplaintStatus.values()) {
            statusFilter.addItem(s.name());
        }
        categoryFilter.addItem(ALL);
        for (Category c : Category.values()) {
            categoryFilter.addItem(c.name());
        }
        statusFilter.addActionListener(e -> refresh());
        categoryFilter.addActionListener(e -> refresh());
        search.addActionListener(e -> refresh());

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        filters.add(new JLabel("Search"));
        filters.add(search);
        filters.add(new JLabel("Status"));
        filters.add(statusFilter);
        filters.add(new JLabel("Category"));
        filters.add(categoryFilter);

        PillRenderer pill = new PillRenderer();
        complaintTable.getColumnModel().getColumn(5).setCellRenderer(pill);
        complaintTable.getColumnModel().getColumn(6).setCellRenderer(pill);
        complaintTable.getColumnModel().getColumn(0).setMaxWidth(50);
        complaintTable.getColumnModel().getColumn(1).setPreferredWidth(240);
        complaintTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    selected(complaintTable, complaintRows).ifPresent(c -> showHistory(c));
                }
            }
        });

        JButton assign = Theme.primaryButton("Assign staff");
        JButton priority = Theme.secondaryButton("Change priority");
        JButton status = Theme.secondaryButton("Update status");
        JButton history = Theme.secondaryButton("View details");
        JButton export = Theme.secondaryButton("Export CSV");
        assign.addActionListener(e -> selected(complaintTable, complaintRows).ifPresent(this::assignDialog));
        priority.addActionListener(e -> selected(complaintTable, complaintRows).ifPresent(this::priorityDialog));
        status.addActionListener(e -> selected(complaintTable, complaintRows).ifPresent(this::statusDialog));
        history.addActionListener(e -> selected(complaintTable, complaintRows).ifPresent(this::showHistory));
        export.addActionListener(e -> exportComplaints());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(assign);
        actions.add(priority);
        actions.add(status);
        actions.add(history);
        actions.add(export);

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(actions, BorderLayout.NORTH);
        body.add(tableScroll(complaintTable), BorderLayout.CENTER);
        return page("Complaints", filters, body);
    }

    private JComponent buildQueue() {
        PillRenderer pill = new PillRenderer();
        queueTable.getColumnModel().getColumn(4).setCellRenderer(pill);
        queueTable.getColumnModel().getColumn(5).setCellRenderer(pill);
        queueTable.getColumnModel().getColumn(0).setMaxWidth(40);
        queueTable.getColumnModel().getColumn(1).setMaxWidth(50);
        queueTable.setAutoCreateRowSorter(false);
        JButton assign = Theme.primaryButton("Assign staff");
        assign.addActionListener(e -> selected(queueTable, queueRows).ifPresent(this::assignDialog));
        JLabel note = new JLabel("Ordered by a java.util.PriorityQueue: most urgent first, oldest first within a priority.");
        note.setFont(Theme.SMALL);
        note.setForeground(Theme.MUTED);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(note, BorderLayout.WEST);
        top.add(assign, BorderLayout.EAST);
        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(top, BorderLayout.NORTH);
        body.add(tableScroll(queueTable), BorderLayout.CENTER);
        return page("Priority queue", null, body);
    }

    // ----------------------------------------------------------------- laundry

    private JComponent buildLaundry() {
        laundryTable.getColumnModel().getColumn(6).setCellRenderer(new PillRenderer());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        for (String s : List.of("PICKED_UP", "DELIVERED", "COMPLETED")) {
            JButton b = Theme.secondaryButton("Mark " + s.replace('_', ' ').toLowerCase());
            b.addActionListener(e -> selected(laundryTable, laundryRows).ifPresent(bk ->
                    run(() -> app.bookings().updateStatus(warden, bk.getId(), s), "Booking #" + bk.getId() + " updated")));
            actions.add(b);
        }
        JButton cancel = Theme.dangerButton("Cancel booking");
        cancel.addActionListener(e -> selected(laundryTable, laundryRows).ifPresent(bk -> {
            if (confirm("Cancel booking #" + bk.getId() + " of " + bk.getStudentName() + "?")) {
                run(() -> app.bookings().cancel(warden, bk.getId()), "Booking cancelled");
            }
        }));
        actions.add(cancel);
        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(actions, BorderLayout.NORTH);
        body.add(tableScroll(laundryTable), BorderLayout.CENTER);
        JLabel range = new JLabel("Last 7 days to next 14 days");
        range.setForeground(Theme.MUTED);
        return page("Laundry bookings", range, body);
    }

    // ----------------------------------------------------------------- announcements

    private JComponent buildAnnouncements() {
        JTextField title = new JTextField();
        JComboBox<AnnouncementType> type = new JComboBox<>(AnnouncementType.values());
        JTextArea message = new JTextArea(6, 20);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        JCheckBox pinned = new JCheckBox("Pin to top");
        pinned.setOpaque(false);
        JButton post = Theme.primaryButton("Post announcement");
        post.addActionListener(e -> run(() -> {
            app.announcements().post(warden, title.getText(), message.getText(),
                    ((AnnouncementType) type.getSelectedItem()).name(), pinned.isSelected());
            title.setText("");
            message.setText("");
            pinned.setSelected(false);
        }, "Announcement posted and students notified"));

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        for (JComponent c : List.of(new JLabel("Title"), title, new JLabel("Type"), type,
                new JLabel("Message"), new JScrollPane(message), pinned, post)) {
            c.setAlignmentX(LEFT_ALIGNMENT);
            if (c instanceof JTextField || c instanceof JComboBox) {
                c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            }
            form.add(c);
            form.add(Box.createVerticalStrut(6));
        }
        JPanel formCard = card("New announcement", form);
        formCard.setPreferredSize(new Dimension(360, 0));

        annTable.getColumnModel().getColumn(0).setMaxWidth(50);
        annTable.getColumnModel().getColumn(1).setPreferredWidth(280);
        JButton delete = Theme.dangerButton("Delete selected");
        delete.addActionListener(e -> selected(annTable, annRows).ifPresent(a -> {
            if (confirm("Delete \"" + a.getTitle() + "\"?")) {
                run(() -> app.announcements().delete(warden, a.getId()), "Announcement deleted");
            }
        }));
        JPanel list = new JPanel(new BorderLayout(0, 10));
        list.setOpaque(false);
        list.add(tableScroll(annTable), BorderLayout.CENTER);
        list.add(delete, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);
        body.add(formCard, BorderLayout.WEST);
        body.add(list, BorderLayout.CENTER);
        return page("Announcements", null, body);
    }

    // ----------------------------------------------------------------- staff

    private JComponent buildStaff() {
        JButton add = Theme.primaryButton("Add staff member");
        add.addActionListener(e -> addStaffDialog());
        return page("Maintenance staff", add, tableScroll(staffTable));
    }

    // =================================================================  data

    /** Loads everything on a background thread (SwingWorker) so the window never freezes. */
    private void refresh() {
        String status = (String) statusFilter.getSelectedItem();
        String category = (String) categoryFilter.getSelectedItem();
        String q = search.getText().trim().toLowerCase();
        new SwingWorker<Snapshot, Void>() {
            @Override
            protected Snapshot doInBackground() {
                List<Complaint> list = app.complaints().list(warden,
                        status == null || ALL.equals(status) ? null : ComplaintStatus.valueOf(status),
                        category == null || ALL.equals(category) ? null : Category.valueOf(category));
                if (!q.isEmpty()) {
                    list = list.stream().filter(c -> c.getTitle().toLowerCase().contains(q)
                            || c.getRoomNo().toLowerCase().contains(q)
                            || (c.getStudentName() != null && c.getStudentName().toLowerCase().contains(q))).toList();
                }
                return new Snapshot(app.reports().dashboard(warden), list, app.complaints().priorityQueue(),
                        app.announcements().recent(100),
                        app.bookings().between(LocalDate.now().minusDays(7), LocalDate.now().plusDays(14)),
                        ActivityLogger.tail(40));
            }

            @Override
            protected void done() {
                try {
                    apply(get());
                    statusBar.setText("Last refreshed " + java.time.LocalTime.now().withNano(0)
                            + "   |   double-click a complaint to see its history");
                } catch (Exception e) {
                    statusBar.setText("Refresh failed: " + e.getMessage());
                }
            }
        }.execute();
    }

    @SuppressWarnings("unchecked")
    private void apply(Snapshot s) {
        Map<String, Object> st = s.stats();
        cTotal.setValue(st.get("total"));
        cPending.setValue(st.get("pending"));
        cEscalated.setValue(st.get("escalated"));
        cOverdue.setValue(st.get("overdue"));
        cResolved.setValue(st.get("resolvedTotal"));
        cRating.setValue(st.get("avgRating") + " / 5");
        chart.setData((Map<String, Integer>) st.get("byCategory"));
        activity.clear();
        List<String> log = new ArrayList<>(s.log());
        java.util.Collections.reverse(log);
        log.forEach(activity::addElement);

        complaintRows = s.complaints();
        complaintModel.setRowCount(0);
        for (Complaint c : complaintRows) {
            complaintModel.addRow(new Object[]{c.getId(), (c.isEscalated() ? "[!] " : "") + c.getTitle(), c.getRoomNo(),
                    c.getStudentName(), c.getCategory().getLabel(), c.getPriority().name(), c.getStatus().name(),
                    c.getAssignedToName() == null ? "-" : c.getAssignedToName(), DT.format(c.getCreatedAt())});
        }

        queueRows = s.queue();
        queueModel.setRowCount(0);
        int i = 1;
        for (Complaint c : queueRows) {
            queueModel.addRow(new Object[]{i++, c.getId(), c.getTitle(), c.getRoomNo(), c.getPriority().name(),
                    c.getStatus().name(), (c.isOverdue() ? "OVERDUE " : "") + DT.format(c.getDueAt()),
                    c.isEscalated() ? "Yes" : "No"});
        }

        annRows = s.announcements();
        annModel.setRowCount(0);
        for (Announcement a : annRows) {
            annModel.addRow(new Object[]{a.getId(), a.getTitle(), a.getType(), a.isPinned() ? "Yes" : "",
                    DT.format(a.getCreatedAt())});
        }

        laundryRows = s.laundry();
        laundryModel.setRowCount(0);
        for (LaundryBooking b : laundryRows) {
            laundryModel.addRow(new Object[]{b.getId(), b.getBookingDate(), b.getSlot().getLabel(), b.getStudentName(),
                    b.getRoomNo(), b.getServiceType().getLabel(), b.getStatus().name()});
        }

        staffModel.setRowCount(0);
        for (Map<String, Object> row : (List<Map<String, Object>>) st.get("staffWorkload")) {
            staffModel.addRow(new Object[]{row.get("id"), row.get("name"), row.get("specializationLabel"),
                    row.get("phone"), row.get("active"), row.get("completed"), row.get("avgRating")});
        }
    }

    // =================================================================  dialogs

    private void assignDialog(Complaint c) {
        if (!c.isOpen()) {
            error("Complaint #" + c.getId() + " is " + c.getStatus() + " and cannot be assigned.");
            return;
        }
        Map<Integer, Integer> load = app.complaints().activeWorkload();
        JComboBox<StaffOption> box = new JComboBox<>();
        Optional<User> suggestion = app.complaints().suggestStaff(c.getCategory());
        for (User u : app.dao().users().findByRole(Role.STAFF)) {
            StaffOption o = new StaffOption(u, load.getOrDefault(u.getId(), 0));
            box.addItem(o);
            if (suggestion.isPresent() && suggestion.get().getId() == u.getId()) {
                box.setSelectedItem(o);
            }
        }
        String hint = suggestion.map(u -> "Suggested: " + u.getName() + " (same specialisation, lowest workload)")
                .orElse("No specialist for " + c.getCategory().getLabel() + ", choose anyone");
        Object[] msg = {"Complaint #" + c.getId() + ": " + c.getTitle(), hint, box};
        if (JOptionPane.showConfirmDialog(this, msg, "Assign staff", JOptionPane.OK_CANCEL_OPTION)
                == JOptionPane.OK_OPTION && box.getSelectedItem() != null) {
            StaffOption chosen = (StaffOption) box.getSelectedItem();
            run(() -> app.complaints().assign(warden, c.getId(), chosen.user().getId()),
                    "Assigned to " + chosen.user().getName());
        }
    }

    private record StaffOption(User user, int activeTasks) {
        @Override
        public String toString() {
            return user.getName() + "  -  " + user.getSubtitle() + "  (" + activeTasks + " active)";
        }
    }

    private void priorityDialog(Complaint c) {
        Priority p = (Priority) JOptionPane.showInputDialog(this, "New priority for #" + c.getId(),
                "Change priority", JOptionPane.PLAIN_MESSAGE, null, Priority.values(), c.getPriority());
        if (p != null && p != c.getPriority()) {
            run(() -> app.complaints().changePriority(warden, c.getId(), p.name()), "Priority set to " + p);
        }
    }

    private void statusDialog(Complaint c) {
        List<ComplaintStatus> allowed = new ArrayList<>();
        for (ComplaintStatus s : ComplaintStatus.values()) {
            if (c.getStatus().canMoveTo(s) && s != c.getStatus()) {
                allowed.add(s);
            }
        }
        if (allowed.isEmpty()) {
            error("Complaint #" + c.getId() + " is " + c.getStatus() + "; no further status change is possible.");
            return;
        }
        JComboBox<ComplaintStatus> box = new JComboBox<>(allowed.toArray(new ComplaintStatus[0]));
        JTextArea note = new JTextArea(3, 26);
        note.setLineWrap(true);
        Object[] msg = {"Current: " + c.getStatus(), box, "Note / remarks (required for RESOLVED and REJECTED)",
                new JScrollPane(note)};
        if (JOptionPane.showConfirmDialog(this, msg, "Update status #" + c.getId(), JOptionPane.OK_CANCEL_OPTION)
                == JOptionPane.OK_OPTION) {
            ComplaintStatus s = (ComplaintStatus) box.getSelectedItem();
            run(() -> app.complaints().updateStatus(warden, c.getId(), s.name(), note.getText()), "Status updated");
        }
    }

    private void showHistory(Complaint c) {
        StringBuilder sb = new StringBuilder();
        sb.append("#").append(c.getId()).append("  ").append(c.getTitle()).append("\n");
        sb.append("Room ").append(c.getRoomNo()).append("  |  ").append(c.getStudentName())
                .append("  |  ").append(c.getCategory().getLabel()).append("  |  ").append(c.getPriority()).append("\n\n");
        sb.append(c.getDescription()).append("\n\n");
        if (c.getRating() != null) {
            sb.append("Rating: ").append(c.getRating()).append("/5  ").append(c.getFeedback() == null ? "" : c.getFeedback())
                    .append("\n\n");
        }
        sb.append("History\n-------\n");
        try {
            for (ComplaintUpdate u : app.complaints().history(warden, c.getId())) {
                sb.append(DT.format(u.getCreatedAt())).append("  ").append(String.format("%-12s", u.getStatus()))
                        .append(u.getNote()).append("  (").append(u.getUpdatedByName() == null ? "System" : u.getUpdatedByName())
                        .append(")\n");
            }
        } catch (HostelException e) {
            sb.append("Could not load history: ").append(e.getMessage());
        }
        JTextArea area = new JTextArea(sb.toString(), 18, 64);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Complaint details", JOptionPane.PLAIN_MESSAGE);
    }

    private void addStaffDialog() {
        JTextField name = new JTextField();
        JTextField email = new JTextField();
        JTextField phone = new JTextField();
        JPasswordField pass = new JPasswordField();
        JComboBox<Category> spec = new JComboBox<>(Category.values());
        Object[] msg = {"Full name", name, "Email", email, "Phone (10 digits)", phone, "Initial password", pass,
                "Specialisation", spec};
        if (JOptionPane.showConfirmDialog(this, msg, "Add maintenance staff", JOptionPane.OK_CANCEL_OPTION)
                == JOptionPane.OK_OPTION) {
            run(() -> app.auth().createStaff(name.getText(), email.getText(), new String(pass.getPassword()),
                    phone.getText(), (Category) spec.getSelectedItem()), "Staff account created");
        }
    }

    private void exportComplaints() {
        try {
            var path = app.export().saveCsv("complaints", Complaint.CSV_HEADER, app.complaints().list(warden));
            info("Report saved to:\n" + path.toAbsolutePath());
        } catch (java.io.IOException e) {
            error("Could not write the file: " + e.getMessage());
        }
    }

    // =================================================================  helpers

    /** An action that may throw one of our checked exceptions. */
    @FunctionalInterface
    private interface Action {
        void run() throws HostelException;
    }

    /** Runs an action, shows success or the exception message, then refreshes. */
    private void run(Action action, String success) {
        try {
            action.run();
            statusBar.setText(success);
            refresh();
        } catch (HostelException e) {
            error(e.getMessage());
        } catch (RuntimeException e) {
            error("Unexpected error: " + e.getMessage());
        }
    }

    private <T> Optional<T> selected(JTable table, List<T> rows) {
        int view = table.getSelectedRow();
        if (view < 0) {
            info("Select a row in the table first.");
            return Optional.empty();
        }
        int model = table.convertRowIndexToModel(view);
        return model < rows.size() ? Optional.of(rows.get(model)) : Optional.empty();
    }

    private void show(String name) {
        cards.show(content, name);
        nav.forEach((k, b) -> {
            boolean active = k.equals(name);
            b.setBackground(active ? Theme.SIDEBAR_ACTIVE : Theme.SIDEBAR);
            b.setForeground(active ? Color.WHITE : new Color(0xD8D2F0));
        });
    }

    private void info(String msg) {
        JOptionPane.showMessageDialog(this, msg, "HostelOps", JOptionPane.INFORMATION_MESSAGE);
    }

    private void error(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Cannot do that", JOptionPane.ERROR_MESSAGE);
    }

    private boolean confirm(String msg) {
        return JOptionPane.showConfirmDialog(this, msg, "Please confirm", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }
}
