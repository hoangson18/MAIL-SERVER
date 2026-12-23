package mailclient.ui;

import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.event.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.text.*;

/** Mau sac, phong chu va cac ham dung giao dien dung chung (phong cach Gmail). */
public final class Theme {
    private Theme() {}

    // ============================== mau ==============================

    static final Color NEN      = new Color(0xF6F8FC);      // nen toan app
    static final Color NEN_PHU  = new Color(0xF2F6FC);      // thu da doc, thanh tieu de cua so soan thu
    static final Color NEN_CHON = new Color(0xD3E3FD);      // muc dang chon
    static final Color CHU      = new Color(0x1F1F1F);
    static final Color CHU_PHU  = new Color(0x5F6368);
    static final Color XANH     = new Color(0x0B57D0);
    static final Color XANH_DAM = new Color(0x001D35);      // chu tren nen dang chon
    static final Color XANH_LA  = new Color(0x1E8E3E);
    static final Color DO       = new Color(0xB3261E);
    static final Color VANG     = new Color(0xF4B400);      // ngoi sao
    static final Color XAM      = new Color(0x9AA0A6);
    static final Color VIEN     = new Color(0xDADCE0);      // vien hop
    static final Color KE       = new Color(0xEDEFF2);      // duong ke manh
    static final Color RE_CHUOT = new Color(0, 0, 0, 18);   // lop phu khi re chuot

    private static final Color[] MAU_AVATAR = {
            new Color(0x1A73E8), new Color(0xD93025), new Color(0x188038), new Color(0xE37400),
            new Color(0xA142F4), new Color(0x129EAF), new Color(0xD01884), new Color(0x5F6368)};

    /** Moi ten luon ra dung 1 mau. */
    static Color mauCua(String ten) { return MAU_AVATAR[Math.floorMod(ten.toLowerCase().hashCode(), MAU_AVATAR.length)]; }

    // ============================== phong chu ==============================

    private static final StyleContext KHO_CHU = new StyleContext();
    private static final String TEN_CHU = chonChu("Google Sans", "Segoe UI", "Roboto", "Helvetica Neue", "Noto Sans", "DejaVu Sans");

    private static String chonChu(String... uuTien) {
        var coSan = Set.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        return Arrays.stream(uuTien).filter(coSan::contains).findFirst().orElse(Font.DIALOG);
    }

    /** StyleContext tu ghep them phong chu du phong, nho vay emoji va ky tu la van hien duoc. */
    static Font font(int kieu, int co) { return KHO_CHU.getFont(TEN_CHU, kieu, co); }

    private static final boolean LINUX = System.getProperty("os.name").startsWith("Linux");
    private static final Pattern KY_HIEU = Pattern.compile("\\p{So}");         // emoji va cac ky hieu hinh
    private static final Map<String, Boolean> VE_DUOC = new HashMap<>();

    /** Java tren Linux khong ve duoc phong emoji mau cua may, vd 👍 ra o trong: hinh nao khong co net nao la khong ve duoc. */
    static boolean veDuoc(String hinh) {
        return !LINUX || VE_DUOC.computeIfAbsent(hinh, h -> !font(Font.PLAIN, 14)
                .createGlyphVector(new FontRenderContext(null, true, true), h).getVisualBounds().isEmpty());
    }

    /** Thay emoji khong ve duoc bang ten cua no, vd 🔥 thanh :fire:, de nguoi doc khong thay tin nhan trong. */
    static String thayEmoji(String s) {
        return KY_HIEU.matcher(s).replaceAll(m -> veDuoc(m.group()) ? m.group()
                : ":" + Character.getName(m.group().codePointAt(0)).toLowerCase() + ":");
    }

    /** Dat phong chu, mau mac dinh cho moi thanh phan Swing. Goi 1 lan luc khoi dong. */
    public static void install() {
        for (Object khoa : Collections.list(UIManager.getDefaults().keys()))
            if (khoa.toString().endsWith(".font")) UIManager.put(khoa, font(Font.PLAIN, 14));
        UIManager.put("ToolTip.background", new Color(0x2B2D30));
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.border", le(4, 8, 4, 8));
        UIManager.put("OptionPane.background", Color.WHITE);
        UIManager.put("Panel.background", Color.WHITE);
        UIManager.put("OptionPane.cancelButtonText", "Hủy");
        UIManager.put("OptionPane.yesButtonText", "Có");
        UIManager.put("OptionPane.noButtonText", "Không");
    }

    // ============================== xep bo cuc ==============================

