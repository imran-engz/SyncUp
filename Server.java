import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.text.*;
import java.net.*;
import java.io.*;

public class Server implements ActionListener {

    // ── UI FIELDS ─────────────────────────────────────────────────
    JTextField text;
    JPanel a1;
    Box vertical = Box.createVerticalBox();
    JFrame f = new JFrame();
    JLabel statusLabel;
    JLabel charCount;
    JScrollPane scrollPane;
    String username = "Server-Admin";
    JTextArea histArea; // instance field for admin panel history refresh

    // ── CONNECTED CLIENTS MAP: username -> output stream ──────────
    static Map<String, DataOutputStream> onlineUsers = new ConcurrentHashMap<>();

    // ── DATA DIRECTORIES ──────────────────────────────────────────
    static final String DATA_DIR       = "chat_data";
    static final String USERS_FILE     = DATA_DIR + "/users.json";
    static final String GROUP_HIST_FILE = DATA_DIR + "/group_history.json";

    String[] emojis = {"😊", "😂", "❤️", "👍", "😢", "🔥", "🎉", "😎", "🙏", "😅"};

    // ═══════════════════════════════════════════════════════════════
    //  ACCOUNT MANAGEMENT  (JSON helpers — no external library needed)
    // ═══════════════════════════════════════════════════════════════

