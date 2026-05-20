package client;

import common.Response;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.List;

public class ChatFrame extends JFrame {

    private final ChatClient client;
    private final JTextArea chatArea = new JTextArea();
    private final JTextField inputField = new JTextField();
    private final JButton sendBtn = new JButton("Send");
    private final JButton exitBtn = new JButton("Exit");
    private final DefaultListModel<String> userListModel = new DefaultListModel<>();
    private final JList<String> userList = new JList<>(userListModel);
    private volatile boolean closed = false;

    public ChatFrame(ChatClient client) {
        super("Chat - " + client.getUsername());
        this.client = client;
        buildUI();
        wireActions();
        setSize(720, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { exit(); }
        });
        client.startReceiver(this::handleResponse, this::onDisconnect);
    }

    private void buildUI() {
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setBorder(BorderFactory.createTitledBorder("Chat"));

        JScrollPane userScroll = new JScrollPane(userList);
        userScroll.setBorder(BorderFactory.createTitledBorder("Active Users"));
        userScroll.setPreferredSize(new Dimension(180, 0));

        JPanel bottom = new JPanel(new BorderLayout(5, 5));
        bottom.add(inputField, BorderLayout.CENTER);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        btns.add(sendBtn);
        btns.add(exitBtn);
        bottom.add(btns, BorderLayout.EAST);

        setLayout(new BorderLayout(5, 5));
        add(chatScroll, BorderLayout.CENTER);
        add(userScroll, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
    }

    private void wireActions() {
        sendBtn.addActionListener(e -> sendMessage());
        inputField.addActionListener(e -> sendMessage());
        exitBtn.addActionListener(e -> exit());
    }

    private void sendMessage() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) return;
        try {
            client.sendMessage(text);
            inputField.setText("");
        } catch (IOException ex) {
            appendChat("[ERROR] Cannot send: " + ex.getMessage());
        }
    }

    private void exit() {
        if (closed) return;
        closed = true;
        client.sendLogout();
        client.close();
        dispose();
        System.exit(0);
    }

    private void handleResponse(Response r) {
        switch (r.getType()) {
            case CHAT:
                appendChat(r.getSender() + ": " + r.getContent());
                break;
            case SYSTEM:
                appendChat("[System] " + r.getContent());
                break;
            case USER_LIST:
                updateUserList(r.getUserList());
                break;
            case KICKED:
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this,
                            r.getContent() != null ? r.getContent() : "You were kicked from the server",
                            "Kicked", JOptionPane.WARNING_MESSAGE);
                    closed = true;
                    client.close();
                    dispose();
                    System.exit(0);
                });
                break;
            case SERVER_STOPPED:
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "The server has stopped",
                            "Disconnected", JOptionPane.INFORMATION_MESSAGE);
                    closed = true;
                    client.close();
                    dispose();
                    System.exit(0);
                });
                break;
            default:
                break;
        }
    }

    private void onDisconnect() {
        if (closed) return;
        SwingUtilities.invokeLater(() -> appendChat("[System] Disconnected from server"));
    }

    private void appendChat(String text) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(text + "\n");
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }

    private void updateUserList(List<String> users) {
        SwingUtilities.invokeLater(() -> {
            userListModel.clear();
            if (users != null) {
                for (String u : users) userListModel.addElement(u);
            }
        });
    }
}
