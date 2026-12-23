#!/bin/bash
# Mo QSMAIL tren Linux:   bash mo-client.sh       mo 1 cua so
#                         bash mo-client.sh 5     mo 5 cua so, moi cua so dang nhap 1 tai khoan
# Dia chi server dien san nam trong file may-chu.txt o thu muc ngoai.
cd "$(dirname "$0")" || exit 1
SO=${1:-1}
MAYCHU=$(tr -d '\r\n' < ../may-chu.txt)

# Can Java 17 tro len, ban day du: ban "headless" thieu libawt_xawt.so nen khong ve duoc cua so.
tim_java() {
    for JAVA in "$(command -v java)" /usr/lib/jvm/*/bin/java; do
        JAVA=$(readlink -f "$JAVA")
        [ -f "${JAVA%/bin/java}/lib/libawt_xawt.so" ] && "$JAVA" -version 2>&1 | grep -qE '"(1[7-9]|[2-9][0-9])' && return
    done
    return 1
}
if ! tim_java; then
    echo "May nay chua co Java 17 ban day du. Dang cai, hay go mat khau cua may Linux khi duoc hoi."
    sudo apt update
    sudo apt install -y openjdk-21-jre || sudo apt install -y openjdk-17-jre || sudo apt install -y default-jre
    tim_java || { echo "Chua cai duoc Java. Doc loi o tren, sua xong roi chay lai lenh nay."; exit 1; }
fi

# Them QSMAIL vao danh sach ung dung cua Linux: lan sau bam phim Windows, go qsmail roi Enter la mo.
mkdir -p ~/.local/share/applications
cat > ~/.local/share/applications/qsmail.desktop <<HET
[Desktop Entry]
Type=Application
Name=QSMAIL
Icon=$PWD/qsmail.png
Exec=bash "$PWD/mo-client.sh"
HET

for i in $(seq "$SO"); do
    nohup "$JAVA" -Dmaychu="$MAYCHU" -jar qsmail-client.jar > /dev/null 2>&1 &
done
sleep 2
DANG_MO=$(jobs -rp | wc -l)
echo "Dang mo $DANG_MO/$SO cua so, noi toi $MAYCHU"
[ "$DANG_MO" -eq "$SO" ] || echo "Thieu cua so thi chay lenh nay de xem loi:  \"$JAVA\" -jar \"$PWD/qsmail-client.jar\""