    /** Returns the raw JSON string of the users file, or "{}" if missing. */
    static synchronized String readUsersJson() {
        File f = new File(USERS_FILE);
        if (!f.exists()) return "{}";
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            return sb.toString();
        } catch (Exception e) { return "{}"; }
    }

    /**
     * Tiny hand-rolled JSON parser for our users.json structure:
     * { "alice": { "password": "1234", "displayName": "Alice" }, ... }
     */
    static synchronized Map<String, Map<String, String>> parseUsers() {
        Map<String, Map<String, String>> result = new LinkedHashMap<>();
        String raw = readUsersJson().trim();
        // Strip outer braces
        if (raw.length() < 2) return result;
        raw = raw.substring(1, raw.length() - 1).trim();
        if (raw.isEmpty()) return result;

        // Split by top-level entries – look for pattern: "key": { ... }
        int i = 0;
        while (i < raw.length()) {
            // Skip whitespace / commas
            while (i < raw.length() && (raw.charAt(i) == ',' || Character.isWhitespace(raw.charAt(i)))) i++;
            if (i >= raw.length()) break;

            // Read key
            if (raw.charAt(i) != '"') { i++; continue; }
            int keyStart = i + 1;
            int keyEnd = raw.indexOf('"', keyStart);
            if (keyEnd < 0) break;
            String key = raw.substring(keyStart, keyEnd);
            i = keyEnd + 1;

            // Skip : and whitespace
            while (i < raw.length() && (raw.charAt(i) == ':' || Character.isWhitespace(raw.charAt(i)))) i++;

            // Read value object { ... }
            if (i >= raw.length() || raw.charAt(i) != '{') { i++; continue; }
            int depth = 0, objStart = i;
            while (i < raw.length()) {
                if (raw.charAt(i) == '{') depth++;
                else if (raw.charAt(i) == '}') { depth--; if (depth == 0) { i++; break; } }
                i++;
            }
            String objStr = raw.substring(objStart + 1, i - 1).trim();

            // Parse inner fields
            Map<String, String> fields = new LinkedHashMap<>();
            for (String part : objStr.split(",")) {
                String[] kv = part.split(":", 2);
                if (kv.length == 2) {
                    String k = kv[0].trim().replaceAll("\"", "");
                    String v = kv[1].trim().replaceAll("\"", "");
                    fields.put(k, v);
                }
            }
            result.put(key, fields);
        }
        return result;
    }

    static synchronized void writeUsers(Map<String, Map<String, String>> users) {
        try {
            new File(DATA_DIR).mkdirs();
            StringBuilder sb = new StringBuilder("{\n");
            int idx = 0;
            for (Map.Entry<String, Map<String, String>> e : users.entrySet()) {
                sb.append("  \"").append(e.getKey()).append("\": {\n");
                int fi = 0;
                for (Map.Entry<String, String> f : e.getValue().entrySet()) {
                    sb.append("    \"").append(f.getKey()).append("\": \"").append(f.getValue()).append("\"");
                    if (++fi < e.getValue().size()) sb.append(",");
                    sb.append("\n");
                }
                sb.append("  }");
                if (++idx < users.size()) sb.append(",");
                sb.append("\n");
            }
            sb.append("}");
            try (FileWriter fw = new FileWriter(USERS_FILE)) { fw.write(sb.toString()); }
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    /** Returns true if username+password match a stored account. */
    static boolean authenticate(String username, String password) {
        Map<String, Map<String, String>> users = parseUsers();
        Map<String, String> rec = users.get(username);
        return rec != null && password.equals(rec.get("password"));
    }

    /** Creates a new account. Returns false if username already exists. */
    static synchronized boolean register(String username, String password, String displayName) {
        Map<String, Map<String, String>> users = parseUsers();
        if (users.containsKey(username)) return false;
        Map<String, String> rec = new LinkedHashMap<>();
        rec.put("password", password);
        rec.put("displayName", displayName.isEmpty() ? username : displayName);
        users.put(username, rec);
        writeUsers(users);
        // Create empty DM history file
        new File(DATA_DIR + "/dm_" + username + ".json").delete();
        return true;
    }

    // ── CHAT HISTORY ──────────────────────────────────────────────

    /** Append one message line to group history. */
    static synchronized void appendGroupHistory(String sender, String msg) {
        try {
            new File(DATA_DIR).mkdirs();
            Calendar cal = Calendar.getInstance();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            String line = "{\"time\":\"" + sdf.format(cal.getTime()) + "\","
                    + "\"sender\":\"" + escJson(sender) + "\","
                    + "\"msg\":\"" + escJson(msg) + "\"},\n";
            try (FileWriter fw = new FileWriter(GROUP_HIST_FILE, true)) { fw.write(line); }
        } catch (Exception e) { e.printStackTrace(); }
    }

    /** Append one message to a DM conversation file (sorted by the two usernames). */
    static synchronized void appendDmHistory(String from, String to, String msg) {
        try {
            new File(DATA_DIR).mkdirs();
            String dmFile = dmFilePath(from, to);
            Calendar cal = Calendar.getInstance();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            String line = "{\"time\":\"" + sdf.format(cal.getTime()) + "\","
                    + "\"sender\":\"" + escJson(from) + "\","
                    + "\"msg\":\"" + escJson(msg) + "\"},\n";
            try (FileWriter fw = new FileWriter(dmFile, true)) { fw.write(line); }
        } catch (Exception e) { e.printStackTrace(); }
    }

    /** Read history lines from a file and return as list of "sender: msg (time)" strings. */
    static List<String[]> readHistory(String filePath) {
        List<String[]> lines = new ArrayList<>();
        File file = new File(filePath);
        if (!file.exists()) return lines;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim().replaceAll(",$", "");
                if (line.isEmpty() || line.equals("[") || line.equals("]")) continue;
                String time   = extractJson(line, "time");
                String sender = extractJson(line, "sender");
                String msg    = extractJson(line, "msg");
                if (sender != null && msg != null) lines.add(new String[]{sender, msg, time == null ? "" : time});
            }
        } catch (Exception e) { e.printStackTrace(); }
        return lines;
    }

    /** Delete a specific message from a history file by sender+msg match. */
    static synchronized void deleteFromHistory(String filePath, String targetSender, String targetMsg) {
        File file = new File(filePath);
        if (!file.exists()) return;
        List<String> kept = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                String trimmed = line.trim().replaceAll(",$", "");
                String sender = extractJson(trimmed, "sender");
                String msg    = extractJson(trimmed, "msg");
                if (targetSender.equals(sender) && targetMsg.equals(msg)) continue;
                kept.add(line);
            }
        } catch (Exception e) { e.printStackTrace(); }
        try (FileWriter fw = new FileWriter(file, false)) {
            for (String l : kept) fw.write(l + "\n");
        } catch (Exception e) { e.printStackTrace(); }
    }

    static String dmFilePath(String a, String b) {
        String[] pair = {a, b};
        Arrays.sort(pair);
        return DATA_DIR + "/dm_" + pair[0] + "_" + pair[1] + ".json";
    }

    private static String escJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String extractJson(String line, String key) {
        String search = "\"" + key + "\":\"";
        int start = line.indexOf(search);
        if (start < 0) return null;
        start += search.length();
        int end = line.indexOf("\"", start);
        if (end < 0) return null;
        return line.substring(start, end);
    }

    // ═══════════════════════════════════════════════════════════════
    //  SERVER CONSTRUCTOR — Admin UI
    // ═══════════════════════════════════════════════════════════════
    Server() {
        new File(DATA_DIR).mkdirs();

        f.setLayout(null);

        // ── HEADER ────────────────────────────────────────────────
        JPanel p1 = new JPanel();
        p1.setBackground(new Color(51, 153, 255));
        p1.setBounds(0, 0, 450, 70);
        p1.setLayout(null);
        f.add(p1);

        ImageIcon i1 = new ImageIcon(ClassLoader.getSystemResource("icons/3.png"));
        JLabel back = new JLabel(new ImageIcon(i1.getImage().getScaledInstance(25, 25, Image.SCALE_DEFAULT)));
        back.setBounds(5, 20, 25, 25);
        p1.add(back);
        back.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent ae) { System.exit(0); }
        });

        ImageIcon i4 = new ImageIcon(ClassLoader.getSystemResource("icons/1.png"));
        JLabel profile = new JLabel(new ImageIcon(i4.getImage().getScaledInstance(50, 50, Image.SCALE_DEFAULT)));
        profile.setBounds(40, 10, 50, 50);
        p1.add(profile);

       

        JLabel name = new JLabel("Server — Admin");
        name.setBounds(110, 15, 200, 18);
        name.setFont(new Font("SAN_SERIF", Font.BOLD, 18));
        name.setForeground(Color.WHITE);
        p1.add(name);

        statusLabel = new JLabel("Waiting for connections...");
        statusLabel.setBounds(110, 35, 250, 18);
        statusLabel.setFont(new Font("SAN_SERIF", Font.BOLD, 13));
        statusLabel.setForeground(Color.WHITE);
        p1.add(statusLabel);

        // ── CHAT AREA ─────────────────────────────────────────────
        a1 = new JPanel();
        a1.setBackground(new Color(240, 240, 240));
        a1.setLayout(new BorderLayout());
        scrollPane = new JScrollPane(a1);
        scrollPane.setBounds(5, 75, 440, 300);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setBorder(null);
        f.add(scrollPane);

        charCount = new JLabel("0/200");
        charCount.setBounds(5, 618, 60, 18);
        charCount.setFont(new Font("SAN_SERIF", Font.PLAIN, 11));
        charCount.setForeground(Color.GRAY);
        f.add(charCount);

        text = new JTextField();
        text.setBounds(5, 637, 260, 40);
        text.setFont(new Font("SAN_SERIF", Font.PLAIN, 16));
        f.add(text);
        text.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                int len = text.getText().length();
                charCount.setText(len + "/200");
                charCount.setForeground(len > 200 ? Color.RED : Color.GRAY);
            }
        });

        JButton emojiBtn = new JButton("😊");
        emojiBtn.setBounds(270, 637, 50, 40);
        emojiBtn.setBackground(new Color(7, 94, 84));
        emojiBtn.setForeground(Color.WHITE);
        emojiBtn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        emojiBtn.setBorder(null);
        f.add(emojiBtn);
        JPopupMenu emojiPopup = new JPopupMenu();
        emojiPopup.setLayout(new GridLayout(2, 5));
        for (String emoji : emojis) {
            JMenuItem item = new JMenuItem(emoji);
            item.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
            item.addActionListener(e -> text.setText(text.getText() + emoji));
            emojiPopup.add(item);
        }
        emojiBtn.addActionListener(e ->
                emojiPopup.show(emojiBtn, 0, -emojiPopup.getPreferredSize().height));

        JButton send = new JButton("Send");
        send.setBounds(325, 637, 120, 40);
        send.setBackground(new Color(7, 94, 84));
        send.setForeground(Color.WHITE);
        send.setFont(new Font("SAN_SERIF", Font.PLAIN, 16));
        send.addActionListener(this);
        f.add(send);
        text.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) send.doClick();
            }
        });

