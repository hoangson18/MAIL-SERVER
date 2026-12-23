package mailclient.model;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

import mailclient.Config;

/**
 * [FR05] Nho thu nao da doc (POP3 khong co khai niem "da doc") de in dam thu chua doc.
 * Luu o ~/.mailclient/<user>@<host>.read, moi dong 1 uid.
 */
public class ReadState {
    private final Path tep;
    private final Set<String> daDoc = new LinkedHashSet<>();

    public ReadState(String ten, String mayChu) {
        tep = Config.THU_MUC.resolve((ten + "@" + mayChu).replaceAll("[^A-Za-z0-9._@-]", "_") + ".read");
        try {
            if (Files.exists(tep)) daDoc.addAll(Files.readAllLines(tep));
        } catch (IOException e) { /* khong doc duoc thi coi nhu chua doc thu nao */ }
    }

    public boolean daDoc(String uid) { return daDoc.contains(uid); }

    /** [FR23] doc = false: danh dau lai la chua doc. */
    public void danhDau(Collection<String> uid, boolean doc) {
        if (!(doc ? daDoc.addAll(uid) : daDoc.removeAll(uid))) return;       // khong co gi thay doi
        try {
            Files.createDirectories(tep.getParent());
            Files.write(tep, daDoc);
        } catch (IOException e) { /* khong ghi duoc thi chi nho trong phien nay */ }
    }
}
