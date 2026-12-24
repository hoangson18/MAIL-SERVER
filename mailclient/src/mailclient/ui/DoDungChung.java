package mailclient.ui;

import java.awt.*;
import java.awt.event.*;
import java.awt.font.FontRenderContext;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.LongConsumer;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.event.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.text.*;

import mailclient.Config;
import mailclient.DuLieu.*;

/**
 * DO DUNG CHUNG DE VE GIAO DIEN (khong co phan mang).
 *   Theme      mau, co chu, khung      Icons       hinh ve cac nut
 *   Con lai: thanh ben trai, nut bam, o nhap, menu, thong bao
 */
public final class DoDungChung {
    private DoDungChung() {}

    // ====================================================================================================
    // MAU, CHU, HINH
    // ====================================================================================================

    /** Mau sac, phong chu va cac ham dung giao dien dung chung (phong cach Gmail). */
    public static final class Theme {
        private Theme() {}

        // ============================== mau ==============================

        public static final Color NEN      = new Color(0xF6F8FC);      // nen toan app
        public static final Color NEN_PHU  = new Color(0xF2F6FC);      // thu da doc, thanh tieu de cua so soan thu
        public static final Color NEN_CHON = new Color(0xD3E3FD);      // muc dang chon
        public static final Color CHU      = new Color(0x1F1F1F);
        public static final Color CHU_PHU  = new Color(0x5F6368);
        public static final Color XANH     = new Color(0x0B57D0);
        public static final Color XANH_DAM = new Color(0x001D35);      // chu tren nen dang chon
        public static final Color XANH_LA  = new Color(0x1E8E3E);
        public static final Color DO       = new Color(0xB3261E);
        public static final Color VANG     = new Color(0xF4B400);      // ngoi sao
        public static final Color XAM      = new Color(0x9AA0A6);
        public static final Color VIEN     = new Color(0xDADCE0);      // vien hop
        public static final Color KE       = new Color(0xEDEFF2);      // duong ke manh
        public static final Color RE_CHUOT = new Color(0, 0, 0, 18);   // lop phu khi re chuot

        private static final Color[] MAU_AVATAR = {
                new Color(0x1A73E8), new Color(0xD93025), new Color(0x188038), new Color(0xE37400),
                new Color(0xA142F4), new Color(0x129EAF), new Color(0xD01884), new Color(0x5F6368)};

        /** Moi ten luon ra dung 1 mau. */
        public static Color mauCua(String ten) { return MAU_AVATAR[Math.floorMod(ten.toLowerCase().hashCode(), MAU_AVATAR.length)]; }

        // ============================== phong chu ==============================

        private static final StyleContext KHO_CHU = new StyleContext();
        private static final String TEN_CHU = chonChu("Google Sans", "Segoe UI", "Roboto", "Helvetica Neue", "Noto Sans", "DejaVu Sans");

        private static String chonChu(String... uuTien) {
            var coSan = Set.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
            return Arrays.stream(uuTien).filter(coSan::contains).findFirst().orElse(Font.DIALOG);
        }

        /** StyleContext tu ghep them phong chu du phong, nho vay emoji va ky tu la van hien duoc. */
        public static Font font(int kieu, int co) { return KHO_CHU.getFont(TEN_CHU, kieu, co); }

        private static final boolean LINUX = System.getProperty("os.name").startsWith("Linux");
        private static final Pattern KY_HIEU = Pattern.compile("\\p{So}");         // emoji va cac ky hieu hinh
        private static final Map<String, Boolean> VE_DUOC = new HashMap<>();

        /** Java tren Linux khong ve duoc phong emoji mau cua may, vd 👍 ra o trong: hinh nao khong co net nao la khong ve duoc. */
        public static boolean veDuoc(String hinh) {
            return !LINUX || VE_DUOC.computeIfAbsent(hinh, h -> !font(Font.PLAIN, 14)
                    .createGlyphVector(new FontRenderContext(null, true, true), h).getVisualBounds().isEmpty());
        }