JButton clearBtn = new JButton("🗑 Clear");
clearBtn.setBounds(325, 613, 120, 22);
clearBtn.setBackground(new Color(180, 50, 50));
clearBtn.setForeground(Color.WHITE);
clearBtn.setFont(new Font("SAN_SERIF", Font.PLAIN, 12));
clearBtn.setBorder(null);
clearBtn.addActionListener(e -> {
    a1.removeAll();
    a1.revalidate();
    a1.repaint();
    try { new java.io.FileWriter(GROUP_HIST_FILE, false).close(); } catch (Exception ex) {}
});
f.add(clearBtn);
        // ── INLINE ADMIN PANEL ────────────────────────────────────
JPanel adminPanel = new JPanel(new BorderLayout());
adminPanel.setBounds(5, 380, 440, 230);
adminPanel.setBorder(BorderFactory.createTitledBorder("Admin Panel"));
adminPanel.setBackground(Color.WHITE);

JTabbedPane adminTabs = new JTabbedPane();

// Users tab
JPanel userTab = new JPanel(new BorderLayout());
DefaultListModel<String> listModel = new DefaultListModel<>();
refreshUserList(listModel);
JList<String> userList = new JList<>(listModel);
userList.setFont(new Font("Monospaced", Font.PLAIN, 12));
userTab.add(new JScrollPane(userList), BorderLayout.CENTER);

