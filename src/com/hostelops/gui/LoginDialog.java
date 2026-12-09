package com.hostelops.gui;

import com.hostelops.HostelApp;
import com.hostelops.exception.AuthenticationException;
import com.hostelops.model.User;
import com.hostelops.model.enums.Role;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Modal login window. Only the warden may use the desktop console. */
public class LoginDialog extends JDialog {

    private final HostelApp app;
    private final JTextField email = new JTextField("warden@hostel.edu", 22);
    private final JPasswordField password = new JPasswordField(22);
    private final JLabel error = new JLabel(" ");
    private User loggedIn;

    public LoginDialog(HostelApp app) {
        super((java.awt.Frame) null, "HostelOps - Warden Login", true);
        this.app = app;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.SIDEBAR);
        header.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        JLabel brand = new JLabel("HostelOps");
        brand.setFont(new Font("SansSerif", Font.BOLD, 24));
        brand.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Warden desktop console");
        sub.setForeground(new Color(0xB9B0DD));
        sub.setFont(Theme.BODY);
        header.add(brand, BorderLayout.NORTH);
        header.add(sub, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 0, 4, 0);
        form.add(label("Email"), c);
        form.add(email, c);
        form.add(label("Password"), c);
        form.add(password, c);
        error.setForeground(Theme.RED);
        error.setFont(Theme.SMALL);
        form.add(error, c);
        var login = Theme.primaryButton("Log in");
        c.insets = new Insets(10, 0, 0, 0);
        form.add(login, c);
        JLabel hint = new JLabel("Demo password: password123");
        hint.setFont(Theme.SMALL);
        hint.setForeground(Theme.MUTED);
        form.add(hint, c);
        add(form, BorderLayout.CENTER);

        login.addActionListener(e -> attempt());
        password.addActionListener(e -> attempt());   // Enter key
        getRootPane().setDefaultButton(login);
        pack();
        setLocationRelativeTo(null);
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.SMALL.deriveFont(Font.BOLD));
        l.setForeground(Theme.MUTED);
        return l;
    }

    private void attempt() {
        try {
            User u = app.auth().login(email.getText(), new String(password.getPassword()));
            if (u.getRole() != Role.WARDEN) {
                throw new AuthenticationException("The desktop console is for the warden. "
                        + "Students and staff use the website.");
            }
            loggedIn = u;
            dispose();
        } catch (AuthenticationException ex) {
            error.setText(ex.getMessage());
            password.setText("");
        }
    }

    /** Shows the dialog and returns the user, or null if it was closed. */
    public User showAndWait() {
        setVisible(true);
        return loggedIn;
    }
}
