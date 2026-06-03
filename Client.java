import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.text.*;
import java.net.*;
import java.io.*;

/**
 * Intelligent Secure Messaging Platform — Client  (UI Upgrade v2)
 *
 * Full dark-theme redesign: custom-painted rounded bubbles, modern sidebar,
 * polished dialogs, smooth hover effects. All 4 features preserved.
 *
 *   1. Chat Summary  (BriefSummarizer / AcademicSummarizer / MeetingSummarizer)
 *   2. Parallel Threads  (ThreadChat)
 *   3. ELI5  (SimpleExplanation / BulletPointExplanation / ShortSummaryExplanation)
 *   4. AI Firewall  (ScamDetector + sub-detectors)
 */
public class Client implements ActionListener {

    // ── Colour palette ─────────────────────────────────────────────
    static final Color C_BG         = new Color(13,  17,  23);
    static final Color C_PANEL      = new Color(22,  27,  34);
    static final Color C_SIDEBAR    = new Color(18,  22,  29);
    static final Color C_HEADER     = new Color(16,  20,  27);
    static final Color C_INPUT_BG   = new Color(30,  36,  46);
    static final Color C_BUBBLE_OUT = new Color(0,  132, 255);
    static final Color C_BUBBLE_IN  = new Color(36,  42,  54);
    static final Color C_TEXT       = new Color(230, 237, 243);
    static final Color C_MUTED      = new Color(125, 133, 144);
    static final Color C_ACCENT     = new Color(0,  132, 255);
    static final Color C_SUCCESS    = new Color(35,  197, 114);
    static final Color C_WARN       = new Color(255, 165,   0);
    static final Color C_DANGER     = new Color(220,  53,  69);
    static final Color C_BORDER     = new Color(48,   54,  64);
    static final Color C_HOVER      = new Color(44,   51,  63);
    static final Color C_SEL        = new Color(0,   100, 200);

    // ── Network ────────────────────────────────────────────────────
    DataOutputStream dout;
    DataInputStream  din;

    // ── Session ────────────────────────────────────────────────────
    String username    = "";
    String displayName = "";
    String currentChat = "GROUP";

    List<String>            onlineUsers  = new ArrayList<>();
    List<String>            chatMessages = new ArrayList<>();
    Map<String, ThreadChat> threadMap    = new LinkedHashMap<>();
    // ── Selective delete: maps "sender::msgBody" -> content panel ──
    Map<String, JPanel>     bubblePanels = new LinkedHashMap<>();

    // ── Feature strategies ─────────────────────────────────────────
    private Summarizer          activeSummarizer    = new BriefSummarizer();
    private ExplanationStrategy explanationStrategy = new SimpleExplanation();
    private final ScamDetector  scamDetector        = new ScamDetector();

    // ── UI references ──────────────────────────────────────────────
    JFrame     f             = new JFrame();
    JTextField text;
    JPanel     chatArea;
    Box        vertical      = Box.createVerticalBox();
    JScrollPane scrollPane;
    JLabel     statusLabel;
    JLabel     charCount;
    JLabel     chatTitleLabel;
    JList<String>            userList;
    DefaultListModel<String> userListModel = new DefaultListModel<>();

    static int windowCount = 0;
    String[] emojis = {"😊","😂","❤️","👍","😢","🔥","🎉","😎","🙏","😅"};

    Client() { showAuthScreen(); }

    // ═══════════════════════════════════════════════════════════════
    //  AUTH SCREEN
    // ═══════════════════════════════════════════════════════════════
    void showAuthScreen() {
        JFrame auth = new JFrame("SyncUp — Sign In");
        auth.setSize(420, 500);
        auth.setResizable(true);
        auth.setLayout(null);
        auth.setLocationRelativeTo(null);
        auth.getContentPane().setBackground(C_BG);

       

        ImageIcon logoIcon = new ImageIcon(getClass().getResource("syncup_logo.png"));
Image scaled = logoIcon.getImage().getScaledInstance(120, 40, Image.SCALE_SMOOTH);
JLabel logoLabel = new JLabel(new ImageIcon(scaled));
logoLabel.setBounds(150, 20, 120, 40);
auth.add(logoLabel);
        
        JLabel title = new JLabel("SyncUp", SwingConstants.CENTER);
        title.setBounds(0, 64, 420, 30);
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(C_TEXT);
        auth.add(title);

        JLabel sub = new JLabel("Intelligent · Secure · Private", SwingConstants.CENTER);
        sub.setBounds(0, 96, 420, 18);
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        sub.setForeground(C_MUTED);
        auth.add(sub);

        // Card (rounded panel)
        RoundedPanel card = new RoundedPanel(14, C_PANEL, C_BORDER);
        card.setLayout(null);
        card.setBounds(30, 125, 360, 330);
        auth.add(card);

        addDarkLabel(card, "Username",              22,  14, 316);
        JTextField uField = addDarkField(card,      22,  34, 316);
        addDarkLabel(card, "Password",              22,  80, 316);
        JPasswordField pField = new JPasswordField();
        styleField(pField);
        pField.setBounds(22, 100, 316, 36);
        card.add(pField);
        addDarkLabel(card, "Display Name (register only)", 22, 146, 316);
        JTextField dField = addDarkField(card,      22, 166, 316);

        JLabel msgLbl = new JLabel("", SwingConstants.CENTER);
        msgLbl.setBounds(0, 212, 360, 18);
        msgLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        msgLbl.setForeground(C_DANGER);
        card.add(msgLbl);

        ModernButton loginBtn = new ModernButton("Sign In", C_ACCENT);
        loginBtn.setBounds(22, 240, 148, 40);
        card.add(loginBtn);
        ModernButton regBtn = new ModernButton("Register", new Color(40, 167, 69));
        regBtn.setBounds(190, 240, 148, 40);
        card.add(regBtn);

        JLabel footer = new JLabel("© 2025 SyncUp", SwingConstants.CENTER);
        footer.setBounds(0, 462, 420, 16);
        footer.setFont(new Font("SansSerif", Font.PLAIN, 10));
        footer.setForeground(C_MUTED);
        auth.add(footer);

        auth.setVisible(true);

        loginBtn.addActionListener(e -> {
            String u = uField.getText().trim(), p = new String(pField.getPassword()).trim();
            if (u.isEmpty() || p.isEmpty()) { msgLbl.setText("Enter username and password."); return; }
            msgLbl.setForeground(C_ACCENT); msgLbl.setText("Connecting…");
            tryConnect(u, p, null, auth, msgLbl);
        });
        regBtn.addActionListener(e -> {
            String u = uField.getText().trim(), p = new String(pField.getPassword()).trim(), d = dField.getText().trim();
            if (u.isEmpty() || p.isEmpty()) { msgLbl.setText("Username and password required."); return; }
            if (p.length() < 4) { msgLbl.setText("Password must be ≥ 4 characters."); return; }
            msgLbl.setForeground(C_ACCENT); msgLbl.setText("Registering…");
            tryConnect(u, p, d.isEmpty() ? u : d, auth, msgLbl);
        });
        KeyAdapter enter = new KeyAdapter() {
            public void keyPressed(KeyEvent e) { if (e.getKeyCode() == KeyEvent.VK_ENTER) loginBtn.doClick(); }
        };
        uField.addKeyListener(enter); pField.addKeyListener(enter);
    }

