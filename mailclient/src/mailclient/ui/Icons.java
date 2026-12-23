package mailclient.ui;

import java.awt.*;
import java.awt.geom.*;
import java.util.stream.Stream;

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
    void ve(Graphics2D g0, double x, double y, double co, Color mau) {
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