JPanel userBtns = new JPanel(new FlowLayout());
JButton addUser = new JButton("Add User");
JButton changePass = new JButton("Change Password");
JButton deleteUser = new JButton("Delete User");
userBtns.add(addUser); userBtns.add(changePass); userBtns.add(deleteUser);
userTab.add(userBtns, BorderLayout.SOUTH);

addUser.addActionListener(e -> {
    JTextField uField = new JTextField();
    JTextField pField = new JTextField();
    JTextField dField = new JTextField();
    Object[] fields = {"Username:", uField, "Password:", pField, "Display Name:", dField};
    int r = JOptionPane.showConfirmDialog(f, fields, "Add User", JOptionPane.OK_CANCEL_OPTION);
    if (r == JOptionPane.OK_OPTION) {
        String u = uField.getText().trim(), p = pField.getText().trim(), d = dField.getText().trim();
        if (u.isEmpty() || p.isEmpty()) {
            JOptionPane.showMessageDialog(f, "Username and password required.");
        } else if (register(u, p, d)) {
            JOptionPane.showMessageDialog(f, "User '" + u + "' created!");
            refreshUserList(listModel);
        } else {
            JOptionPane.showMessageDialog(f, "Username already exists.");
        }
    }
});
changePass.addActionListener(e -> {
    String sel = userList.getSelectedValue();
    if (sel == null) { JOptionPane.showMessageDialog(f, "Select a user first."); return; }
    String uname = sel.split(" ")[0];
    String newPass = JOptionPane.showInputDialog(f, "New password for '" + uname + "':");
    if (newPass != null && !newPass.trim().isEmpty()) {
        Map<String, Map<String, String>> users = parseUsers();
        if (users.containsKey(uname)) {
            users.get(uname).put("password", newPass.trim());
            writeUsers(users);
            JOptionPane.showMessageDialog(f, "Password updated.");
            refreshUserList(listModel);
        }
    }
});
deleteUser.addActionListener(e -> {
    String sel = userList.getSelectedValue();
    if (sel == null) { JOptionPane.showMessageDialog(f, "Select a user first."); return; }
    String uname = sel.split(" ")[0];
    int confirm = JOptionPane.showConfirmDialog(f, "Delete user '" + uname + "'?");
    if (confirm == JOptionPane.YES_OPTION) {
        Map<String, Map<String, String>> users = parseUsers();
        users.remove(uname);
        writeUsers(users);
        refreshUserList(listModel);
        JOptionPane.showMessageDialog(f, "User deleted.");
    }
});

// Group History tab
JPanel histTab = new JPanel(new BorderLayout());
histArea = new JTextArea();
histArea.setEditable(false);
histArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
List<String[]> hist = readHistory(GROUP_HIST_FILE);
StringBuilder histSb = new StringBuilder();
for (String[] h : hist) histSb.append("[").append(h[2]).append("] ").append(h[0]).append(": ").append(h[1]).append("\n");
histArea.setText(histSb.toString());
histTab.add(new JScrollPane(histArea), BorderLayout.CENTER);