    // ═══════════════════════════════════════════════════════════════
    //  NETWORK
    // ═══════════════════════════════════════════════════════════════
    void tryConnect(String u, String p, String dispArg, JFrame authFrame, JLabel msgLbl) {
        new Thread(() -> {
            try {
                Socket s = new Socket("127.0.0.1", 6001);
                din  = new DataInputStream(s.getInputStream());
                dout = new DataOutputStream(s.getOutputStream());
                dout.writeUTF(dispArg == null
                        ? "LOGIN::" + u + "::" + p
                        : "REGISTER::" + u + "::" + p + "::" + dispArg);
                String resp = din.readUTF();
                if (resp.startsWith("AUTH_OK::")) {
                    username = u; displayName = resp.substring(9);
                    SwingUtilities.invokeLater(() -> { authFrame.dispose(); buildMainUI(); startListening(); });
                } else {
                    String reason = resp.startsWith("AUTH_FAIL::") ? resp.substring(11) : "Authentication failed";
                    SwingUtilities.invokeLater(() -> { msgLbl.setForeground(C_DANGER); msgLbl.setText(reason); });
                    s.close();
                }
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> { msgLbl.setForeground(C_DANGER); msgLbl.setText("Cannot connect to server."); });
            }
        }).start();
    }

    // ═══════════════════════════════════════════════════════════════
    //  MAIN UI
    // ═══════════════════════════════════════════════════════════════
    void buildMainUI() {
        windowCount++;
        int xPos = 150 + 500 * windowCount;
        Dimension sc = Toolkit.getDefaultToolkit().getScreenSize();
        if (xPos + 780 > sc.width) xPos = 60;

        f.setLayout(null);
        f.setSize(780, 760);
        f.setResizable(true);
        f.setLocation(xPos, 30);
        f.setUndecorated(true);
        f.getContentPane().setBackground(C_BG);

        // ── Custom title bar ──────────────────────────────────────
        JPanel tb = new JPanel(null);
        tb.setBackground(C_HEADER);
        tb.setBounds(0, 0, 780, 28);
        tb.setBorder(BorderFactory.createMatteBorder(0,0,1,0, C_BORDER));
        f.add(tb);

        JLabel appName = new JLabel("  🔐 SecureChat");
        appName.setBounds(0, 0, 260, 28);
        appName.setFont(new Font("SansSerif", Font.BOLD, 11));
        appName.setForeground(C_MUTED);
        tb.add(appName);

        // Drag
        final int[] dp = new int[2];
        tb.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) { dp[0] = e.getX(); dp[1] = e.getY(); }
        });
        tb.addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseDragged(MouseEvent e) {
                Point loc = f.getLocation();
                f.setLocation(loc.x + e.getX() - dp[0], loc.y + e.getY() - dp[1]);
            }
        });

        // Window controls
        String[] ctl = {"–", "□", "✕"};
        Color[] cc   = {C_MUTED, C_MUTED, C_DANGER};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            JLabel cl = new JLabel(ctl[i], SwingConstants.CENTER);
            cl.setBounds(780 - 30 * (3 - i), 0, 30, 28);
            cl.setFont(new Font("SansSerif", Font.PLAIN, 13));
            cl.setForeground(cc[i]);
            cl.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            cl.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) {
                    if (idx == 0) f.setState(JFrame.ICONIFIED);
                    else if (idx == 1) { f.dispose(); new Client(); }
                    else f.dispose();
                }
                public void mouseEntered(MouseEvent e) { cl.setOpaque(true); cl.setBackground(C_HOVER); }
                public void mouseExited (MouseEvent e) { cl.setOpaque(false); }
            });
            tb.add(cl);
        }

        // ── Header bar ────────────────────────────────────────────
        JPanel header = new JPanel(null);
        header.setBackground(C_HEADER);
        header.setBounds(0, 28, 780, 64);
        header.setBorder(BorderFactory.createMatteBorder(0,0,1,0, C_BORDER));
        f.add(header);

        // Avatar circle
        JPanel avatar = makeAvatarCircle(displayName, 40, C_ACCENT);
        avatar.setBounds(12, 12, 40, 40);
        header.add(avatar);

        chatTitleLabel = new JLabel("👥 Group Chat");
        chatTitleLabel.setBounds(62, 10, 380, 24);
        chatTitleLabel.setFont(new Font("SansSerif", Font.BOLD, 17));
        chatTitleLabel.setForeground(C_TEXT);
        header.add(chatTitleLabel);

        statusLabel = new JLabel("Connecting…");
        statusLabel.setBounds(62, 36, 380, 16);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        statusLabel.setForeground(C_MUTED);
        header.add(statusLabel);

        JLabel meLabel = new JLabel("👤 " + displayName);
        meLabel.setBounds(530, 22, 240, 20);
        meLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        meLabel.setForeground(C_MUTED);
        header.add(meLabel);

        // ── Sidebar ───────────────────────────────────────────────
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBounds(0, 92, 182, 610);
        sidebar.setBackground(C_SIDEBAR);
        sidebar.setBorder(BorderFactory.createMatteBorder(0,0,0,1, C_BORDER));
        f.add(sidebar);

        JPanel sideTop = new JPanel(null);
        sideTop.setBackground(C_SIDEBAR);
        sideTop.setPreferredSize(new Dimension(182, 38));
        JLabel sideTitle = new JLabel("  💬 Chats");
        sideTitle.setBounds(0, 0, 182, 38);
        sideTitle.setFont(new Font("SansSerif", Font.BOLD, 13));
        sideTitle.setForeground(C_MUTED);
        sideTop.add(sideTitle);
        sidebar.add(sideTop, BorderLayout.NORTH);

        userListModel.addElement("👥 Group Chat");
        userList = new JList<>(userListModel);
        userList.setBackground(C_SIDEBAR);
        userList.setForeground(C_TEXT);
        userList.setFont(new Font("SansSerif", Font.PLAIN, 13));
        userList.setSelectionBackground(C_SEL);
        userList.setSelectionForeground(Color.WHITE);
        userList.setFixedCellHeight(44);
        userList.setSelectedIndex(0);
        userList.setBorder(new EmptyBorder(2,0,2,0));
        userList.setCellRenderer(new SidebarRenderer());
        JScrollPane ssp = new JScrollPane(userList);
        ssp.setBorder(null);
        ssp.getViewport().setBackground(C_SIDEBAR);
        styleScroll(ssp.getVerticalScrollBar());
        sidebar.add(ssp, BorderLayout.CENTER);

        userList.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                String sel = userList.getSelectedValue();
                if (sel == null) return;
                if (sel.contains("Group Chat")) { switchToGroup(); return; }
                String target = sel.replaceAll("[🟢⚪🔴] ","").replace(" (new)","").trim();
                if (!target.equals(username)) switchToDM(target);
            }
        });

        // ── Chat scroll area ──────────────────────────────────────
        chatArea = new JPanel();
        chatArea.setBackground(C_BG);
        chatArea.setLayout(new BorderLayout());
        scrollPane = new JScrollPane(chatArea);
        scrollPane.setBounds(185, 92, 595, 602);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(C_BG);
        styleScroll(scrollPane.getVerticalScrollBar());
        f.add(scrollPane);

        // ── Bottom bar ────────────────────────────────────────────
        JPanel bottom = new JPanel(null);
        bottom.setBackground(C_PANEL);
        bottom.setBounds(0, 694, 780, 66);
        bottom.setBorder(BorderFactory.createMatteBorder(1,0,0,0, C_BORDER));
        f.add(bottom);

        charCount = new JLabel("0/200");
        charCount.setBounds(188, 4, 55, 13);
        charCount.setFont(new Font("SansSerif", Font.PLAIN, 10));
        charCount.setForeground(C_MUTED);
        bottom.add(charCount);

        RoundedField inputField = new RoundedField();
        inputField.setBounds(185, 18, 362, 36);
        bottom.add(inputField);
        text = inputField;

        text.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                int len = text.getText().length();
                charCount.setText(len + "/200");
                charCount.setForeground(len > 190 ? C_WARN : C_MUTED);
                try { if (dout != null) dout.writeUTF(len > 0 ? "TYPING::"+displayName : "STOPPED_TYPING"); } catch (Exception ex) {}
            }
        });

        ModernButton summBtn = new ModernButton("📋 Summary", new Color(88, 101, 242));
        summBtn.setBounds(558, 20, 108, 32);
        summBtn.addActionListener(e -> openSummaryDialog());
        bottom.add(summBtn);

        ModernButton emojiBtn = new ModernButton("😊", C_INPUT_BG);
        emojiBtn.setBounds(670, 20, 36, 32);
        bottom.add(emojiBtn);
        JPopupMenu ep = darkPopup();
        ep.setLayout(new GridLayout(2, 5, 2, 2));
        for (String em : emojis) {
            JMenuItem it = new JMenuItem(em);
            it.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
            it.setBackground(C_PANEL); it.setForeground(C_TEXT);
            it.addActionListener(ev -> text.setText(text.getText() + em));
            ep.add(it);
        }
        emojiBtn.addActionListener(e -> ep.show(emojiBtn, 0, -ep.getPreferredSize().height));

        ModernButton sendBtn = new ModernButton("▶", C_ACCENT);
        sendBtn.setBounds(710, 20, 52, 32);
        sendBtn.addActionListener(this);
        bottom.add(sendBtn);
        text.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) { if (e.getKeyCode() == KeyEvent.VK_ENTER) sendBtn.doClick(); }
        });

        f.setVisible(true);
    }

    // ═══════════════════════════════════════════════════════════════
    //  FEATURE 1 — SUMMARY DIALOG
    // ═══════════════════════════════════════════════════════════════
    void openSummaryDialog() {
        JDialog d = darkDialog(f, "📋 Chat Summary", 560, 580);
        d.add(dialogHeader("📋 Intelligent Chat Summarizer", new Color(88, 101, 242)), BorderLayout.NORTH);

        JPanel sel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        sel.setBackground(C_PANEL);
        sel.setBorder(BorderFactory.createMatteBorder(0,0,1,0, C_BORDER));
        JLabel h = plainLabel("Summary style:", C_MUTED, 12); sel.add(h);
        ButtonGroup bg = new ButtonGroup();
        DarkRadio brief    = new DarkRadio("📋 Brief",    true);
        DarkRadio academic = new DarkRadio("📚 Academic", false);
        DarkRadio meeting  = new DarkRadio("📅 Meeting",  false);
        for (DarkRadio r : new DarkRadio[]{brief, academic, meeting}) { bg.add(r); sel.add(r); }
        d.add(sel, BorderLayout.PAGE_START);

        JTextArea res = darkTextArea("← Select a style and click Generate.");
        JScrollPane sp = darkScroll(res);
        d.add(sp, BorderLayout.CENTER);

        JPanel btm = btnRow();
        ModernButton gen   = new ModernButton("⚡ Generate", new Color(88, 101, 242));
        ModernButton close = new ModernButton("Close", C_INPUT_BG);
        gen.setPreferredSize(new Dimension(130, 34));
        close.setPreferredSize(new Dimension(80, 34));
        btm.add(gen); btm.add(close);
        d.add(btm, BorderLayout.SOUTH);

        gen.addActionListener(e -> {
            if (brief.isSelected())         activeSummarizer = new BriefSummarizer();
            else if (academic.isSelected()) activeSummarizer = new AcademicSummarizer();
            else                            activeSummarizer = new MeetingSummarizer();
            List<String> snap;
            synchronized (chatMessages) { snap = new ArrayList<>(chatMessages); }
            res.setText(activeSummarizer.summarize(snap));
            res.setCaretPosition(0);
        });
        close.addActionListener(e -> d.dispose());
        d.setVisible(true);
    }

    // ═══════════════════════════════════════════════════════════════
    //  CHAT SWITCHING
    // ═══════════════════════════════════════════════════════════════
    void switchToGroup() {
        currentChat = "GROUP"; chatTitleLabel.setText("👥 Group Chat");
        vertical = Box.createVerticalBox(); chatArea.removeAll();
        chatArea.add(vertical, BorderLayout.PAGE_START);
        f.repaint(); f.validate(); scrollToBottom();
        try { dout.writeUTF("GROUP_HISTORY"); } catch (Exception e) {}
    }

    void switchToDM(String target) {
        currentChat = target; chatTitleLabel.setText("💬 " + target);
        vertical = Box.createVerticalBox(); chatArea.removeAll();
        chatArea.add(vertical, BorderLayout.PAGE_START);
        f.repaint(); f.validate();
        try { dout.writeUTF("DM_HISTORY::" + target); } catch (Exception e) {}
    }

    // ═══════════════════════════════════════════════════════════════
    //  NETWORK LISTENER
    // ═══════════════════════════════════════════════════════════════
    void startListening() {
        new Thread(() -> {
            try {
                SwingUtilities.invokeLater(() -> { statusLabel.setText("● Online"); statusLabel.setForeground(C_SUCCESS); });
                while (true) {
                    String msg = din.readUTF();
                    if (msg.startsWith("ONLINE_USERS::")) {
                        String[] pts = msg.substring(14).split(",");
                        SwingUtilities.invokeLater(() -> {
                            onlineUsers.clear();
                            for (String u : pts) if (!u.isEmpty()) onlineUsers.add(u);
                            rebuildUserList();
                        }); continue;
                    }
                    if (msg.startsWith("USER_JOINED::")) {
                        String u = msg.substring(13);
                        SwingUtilities.invokeLater(() -> { if (!onlineUsers.contains(u)) onlineUsers.add(u); rebuildUserList(); showSys(u+" joined"); }); continue;
                    }
                    if (msg.startsWith("USER_LEFT::")) {
                        String u = msg.substring(11);
                        SwingUtilities.invokeLater(() -> { onlineUsers.remove(u); rebuildUserList(); showSys(u+" left"); }); continue;
                    }
                    if (msg.startsWith("TYPING::")) {
                        String ty = msg.replace("TYPING::","");
                        SwingUtilities.invokeLater(() -> statusLabel.setText(ty + " is typing…")); continue;
                    }
                    if (msg.startsWith("STOPPED_TYPING")) {
                        SwingUtilities.invokeLater(() -> { statusLabel.setText("● Online"); statusLabel.setForeground(C_SUCCESS); }); continue;
                    }
                    if (msg.equals("READ_RECEIPT")) continue;
                    if (msg.startsWith("HISTORY_START::")) {
                        String ctx = msg.substring(15);
                        List<String[]> hist = new ArrayList<>();
                        while (true) {
                            String hl = din.readUTF();
                            if (hl.startsWith("HISTORY_END::")) break;
                            if (hl.startsWith("HISTORY_MSG::")) { String[] p = hl.substring(13).split("::",3); if (p.length>=2) hist.add(p); }
                        }
                        final List<String[]> fH = hist; final String fC = ctx;
                        SwingUtilities.invokeLater(() -> {
                            boolean isGrp = fC.equals("GROUP");
                            boolean isDm  = fC.startsWith("DM::") && fC.substring(4).equals(currentChat);
                            if ((isGrp && currentChat.equals("GROUP")) || isDm) {
                                vertical = Box.createVerticalBox(); chatArea.removeAll();
                                synchronized (chatMessages) { chatMessages.clear(); }
                                for (String[] h : fH) {
                                    boolean mine = h[0].equals(username);
                                    String lbl = h[0]+": "+h[1]+(h.length>2&&!h[2].isEmpty()?"  "+h[2]:"");
                                    addBubble(lbl, mine, true);
                                    synchronized (chatMessages) { chatMessages.add(lbl); }
                                }
                                chatArea.add(vertical, BorderLayout.PAGE_START);
                                f.validate(); f.repaint(); scrollToBottom();
                            }
                        }); continue;
                    }
if (msg.startsWith("THREAD_REPLY::")) {
    String[] pts = msg.split("::", 3);
    if (pts.length == 3) {
        String parentMsg = pts[1], reply = pts[2];
        SwingUtilities.invokeLater(() -> {
            ThreadChat tc = threadMap.computeIfAbsent(parentMsg, ThreadChat::new);
            tc.addReply(reply);
        });
    }
    continue;
}


                    if (msg.startsWith("GROUP::")) {
                        String c = msg.substring(7);
                        SwingUtilities.invokeLater(() -> {
                            if (currentChat.equals("GROUP")) {
                                addBubble(c, false, false);
                                synchronized (chatMessages) { chatMessages.add(c); }
                                chatArea.add(vertical, BorderLayout.PAGE_START);
                                f.validate(); f.repaint(); scrollToBottom();
                            }
                        }); Toolkit.getDefaultToolkit().beep(); continue;
                    }
                    if (msg.startsWith("DM_FROM::")) {
                        String[] pts = msg.split("::",3);
                        if (pts.length<3) continue;
                        String from = pts[1], dt = pts[2];
                        SwingUtilities.invokeLater(() -> {
                            if (currentChat.equals(from)) {
                                String lbl = from+": "+dt;
                                addBubble(lbl, false, false);
                                synchronized (chatMessages) { chatMessages.add(lbl); }
                                chatArea.add(vertical, BorderLayout.PAGE_START);
                                f.validate(); f.repaint(); scrollToBottom();
                            } else highlightDM(from);
                        }); Toolkit.getDefaultToolkit().beep(); continue;
                    }
                    // Selective delete: server broadcasts MSG_DELETED to all clients
                    if (msg.startsWith("MSG_DELETED::")) {
                        // FORMAT: MSG_DELETED::GROUP::sender::msgBody
                        //      or MSG_DELETED::DM::otherUser::sender::msgBody
                        String[] pts = msg.split("::", 5);
                        if (pts.length >= 4) {
                            String sender  = pts[2];
                            String body    = pts.length == 5 ? pts[4] : pts[3];
                            String key     = sender + "::" + body;
                            String fullLbl = sender + ": " + body;
                            SwingUtilities.invokeLater(() -> {
                                JPanel p = bubblePanels.remove(key);
                                if (p != null) { vertical.remove(p); vertical.revalidate(); vertical.repaint(); }
                                synchronized (chatMessages) { chatMessages.remove(fullLbl); }
                            });
                        }
                        continue;
                    }
                }
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> { statusLabel.setText("● Disconnected"); statusLabel.setForeground(C_DANGER); });
            }
        }).start();
    }

    // ═══════════════════════════════════════════════════════════════
    //  SEND MESSAGE
    // ═══════════════════════════════════════════════════════════════
    @Override
    public void actionPerformed(ActionEvent ae) {
        try {
            String out = text.getText().trim();
            if (out.isEmpty()) return;
            if (out.length() > 200) { JOptionPane.showMessageDialog(f,"Max 200 characters!"); return; }
            String full = displayName+": "+out;
            addBubble(full, true, false);
            synchronized (chatMessages) { chatMessages.add(full); }
            chatArea.add(vertical, BorderLayout.PAGE_START);
            if (currentChat.equals("GROUP")) dout.writeUTF("GROUP::"+full);
            else dout.writeUTF("DM::"+currentChat+"::"+out);
            try { dout.writeUTF("STOPPED_TYPING"); } catch (Exception ex) {}
            text.setText(""); charCount.setText("0/200");
            f.repaint(); f.invalidate(); f.validate(); scrollToBottom();
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ═══════════════════════════════════════════════════════════════
    //  CHAT BUBBLE
    // ═══════════════════════════════════════════════════════════════
    void addBubble(String out, boolean isSent, boolean isHistory) {

        // Feature 4: scan
        String body = extractBody(out);
        ScanResult scan = scamDetector.scan(body);
        boolean alerted = scan.getLevel() != ThreatLevel.SAFE;

        // Feature 2: thread
        ThreadChat thread = threadMap.computeIfAbsent(out, ThreadChat::new);

        // Bubble background
        Color bubbleBg;
        if (alerted) {
            bubbleBg = scan.getLevel() == ThreatLevel.DANGEROUS ? new Color(70,18,18) : new Color(65,45,5);
        } else {
            bubbleBg = isSent ? C_BUBBLE_OUT : C_BUBBLE_IN;
        }

        // Reply-count label (needs reference for thread popup callback)
        JLabel replyLbl = new JLabel(replyText(thread));
        replyLbl.setFont(new Font("SansSerif", Font.PLAIN, 10));
        replyLbl.setForeground(C_ACCENT);

        // Content panel
        JPanel content = new JPanel();
        content.setBackground(C_BG);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        // Bubble
        Bubble bubble = new Bubble(out, isSent, bubbleBg);
        JPanel bRow = flowPanel(isSent ? FlowLayout.RIGHT : FlowLayout.LEFT);
        bRow.add(bubble);
        content.add(Box.createVerticalStrut(4));
        content.add(bRow);

        // Threat badge
        if (alerted) {
            JPanel bBadge = flowPanel(isSent ? FlowLayout.RIGHT : FlowLayout.LEFT);
            bBadge.add(new ThreatBadge(scan));
            content.add(bBadge);
        }

        // Meta row: time + reply count
        JPanel meta = flowPanel(isSent ? FlowLayout.RIGHT : FlowLayout.LEFT);
        JLabel timeLbl = new JLabel(new SimpleDateFormat("HH:mm").format(new Date()) + (isSent ? " ✓" : ""));
        timeLbl.setFont(new Font("SansSerif", Font.PLAIN, 10));
        timeLbl.setForeground(C_MUTED);
        meta.add(timeLbl);
        meta.add(replyLbl);
        content.add(meta);

        // Action buttons
        JPanel btns = flowPanel(isSent ? FlowLayout.RIGHT : FlowLayout.LEFT);
        PillButton threadBtn  = new PillButton("🧵 Thread");
        PillButton explainBtn = new PillButton("💡 ELI5");
        threadBtn.addActionListener(e -> openThreadPopup(out, thread, replyLbl));
        explainBtn.addActionListener(e -> openExplainDialog(out));
        btns.add(threadBtn); btns.add(explainBtn);

        // Register ALL bubbles so MSG_DELETED can remove them on any client
        {
            String _sender = out.contains(": ") ? out.substring(0, out.indexOf(": ")) : displayName;
            String _body   = extractBody(out);
            bubblePanels.put(_sender + "::" + _body, content);
        }

        // Selective delete button — only own messages
        if (isSent) {
            String senderPart = out.contains(": ") ? out.substring(0, out.indexOf(": ")) : displayName;
            String bodyPart   = extractBody(out);
            String bubbleKey  = senderPart + "::" + bodyPart;
            PillButton delBtn = new PillButton("🗑 Delete");
            delBtn.setBackground(new Color(80, 20, 20));
            delBtn.setForeground(C_DANGER);
            delBtn.addActionListener(e -> {
                try {
                    if (currentChat.equals("GROUP"))
                        dout.writeUTF("DELETE_MSG::GROUP::" + senderPart + "::" + bodyPart);
                    else
                        dout.writeUTF("DELETE_MSG::DM::" + currentChat + "::" + senderPart + "::" + bodyPart);
                    JPanel p = bubblePanels.remove(bubbleKey);
                    if (p != null) { vertical.remove(p); vertical.revalidate(); vertical.repaint(); }
                    synchronized (chatMessages) { chatMessages.remove(out); }
                } catch (Exception ex) { ex.printStackTrace(); }
            });
            btns.add(delBtn);
        }

        if (alerted) {
            PillButton warnBtn = new PillButton("🚨 Details");
            warnBtn.setBackground(new Color(60,15,15));
            warnBtn.addActionListener(e -> showScamWarning(out, scan));
            btns.add(warnBtn);
            if (!isHistory && scan.getLevel() == ThreatLevel.DANGEROUS)
                SwingUtilities.invokeLater(() -> showScamWarning(out, scan));
        }
        content.add(btns);
        content.add(Box.createVerticalStrut(4));

        vertical.add(content);
        vertical.add(Box.createVerticalStrut(2));
    }

    // ═══════════════════════════════════════════════════════════════
    //  FEATURE 4: Scam warning
    // ═══════════════════════════════════════════════════════════════
    void showScamWarning(String orig, ScanResult res) {
        Color ac = res.getLevel() == ThreatLevel.DANGEROUS ? C_DANGER : C_WARN;
        JDialog d = darkDialog(f, "🚨 Security Alert", 460, 290);
        d.add(dialogHeader(res.getLevel().getLabel() + "  —  AI Firewall", ac), BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setBackground(C_PANEL);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(16,18,16,18));
        body.add(htmlLabel("<b>Reason:</b>  " + res.getReason(), C_TEXT, 13));
        body.add(Box.createVerticalStrut(10));
        body.add(htmlLabel("<b>Message:</b>  " + escHtml(trunc(orig, 90)), new Color(255,130,130), 12));
        body.add(Box.createVerticalStrut(12));
        body.add(htmlLabel("<i>Do not click links, share personal data, or reply to requests in this message.</i>", C_MUTED, 12));
        d.add(body, BorderLayout.CENTER);

        JPanel btm = btnRow();
        ModernButton ok = new ModernButton("Understood", ac);
        ok.setPreferredSize(new Dimension(120, 34));
        ok.addActionListener(e -> d.dispose());
        btm.add(ok);
        d.add(btm, BorderLayout.SOUTH);
        d.setVisible(true);
    }

    // ═══════════════════════════════════════════════════════════════
    //  FEATURE 2: Thread popup
    // ═══════════════════════════════════════════════════════════════
    void openThreadPopup(String parentMsg, ThreadChat thread, JLabel replyLbl) {
        JDialog d = darkDialog(f, "🧵 Thread", 460, 540);
        d.add(dialogHeader("🧵 Thread Conversation", C_SUCCESS), BorderLayout.NORTH);

        JPanel parentP = new JPanel(new BorderLayout());
        parentP.setBackground(new Color(26,33,42));
        parentP.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0,0,1,0, C_BORDER), new EmptyBorder(10,14,10,14)));
        parentP.add(htmlLabel("<b style='color:#888'>Original:</b> " + escHtml(parentMsg), C_TEXT, 13));
        d.add(parentP, BorderLayout.PAGE_START);

        Box repliesBox = Box.createVerticalBox();
        JPanel rWrap = new JPanel(new BorderLayout());
        rWrap.setBackground(C_BG); rWrap.add(repliesBox, BorderLayout.PAGE_START);
        JScrollPane rsp = darkScroll(rWrap);
        d.add(rsp, BorderLayout.CENTER);

        Runnable refresh = () -> {
            repliesBox.removeAll();
            for (String reply : thread.getReplies()) {
                Bubble rb = new Bubble(reply, false, C_BUBBLE_IN);
                JPanel row = flowPanel(FlowLayout.LEFT); row.add(rb);
                repliesBox.add(row);
            }
            repliesBox.revalidate(); repliesBox.repaint();
        };
        refresh.run();

        JPanel inp = new JPanel(new BorderLayout(6,0));
        inp.setBackground(C_PANEL);
        inp.setBorder(new EmptyBorder(8,10,10,10));
        RoundedField rf = new RoundedField();
        inp.add(rf, BorderLayout.CENTER);
        ModernButton replyBtn = new ModernButton("Reply", C_SUCCESS);
        replyBtn.setPreferredSize(new Dimension(72,32));
        inp.add(replyBtn, BorderLayout.EAST);
        d.add(inp, BorderLayout.SOUTH);

        Runnable submit = () -> {
            String t = rf.getText().trim(); if (t.isEmpty()) return;
            thread.addReply(displayName+": "+t); rf.setText("");
try { dout.writeUTF("THREAD_REPLY::"+parentMsg+"::"+displayName+": "+t); } catch (Exception ex) {}
            refresh.run(); replyLbl.setText(replyText(thread));
            SwingUtilities.invokeLater(() -> { JScrollBar bar = rsp.getVerticalScrollBar(); bar.setValue(bar.getMaximum()); });
        };
        replyBtn.addActionListener(e -> submit.run());
        rf.addKeyListener(new KeyAdapter() { public void keyPressed(KeyEvent e) { if (e.getKeyCode()==KeyEvent.VK_ENTER) submit.run(); }});
        d.setVisible(true);
    }

    // ═══════════════════════════════════════════════════════════════
    //  FEATURE 3: ELI5 dialog
    // ═══════════════════════════════════════════════════════════════
    void openExplainDialog(String msgText) {
        JDialog d = darkDialog(f, "💡 Explain Like I'm 5", 460, 400);
        d.add(dialogHeader("💡 Explain Like I'm 5  (ELI5)", new Color(200,150,0)), BorderLayout.NORTH);

        JPanel sel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        sel.setBackground(C_PANEL);
        sel.setBorder(BorderFactory.createMatteBorder(0,0,1,0, C_BORDER));
        sel.add(plainLabel("Style:", C_MUTED, 12));
        ButtonGroup bg = new ButtonGroup();
        DarkRadio simple = new DarkRadio("💬 Simple", true);
        DarkRadio bullet = new DarkRadio("📋 Bullets", false);
        DarkRadio tldr   = new DarkRadio("📝 TL;DR",   false);
        for (DarkRadio r : new DarkRadio[]{simple, bullet, tldr}) { bg.add(r); sel.add(r); }
        d.add(sel, BorderLayout.PAGE_START);

        JTextArea res = darkTextArea("← Pick a style and click Explain.");
        d.add(darkScroll(res), BorderLayout.CENTER);

        JPanel btm = btnRow();
        ModernButton exp   = new ModernButton("⚡ Explain", new Color(200,150,0));
        ModernButton close = new ModernButton("Close", C_INPUT_BG);
        exp.setForeground(new Color(25,18,0));
        exp.setPreferredSize(new Dimension(110,34));
        close.setPreferredSize(new Dimension(80,34));
        btm.add(exp); btm.add(close);
        d.add(btm, BorderLayout.SOUTH);

        exp.addActionListener(e -> {
            if (simple.isSelected())      explanationStrategy = new SimpleExplanation();
            else if (bullet.isSelected()) explanationStrategy = new BulletPointExplanation();
            else                          explanationStrategy = new ShortSummaryExplanation();
            res.setText(explanationStrategy.explain(msgText));
            res.setCaretPosition(0);
        });
        close.addActionListener(e -> d.dispose());
        d.setVisible(true);
    }

    // ═══════════════════════════════════════════════════════════════
    //  HELPERS
    // ═══════════════════════════════════════════════════════════════
    void showSys(String msg) {
        JLabel l = new JLabel(msg, SwingConstants.CENTER);
        l.setFont(new Font("SansSerif", Font.ITALIC, 11));
        l.setForeground(C_MUTED);
        JPanel w = flowPanel(FlowLayout.CENTER); w.add(l);
        vertical.add(w);
        if (currentChat.equals("GROUP")) { chatArea.add(vertical, BorderLayout.PAGE_START); f.validate(); f.repaint(); scrollToBottom(); }
    }

    void rebuildUserList() {
        String prev = userList != null ? userList.getSelectedValue() : null;
        userListModel.clear();
        userListModel.addElement("👥 Group Chat");
        for (String u : onlineUsers) if (!u.equals(username)) userListModel.addElement("🟢 "+u);
        if (prev != null) for (int i = 0; i < userListModel.size(); i++)
            if (userListModel.get(i).equals(prev) || userListModel.get(i).contains(prev.replaceAll("[🟢⚪🔴] ","").replace(" (new)","")))
                { userList.setSelectedIndex(i); break; }
    }

    void highlightDM(String from) {
        for (int i = 0; i < userListModel.size(); i++)
            if (userListModel.get(i).contains(from)) { userListModel.set(i,"🔴 "+from+" (new)"); break; }
    }

    void scrollToBottom() {
        SwingUtilities.invokeLater(() -> { JScrollBar b = scrollPane.getVerticalScrollBar(); b.setValue(b.getMaximum()); });
    }

    String replyText(ThreadChat t) { int c = t.getReplyCount(); return c == 0 ? "" : "  🧵 "+c+(c==1?" reply":" replies"); }
    String extractBody(String s) { int i = s.indexOf(": "); return i>=0 ? s.substring(i+2) : s; }
    String escHtml(String s) { return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;"); }
    String trunc(String s, int m) { return s.length()>m ? s.substring(0,m)+"…" : s; }

    // ── Dialog / label factories ───────────────────────────────────
    JDialog darkDialog(Frame owner, String title, int w, int h) {
        JDialog d = new JDialog(owner, title, true);
        d.setSize(w,h); d.setLocationRelativeTo(owner);
        d.setLayout(new BorderLayout());
        d.getContentPane().setBackground(C_PANEL);
        d.getRootPane().setBorder(BorderFactory.createLineBorder(C_BORDER));
        return d;
    }

    JPanel dialogHeader(String text, Color accent) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(accent.darker());
        p.setBorder(new EmptyBorder(12,16,12,16));
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.BOLD, 14));
        l.setForeground(Color.WHITE);
        p.add(l, BorderLayout.WEST);
        return p;
    }

    JPanel btnRow() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        p.setBackground(C_PANEL);
        p.setBorder(BorderFactory.createMatteBorder(1,0,0,0, C_BORDER));
        return p;
    }

    JTextArea darkTextArea(String placeholder) {
        JTextArea a = new JTextArea(placeholder);
        a.setFont(new Font("Monospaced", Font.PLAIN, 13));
        a.setBackground(C_BG); a.setForeground(C_TEXT); a.setCaretColor(C_TEXT);
        a.setLineWrap(true); a.setWrapStyleWord(true); a.setEditable(false);
        a.setBorder(new EmptyBorder(12,14,12,14));
        return a;
    }

    JScrollPane darkScroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(null); sp.getViewport().setBackground(C_BG);
        styleScroll(sp.getVerticalScrollBar()); return sp;
    }

    JPanel flowPanel(int align) {
        JPanel p = new JPanel(new FlowLayout(align, 6, 0));
        p.setBackground(C_BG); return p;
    }

    JLabel htmlLabel(String inner, Color fg, int size) {
        JLabel l = new JLabel("<html><p style='width:380px'>"+inner+"</p></html>");
        l.setFont(new Font("SansSerif", Font.PLAIN, size));
        l.setForeground(fg); l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    JLabel plainLabel(String text, Color fg, int size) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.PLAIN, size));
        l.setForeground(fg); return l;
    }

    void styleScroll(JScrollBar bar) {
        bar.setPreferredSize(new Dimension(6,0));
        bar.setBackground(C_PANEL);
        bar.setUI(new BasicScrollBarUI() {
            protected void configureScrollBarColors() { thumbColor = C_BORDER; trackColor = C_PANEL; }
            protected JButton createDecreaseButton(int o) { return zBtn(); }
            protected JButton createIncreaseButton(int o) { return zBtn(); }
            JButton zBtn() { JButton b = new JButton(); b.setPreferredSize(new Dimension(0,0)); return b; }
        });
    }

    JPopupMenu darkPopup() {
        JPopupMenu m = new JPopupMenu();
        m.setBackground(C_PANEL); m.setBorder(BorderFactory.createLineBorder(C_BORDER)); return m;
    }

    JPanel makeAvatarCircle(String name, int size, Color bg) {
        return new JPanel() {
            { setOpaque(false); setPreferredSize(new Dimension(size,size)); }
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg); g2.fillOval(0,0,size,size);
                g2.setColor(Color.WHITE); g2.setFont(new Font("SansSerif", Font.BOLD, size/2));
                FontMetrics fm = g2.getFontMetrics();
                String ltr = name.isEmpty() ? "?" : String.valueOf(name.charAt(0)).toUpperCase();
                g2.drawString(ltr, (size-fm.stringWidth(ltr))/2, (size+fm.getAscent()-fm.getDescent())/2);
                g2.dispose();
            }
        };
    }

    // ── Auth helpers ──────────────────────────────────────────────
    void addDarkLabel(JPanel p, String text, int x, int y, int w) {
        JLabel l = new JLabel(text); l.setBounds(x,y,w,16);
        l.setFont(new Font("SansSerif", Font.PLAIN, 11)); l.setForeground(C_MUTED); p.add(l);
    }

    JTextField addDarkField(JPanel p, int x, int y, int w) {
        JTextField f = new JTextField(); f.setBounds(x,y,w,36); styleField(f); p.add(f); return f;
    }

    void styleField(JTextField f) {
        f.setFont(new Font("SansSerif", Font.PLAIN, 14));
        f.setBackground(C_INPUT_BG); f.setForeground(C_TEXT); f.setCaretColor(C_TEXT);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(C_BORDER), new EmptyBorder(4,10,4,10)));
    }

    // ═══════════════════════════════════════════════════════════════
    //  INNER COMPONENT CLASSES
    // ═══════════════════════════════════════════════════════════════

    /** Rounded chat bubble. */
    static class Bubble extends JLabel {
        private final Color bg; private final boolean sent;
        Bubble(String text, boolean sent, Color bg) {
            super("<html><p style='width:230px;padding:1px 2px'>"
                    + text.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;") + "</p></html>");
            this.bg = bg; this.sent = sent;
            setFont(new Font("SansSerif", Font.PLAIN, 14));
            setForeground(Color.WHITE);
            setBorder(new EmptyBorder(10,14,10,14));
            setOpaque(false);
        }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg); g2.fillRoundRect(0,0,getWidth(),getHeight(),18,18);
            g2.dispose(); super.paintComponent(g);
        }
    }

    /** Rounded panel with optional outline. */
    static class RoundedPanel extends JPanel {
        private final int r; private final Color border;
        RoundedPanel(int r, Color bg, Color border) {
            this.r = r; this.border = border;
            setBackground(bg); setOpaque(false);
        }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground()); g2.fillRoundRect(0,0,getWidth(),getHeight(),r,r);
            if (border != null) { g2.setColor(border); g2.setStroke(new BasicStroke(1f)); g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,r,r); }
            g2.dispose();
        }
        protected void paintChildren(Graphics g) {
            Graphics2D g2 = (Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setClip(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),r,r));
            super.paintChildren(g2); g2.dispose();
        }
    }

    /** Rounded text input field. */
    static class RoundedField extends JTextField {
        RoundedField() {
            super(20); setOpaque(false);
            setFont(new Font("SansSerif", Font.PLAIN, 14));
            setForeground(C_TEXT); setCaretColor(C_TEXT);
            setBorder(new EmptyBorder(8,14,8,14));
        }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(C_INPUT_BG); g2.fillRoundRect(0,0,getWidth(),getHeight(),20,20);
            g2.setColor(C_BORDER); g2.setStroke(new BasicStroke(1f)); g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,20,20);
            g2.dispose(); super.paintComponent(g);
        }
    }

    /** Flat button with hover highlight. */
    static class ModernButton extends JButton {
        private final Color norm; private Color cur;
        ModernButton(String text, Color bg) {
            super(text); this.norm = bg; this.cur = bg;
            setFont(new Font("SansSerif", Font.BOLD, 12));
            setForeground(Color.WHITE); setOpaque(false);
            setBorder(new EmptyBorder(6,14,6,14)); setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { cur = norm.brighter(); repaint(); }
                public void mouseExited (MouseEvent e) { cur = norm; repaint(); }
            });
        }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(cur); g2.fillRoundRect(0,0,getWidth(),getHeight(),8,8);
            g2.dispose(); super.paintComponent(g);
        }
    }

    /** Small pill-shaped action button on bubble. */
    static class PillButton extends JButton {
        private boolean hov;
        PillButton(String text) {
            super(text);
            setFont(new Font("Segoe UI Emoji", Font.PLAIN, 10));
            setForeground(C_MUTED); setBackground(C_BORDER);
            setOpaque(false); setBorder(new EmptyBorder(3,8,3,8));
            setFocusPainted(false); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hov=true; repaint(); }
                public void mouseExited (MouseEvent e) { hov=false; repaint(); }
            });
        }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(hov ? C_HOVER : getBackground()); g2.fillRoundRect(0,0,getWidth(),getHeight(),getHeight(),getHeight());
            g2.dispose(); super.paintComponent(g);
        }
    }

    /** Pill-shaped threat badge. */
    static class ThreatBadge extends JLabel {
        private final Color bg;
        ThreatBadge(ScanResult r) {
            super(" "+r.getLevel().getLabel()+" ");
            bg = r.getLevel().getDisplayColor();
            setFont(new Font("SansSerif", Font.BOLD, 10));
            setForeground(Color.WHITE); setOpaque(false);
            setBorder(new EmptyBorder(2,8,2,8));
            setToolTipText(r.getReason());
        }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg); g2.fillRoundRect(0,0,getWidth(),getHeight(),getHeight(),getHeight());
            g2.dispose(); super.paintComponent(g);
        }
    }

    /** Dark-themed radio button. */
    static class DarkRadio extends JRadioButton {
        DarkRadio(String text, boolean sel) {
            super(text, sel);
            setFont(new Font("SansSerif", Font.PLAIN, 13));
            setForeground(C_TEXT); setBackground(C_PANEL);
            setOpaque(true); setFocusPainted(false);
        }
    }

    /** Sidebar list cell renderer. */
    class SidebarRenderer extends DefaultListCellRenderer {
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean focus) {
            JLabel l = (JLabel)super.getListCellRendererComponent(list,value,index,sel,focus);
            l.setBackground(sel ? C_SEL : C_SIDEBAR);
            l.setForeground(sel ? Color.WHITE : C_TEXT);
            l.setBorder(new EmptyBorder(9,14,9,14));
            l.setFont(new Font("SansSerif", Font.PLAIN, 13));
            l.setOpaque(true); return l;
        }
    }

    // ═══════════════════════════════════════════════════════════════
    //  MAIN
    // ═══════════════════════════════════════════════════════════════
    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
        UIManager.put("ToolTip.background", C_PANEL);
        UIManager.put("ToolTip.foreground", C_TEXT);
        UIManager.put("OptionPane.background", C_PANEL);
        UIManager.put("Panel.background", C_PANEL);
        UIManager.put("OptionPane.messageForeground", C_TEXT);
        SwingUtilities.invokeLater(Client::new);
    }
}