        /** Thay emoji khong ve duoc bang ten cua no, vd 🔥 thanh :fire:, de nguoi doc khong thay tin nhan trong. */
        public static String thayEmoji(String s) {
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
        public static JPanel khung(Border vien, Object... viTriVaThanhPhan) {
            JPanel p = khoi(new BorderLayout(), vien);
            for (int i = 0; i < viTriVaThanhPhan.length; i += 2) p.add((Component) viTriVaThanhPhan[i + 1], viTriVaThanhPhan[i]);
            return p;
        }

        /** Xep ngang; canLe = FlowLayout.LEFT / CENTER / RIGHT. */
        public static JPanel hang(int canLe, int khoangCach, Component... con) {
            JPanel p = khoi(new FlowLayout(canLe, khoangCach, 0), null);
            for (Component c : con) p.add(c);
            return p;
        }

        /** Xep doc tu tren xuong, canh trai. */
        public static JPanel cot(Border vien, Component... con) {
            JPanel p = khoi(null, vien);
            p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
            for (Component c : con) {
                if (c instanceof JComponent j) j.setAlignmentX(Component.LEFT_ALIGNMENT);
                p.add(c);
            }
            return p;
        }

        /** Dat 1 thanh phan vao chinh giua. */
        public static JPanel giua(Component con) {
            JPanel p = khoi(new GridBagLayout(), null);
            p.add(con);
            return p;
        }

        public static Component cach(int cao) { return Box.createVerticalStrut(cao); }
        public static Border le(int tren, int trai, int duoi, int phai) { return BorderFactory.createEmptyBorder(tren, trai, duoi, phai); }

        /** Duong ke 1 px ben duoi + le ben trong. */
        public static Border keDuoi(Border trong) {
            return BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, KE), trong);
        }

        // ============================== thanh phan nho ==============================

        public static JLabel nhan(String chu, int kieu, int co, Color mau) {
            JLabel l = new JLabel(chu);
            l.setFont(font(kieu, co));
            l.setForeground(mau);
            return l;
        }