    /** Panel trong suot, khi xep doc thi rong het co nhung khong cao qua muc can thiet. */
    private static final class Khoi extends JPanel {
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    }

    private static JPanel khoi(LayoutManager boCuc, Border vien) {
        JPanel p = new Khoi();
        p.setOpaque(false);
        p.setLayout(boCuc);
        p.setBorder(vien);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    /** Khung BorderLayout, vd: khung(le(4, 12, 4, 12), "West", a, "Center", b). */
    static JPanel khung(Border vien, Object... viTriVaThanhPhan) {
        JPanel p = khoi(new BorderLayout(), vien);
        for (int i = 0; i < viTriVaThanhPhan.length; i += 2) p.add((Component) viTriVaThanhPhan[i + 1], viTriVaThanhPhan[i]);
        return p;
    }

    /** Xep ngang; canLe = FlowLayout.LEFT / CENTER / RIGHT. */
    static JPanel hang(int canLe, int khoangCach, Component... con) {
        JPanel p = khoi(new FlowLayout(canLe, khoangCach, 0), null);
        for (Component c : con) p.add(c);
        return p;
    }

    /** Xep doc tu tren xuong, canh trai. */
    static JPanel cot(Border vien, Component... con) {
        JPanel p = khoi(null, vien);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (Component c : con) {
            if (c instanceof JComponent j) j.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(c);
        }
        return p;
    }

    /** Dat 1 thanh phan vao chinh giua. */
    static JPanel giua(Component con) {
        JPanel p = khoi(new GridBagLayout(), null);
        p.add(con);
        return p;
    }

    static Component cach(int cao) { return Box.createVerticalStrut(cao); }
    static Border le(int tren, int trai, int duoi, int phai) { return BorderFactory.createEmptyBorder(tren, trai, duoi, phai); }

    /** Duong ke 1 px ben duoi + le ben trong. */
    static Border keDuoi(Border trong) {
        return BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, KE), trong);
    }

    // ============================== thanh phan nho ==============================

    static JLabel nhan(String chu, int kieu, int co, Color mau) {
        JLabel l = new JLabel(chu);
        l.setFont(font(kieu, co));
        l.setForeground(mau);
        return l;
    }

    /** Doan chu tu xuong dong, boi den de copy duoc nhung khong sua duoc. */
    static JTextArea vanBan(String chu, int co, Color mau) {
        JTextArea t = new JTextArea(chu);
        t.setFont(font(Font.PLAIN, co));
        t.setForeground(mau);
        t.setOpaque(false);
        t.setEditable(false);
        t.setLineWrap(true);
        t.setWrapStyleWord(true);
        t.setBorder(null);
        return t;
    }

    /** O tu ve co kich thuoc co dinh. */
    static JComponent hinh(int rong, int cao, Consumer<Graphics2D> cachVe) {
        JComponent c = new JComponent() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = muot(g0);
                cachVe.accept(g);
                g.dispose();
            }
        };
        c.setPreferredSize(new Dimension(rong, cao));
        c.setMaximumSize(new Dimension(rong, cao));
        return c;
    }

    /** Goi `viec` moi khi noi dung o nhap thay doi. */
    static void khiGo(JTextComponent o, Runnable viec) {
        o.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { viec.run(); }
            @Override public void removeUpdate(DocumentEvent e) { viec.run(); }
            @Override public void changedUpdate(DocumentEvent e) { viec.run(); }
        });
    }

    /** Vien bo goc cho o nhap, doi sang xanh khi dang go. */
    static <T extends JTextComponent> T vienNhap(T o) {
        o.setFont(font(Font.PLAIN, 15));
        o.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        o.setBorder(new Border() {
            @Override public void paintBorder(Component c, Graphics g0, int x, int y, int w, int h) {
                Graphics2D g = muot(g0);
                g.setColor(c.hasFocus() ? XANH : new Color(0x747775));
                g.setStroke(new BasicStroke(c.hasFocus() ? 2f : 1f));
                g.draw(new RoundRectangle2D.Double(x + 1, y + 1, w - 2, h - 2, 8, 8));
                g.dispose();
            }
            @Override public Insets getBorderInsets(Component c) { return new Insets(11, 14, 11, 14); }
            @Override public boolean isBorderOpaque() { return false; }
        });
        o.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { o.repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent e) { o.repaint(); }
        });
        return o;
    }

    /** Vung cuon doc voi thanh cuon manh. */
    static JScrollPane cuon(Component trong) {
        JScrollPane sp = new JScrollPane(trong, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        JScrollBar thanh = sp.getVerticalScrollBar();
        thanh.setUI(new BasicScrollBarUI() {
            @Override protected JButton createDecreaseButton(int huong) { return khongNut(); }
            @Override protected JButton createIncreaseButton(int huong) { return khongNut(); }
            private JButton khongNut() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension());
                return b;
            }
            @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }
            @Override protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
                Graphics2D g = muot(g0);
                g.setColor(isThumbRollover() ? XAM : new Color(0xC4C7C5));
                g.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
                g.dispose();
            }
        });
        thanh.setPreferredSize(new Dimension(12, 0));
        thanh.setUnitIncrement(18);
        thanh.setOpaque(false);
        return sp;
    }

    // ============================== ve ==============================

    /** Ban sao cua g voi net ve khu rang cua. Ve xong nho dispose(). */
    static Graphics2D muot(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    /** Ve 1 dong chu tai x, can giua theo chieu doc trong khoang cao h. Tra ve be rong cua chu. */
    static int chu(Graphics2D g, String s, int x, int h) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, x, (h - fm.getHeight()) / 2 + fm.getAscent());
        return fm.stringWidth(s);
    }

    /** Cat bot cho vua be rong va them "…". */
    static String vua(String s, FontMetrics fm, int rong) {
        if (rong <= 0) return "";
        if (s.length() > 300) s = s.substring(0, 300);            // khong do ca doan chu qua dai
        s = thayEmoji(s);
        if (fm.stringWidth(s) <= rong) return s;
        int n = s.length();
        while (n > 0 && fm.stringWidth(s.substring(0, n)) + fm.charWidth('…') > rong) n -= Math.max(1, n / 32);
        if (n > 0 && Character.isHighSurrogate(s.charAt(n - 1))) n--;                 // khong cat doi emoji
        return s.substring(0, Math.max(0, n)).stripTrailing() + "…";
    }

    /** Hinh tron (vuong bo goc neu la nhom) co chu cai dau cua ten. */
    static void avatar(Graphics2D g, String ten, int x, int y, int d, boolean vuong) {
        double bo = vuong ? d * 0.32 : d;
        g.setColor(mauCua(ten));
        g.fill(new RoundRectangle2D.Double(x, y, d, d, bo, bo));
        String s = ten.isEmpty() ? "?" : ten.substring(0, ten.offsetByCodePoints(0, 1)).toUpperCase();
        g.setColor(Color.WHITE);
        g.setFont(font(Font.PLAIN, Math.round(d * 0.45f)));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, x + (d - fm.stringWidth(s)) / 2f, y + (d - fm.getHeight()) / 2f + fm.getAscent());
    }

    /** Hinh vien thuoc chua 1 con so; canh phai tai x, tam doc tai y. */
    static void huyHieu(Graphics2D g, int so, int x, int y, Color nen) {
        if (so <= 0) return;
        String s = so > 99 ? "99+" : String.valueOf(so);
        g.setFont(font(Font.BOLD, 11));
        int rongChu = g.getFontMetrics().stringWidth(s), w = Math.max(18, rongChu + 12);
        g.setColor(nen);
        g.fillRoundRect(x - w, y - 9, w, 18, 18, 18);
        g.setColor(Color.WHITE);
        g.translate(0, y - 9);
        chu(g, s, x - w + (w - rongChu) / 2, 18);
        g.translate(0, 9 - y);
    }

    /** Logo: phong bi vien do co chu M. */
    static void logo(Graphics2D g, double x, double y, double w) {
        double h = w * 0.72, net = Math.max(2, w * 0.1);
        g.setStroke(new BasicStroke((float) net, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Double(x, y, w, h, w * 0.14, w * 0.14));
        g.setColor(new Color(0xEA4335));
        g.draw(new RoundRectangle2D.Double(x + net / 2, y + net / 2, w - net, h - net, w * 0.12, w * 0.12));
        Path2D m = new Path2D.Double();
        m.moveTo(x + w * 0.14, y + h * 0.26);
        m.lineTo(x + w * 0.5, y + h * 0.58);
        m.lineTo(x + w * 0.86, y + h * 0.26);
        g.draw(m);
    }

    /** Logo thanh anh de lam bieu tuong cua so. */
    static Image bieuTuong(int co) {
        BufferedImage anh = new BufferedImage(co, co, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = muot(anh.getGraphics());
        logo(g, co * 0.08, co * 0.2, co * 0.84);
        g.dispose();
        return anh;
    }
}
