package client;

import common.Response;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;

public class LoginFrame extends JFrame {

    private final JTextField hostField = new JTextField("127.0.0.1", 14);
    private final JTextField portField = new JTextField("5000", 6);
    private final JTextField userField = new JTextField(14);
    private final JButton loginBtn = new JButton("Login");

    public LoginFrame() {
        super("Chat Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        buildUI();
        loginBtn.addActionListener(e -> doLogin());
        userField.addActionListener(e -> doLogin());
        pack();
        setLocationRelativeTo(null);
    }

    private void buildUI() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0; p.add(new JLabel("Server IP:"), c);
        c.gridx = 1; p.add(hostField, c);

        c.gridx = 0; c.gridy = 1; p.add(new JLabel("Port:"), c);
        c.gridx = 1; p.add(portField, c);

        c.gridx = 0; c.gridy = 2; p.add(new JLabel("Username:"), c);
        c.gridx = 1; p.add(userField, c);

        c.gridx = 0; c.gridy = 3; c.gridwidth = 2;
        c.anchor = GridBagConstraints.CENTER;
        p.add(loginBtn, c);

        add(p);
    }

    private void doLogin() {
        String host = hostField.getText().trim();
        String username = userField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid port number", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (host.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Server IP is required", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (username.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Username is required", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        loginBtn.setEnabled(false);
        new Thread(() -> {
            ChatClient client = null;
            try {
                client = new ChatClient(host, port, username);
                client.sendLogin();
                Response resp = client.readResponse();
                final ChatClient finalClient = client;

                if (resp.getType() == Response.Type.LOGIN_OK) {
                    SwingUtilities.invokeLater(() -> {
                        ChatFrame chat = new ChatFrame(finalClient);
                        chat.setVisible(true);
                        dispose();
                    });
                } else {
                    String reason = resp.getContent() != null ? resp.getContent() : "Login rejected";
                    finalClient.close();
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(this, reason, "Login Failed", JOptionPane.ERROR_MESSAGE);
                        loginBtn.setEnabled(true);
                    });
                }
            } catch (IOException | ClassNotFoundException ex) {
                if (client != null) client.close();
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Cannot connect: " + ex.getMessage(),
                            "Connection Error", JOptionPane.ERROR_MESSAGE);
                    loginBtn.setEnabled(true);
                });
            }
        }, "LoginWorker").start();
    }
}