adminTabs.addTab("Users", userTab);
adminTabs.addTab("Group History", histTab);
adminPanel.add(adminTabs, BorderLayout.CENTER);
f.add(adminPanel);
        f.setSize(450, 700);
        f.setResizable(true);
        f.setLocation(200, 30);
        f.setUndecorated(true);
        f.getContentPane().setBackground(Color.WHITE);
        f.setVisible(true);
    }

    // ── ADMIN PANEL ───────────────────────────────────────────────
    
    void openAdminPanel() {
        JFrame admin = new JFrame("Admin Panel");
        admin.setSize(500, 500);
        admin.setResizable(true);
        admin.setLayout(new BorderLayout());
        admin.setLocationRelativeTo(f);

        JTabbedPane tabs = new JTabbedPane();

        // Tab 1: User management
        JPanel userTab = new JPanel(new BorderLayout());
        DefaultListModel<String> listModel = new DefaultListModel<>();
        refreshUserList(listModel);
        JList<String> userList = new JList<>(listModel);
        userList.setFont(new Font("Monospaced", Font.PLAIN, 13));
        userTab.add(new JScrollPane(userList), BorderLayout.CENTER);

        JPanel userBtns = new JPanel(new FlowLayout());
        JButton addUser = new JButton("Add User");
        JButton changePass = new JButton("Change Password");
        JButton deleteUser = new JButton("Delete User");
        userBtns.add(addUser);
        userBtns.add(changePass);
        userBtns.add(deleteUser);
        userTab.add(userBtns, BorderLayout.SOUTH);

        addUser.addActionListener(e -> {
            JTextField uField = new JTextField();
            JTextField pField = new JTextField();
            JTextField dField = new JTextField();
            Object[] fields = {"Username:", uField, "Password:", pField, "Display Name:", dField};
            int r = JOptionPane.showConfirmDialog(admin, fields, "Add User", JOptionPane.OK_CANCEL_OPTION);
            if (r == JOptionPane.OK_OPTION) {
                String u = uField.getText().trim(), p = pField.getText().trim(), d = dField.getText().trim();
                if (u.isEmpty() || p.isEmpty()) {
                    JOptionPane.showMessageDialog(admin, "Username and password required.");
                } else if (register(u, p, d)) {
                    JOptionPane.showMessageDialog(admin, "User '" + u + "' created!");
                    refreshUserList(listModel);
                } else {
                    JOptionPane.showMessageDialog(admin, "Username already exists.");
                }
            }
        });

        changePass.addActionListener(e -> {
            String sel = userList.getSelectedValue();
            if (sel == null) { JOptionPane.showMessageDialog(admin, "Select a user first."); return; }
            String uname = sel.split(" ")[0];
            String newPass = JOptionPane.showInputDialog(admin, "New password for '" + uname + "':");
            if (newPass != null && !newPass.trim().isEmpty()) {
                Map<String, Map<String, String>> users = parseUsers();
                if (users.containsKey(uname)) {
                    users.get(uname).put("password", newPass.trim());
                    writeUsers(users);
                    JOptionPane.showMessageDialog(admin, "Password updated.");
                    refreshUserList(listModel);
                }
            }
        });

        deleteUser.addActionListener(e -> {
            String sel = userList.getSelectedValue();
            if (sel == null) { JOptionPane.showMessageDialog(admin, "Select a user first."); return; }
            String uname = sel.split(" ")[0];
            int confirm = JOptionPane.showConfirmDialog(admin, "Delete user '" + uname + "'?");
            if (confirm == JOptionPane.YES_OPTION) {
                Map<String, Map<String, String>> users = parseUsers();
                users.remove(uname);
                writeUsers(users);
                refreshUserList(listModel);
                JOptionPane.showMessageDialog(admin, "User deleted.");
            }
        });

        // Tab 2: Group chat history
        JPanel histTab = new JPanel(new BorderLayout());
        JTextArea histArea = new JTextArea();
        histArea.setEditable(false);
        histArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        List<String[]> hist = readHistory(GROUP_HIST_FILE);
        StringBuilder histSb = new StringBuilder();
        for (String[] h : hist) histSb.append("[").append(h[2]).append("] ").append(h[0]).append(": ").append(h[1]).append("\n");
        histArea.setText(histSb.toString());
        histTab.add(new JScrollPane(histArea), BorderLayout.CENTER);

        tabs.addTab("Users", userTab);
        tabs.addTab("Group History", histTab);
        admin.add(tabs, BorderLayout.CENTER);
        admin.setVisible(true);
    }

    void refreshUserList(DefaultListModel<String> model) {
        model.clear();
        Map<String, Map<String, String>> users = parseUsers();
        for (Map.Entry<String, Map<String, String>> e : users.entrySet()) {
            String online = onlineUsers.containsKey(e.getKey()) ? " [ONLINE]" : "";
            model.addElement(e.getKey() + " | " + e.getValue().getOrDefault("displayName", e.getKey()) + online);
        }
    }

    // ── SEND (admin broadcasts to group) ─────────────────────────
    public void actionPerformed(ActionEvent ae) {
        try {
            String out = text.getText().trim();
            if (out.isEmpty()) return;
            if (out.length() > 200) { JOptionPane.showMessageDialog(f, "Max 200 chars."); return; }

            String fullMsg = "GROUP::" + username + ": " + out;

            JPanel p2 = formatLabel(username + ": " + out, true);
            JPanel right = new JPanel(new BorderLayout());
            right.setBackground(new Color(240, 240, 240));
            right.add(p2, BorderLayout.LINE_END);
            vertical.add(right);
            vertical.add(Box.createVerticalStrut(5));
            a1.add(vertical, BorderLayout.PAGE_START);

            broadcastToAll(fullMsg, null);
            appendGroupHistory(username, out);

            text.setText("");
            charCount.setText("0/200");
            f.repaint(); f.invalidate(); f.validate();
            SwingUtilities.invokeLater(() -> {
                JScrollBar bar = scrollPane.getVerticalScrollBar();
                bar.setValue(bar.getMaximum());
            });
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ── BROADCAST ─────────────────────────────────────────────────
    static void broadcastToAll(String msg, String excludeUser) {
        List<String> dead = new ArrayList<>();
        for (Map.Entry<String, DataOutputStream> e : onlineUsers.entrySet()) {
            if (e.getKey().equals(excludeUser)) continue;
            try { e.getValue().writeUTF(msg); }
            catch (Exception ex) { dead.add(e.getKey()); }
        }
        dead.forEach(onlineUsers::remove);
    }

    static void sendToUser(String targetUser, String msg) {
        DataOutputStream dout = onlineUsers.get(targetUser);
        if (dout != null) {
            try { dout.writeUTF(msg); }
            catch (Exception e) { onlineUsers.remove(targetUser); }
        }
    }

    // ── FORMAT BUBBLE ─────────────────────────────────────────────
    JPanel formatLabel(String out, boolean isSent) {
        JPanel panel = new JPanel();
        panel.setBackground(new Color(240, 240, 240));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel output = new JLabel("<html><p style=\"width:150px\">" + out + "</p></html>");
        output.setFont(new Font("Tahoma", Font.PLAIN, 16));
        output.setBackground(isSent ? new Color(37, 211, 102) : Color.WHITE);
        output.setOpaque(true);
        output.setBorder(new EmptyBorder(10, 15, 10, 15));
        panel.add(output);
        JLabel time = new JLabel(new SimpleDateFormat("HH:mm").format(Calendar.getInstance().getTime()) + (isSent ? " ✓" : ""));
        time.setFont(new Font("SAN_SERIF", Font.PLAIN, 11));
        time.setForeground(Color.GRAY);
        panel.add(time);
        return panel;
    }

    // ═══════════════════════════════════════════════════════════════
    //  MAIN
    // ═══════════════════════════════════════════════════════════════
    public static void main(String[] args) {
        Server server = new Server();

        try {
            ServerSocket skt = new ServerSocket(6001);
            System.out.println("Server started on port 6001");

            while (true) {
                Socket clientSocket = skt.accept();
                DataInputStream din   = new DataInputStream(clientSocket.getInputStream());
                DataOutputStream dout = new DataOutputStream(clientSocket.getOutputStream());

                // Handle each client in its own thread
                new Thread(() -> {
                    String loggedInUser = null;
                    try {
                        // ── AUTH HANDSHAKE ─────────────────────────────────
                        while (loggedInUser == null) {
                            String authMsg = din.readUTF(); // FORMAT: "LOGIN::user::pass" or "REGISTER::user::pass::displayName"

                            if (authMsg.startsWith("REGISTER::")) {
                                String[] parts = authMsg.split("::", 4);
                                if (parts.length < 3) { dout.writeUTF("AUTH_FAIL::Invalid format"); continue; }
                                String u = parts[1], p = parts[2], d = parts.length == 4 ? parts[3] : parts[1];
                                if (register(u, p, d)) {
                                    dout.writeUTF("AUTH_OK::" + d);
                                    loggedInUser = u;
                                } else {
                                    dout.writeUTF("AUTH_FAIL::Username already taken");
                                }

                            } else if (authMsg.startsWith("LOGIN::")) {
                                String[] parts = authMsg.split("::", 3);
                                if (parts.length < 3) { dout.writeUTF("AUTH_FAIL::Invalid format"); continue; }
                                String u = parts[1], p = parts[2];
                                if (authenticate(u, p)) {
                                    Map<String, String> rec = parseUsers().get(u);
                                    String displayName = rec.getOrDefault("displayName", u);
                                    dout.writeUTF("AUTH_OK::" + displayName);
                                    loggedInUser = u;
                                } else {
                                    dout.writeUTF("AUTH_FAIL::Wrong username or password");
                                }
                            }
                        }

                        // ── SEND ONLINE USERS LIST ─────────────────────────
                        onlineUsers.put(loggedInUser, dout);
                        int count = onlineUsers.size();
                        SwingUtilities.invokeLater(() ->
                                server.statusLabel.setText(count + " user(s) online ●"));

                        // Send online users to the new client
                        StringBuilder onlineList = new StringBuilder("ONLINE_USERS::");
                        for (String u : onlineUsers.keySet()) onlineList.append(u).append(",");
                        dout.writeUTF(onlineList.toString());

                        // Notify others this user came online
                        broadcastToAll("USER_JOINED::" + loggedInUser, loggedInUser);

                        // ── SEND GROUP HISTORY ─────────────────────────────
                        List<String[]> groupHist = readHistory(GROUP_HIST_FILE);
                        dout.writeUTF("HISTORY_START::GROUP");
                        for (String[] h : groupHist) {
                            dout.writeUTF("HISTORY_MSG::" + h[0] + "::" + h[1] + "::" + h[2]);
                        }
                        dout.writeUTF("HISTORY_END::GROUP");

                        final String finalUser = loggedInUser;

                        // ── MESSAGE LOOP ───────────────────────────────────
                        while (true) {
                            String msg = din.readUTF();

                            if (msg.equals("READ_RECEIPT")) continue;

                            // Typing indicators
                            if (msg.startsWith("TYPING::")) {
                                broadcastToAll(msg, finalUser);
                                continue;
                            }
                            if (msg.equals("STOPPED_TYPING")) {
                                broadcastToAll("STOPPED_TYPING::" + finalUser, finalUser);
                                continue;
                            }

                            // Group history request (on-demand, for chat switching)
                            if (msg.equals("GROUP_HISTORY")) {
                                List<String[]> grpHist = readHistory(GROUP_HIST_FILE);
                                dout.writeUTF("HISTORY_START::GROUP");
                                for (String[] h : grpHist) {
                                    dout.writeUTF("HISTORY_MSG::" + h[0] + "::" + h[1] + "::" + h[2]);
                                }
                                dout.writeUTF("HISTORY_END::GROUP");
                                continue;
                            }

                            // DM history request: "DM_HISTORY::otherUser"
                            if (msg.startsWith("THREAD_REPLY::")) {
    broadcastToAll(msg, finalUser);
    continue;
}
                            
                            
                            if (msg.startsWith("DM_HISTORY::")) {
                                String other = msg.substring(12);
                                List<String[]> dmHist = readHistory(dmFilePath(finalUser, other));
                                dout.writeUTF("HISTORY_START::DM::" + other);
                                for (String[] h : dmHist) {
                                    dout.writeUTF("HISTORY_MSG::" + h[0] + "::" + h[1] + "::" + h[2]);
                                }
                                dout.writeUTF("HISTORY_END::DM::" + other);
                                continue;
                            }

                            // Selective message delete
                            // FORMAT: DELETE_MSG::GROUP::sender::msgBody
                            //      or DELETE_MSG::DM::otherUser::sender::msgBody
                            if (msg.startsWith("DELETE_MSG::")) {
                                String[] pts = msg.split("::", 5);
                                if (pts.length >= 4 && pts[1].equals("GROUP")) {
                                    deleteFromHistory(GROUP_HIST_FILE, pts[2], pts[3]);
                                    broadcastToAll("MSG_DELETED::GROUP::" + pts[2] + "::" + pts[3], null);
                                    // Refresh admin panel history view
                                    final Server srv = server;
                                    SwingUtilities.invokeLater(() -> {
                                        List<String[]> updated = readHistory(GROUP_HIST_FILE);
                                        StringBuilder sb = new StringBuilder();
                                        for (String[] h : updated)
                                            sb.append("[").append(h[2]).append("] ").append(h[0]).append(": ").append(h[1]).append("\n");
                                        if (srv.histArea != null) srv.histArea.setText(sb.toString());
                                    });
                                } else if (pts.length == 5 && pts[1].equals("DM")) {
                                    // pts: DELETE_MSG::DM::otherUser::sender::msgBody
                                    String otherUser = pts[2];
                                    deleteFromHistory(dmFilePath(finalUser, otherUser), pts[3], pts[4]);
                                    String notif = "MSG_DELETED::DM::" + otherUser + "::" + pts[3] + "::" + pts[4];
                                    sendToUser(otherUser, notif);
                                    dout.writeUTF(notif);
                                }
                                continue;
                            }

                            // Private (DM) message: "DM::targetUser::message text"
                            if (msg.startsWith("DM::")) {
                                String[] parts = msg.split("::", 3);
                                if (parts.length < 3) continue;
                                String target = parts[1], text = parts[2];
                                String fwd = "DM_FROM::" + finalUser + "::" + text;
                                sendToUser(target, fwd);
                                appendDmHistory(finalUser, target, text);
                                try { dout.writeUTF("READ_RECEIPT"); } catch (Exception ex) {}
                                continue;
                            }

                            // Group message: "GROUP::sender: message"
                            if (msg.startsWith("GROUP::")) {
                                String content = msg.substring(7); // "sender: message"
                                broadcastToAll(msg, finalUser);
                                // Show on server UI
                                final String fc = content;
                                SwingUtilities.invokeLater(() -> {
                                    JPanel panel = server.formatLabel(fc, false);
                                    JPanel left = new JPanel(new BorderLayout());
                                    left.setBackground(new Color(240, 240, 240));
                                    left.add(panel, BorderLayout.LINE_START);
                                    server.vertical.add(left);
                                    server.vertical.add(Box.createVerticalStrut(5));
                                    server.a1.add(server.vertical, BorderLayout.PAGE_START);
                                    server.f.validate(); server.f.repaint();
                                    JScrollBar bar = server.scrollPane.getVerticalScrollBar();
                                    bar.setValue(bar.getMaximum());
                                });
                                // Extract just sender and text for history
                                int colonIdx = content.indexOf(": ");
                                if (colonIdx > 0) appendGroupHistory(content.substring(0, colonIdx), content.substring(colonIdx + 2));
                                Toolkit.getDefaultToolkit().beep();
                                try { dout.writeUTF("READ_RECEIPT"); } catch (Exception ex) {}
                            }
                        }

                    } catch (Exception e) {
                        // Client disconnected
                        if (loggedInUser != null) {
                            onlineUsers.remove(loggedInUser);
                            broadcastToAll("USER_LEFT::" + loggedInUser, null);
                            int n = onlineUsers.size();
                            SwingUtilities.invokeLater(() ->
                                    server.statusLabel.setText(n + " user(s) online ●"));
                        }
                    }
                }).start();
            }
        } catch (Exception e) { e.printStackTrace(); }
    }
}