        /** Doan chu tu xuong dong, boi den de copy duoc nhung khong sua duoc. */
        public static JTextArea vanBan(String chu, int co, Color mau) {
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
        public static JComponent hinh(int rong, int cao, Consumer<Graphics2D> cachVe) {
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
        public static void khiGo(JTextComponent o, Runnable viec) {
            o.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent e) { viec.run(); }
                @Override public void removeUpdate(DocumentEvent e) { viec.run(); }
                @Override public void changedUpdate(DocumentEvent e) { viec.run(); }
            });
        }

        /** Vien bo goc cho o nhap, doi sang xanh khi dang go. */
        public static <T extends JTextComponent> T vienNhap(T o) {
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
        public static JScrollPane cuon(Component trong) {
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
        public static Graphics2D muot(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            return g2;
        }

        /** Ve 1 dong chu tai x, can giua theo chieu doc trong khoang cao h. Tra ve be rong cua chu. */
        public static int chu(Graphics2D g, String s, int x, int h) {
            FontMetrics fm = g.getFontMetrics();
            g.drawString(s, x, (h - fm.getHeight()) / 2 + fm.getAscent());
            return fm.stringWidth(s);
        }

        /** Cat bot cho vua be rong va them "…". */
        public static String vua(String s, FontMetrics fm, int rong) {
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
        public static void avatar(Graphics2D g, String ten, int x, int y, int d, boolean vuong) {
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
        public static void huyHieu(Graphics2D g, int so, int x, int y, Color nen) {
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
        public static void logo(Graphics2D g, double x, double y, double w) {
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
        public static Image bieuTuong(int co) {
            BufferedImage anh = new BufferedImage(co, co, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = muot(anh.getGraphics());
            logo(g, co * 0.08, co * 0.2, co * 0.84);
            g.dispose();
            return anh;
        }
    }

    /**
     * Bieu tuong ve bang Java2D (khong can file anh), toa do trong o 24 x 24. Phan truoc dau | la net vien, sau dau | la to dac.
     * M x y: nhac but toi   L x y ...: ke doan thang   Q, C: duong cong   Z: khep kin
     * O x y r: hinh tron    R x y rong cao bo: khung bo goc    A x y rong cao gocDau gocQuet: cung tron
     */
    public enum Icons {
        MENU("M4 6 L20 6 M4 12 L20 12 M4 18 L20 18"),
        INBOX("M4 13 L7 5 17 5 20 13 20 19 4 19 Z M4 13 L9 13 Q12 18.5 15 13 L20 13"),
        SEND("M3 11 L21 3 14 21 11.5 13.5 Z M11.5 13.5 L21 3"),
        EDIT("M4 20 L5 15 16 4 20 8 9 19 Z M13 7 L17 11"),
        TRASH("M4 6 L20 6 M6 6 L7 20 17 20 18 6 M9 6 L9 3.5 15 3.5 15 6 M10 10 L10 16 M14 10 L14 16"),
        REPLY("M10 6 L4 12 10 18 M4 12 L14 12 Q20 12 20 19"),
        REPLY_ALL("M8 6 L2 12 8 18 M13 6 L7 12 13 18 M7 12 L15 12 Q21 12 21 19"),
        FORWARD("M14 6 L20 12 14 18 M20 12 L10 12 Q4 12 4 19"),
        REFRESH("A5 5 14 14 40 280 | M19.3 14 L19.7 18.4 15.1 14.6 Z"),
        SEARCH("O10 10 6 M14 14 L20 20"),
        CHAT("R3 4 18 13 6 M8 17 L8 21 12.5 17"),
        GROUP("O8.5 7.5 3 A2.5 13 12 10 0 180 O16.25 8.75 2.25 A15 14 7 7 0 180"),
        PLUS("M12 5 L12 19 M5 12 L19 12"),
        CLOSE("M6 6 L18 18 M18 6 L6 18"),
        BACK("M11 6 L5 12 11 18 M5 12 L20 12"),
        USER_ADD("O7.5 8.5 3.5 A1.5 14 12 10 0 180 M18 6 L18 14 M14 10 L22 10"),
        EXIT("M10 4 L4 4 4 20 10 20 M9 12 L20 12 M16 8 L20 12 16 16"),
        MAIL("R3 5 18 14 3 M3.8 6.6 L12 13 20.2 6.6"),
        MAIL_READ("M2 13 L6.5 17.5 15.5 7 M11.5 16.5 L12.5 17.5 21.5 7"),
        MINIMIZE("M6 18 L18 18"),
        EXPAND("M14 5 L19 5 19 10 M10 19 L5 19 5 14 M19 5 L13.5 10.5 M5 19 L10.5 13.5"),
        ARROW_DOWN("| M7 10 L12 15 17 10 Z"),
        ATTACH("M16.5 7.5 L16.5 16 C16.5 19.5 11 19.5 11 16 L11 6.5 C11 4.2 14 4.2 14 6.5 L14 15 "
                + "M7.5 8 L7.5 16 C7.5 21.5 16.5 21.5 16.5 16"),
        LINK("R3 8.5 9.5 7 7 R11.5 8.5 9.5 7 7 M9 12 L15 12"),
        EMOJI("O12 12 8.5 A7.5 8.5 9 8 200 140 | O9.2 10 1 O14.8 10 1"),
        IMAGE("R3.5 4.5 17 15 2 M5 17.5 L10 11.5 13.5 15.5 15.5 13 19 17.5 | O15.5 8.3 1.3"),
        PEN("M4 20 L5.2 15.5 16.5 4.5 19.5 7.5 8.5 18.8 Z M14 7 L17 10"),
        CALENDAR("R4 5.5 16 14.5 3 M4 10.5 L20 10.5 M8.5 3.5 L8.5 7.5 M15.5 3.5 L15.5 7.5 | O9.2 14.7 1.2"),
        STAR("M12 3.6 L14.4 9.5 20.8 10 15.9 14.1 17.4 20.2 12 16.9 6.6 20.2 8.1 14.1 3.2 10 9.6 9.5 Z"),
        STAR_FILLED(STAR.moTa + "|" + STAR.moTa),
        CLOCK("O12 12 8.5 M12 7.5 L12 12 15.5 14"),
        FILE("M6 3.5 L14 3.5 19 8.5 19 20.5 6 20.5 Z M14 3.5 L14 8.5 19 8.5"),
        DOWNLOAD("M12 4 L12 15 M7.5 10.5 L12 15 16.5 10.5 M5 19.5 L19 19.5"),
        VIDEO("R2.5 6 13 12 3 M15.5 10.5 L21.5 7 21.5 17 15.5 13.5"),
        PHONE("M5 4 L9.5 4 11 8.5 8.5 10.3 Q10.3 13.8 13.7 15.5 L15.5 13 20 14.5 20 19 Q18 20.5 15.5 19.8 Q6.5 17 4.2 8.5 Q3.5 6 5 4 Z");

        private final String moTa;
        private final Path2D vien = new Path2D.Double(), dac = new Path2D.Double();

        Icons(String moTa) {
            this.moTa = moTa;
            String[] phan = moTa.split("\\|");
            doc(vien, phan[0]);
            if (phan.length > 1) doc(dac, phan[1]);
        }

        private static void doc(Path2D p, String moTa) {
            for (String lenh : moTa.trim().split("\\s*(?=[A-Z])")) {
                if (lenh.isBlank()) continue;
                double[] s = Stream.of(lenh.substring(1).trim().split(" "))
                        .filter(x -> !x.isEmpty()).mapToDouble(Double::parseDouble).toArray();
                switch (lenh.charAt(0)) {
                    case 'M' -> p.moveTo(s[0], s[1]);
                    case 'L' -> { for (int i = 0; i < s.length; i += 2) p.lineTo(s[i], s[i + 1]); }
                    case 'Q' -> p.quadTo(s[0], s[1], s[2], s[3]);
                    case 'C' -> p.curveTo(s[0], s[1], s[2], s[3], s[4], s[5]);
                    case 'Z' -> p.closePath();
                    case 'O' -> p.append(new Ellipse2D.Double(s[0] - s[2], s[1] - s[2], 2 * s[2], 2 * s[2]), false);
                    case 'R' -> p.append(new RoundRectangle2D.Double(s[0], s[1], s[2], s[3], s[4], s[4]), false);
                    case 'A' -> p.append(new Arc2D.Double(s[0], s[1], s[2], s[3], s[4], s[5], Arc2D.OPEN), false);
                    default -> throw new IllegalArgumentException(lenh);
                }
            }
        }

        /** Ve tai (x, y) voi canh `co` px. */
        public void ve(Graphics2D g0, double x, double y, double co, Color mau) {
            Graphics2D g = (Graphics2D) g0.create();
            g.translate(x, y);
            g.scale(co / 24, co / 24);
            g.setColor(mau);
            g.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(vien);
            g.fill(dac);
            g.dispose();
        }
    }

    // ====================================================================================================
    // THANH BEN TRAI
    // ====================================================================================================

    /** Khung sau dang nhap: thanh tren (menu, logo, tim kiem, tai khoan) + cot trai (Thu / Chat / Nhom) + noi dung. */
    public static class DashboardPanel extends JPanel {
        public enum Muc {
            THU("Thư", Icons.MAIL, "Tìm trong thư"),
            CHAT("Chat", Icons.CHAT, "Tìm người để trò chuyện"),
            NHOM("Nhóm", Icons.GROUP, "Tìm nhóm");

            final String ten, goiYTim;
            final Icons hinh;
            Muc(String ten, Icons hinh, String goiYTim) { this.ten = ten; this.hinh = hinh; this.goiYTim = goiYTim; }
        }

        private final MainFrame khung;
        private final CardLayout the = new CardLayout();
        private final JPanel noiDung = new JPanel(the);
        private final Map<Muc, NutMuc> nut = new EnumMap<>(Muc.class);
        private final HintField oTim = new HintField("");
        private final PaintButton nutTaiKhoan;
        private Muc dangMo = Muc.THU;
        private String ten = "?";

        DashboardPanel(MainFrame khung) {
            super(new BorderLayout());
            this.khung = khung;
            setBackground(Theme.NEN);

            // ---- thanh tren ----
            JComponent logo = Theme.hinh(145, 40, g -> {
                Theme.logo(g, 2, 8, 30);
                g.setFont(Theme.font(Font.PLAIN, 22));
                g.setColor(Theme.CHU_PHU);
                Theme.chu(g, "QSMAIL", 42, 40);
            });
            JPanel trai = Theme.hang(FlowLayout.LEFT, 4, FlatButton.hinh(Icons.MENU, "Thanh bên", this::anHienThanhBen), logo);
            trai.setPreferredSize(new Dimension(240, 48));
            oTim.setFont(Theme.font(Font.PLAIN, 16));
            JComponent kinhLup = Theme.hinh(56, 48, g -> Icons.SEARCH.ve(g, 16, 12, 24, Theme.CHU_PHU));
            RoundPanel hopTim = new RoundPanel(new Color(0xEAF1FB), null, 48,
                    Theme.khung(Theme.le(0, 0, 0, 16), "West", kinhLup, "Center", oTim));
            hopTim.setMaximumSize(new Dimension(720, 48));                       // cua so hep thi tu co lai
            Box giuaTren = Box.createHorizontalBox();
            giuaTren.add(hopTim);
            nutTaiKhoan = new PaintButton(40, 40, this::menuTaiKhoan) {
                @Override protected void ve(Graphics2D g, int w, int h) { Theme.avatar(g, ten, 2, 2, 36, false); }
            };
            add(Theme.khung(Theme.le(8, 12, 8, 16), "West", trai, "Center", giuaTren,
                    "East", Theme.giua(nutTaiKhoan)), "North");

            // ---- cot trai ----
            JPanel cot = Theme.cot(Theme.le(4, 0, 0, 0));
            for (Muc m : Muc.values()) {
                NutMuc b = new NutMuc(m);
                nut.put(m, b);
                cot.add(b);
            }
            add(cot, "West");

            noiDung.setOpaque(false);
            noiDung.add(khung.hopThu, "thu");
            noiDung.add(khung.chat, "chat");
            add(noiDung, "Center");

            Theme.khiGo(oTim, () -> {                                                    // [FR08]
                if (dangMo == Muc.THU) khung.hopThu.loc(oTim.getText()); else khung.chat.loc(oTim.getText());
            });
            mo(Muc.THU);
        }

        public void mo(Muc muc) {
            oTim.setText("");                                   // bo loc cua muc dang mo truoc khi chuyen sang muc khac
            dangMo = muc;
            nut.values().forEach(Component::repaint);
            oTim.setGoiY(muc.goiYTim);
            khung.chat.hienThi(muc != Muc.THU, muc == Muc.NHOM);
            the.show(noiDung, muc == Muc.THU ? "thu" : "chat");
        }

        public void datSo(Muc muc, int so) {
            nut.get(muc).so = so;
            nut.get(muc).repaint();
        }

        void datTen(String ten) {
            this.ten = ten;
            nutTaiKhoan.setToolTipText(ten);
            nutTaiKhoan.repaint();
        }

        private void anHienThanhBen() {
            if (dangMo == Muc.THU) khung.hopThu.anHienThanhBen(); else khung.chat.anHienThanhBen();
        }

        private void menuTaiKhoan() {
            new QuickMenu().tieuDe(khung.taiKhoan().ten() + " @ " + khung.taiKhoan().mayChu())
                    .muc("Đổi mật khẩu", khung::doiMatKhau)
                    .muc("Đăng xuất", khung::dangXuat)
                    .hien(nutTaiKhoan, -160, nutTaiKhoan.getHeight() + 4);
        }

        /** Nut o cot trai: hinh trong vien thuoc, chu ben duoi, huy hieu so chua doc. */
        private final class NutMuc extends PaintButton {
            private final Muc muc;
            private final String chu;
            private int so;

            NutMuc(Muc muc) {
                super(72, 70, () -> mo(muc));
                this.muc = muc;
                chu = muc.ten;
            }

            @Override public Dimension getMaximumSize() { return getPreferredSize(); }

            @Override protected void ve(Graphics2D g, int w, int h) {
                boolean chon = dangMo == muc;
                if (chon || reChuot) {
                    g.setColor(chon ? Theme.NEN_CHON : Theme.RE_CHUOT);
                    g.fillRoundRect(8, 2, 56, 32, 32, 32);
                }
                muc.hinh.ve(g, 25, 7, 22, chon ? Theme.XANH_DAM : Theme.CHU_PHU);
                g.setFont(Theme.font(chon ? Font.BOLD : Font.PLAIN, 12));
                g.setColor(chon ? Theme.CHU : Theme.CHU_PHU);
                Theme.chu(g, chu, (w - g.getFontMetrics().stringWidth(chu)) / 2, 90);
                Theme.huyHieu(g, so, 64, 9, Theme.DO);
            }
        }
    }

    /** 1 dong trong thanh ben: thu muc thu (hinh + ten + so) hoac nguoi / nhom chat (avatar + ten + dong phu + so chua doc). */
    public static class NavItem extends PaintButton {
        private final Icons hinh;                 // null = dang nguoi / nhom
        private final String ten, dongPhu;
        private final Boolean online;             // null = khong phai 1 nguoi (nhom): avatar vuong, khong co cham trang thai
        private int so;
        private boolean inDam, dangChon;

        /** Thu muc thu. */
        public NavItem(Icons hinh, String ten, Runnable khiBam) {
            super(10, 34, khiBam);
            this.hinh = hinh;
            this.ten = ten;
            dongPhu = "";
            online = null;
        }

        /** Nguoi hoac nhom chat. */
        public NavItem(String ten, String dongPhu, Boolean online, Runnable khiBam) {
            super(10, 56, khiBam);
            hinh = null;
            this.ten = ten;
            this.dongPhu = dongPhu;
            this.online = online;
        }

        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

        /** inDam: co so thi ten in dam (thu / tin chua doc). */
        public void datSo(int so, boolean inDam) {
            this.so = so;
            this.inDam = inDam && so > 0;
            repaint();
        }

        public void chon(boolean dangChon) { this.dangChon = dangChon; repaint(); }

        @Override protected void ve(Graphics2D g, int w, int h) {
            if (dangChon || reChuot) {
                int bo = hinh != null ? h : 20;
                g.setColor(dangChon ? Theme.NEN_CHON : Theme.RE_CHUOT);
                g.fillRoundRect(0, 0, w, h, bo, bo);
            }
            if (hinh != null) veThuMuc(g, w, h); else veNguoi(g, w, h);
        }

        private void veThuMuc(Graphics2D g, int w, int h) {
            Color muc = dangChon ? Theme.XANH_DAM : Theme.CHU;
            hinh.ve(g, 16, (h - 20) / 2.0, 20, muc);
            g.setColor(muc);
            g.setFont(Theme.font(dangChon || inDam ? Font.BOLD : Font.PLAIN, 14));
            Theme.chu(g, Theme.vua(ten, g.getFontMetrics(), w - 96), 52, h);
            if (so == 0) return;
            String s = so > 99 ? "99+" : String.valueOf(so);
            g.setFont(Theme.font(Font.BOLD, 12));
            Theme.chu(g, s, w - 16 - g.getFontMetrics().stringWidth(s), h);
        }

        private void veNguoi(Graphics2D g, int w, int h) {
            Theme.avatar(g, ten, 12, 9, 38, online == null);
            if (online != null) {
                g.setColor(Color.WHITE);
                g.fillOval(37, 34, 13, 13);
                g.setColor(online ? Theme.XANH_LA : Theme.XAM);
                g.fillOval(39, 36, 9, 9);
            }
            int rong = w - 74 - (so > 0 ? 30 : 0);
            g.setFont(Theme.font(inDam ? Font.BOLD : Font.PLAIN, 14));
            g.setColor(Theme.CHU);
            Theme.chu(g, Theme.vua(ten, g.getFontMetrics(), rong), 62, h - 18);
            g.setFont(Theme.font(Font.PLAIN, 12));
            g.setColor(Theme.CHU_PHU);
            Theme.chu(g, Theme.vua(dongPhu, g.getFontMetrics(), rong), 62, h + 18);
            Theme.huyHieu(g, so, w - 12, h / 2, Theme.XANH);
        }
    }

    // ====================================================================================================
    // NUT, O NHAP, KHUNG, MENU, THONG BAO
    // ====================================================================================================

    /** Thanh phan tu ve va bam duoc. Lop con chi viet ham ve(); bien reChuot cho biet chuot co dang o tren khong. */
    public abstract static class PaintButton extends JComponent {
        protected boolean reChuot;

        public PaintButton(int rong, int cao, Runnable khiBam) {
            setPreferredSize(new Dimension(rong, cao));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(LEFT_ALIGNMENT);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { reChuot = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { reChuot = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) { if (isEnabled()) khiBam.run(); }
            });
        }

        protected abstract void ve(Graphics2D g, int w, int h);

        @Override protected final void paintComponent(Graphics g0) {
            Graphics2D g = Theme.muot(g0);
            ve(g, getWidth(), getHeight());
            g.dispose();
        }
    }

    /** Nut phang kieu Gmail, gom hinh va / hoac chu. */
    public static class FlatButton extends JButton {
        public enum Kieu {
            XANH,       // nen xanh, chu trang: nut chinh
            NHAT,       // nen xanh nhat: Soan thu, Tao nhom
            CHU,        // chi co chu xanh
            VIEN,       // chu xanh co vien
            HINH,       // chi co hinh, nen tron hien ra khi re chuot
            TRANG       // chu trang, dat tren nen co mau
        }

        private final Kieu kieu;
        private final int coHinh;
        private Icons hinh;
        private Color mauHinh = Theme.CHU_PHU;

        public FlatButton(String chu, Icons hinh, Kieu kieu, Runnable khiBam) { this(chu, hinh, kieu, 20, khiBam); }

        private FlatButton(String chu, Icons hinh, Kieu kieu, int coHinh, Runnable khiBam) {
            super(chu);
            this.hinh = hinh;
            this.kieu = kieu;
            this.coHinh = coHinh;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(Theme.font(Font.BOLD, 14));
            addActionListener(e -> khiBam.run());
        }

        /** Nut chi co hinh; oVuong = canh cua nut, coHinh = canh cua hinh ben trong. */
        public static FlatButton hinh(Icons hinh, String goiY, int oVuong, int coHinh, Runnable khiBam) {
            FlatButton b = new FlatButton("", hinh, Kieu.HINH, coHinh, khiBam);
            b.setToolTipText(goiY);
            b.setPreferredSize(new Dimension(oVuong, oVuong));
            return b;
        }

        public static FlatButton hinh(Icons hinh, String goiY, Runnable khiBam) { return hinh(hinh, goiY, 40, 20, khiBam); }

        public void doiHinh(Icons hinh, Color mau) {
            this.hinh = hinh;
            mauHinh = mau;
            repaint();
        }

        @Override public Dimension getPreferredSize() {
            if (isPreferredSizeSet()) return super.getPreferredSize();
            int le = kieu == Kieu.CHU ? 12 : 24;
            return new Dimension(rongNoiDung() + le * 2, 40);
        }

        private int rongNoiDung() {
            int rongChu = getFontMetrics(getFont()).stringWidth(getText());
            return rongChu + (hinh == null ? 0 : coHinh) + (hinh == null || rongChu == 0 ? 0 : 8);
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Theme.muot(g0);
            int w = getWidth(), h = getHeight();
            boolean bat = isEnabled(), re = bat && getModel().isRollover(), nhan = bat && getModel().isPressed();
            Color nen = switch (kieu) {
                case XANH -> !bat ? Theme.VIEN : nhan ? new Color(0x0842A0) : re ? new Color(0x0B4CBB) : Theme.XANH;
                case NHAT -> nhan ? new Color(0xA9D8F5) : re ? new Color(0xB4DEF8) : new Color(0xC2E7FF);
                case HINH, TRANG -> re ? Theme.RE_CHUOT : null;
                default -> re ? new Color(11, 87, 208, 24) : null;
            };
            Color muc = !bat ? (kieu == Kieu.HINH ? new Color(0xBDC1C6) : Theme.CHU_PHU) : switch (kieu) {
                case XANH, TRANG -> Color.WHITE;
                case NHAT -> Theme.XANH_DAM;
                case HINH -> mauHinh;
                default -> Theme.XANH;
            };
            int bo = kieu == Kieu.NHAT && h > 48 ? 18 : h;
            if (nen != null) {
                g.setColor(nen);
                g.fillRoundRect(0, 0, w, h, bo, bo);
            }
            if (kieu == Kieu.VIEN) {
                g.setColor(new Color(0x747775));
                g.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, bo, bo));
            }
            int x = (w - rongNoiDung()) / 2;
            if (hinh != null) {
                hinh.ve(g, x, (h - coHinh) / 2.0, coHinh, muc);
                x += coHinh + 8;
            }
            g.setFont(getFont());
            g.setColor(muc);
            Theme.chu(g, getText(), x, h);
            g.dispose();
        }
    }

    /** O nhap co chu goi y mau xam khi dang trong. */
    public static class HintField extends JTextField {
        private String goiY;

        public HintField(String goiY) {
            this.goiY = goiY;
            setOpaque(false);
            setBorder(null);
            setForeground(Theme.CHU);
        }

        void setGoiY(String goiY) { this.goiY = goiY; repaint(); }

        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            if (!getText().isEmpty()) return;
            Graphics2D g = Theme.muot(g0);
            g.setColor(Theme.CHU_PHU);
            g.setFont(getFont());
            Theme.chu(g, goiY, getInsets().left, getHeight());
            g.dispose();
        }
    }

    /** Panel nen bo goc; thanh phan ben trong cung bi cat theo goc bo. */
    public static class RoundPanel extends JPanel {
        private final Color nen, vien;             // vien = null: khong ve vien
        private final int bo;

        public RoundPanel(Color nen, Color vien, int bo, Component con) {
            super(new BorderLayout());
            this.nen = nen;
            this.vien = vien;
            this.bo = bo;
            setOpaque(false);
            add(con);
        }

        private Shape hinhDang() { return new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), bo, bo); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Theme.muot(g0);
            g.setColor(nen);
            g.fill(hinhDang());
            if (vien != null) {
                g.setColor(vien);
                g.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, bo, bo));
            }
            g.dispose();
        }

        @Override protected void paintChildren(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.clip(hinhDang());
            super.paintChildren(g);
            g.dispose();
        }
    }

    /** Trang cuon doc: luon rong bang khung nhin (de chu tu xuong dong), cac thanh phan xep tu tren xuong. */
    public static class Page extends JPanel implements Scrollable {
        private int rongCu = -1;

        public Page(Border vien) {
            setOpaque(false);
            setBorder(vien);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            addComponentListener(new ComponentAdapter() {        // doi be rong thi so dong chu doi theo, phai xep lai
                @Override public void componentResized(ComponentEvent e) {
                    if (getWidth() == rongCu) return;
                    rongCu = getWidth();
                    SwingUtilities.invokeLater(Page.this::revalidate);
                }
            });
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int huong, int chieu) { return 18; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int huong, int chieu) { return Math.max(40, r.height - 40); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    /** Menu noi viet gon: new QuickMenu().tieuDe("...").muc("Xóa", this::xoa).hien(nut, 0, 0). */
    public static class QuickMenu extends JPopupMenu {
        /** Bang chon hien 16 hinh dau tien ma may ve duoc: Windows ve duoc het, Linux thieu hinh nao thi lay hinh sau bu vao. */
        private static final String[] EMOJI = "😀 😂 😊 😍 😘 😎 🤔 😢 😡 👍 👏 🙏 🎉 ❤ 🔥 ✅ 😉 😜 😭 😱 😇 ✌".split(" ");

        public QuickMenu muc(String chu, Runnable viec) {
            add(chu).addActionListener(e -> viec.run());
            return this;
        }

        /** Dong chu xam khong bam duoc + duong ke. */
        public QuickMenu tieuDe(String chu) {
            add(chu).setEnabled(false);
            addSeparator();
            return this;
        }

        public void hien(Component neo, int x, int y) { show(neo, x, y); }
        public void hienPhiaTren(Component neo) { show(neo, 0, -getPreferredSize().height - 4); }

        /** Cac moc gio dung chung cho tam an [FR16] va hen gio gui [FR20]. */
        public QuickMenu mocGio(LongConsumer chon) {
            ZonedDateTime bayGio = ZonedDateTime.now(), sang8h = bayGio.with(LocalTime.of(8, 0));
            ZonedDateTime[] moc = {bayGio.plusHours(1), bayGio.plusHours(3), sang8h.plusDays(1),
                    sang8h.with(TemporalAdjusters.next(DayOfWeek.MONDAY))};
            String[] chu = {"1 giờ nữa", "3 giờ nữa", "Ngày mai, 08:00", "Thứ Hai tuần sau, 08:00"};
            for (int i = 0; i < moc.length; i++) {
                long luc = moc[i].toInstant().toEpochMilli();
                muc(chu[i], () -> chon.accept(luc));
            }
            return muc("Chọn ngày giờ…", () -> {
                Date macDinh = Date.from(bayGio.plusMinutes(5).toInstant());
                JSpinner o = new JSpinner(new SpinnerDateModel(macDinh, new Date(), null, Calendar.MINUTE));
                o.setEditor(new JSpinner.DateEditor(o, "HH:mm  dd/MM/yyyy"));
                Component cuaSo = SwingUtilities.getWindowAncestor(getInvoker());
                int nut = JOptionPane.showConfirmDialog(cuaSo, o, "Chọn ngày giờ",
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                if (nut == JOptionPane.OK_OPTION) chon.accept(((Date) o.getValue()).getTime());
            });
        }

        /** [FR04] Bang chon bieu tuong cam xuc, mo phia tren nut `neo`. */
        public static void emoji(Component neo, Consumer<String> chon) {
            QuickMenu menu = new QuickMenu();
            JPanel luoi = new JPanel(new GridLayout(2, 8, 2, 2));
            luoi.setBorder(Theme.le(6, 6, 6, 6));
            for (String e : Stream.of(EMOJI).filter(Theme::veDuoc).limit(16).toList()) {
                JButton b = new JButton(e);
                b.setFont(Theme.font(Font.PLAIN, 18));
                b.setBorder(Theme.le(6, 8, 6, 8));
                b.setContentAreaFilled(false);
                b.addActionListener(a -> { menu.setVisible(false); chon.accept(e); });
                luoi.add(b);
            }
            menu.add(luoi);
            menu.hienPhiaTren(neo);
        }
    }

    /** Thong bao noi o goc duoi ben trai, co the kem 1 nut ("Mở", "Hoàn tác"). Tu tat sau vai giay. */
    public static class Toast extends PaintButton {
        private static final int RONG_TOI_DA = 520;
        private String chu = "", chuNut = "";
        private Runnable khiBam;
        private final Timer henTat = new Timer(4000, e -> setVisible(false));

        Toast() {
            super(0, 48, () -> { });
            henTat.setRepeats(false);
            setVisible(false);
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                    setVisible(false);
                    if (khiBam != null) khiBam.run();
                }
            });
        }

        /** chuNut = null neu khong can nut. */
        void hien(String chu, String chuNut, Runnable khiBam) {
            this.chuNut = chuNut == null ? "" : chuNut;
            this.khiBam = khiBam;
            FontMetrics fm = getFontMetrics(Theme.font(Font.PLAIN, 14)), fmNut = getFontMetrics(Theme.font(Font.BOLD, 14));
            this.chu = Theme.vua(chu, fm, RONG_TOI_DA);
            int rongNut = chuNut == null ? 0 : fmNut.stringWidth(chuNut) + 24;
            setSize(Math.max(180, fm.stringWidth(this.chu) + 48 + rongNut), 48);
            setVisible(true);
            repaint();
            henTat.setInitialDelay(khiBam == null ? 4000 : 7000);
            henTat.restart();
        }

        @Override protected void ve(Graphics2D g, int w, int h) {
            g.setColor(new Color(0x2B2D30));
            g.fillRoundRect(0, 0, w, h, 10, 10);
            g.setFont(Theme.font(Font.PLAIN, 14));
            g.setColor(Color.WHITE);
            Theme.chu(g, chu, 24, h);
            g.setFont(Theme.font(Font.BOLD, 14));
            g.setColor(new Color(0xA8C7FA));
            Theme.chu(g, chuNut, w - 24 - g.getFontMetrics().stringWidth(chuNut), h);
        }
    }
}
