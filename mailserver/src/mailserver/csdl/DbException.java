// CSDL: loi khi chay SQL
package mailserver.csdl;



/** Loi CSDL. La loi unchecked nen noi goi khong phai try/catch SQLException khap noi. */
public class DbException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public DbException(String loi, Throwable goc) { super(loi, goc); }
}
