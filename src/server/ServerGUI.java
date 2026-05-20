package server;

import common.Request;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.IOException;
import java.util.List;

public class ServerGUI extends JFrame {

    private final JTextField portField = new JTextField("5000", 6);
    private final JButton startBtn = new JButton("Start Server");
    private final JButton stopBtn = new JButton("Stop Server");
    private final JButton kickBtn = new JButton("Kick Selected User");
    private final JTextArea chatArea = new JTextArea();
    private final JTextArea logArea = new JTextArea();
    private final DefaultListModel<String> userListModel = new DefaultListModel<>();
    private final JList<String> userList = new JList<>(userListModel);

    private ChatServer server;

    public ServerGUI() {
        super("Chat Server");
        buildUI();
        wireActions();
        setSize(820, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        stopBtn.setEnabled(false);
        kickBtn.setEnabled(false);
    }

    private void buildUI() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Port:"));
        top.add(portField);
        top.add(startBtn);
        top.add(stopBtn);

        JPanel right = new JPanel(new BorderLayout(5, 5));
        right.setBorder(BorderFactory.createTitledBorder("Active Users"));
        right.add(new JScrollPane(userList), BorderLayout.CENTER);
        right.add(kickBtn, BorderLayout.SOUTH);
        right.setPreferredSize(new Dimension(220, 0));

        chatArea.setEditable(false);
        logArea.setEditable(false);
        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setBorder(BorderFactory.createTitledBorder("Chat Messages"));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("Server Log"));

        JSplitPane center = new JSplitPane(JSplitPane.VERTICAL_SPLIT, chatScroll, logScroll);
        center.setResizeWeight(0.7);

        setLayout(new BorderLayout(5, 5));
        add(top, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);
    }

    private void wireActions() {
        startBtn.addActionListener(e -> startServer());
        stopBtn.addActionListener(e -> stopServer());
        kickBtn.addActionListener(e -> kickSelected());
    }

    private void startServer() {
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid port number", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            server = new ChatServer(port, this);
            server.start();
            startBtn.setEnabled(false);
            portField.setEditable(false);
            stopBtn.setEnabled(true);
            kickBtn.setEnabled(true);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Cannot start server: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void stopServer() {
        if (server == null) return;
        stopBtn.setEnabled(false);
        kickBtn.setEnabled(false);
        // STOP also flows through the shared buffer (admin is a producer too).
        server.produceRequest(new RequestEnvelope(Request.stop(), null));
    }

    private void kickSelected() {
        String selected = userList.getSelectedValue();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select a user from the list first",
                    "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (server != null && server.isRunning()) {
            server.produceRequest(new RequestEnvelope(Request.kick(selected), null));
        }
    }

    public void appendChat(String text) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(text + "\n");
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }

    public void appendLog(String text) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(text + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    public void updateUserList(List<String> usernames) {
        SwingUtilities.invokeLater(() -> {
            userListModel.clear();
            for (String u : usernames) userListModel.addElement(u);
        });
    }

    public void notifyServerStopped() {
        SwingUtilities.invokeLater(() -> {
            startBtn.setEnabled(true);
            portField.setEditable(true);
            stopBtn.setEnabled(false);
            kickBtn.setEnabled(false);
        });
    }
}
