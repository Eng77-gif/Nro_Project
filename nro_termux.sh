#!/data/data/com.termux/files/usr/bin/bash
# Quản lý server NRO trên Termux. Gõ `nro` để mở menu, hoặc: nro setup|start|stop|restart|log|update|backup|restore|ram|ip|ngam|web|tunnel|mo
DIR="$(cd "$(dirname "$(readlink -f "$0")")" && pwd)"
cd "$DIR" || exit 1
# Java / MariaDB trên Termux không tự biết múi giờ Android (chạy theo UTC, lệch 7 tiếng với dữ liệu từ VPS)
[ -z "$TZ" ] && TZ=$(getprop persist.sys.timezone 2>/dev/null) && export TZ
DB_USER=nro
DB_PASS=${DB_PASS:-nro123}
REPO=https://github.com/Eng77-gif/Nro_Project
BACKUP_DIR="$HOME/storage/downloads/nro_backup"
[ -d "$HOME/storage/downloads" ] || BACKUP_DIR="$DIR/backup"
RAM_FILE="$DIR/.termux_ram"
PASS_FILE="$DIR/.termux_panel"
CF_FILE="$DIR/.termux_cf_token"   # token Cloudflare Tunnel (web nro-web.workers.dev trỏ về máy này)
KEY_FILE="$DIR/.termux_proxykey"  # khoá riêng của máy này, gửi kèm link tunnel cho web (server tin IP người chơi theo khoá này)
WEB_URL=https://nro-web.dov77471.workers.dev
TLOG=logs/tunnel.log
PUB_FILE="$DIR/.termux_public"      # có file = mở cho người chơi ngoài qua bore.pub; nội dung: cổng giữ cố định
NAP_FILE="$DIR/.termux_nap_users"   # tài khoản được tự duyệt nạp trên web
CONF_FILE="$DIR/.termux_config"     # cấu hình sửa trên panel (khoá payOS, cổng thẻ...): giữ lại khi cập nhật ghi đè Config.properties
CONF_KEEP='^(web\.payos\.[a-z_]+|web\.card\.[a-z_]+|web\.download\.[a-z]+|web\.turnstile\.[a-z]+|web\.public\.url|web\.nap\.x3|server\.name|server\.expserver|server\.maxplayer|server\.maxperip|server\.waitlogin|event\.active|admin\.xuyengiap)='
LOG=logs/server.log

db_up() {
    [ -d "$PREFIX/var/lib/mysql/mysql" ] || mysql_install_db >/dev/null
    if ! mysqladmin ping >/dev/null 2>&1; then
        (mysqld_safe >/dev/null 2>&1 &)
        for i in $(seq 1 60); do mysqladmin ping >/dev/null 2>&1 && break; sleep 1; done
    fi
}

panel_pass() {  # mật khẩu panel cố định cho Termux (Config.properties bị git ghi đè khi cập nhật)
    [ -s "$PASS_FILE" ] || tr -dc 'a-z0-9' < /dev/urandom 2>/dev/null | head -c 8 > "$PASS_FILE"
    cat "$PASS_FILE"
}
conf_save() { [ -f Config.properties ] || return 0; { grep -E "$CONF_KEEP" Config.properties | grep -v '=$' || true; } > "$CONF_FILE.tmp" && mv "$CONF_FILE.tmp" "$CONF_FILE"; }
conf_apply() {  # ghi lại các mục đã lưu (thay dòng cũ hoặc thêm mới), dùng awk để giá trị có / & không hỏng
    [ -s "$CONF_FILE" ] || return 0
    awk -F= 'NR==FNR { k=$1; sub(/^[^=]*=/, ""); v[k]=$0; next }
        { k=$1; if (k in v) { print k "=" v[k]; done[k]=1 } else print }
        END { for (k in v) if (!(k in done)) print k "=" v[k] }' "$CONF_FILE" Config.properties > Config.properties.tmp && mv Config.properties.tmp Config.properties
}
config_db() {  # git pull / chép lại sẽ ghi đè Config.properties: sửa mỗi lần
    [ -f Config.properties ] || cp Config.default.properties Config.properties
    conf_apply
    sed -i "s/^panel.pass=.*/panel.pass=$(panel_pass)/" Config.properties
    sed -i "s/^database.user=.*/database.user=$DB_USER/; s/^database.pass=.*/database.pass=$DB_PASS/; s/^database.host=.*/database.host=127.0.0.1/" Config.properties
    # địa chỉ server gửi cho người chơi: bore.pub:cổng khi mở ra ngoài, không thì máy này
    local gp=$(game_port)
    grep -q '^server.public.port=' Config.properties || echo 'server.public.port=' >> Config.properties
    if [ -n "$gp" ]; then sed -i "s/^server.ip=.*/server.ip=$(game_host)/; s/^server.public.port=.*/server.public.port=$gp/" Config.properties
    else sed -i "s/^server.ip=.*/server.ip=127.0.0.1/; s/^server.public.port=.*/server.public.port=/" Config.properties; fi
    sed -i "s/^web.enable=.*/web.enable=true/" Config.properties
    # tài khoản tự duyệt nạp trên web (phím W > 5), lưu riêng vì Config.properties bị ghi đè khi cập nhật
    grep -q '^web.nap.auto.users=' Config.properties || echo 'web.nap.auto.users=' >> Config.properties
    sed -i "s/^web.nap.auto.users=.*/web.nap.auto.users=$(cat "$NAP_FILE" 2>/dev/null | tr -cd 'A-Za-z0-9_,')/" Config.properties
    [ -s "$KEY_FILE" ] || tr -dc 'A-Za-z0-9' < /dev/urandom 2>/dev/null | head -c 32 > "$KEY_FILE"
    sed -i "s/^web.proxy.key=.*/web.proxy.key=$(cat "$KEY_FILE")/; s/^web.cloudflare=.*/web.cloudflare=true/" Config.properties
}

# user database cho server: chạy mỗi lần bật (MariaDB trên Termux chỉ cho user Termux đăng nhập qua socket;
# JDBC cần user có mật khẩu qua TCP; xoá user ẩn danh vì nó chen vào đăng nhập từ localhost)
MYSQL=$(command -v mariadb || command -v mysql)
DUMP=$(command -v mariadb-dump || command -v mysqldump)
# user quản trị: chỉ nhận user đọc được mysql.user (user ẩn danh ''@localhost "đăng nhập được" bằng mọi tên nhưng không có quyền)
DBA=()
db_admin() {
    local a
    for a in "-u $(whoami)" "-u root" "-u $DB_USER -p$DB_PASS" "-h 127.0.0.1 -u $DB_USER -p$DB_PASS"; do
        "$MYSQL" $a -e "select 1 from mysql.user limit 1" >/dev/null 2>&1 && { DBA=($a); return 0; }
    done
    return 1
}
msql() { "$MYSQL" "${DBA[@]}" "$@"; }
# đợi tiến trình thoát hẳn (ping tắt sớm hơn, bật lại ngay sẽ bị khoá file dữ liệu)
db_wait_down() { for i in $(seq 1 30); do pgrep -f 'mariadbd|mysqld' >/dev/null || return 0; sleep 1; done; }
# không user nào có quyền: bật MariaDB bỏ qua kiểm tra quyền (chỉ socket nội bộ), tạo user nro toàn quyền rồi bật lại bình thường
reset_grants() {
    echo ">> Không có user quản trị MariaDB, đang khôi phục quyền ..."
    pkill -f mariadbd 2>/dev/null; pkill -f mysqld 2>/dev/null; db_wait_down
    (mysqld_safe --skip-grant-tables --skip-networking >/dev/null 2>&1 &)
    for i in $(seq 1 60); do mysqladmin ping >/dev/null 2>&1 && break; sleep 1; done
    "$MYSQL" -u root <<SQL
FLUSH PRIVILEGES;
DROP USER IF EXISTS ''@'localhost';
DROP USER IF EXISTS ''@'$(hostname)';
CREATE USER IF NOT EXISTS '$DB_USER'@'localhost' IDENTIFIED BY '$DB_PASS';
CREATE USER IF NOT EXISTS '$DB_USER'@'127.0.0.1' IDENTIFIED BY '$DB_PASS';
ALTER USER '$DB_USER'@'localhost' IDENTIFIED BY '$DB_PASS';
ALTER USER '$DB_USER'@'127.0.0.1' IDENTIFIED BY '$DB_PASS';
GRANT ALL PRIVILEGES ON *.* TO '$DB_USER'@'localhost' WITH GRANT OPTION;
GRANT ALL PRIVILEGES ON *.* TO '$DB_USER'@'127.0.0.1' WITH GRANT OPTION;
FLUSH PRIVILEGES;
SQL
    mysqladmin -u root shutdown >/dev/null 2>&1 || { pkill -f mariadbd; pkill -f mysqld; }
    db_wait_down; db_up
}
ensure_db() {
    db_up
    if ! db_admin; then reset_grants; db_admin || { echo "!! Không khôi phục được quyền MariaDB."; return 1; }; fi
    msql <<SQL
CREATE DATABASE IF NOT EXISTS team2026 CHARACTER SET utf8mb4;
DROP USER IF EXISTS ''@'localhost';
DROP USER IF EXISTS ''@'$(hostname)';
CREATE USER IF NOT EXISTS '$DB_USER'@'localhost' IDENTIFIED BY '$DB_PASS';
CREATE USER IF NOT EXISTS '$DB_USER'@'127.0.0.1' IDENTIFIED BY '$DB_PASS';
ALTER USER '$DB_USER'@'localhost' IDENTIFIED BY '$DB_PASS';
ALTER USER '$DB_USER'@'127.0.0.1' IDENTIFIED BY '$DB_PASS';
GRANT ALL PRIVILEGES ON *.* TO '$DB_USER'@'localhost' WITH GRANT OPTION;
GRANT ALL PRIVILEGES ON *.* TO '$DB_USER'@'127.0.0.1' WITH GRANT OPTION;
FLUSH PRIVILEGES;
SQL
    config_db
    if [ "$(msql -N -e "select count(*) from information_schema.tables where table_schema='team2026'")" = "0" ]; then
        # có dữ liệu mã hoá trên GitHub + mật khẩu thì nạp bản đó, không thì dữ liệu mẫu
        if [ -f sql/team2026.sql.enc ] && [ -f backup.key ] && java -cp 20.jar nro.models.data.SqlBackup import; then :
        else echo ">> Nạp sql/team2026.sql ..."; msql team2026 < sql/team2026.sql; fi
    fi
    if ! "$MYSQL" -h 127.0.0.1 -u "$DB_USER" -p"$DB_PASS" -e "select 1" team2026 >/dev/null 2>&1; then
        echo "!! User database $DB_USER chưa đăng nhập được qua 127.0.0.1. Chụp màn hình lệnh sau gửi admin:"
        echo "   mariadb -h 127.0.0.1 -u $DB_USER -p$DB_PASS team2026 -e 'select 1'"
        return 1
    fi
}

setup() {
    if ! command -v java >/dev/null || ! command -v mysqld_safe >/dev/null || ! command -v git >/dev/null; then
        echo ">> Cài Java 21, MariaDB, git (lần đầu, vài phút) ..."
        yes | pkg update || true
        pkg install -y openjdk-21 mariadb git
    fi
    db_up
    ensure_db
    config_db
    mkdir -p logs "$HOME/.termux/boot"
    # tự chạy khi bật máy (cần app Termux:Boot, mở app đó 1 lần)
    printf '#!/data/data/com.termux/files/usr/bin/bash\ntermux-wake-lock\n%s/nro_termux.sh start\n' "$DIR" > "$HOME/.termux/boot/nro_server.sh"
    chmod +x "$HOME/.termux/boot/nro_server.sh"
    ln -sf "$DIR/nro_termux.sh" "$PREFIX/bin/nro"
}

running() { pgrep -f "java.*20.jar" >/dev/null; }
launcher() { pgrep -f "sh run_vps_yeu.sh" >/dev/null; }

# ---------- giao diện ----------
# Một màu nhấn (cam), chữ xám cho nhãn phụ, xanh / vàng / đỏ chỉ dùng cho trạng thái. Khung tự co theo bề rộng màn hình.
C0=$'\e[0m'; B=$'\e[1m'; DIM=$'\e[2m'; R=$'\e[31m'; G=$'\e[32m'; Y=$'\e[33m'; CY=$'\e[36m'; M=$'\e[35m'; W=$'\e[97m'
c256() { printf '\e[38;5;%sm' "$1"; }
AC=$(c256 214); GR=$(c256 245); LN=$(c256 240); TX=$(c256 252)
HIDE=$'\e[?25l'; SHOW=$'\e[?25h'
trap 'printf "%s" "$SHOW"' EXIT
ok()   { printf "  ${G}✔${C0} %s\n" "$*"; }
warn() { printf "  ${Y}!${C0} %s\n" "$*"; }
err()  { printf "  ${R}✘${C0} %s\n" "$*"; }
row()  { printf "  ${GR}%s${C0} %s\n" "$1" "$2"; }
pause() { echo; printf "  ${GR}Nhấn phím bất kỳ để quay lại menu…${C0}"; read -rsn1 _; }
my_ip() { ifconfig 2>/dev/null | awk '/wlan0/{f=1} f&&/inet /{print $2; exit}'; }
mem_total() { awk '/MemTotal/{print int($2/1024)}' /proc/meminfo 2>/dev/null; }

# chạy lệnh nền kèm vòng xoay; trả mã thoát của lệnh, lỗi thì in phần cuối kết quả
spin() {
    local msg=$1 out f=0 rc; shift
    out=$(mktemp); "$@" >"$out" 2>&1 &
    local pid=$! fr=(⠋ ⠙ ⠹ ⠸ ⠼ ⠴ ⠦ ⠧ ⠇ ⠏)
    printf "%s" "$HIDE"
    while kill -0 $pid 2>/dev/null; do printf "\r  ${AC}%s${C0} %s" "${fr[f++ % 10]}" "$msg"; sleep 0.1; done
    wait $pid; rc=$?
    if [ $rc = 0 ]; then printf "\r  ${G}✔${C0} %s\n" "$msg"; else printf "\r  ${R}✘${C0} %s\n" "$msg"; tail -n 8 "$out" | sed "s/^/    ${GR}/;s/\$/${C0}/"; fi
    printf "%s" "$SHOW"; rm -f "$out"; return $rc
}

vlen() { printf '%s' "$1" | sed 's/\x1b\[[0-9;]*m//g' | LC_ALL=C tr -d '\200-\277' | wc -c; }  # độ rộng hiển thị (bỏ mã màu, đếm ký tự UTF-8)
pad() { local n=$(( $2 - $(vlen "$1") )); printf '%s%*s' "$1" $(( n > 0 ? n : 0 )) ''; }
rep() { local s; printf -v s '%*s' $(( $2 > 0 ? $2 : 0 )) ''; printf '%s' "${s// /$1}"; }
IW=36  # bề rộng trong khung, tính lại theo màn hình ở term_w
term_w() {
    local c; c=$(stty size 2>/dev/null | awk '{print $2}'); c=${c:-${COLUMNS:-40}}
    IW=$((c - 6)); [ $IW -gt 50 ] && IW=50; [ $IW -lt 32 ] && IW=32
}
bar() {  # bar <phần trăm> <chữ>: thanh co theo màn hình
    local w=$((IW - 17)); [ $w -gt 24 ] && w=24
    local n=$(( $1 * w / 100 ))
    printf "\r\e[K  ${AC}%s${LN}%s${C0} ${W}%3d%%${C0}  ${GR}%s${C0}" "$(rep █ $n)" "$(rep ░ $((w - n)))" "$1" "$2"
}
mini() {  # mini <đã dùng> <tối đa> <ô>: thanh nhỏ, đổi màu khi gần đầy
    local n=$(( $2 > 0 ? $1 * $3 / $2 : 0 )); [ $n -gt $3 ] && n=$3
    local c=$AC; [ $n -gt $(( $3 * 85 / 100 )) ] && c=$R
    printf "%s%s${LN}%s${C0}" "$c" "$(rep ■ $n)" "$(rep · $(( $3 - n )))"
}
nice_time() {  # etime [[dd-]hh:]mm:ss -> "1n 2g 05p"
    local t=$1 d=0 h=0 m=0
    [[ $t == *-* ]] && { d=${t%%-*}; t=${t#*-}; }
    IFS=: read -ra p <<< "$t"
    case ${#p[@]} in 3) h=${p[0]}; m=${p[1]};; 2) m=${p[0]};; esac
    h=$((10#$h)); m=$((10#$m))
    if [ $d -gt 0 ]; then echo "${d}n ${h}g"; elif [ $h -gt 0 ]; then echo "${h}g ${m}p"; else echo "${m}p"; fi
}

# khung: ┌─ TIÊU ĐỀ ───┐ / │ nội dung │ / └────┘
box() {  # box <góc trái> <góc phải> [tiêu đề]
    local t=${3:+ $3 }
    printf "  ${LN}%s─${C0}${AC}${B}%s${C0}${LN}%s%s${C0}\n" "$1" "$t" "$(rep ─ $((IW - 1 - $(vlen "$t"))))" "$2"
}
crow() { printf "  ${LN}│${C0} %s ${LN}│${C0}\n" "$(pad "$1" $((IW - 2)))"; }
kv()   { crow "${GR}$(pad "$1" 6)${C0} $2"; }
lr()   { crow "$1$(rep ' ' $(( IW - 2 - $(vlen "$1") - $(vlen "$2") )))$2"; }  # trái + phải canh lề
hdr() {
    local l="${AC}${B}◆ NRO SERVER${C0}" r="${GR}$(git log -1 --format='%h · %cd' --date=format:'%d/%m' 2>/dev/null)${C0}"
    printf "  %s%s%s\n" "$l" "$(rep ' ' $(( IW + 2 - $(vlen "$l") - $(vlen "$r") )))" "$r"
    printf "  ${GR}Ngọc Rồng Online · Termux${C0}\n"
}
title() { term_w; printf '\e[H\e[2J\e[3J'; echo; hdr; echo; printf "  ${AC}${B}%s${C0}\n  ${LN}%s${C0}\n" "$1" "$(rep ─ $((IW + 2)))"; }  # đầu màn hình con
chip() { printf "\e[48;5;237m${AC}${B} %s ${C0}" "$1"; }  # phím bấm
opt()  { printf "  %s %s\n" "$(chip "$1")" "$2"; }      # dòng chọn của màn hình con

status() {
    local pid up mem ip pass st rmax tail
    term_w
    pid=$(pgrep -f "java.*20.jar" | head -1); ip=$(my_ip); pass=$(panel_pass)
    rmax=$(to_mb "$(ram_val)")
    printf '\e[H\e[2J\e[3J'; echo; hdr; echo
    box ┌ ┐ "TRẠNG THÁI"
    if [ -n "$pid" ]; then
        up=$(nice_time "$(ps -o etime= -p "$pid" 2>/dev/null | tr -d ' ')")
        mem=$(ps -o rss= -p "$pid" 2>/dev/null | awk '{print int($1/1024)}')
        if grep -q "Bot: giữ" "$LOG" 2>/dev/null; then st="${G}${B}● Đang chạy${C0}"; else st="${Y}${B}◐ Đang khởi động${C0}"; fi
        lr "$st" "${GR}đã chạy${C0} ${W}$up${C0}"
        tail="${mem:-?}/${rmax} MB"
        crow "${GR}RAM   ${C0}$(mini "${mem:-0}" "$rmax" $((IW - 10 - ${#tail}))) ${W}$tail${C0}"
    else
        lr "${R}${B}○ Đã tắt${C0}" "${GR}bấm${C0} ${AC}${B}1${C0} ${GR}để bật${C0}"
        kv "RAM" "${W}${rmax} MB${C0} ${GR}/ máy $(mem_total) MB${C0}"
    fi
    if mysqladmin ping >/dev/null 2>&1; then st="${G}●${C0} MariaDB"; else st="${R}○${C0} MariaDB ${R}tắt${C0}"; fi
    kv "CSDL" "$st"
    if [ -f "$DIR/.termux_ngam" ]; then st="${G}●${C0} chạy ngầm"; else st="${GR}○ chưa bật · phím${C0} ${AC}${B}N${C0}"; fi
    kv "Nền" "$st"
    if [ -n "$pid" ] && grep -q "clock leap" "$LOG" 2>/dev/null; then  # Hikari: tiến trình bị dừng > vài giây
        crow "${R}${B}! Android đang tạm dừng server${C0}"
        crow "${GR}bấm${C0} ${AC}${B}N${C0} ${GR}(chạy ngầm) hoặc${C0} ${AC}${B}L${C0}"
    fi
    box ├ ┤ "KẾT NỐI"
    kv "Game" "${W}${B}127.0.0.1:14445${C0}"
    [ -n "$ip" ] && kv "Wifi" "${W}$ip:14445${C0}"
    if [ -n "$(game_port)" ]; then kv "Ngoài" "${W}${B}$(game_addr)${C0}"; else kv "Ngoài" "${GR}○ chỉ trong máy · phím${C0} ${AC}${B}O${C0}"; fi
    kv "Panel" "${CY}http://${ip:-127.0.0.1}:8088${C0}"
    kv "Login" "${W}admin${C0} ${GR}/${C0} ${AC}${B}$pass${C0}"
    if tunnel_on; then st="${G}●${C0} ${CY}$(tunnel_url)${C0}"; st="${G}●${C0} nối nro-web"; else st="${GR}○ tắt · phím${C0} ${AC}${B}W${C0}"; fi
    kv "Web" "$st"
    box └ ┘
}

# ---------- Mở server cho người chơi ngoài qua bore.pub (chuyển tiếp TCP miễn phí, không cần tài khoản) ----------
# PUB_FILE có = đang mở ra ngoài; nội dung = cổng bore.pub giữ cố định (APK người chơi trỏ vào bore.pub:<cổng>)
BLOG=logs/bore.log
# chạy nền tách khỏi menu: không có setsid thì Ctrl+C thoát menu cũng tắt luôn bore/cloudflared/server
daemon() {
    if command -v setsid >/dev/null; then setsid "$@"; else "$@"; fi
}
GPAT='bore local 14445|:localhost:14445 serveo'
game_on() { pgrep -f "$GPAT" >/dev/null; }
game_addr() { game_on && grep -aoE '(listening at bore\.pub|connections from serveo\.net):[0-9]+' "$BLOG" 2>/dev/null | tail -1 | grep -oE '[a-z.]+:[0-9]+$'; }
game_port() { game_addr | cut -s -d: -f2; }
game_host() { game_addr | cut -s -d: -f1; }
game_wait() { for i in $(seq 1 15); do [ -n "$(game_addr)" ] && return 0; game_on || return 1; sleep 1; done; return 1; }
game_start() {
    [ -f "$PUB_FILE" ] || return 0
    game_on && return 0
    pkill -f "playitd --secret-path" 2>/dev/null  # bản trước dùng playit
    command -v setsid >/dev/null || pkg install -y util-linux >/dev/null 2>&1
    command -v bore >/dev/null || pkg install -y bore >/dev/null 2>&1
    mkdir -p logs
    local want=$(grep -oE '^[0-9]{4,5}$' "$PUB_FILE" 2>/dev/null) try
    [ -n "$want" ] || want=$((20000 + RANDOM % 40000))  # lần đầu: tự chọn 1 cổng rồi giữ mãi
    command -v bore >/dev/null && for try in "$want" ""; do  # cổng cũ bị chiếm thì lấy cổng ngẫu nhiên (phải build lại APK)
        : > "$BLOG"
        daemon nohup bore local 14445 --to bore.pub ${try:+--port $try} > "$BLOG" 2>&1 &
        game_wait && { game_port > "$PUB_FILE"; [ -z "$try" ] && warn "Cổng $want bị chiếm, đổi sang $(game_port): phải build lại APK."; return 0; }
        pkill -f "bore local 14445"
        grep -qi "already in use" "$BLOG" || break  # chỉ thử cổng khác khi cổng bị chiếm; còn lại là bore.pub sập / bị chặn
    done
    echo "bore.pub không vào được, thử serveo.net ..."
    command -v ssh >/dev/null || pkg install -y openssh >/dev/null 2>&1 || { err "Không cài được openssh."; return 1; }
    for try in "$want" 0; do
        : > "$BLOG"
        daemon nohup ssh -T -o StrictHostKeyChecking=accept-new -o ServerAliveInterval=30 -o ExitOnForwardFailure=yes -R $try:localhost:14445 serveo.net > "$BLOG" 2>&1 < /dev/null &
        game_wait && { game_port > "$PUB_FILE"; [ "$try" = 0 ] && warn "Cổng $want bị chiếm, đổi sang $(game_port): phải build lại APK."; return 0; }
        pkill -f ":localhost:14445 serveo"
        grep -qi "forwarding failed" "$BLOG" || break
    done
    err "Không mở được cổng ra ngoài (bore.pub và serveo.net đều không vào được), cuối log:"; tail -n 5 "$BLOG"; return 1
}
game_menu() {
    local c
    if [ -f "$PUB_FILE" ]; then
        if game_on; then ok "Đang mở cho người chơi ngoài."; else warn "Đã bật nhưng bore đang tắt (khởi động lại server để bật)."; fi
        row "IP   " "${W}${B}$(game_addr || echo "cổng $(cat "$PUB_FILE" 2>/dev/null)")${C0}"
        echo; opt 1 "Tắt (chỉ chơi trong máy / cùng wifi)"; opt 0 "Quay lại"; echo; read -rsn1 c
        [ "$c" = 1 ] && { rm -f "$PUB_FILE"; pkill -f "bore local 14445"; pkill -f ":localhost:14445 serveo"; config_db; ok "Đã tắt. Khởi động lại server (3) để áp dụng."; }
    else
        warn "Server chỉ chơi được trong máy / cùng wifi."
        echo "  Mở ra ngoài qua bore.pub (dự phòng serveo.net): miễn phí, không cần tài khoản, người chơi vào bằng <máy>:<cổng>."
        echo; opt 1 "Mở cho người chơi ngoài"; opt 0 "Quay lại"; echo; read -rsn1 c
        [ "$c" = 1 ] && { : > "$PUB_FILE"; spin "Mở cổng" game_start && config_db && ok "IP cho người chơi: ${B}$(game_addr)${C0} — khởi động lại server (3) để danh sách máy chủ trong game nhận IP mới."; }
    fi
}

# ---------- Web qua Cloudflare Tunnel ----------
tunnel_on() { pgrep -f "cloudflared tunnel" >/dev/null; }
tunnel_url() { grep -o 'https://[a-z0-9-]*\.trycloudflare\.com' "$TLOG" 2>/dev/null | tail -1; }
tunnel_start() {  # có token: tunnel cố định; không: link tạm trycloudflare (đổi mỗi lần bật)
    tunnel_on && return 0
    command -v setsid >/dev/null || pkg install -y util-linux >/dev/null 2>&1
    command -v cloudflared >/dev/null || pkg install -y cloudflared >/dev/null 2>&1 || { err "Không cài được cloudflared (pkg install cloudflared)."; return 1; }
    mkdir -p logs; : > "$TLOG"
    if [ -s "$CF_FILE" ]; then
        TUNNEL_TOKEN=$(cat "$CF_FILE") daemon nohup cloudflared tunnel --no-autoupdate run > "$TLOG" 2>&1 &
    else
        daemon nohup cloudflared tunnel --no-autoupdate --url http://127.0.0.1:8080 > "$TLOG" 2>&1 &
        for i in $(seq 1 30); do [ -n "$(tunnel_url)" ] && break; sleep 1; done
    fi
    sleep 2; tunnel_on || { err "Tunnel tắt ngay, cuối log:"; tail -n 8 "$TLOG"; return 1; }
    [ -s "$CF_FILE" ] || web_register
}
web_register() {  # báo link tunnel mới cho trang web (link trycloudflare đổi mỗi lần bật)
    local u=$(tunnel_url) r
    [ -n "$u" ] || { err "Chưa lấy được link tunnel."; return 1; }
    r=$(curl -s -m 20 -X POST "$WEB_URL/api/_backend" -H 'content-type: application/json' -d "{\"url\":\"$u\",\"key\":\"$(cat "$KEY_FILE")\"}")
    case $r in *'"ok"'*) return 0 ;; *) err "Web không nhận link: $r"; return 1 ;; esac
}
tunnel_stop() { pkill -f "cloudflared tunnel"; }
web_menu() {
    local c t
    if tunnel_on; then ok "Tunnel đang chạy."; else warn "Tunnel đang tắt."; fi
    [ -s "$CF_FILE" ] && row "Kiểu " "${W}tunnel cố định (đã lưu token)${C0}" || row "Kiểu " "${W}link tạm trycloudflare${C0}"
    [ -n "$(tunnel_url)" ] && row "Link " "${CY}$(tunnel_url)${C0}"
    echo
    row "Web  " "${CY}$WEB_URL${C0}"
    echo
    row "Tự duyệt" "${W}$(cat "$NAP_FILE" 2>/dev/null || echo 'chưa có')${C0}"
    echo
    opt 1 "Bật tunnel"; opt 2 "Tắt tunnel"; opt 3 "Nhập token tunnel cố định (không bắt buộc)"; opt 4 "Xoá token (dùng link tạm)"
    opt 5 "Tài khoản tự duyệt nạp"; opt 0 "Quay lại"
    echo; read -rsn1 c
    case $c in
        1) spin "Bật tunnel" tunnel_start && ok "Đã bật." ;;
        2) tunnel_stop; ok "Đã tắt." ;;
        3) echo "  Token lấy ở Cloudflare Zero Trust > Networks > Tunnels > tunnel của anh (chuỗi sau --token)."
           echo "  Public hostname của tunnel trỏ tới http://localhost:8080; worker đặt BACKEND_URL = hostname đó."
           read -rp "  Token: " t
           [ -n "$t" ] && { printf '%s' "$t" > "$CF_FILE"; chmod 600 "$CF_FILE"; }
           tunnel_stop; spin "Bật tunnel" tunnel_start && ok "Đã lưu." ;;
        4) rm -f "$CF_FILE"; tunnel_stop; ok "Đã xoá token." ;;
        5) echo "  Tên tài khoản được tự duyệt nạp, cách nhau dấu phẩy (vd admin,abc). Để trống = không ai."
           read -rp "  Tài khoản: " t
           t=$(printf '%s' "$t" | tr -cd 'A-Za-z0-9_,')
           if [ -n "$t" ]; then printf '%s' "$t" > "$NAP_FILE"; else rm -f "$NAP_FILE"; fi
           config_db; ok "Đã lưu: ${t:-không ai}. Có hiệu lực ngay." ;;
    esac
}

# ---------- RAM ----------
to_mb() { case $1 in *[gG]) echo $(( ${1%?} * 1024 ));; *[mM]) echo ${1%?};; esac; }
ram_val() {  # đọc + sửa giá trị lưu sai (vd "8000" thiếu đơn vị, Java hiểu là 8000 byte)
    local r; [ -f "$RAM_FILE" ] && r=$(tr -d ' \r\n' < "$RAM_FILE")
    [[ $r =~ ^[0-9]+$ ]] && r=${r}m
    [[ $r =~ ^[0-9]+[mMgG]$ ]] || r=512m
    local mb=$(to_mb "$r") tot=$(mem_total)
    [ "$mb" -lt 256 ] && r=256m
    [ -n "$tot" ] && [ "$mb" -gt $((tot * 7 / 10)) ] && r=$((tot * 6 / 10))m
    echo "$r"
}
# AI cho bot: Ollama chạy ngay trên điện thoại, dùng RAM của máy (không tính vào RAM server)
ai_up() { pgrep -f "ollama serve" >/dev/null || (nohup ollama serve > "$DIR/ollama.log" 2>&1 &); for i in $(seq 1 20); do curl -s 127.0.0.1:11434/api/tags >/dev/null && return 0; sleep 1; done; return 1; }
ai_menu() {
    local free m c
    free=$(awk '/MemAvailable/ {print int($2/1024)}' /proc/meminfo)
    row "RAM trống" "${W}$((free / 1024)).$(( free % 1024 * 10 / 1024 )) GB${C0}"
    # model hợp RAM trống, chừa 500 MB cho server game (giống máy chủ chọn trong app)
    if [ "$free" -ge 3900 ]; then m=qwen3:4b-instruct-2507-q4_K_M; elif [ "$free" -ge 2500 ]; then m=qwen3:1.7b; elif [ "$free" -ge 1400 ]; then m=qwen2.5:0.5b
    else err "Máy quá yếu: cần ít nhất 1,4 GB RAM trống mới chạy được AI. Bot vẫn tự học như cũ."; return 1; fi
    echo
    warn "AI chạy ngay trên điện thoại, chiếm nhiều RAM và CPU khi đang nghĩ: server game có thể giật, lag, máy nóng và tốn pin."
    echo "  Sẽ $(command -v ollama >/dev/null || printf 'cài Ollama, ')tải model ${W}$m${C0}. Mặc định AI vẫn tắt, bật trong app sau."
    echo; printf "  ${GR}Đồng ý cài? (y = có, phím khác = huỷ):${C0} "; read -rsn1 c; echo "$c"
    [[ $c == [yY] ]] || { echo "  Huỷ."; return; }
    command -v ollama >/dev/null || spin "Cài Ollama" pkg install -y ollama || { err "Không cài được Ollama (pkg install ollama)."; return 1; }
    spin "Bật Ollama" ai_up || { err "Ollama không chạy, xem $DIR/ollama.log"; return 1; }
    ollama list 2>/dev/null | awk 'NR>1 {print $1}' | grep -qx "$m" || { ollama pull "$m" || { err "Không tải được $m."; return 1; }; }
    ok "Đã có $m. Vào app: AI huấn luyện bot → AI thầy → Chọn model $m → Lưu, rồi tích Bật AI thầy."
}

ram() {
    local tot=$(mem_total) c r
    row "RAM điện thoại " "${W}${tot:-?} MB${C0}"
    row "Server tối đa  " "${W}$(ram_val)${C0}"; echo
    opt 1 "384m  ${GR}máy 2 - 3 GB RAM${C0}"
    opt 2 "512m  ${G}khuyên dùng${C0}"
    opt 3 "768m  ${GR}nhiều bot${C0}"
    opt 4 "1g    ${GR}máy từ 6 GB RAM${C0}"
    opt 5 "Tự nhập ${GR}(640 = 640 MB, 2g = 2 GB)${C0}"; echo
    printf "  ${GR}Chọn:${C0} "; read -rsn1 c; echo "$c"
    case $c in 1) r=384m;; 2) r=512m;; 3) r=768m;; 4) r=1g;;
        5) read -rp "  Nhập RAM: " r; r=$(echo "$r" | tr -d ' '); [[ $r =~ ^[0-9]+$ ]] && r=${r}m ;;
        *) echo "  Huỷ."; return;; esac
    if ! [[ $r =~ ^[0-9]+[mMgG]$ ]]; then err "Sai định dạng: $r"; return; fi
    echo "$r" > "$RAM_FILE"; r=$(ram_val); echo "$r" > "$RAM_FILE"
    ok "Đã đặt RAM $r (bật lại server để áp dụng)"
}

# ---------- server ----------
start() {
    if running; then ok "Server đang chạy."; return; fi
    command -v setsid >/dev/null || pkg install -y util-linux >/dev/null 2>&1
    [ -f "$PUB_FILE" ] && { spin "Mở cổng cho người chơi ngoài (bore.pub)" game_start || warn "Chưa mở được ra ngoài, vẫn chơi trong máy / wifi được."; }
    spin "Kiểm tra database" ensure_db || { err "Database lỗi, xem dòng trên."; return 1; }
    mkdir -p logs; : > "$LOG"
    command -v termux-wake-lock >/dev/null && termux-wake-lock
    RAM_MAX=$(ram_val) daemon nohup sh run_vps_yeu.sh > "$LOG" 2>&1 &
    local t=0 pct=0 txt n
    printf "%s" "$HIDE"
    while :; do
        sleep 0.5; t=$((t + 1))
        if [ $t -gt 4 ] && ! running && ! launcher; then
            printf "%s\n" "$SHOW"; err "Server tắt ngay khi bật. Cuối log:"
            tail -n 12 "$LOG" | sed "s/^/    ${R}/;s/\$/${C0}/"; return 1
        fi
        if grep -q "Bot: giữ" "$LOG"; then bar 100 "Sẵn sàng!"; break
        elif grep -q "đang mở cổng" "$LOG"; then pct=92; txt="Mở cổng"
        else n=$(grep -c "Successfully" "$LOG"); pct=$((5 + n * 3)); [ $pct -gt 88 ] && pct=88; txt="Nạp dữ liệu"; fi
        bar $pct "$txt"
        if [ $t -gt 600 ]; then printf "%s\n" "$SHOW"; warn "Vẫn đang khởi động, xem log (4)."; return; fi
    done
    printf "%s\n\n" "$SHOW"
    ok "Server đã chạy sau $((t / 2)) giây"
    spin "Nối web $WEB_URL" tunnel_start
    ip_info
}

stop_now() {
    pkill -f "sh run_vps_yeu.sh" 2>/dev/null
    running && pkill -f "java.*20.jar"
    for i in $(seq 1 30); do running || return 0; sleep 1; done
    pkill -9 -f "java.*20.jar"
}
stop() {
    if ! running && ! launcher; then ok "Server đang tắt."; return; fi
    spin "Tắt server (lưu dữ liệu người chơi)" stop_now
}

ip_info() {
    local ip=$(my_ip)
    row "Game " "${W}${B}127.0.0.1:14445${C0}"
    [ -n "$ip" ] && row "Wifi " "${W}$ip:14445${C0}"
    [ -n "$(game_port)" ] && row "Ngoài" "${W}${B}$(game_addr)${C0}"
    row "Panel" "${CY}http://${ip:-127.0.0.1}:8088${C0}"
    row "Login" "${W}admin${C0} ${GR}/${C0} ${AC}${B}$(panel_pass)${C0}"
    row "Web  " "${CY}http://${ip:-127.0.0.1}:8080${C0} ${GR}$(tunnel_url)${C0}"
}

# chỉ lấy file server cần chạy: bỏ mã nguồn / công cụ / tài liệu và file chạy Windows (.bat .exe) khỏi thư mục (20.jar đã gồm thư viện lib/)
slim() {
    git config core.sparseCheckout true
    printf '%s\n' '/*' '!/src/' '!/tools/' '!/client/' '!/lib/' '!/nbproject/' '!/docs/' '!/preview/' '!/cloudflare/' '!/out_files/' '!/.github/' \
        '!/build.xml' '!/manifest.mf' '!/Dockerfile' '!/item.xlsx' '!/*.bat' '!/*.exe' '!/*.md' > "$(git rev-parse --git-dir)/info/sparse-checkout"
    git read-tree -mu HEAD 2>/dev/null || true
}

update() {
    local was=0; running && was=1 && stop
    conf_save; git checkout -- Config.properties data/update_data/part 2>/dev/null # part: server ghi lại mỗi lần bật
    slim
    spin "Tải bản mới từ GitHub" git pull --ff-only || warn "Không cập nhật được (mạng hoặc file sửa tay bị trùng)."
    chmod +x "$DIR/nro_termux.sh"
    sleep 1
    # chạy lại bằng bản script vừa tải (menu đang mở vẫn giữ code cũ trong bộ nhớ)
    if [ $was = 1 ]; then exec bash "$DIR/nro_termux.sh" start-menu; else exec bash "$DIR/nro_termux.sh"; fi
}

do_backup() { local f="$BACKUP_DIR/team2026_$(date +%Y%m%d_%H%M%S).sql"; "$DUMP" "${DBA[@]}" team2026 > "$f" && echo "$f"; }
backup() {
    db_up; mkdir -p "$BACKUP_DIR"
    db_admin || { err "Chưa có quyền database, bật server 1 lần trước."; return 1; }
    spin "Sao lưu database" do_backup && ok "Lưu ở $(ls -1t "$BACKUP_DIR"/*.sql | head -1)"
}

restore() {
    db_up
    local files n f
    files=$(ls -1t "$BACKUP_DIR"/*.sql 2>/dev/null | head -9)
    [ -z "$files" ] && { warn "Chưa có bản sao lưu nào trong $BACKUP_DIR"; return; }
    echo "$files" | awk -F/ '{printf "  \033[36m%d\033[0m  %s\n", NR, $NF}'
    echo; printf "  Chọn bản (phím khác = huỷ): "; read -rsn1 n; echo "$n"
    f=$(echo "$files" | sed -n "${n}p" 2>/dev/null)
    [[ $n =~ ^[1-9]$ ]] && [ -n "$f" ] || { echo "  Huỷ."; return; }
    local was=0; running && was=1 && stop
    db_admin || { err "Chưa có quyền database."; return 1; }
    spin "Khôi phục $(basename "$f")" sh -c '"$0" "$@" team2026 < "'"$f"'"' "$MYSQL" "${DBA[@]}"
    [ $was = 1 ] && start
}

set_pass() {
    local p
    echo "  Mật khẩu panel hiện tại: ${Y}$(panel_pass)${C0}"
    read -rp "  Mật khẩu mới (chữ thường + số, 4-20 ký tự, Enter = huỷ): " p
    [ -z "$p" ] && { echo "  Huỷ."; return; }
    [[ $p =~ ^[a-zA-Z0-9]{4,20}$ ]] || { err "Chỉ dùng chữ không dấu và số, 4-20 ký tự."; return; }
    echo "$p" > "$PASS_FILE"; config_db; ok "Đã đổi. Khởi động lại server để áp dụng."
}

# ---------- dữ liệu GitHub ----------
SB="java -cp 20.jar nro.models.data.SqlBackup"
# nạp bản mã hoá; sai mật khẩu thì cho nhập lại mật khẩu của máy đã đẩy bản đó (vd VPS), chỉ giữ mật khẩu mới khi giải mã được
import_retry() {
    local n k
    for n in 1 2 3 4; do
        spin "Giải mã và nạp database" $SB import && { rm -f backup.key.old; return 0; }
        [ $n = 4 ] && break
        read -rsp "  Nhập mật khẩu mã hoá của máy đã đẩy bản này (Enter để bỏ qua): " k; echo
        [ -n "$k" ] || break
        [ ${#k} -ge 6 ] || { err "Mật khẩu quá ngắn."; continue; }
        [ -f backup.key.old ] || cp backup.key backup.key.old
        printf '%s\n' "$k" > backup.key; chmod 600 backup.key
    done
    [ -f backup.key.old ] && mv -f backup.key.old backup.key
    err "Chưa nạp được, dữ liệu máy này giữ nguyên."
    return 1
}
gh_menu() {
    local c k u t
    row "Mã hoá  " "$( [ -f backup.key ] && echo "${G}● đã có mật khẩu" || echo "${R}○ chưa có mật khẩu")${C0}"
    row "Bản mới " "$(git log -1 --format='%cd' --date=format:'%d/%m/%Y %H:%M' -- sql/team2026.sql.enc 2>/dev/null)"
    echo "  ${GR}Server tự đẩy sau mỗi lần bảo trì.${C0}"; echo
    opt 1 "Đặt mật khẩu ${GR}(mọi máy dùng chung)${C0}"
    opt 2 "Đẩy dữ liệu lên GitHub ngay"
    opt 3 "Tải từ GitHub, nạp đè máy này"
    opt 4 "Lưu token GitHub ${GR}(cần để đẩy)${C0}"
    opt 5 "Quên mật khẩu"; echo
    printf "  ${GR}Chọn:${C0} "; read -rsn1 c; echo "$c"; echo
    case $c in
        1) read -rsp "  Mật khẩu (từ 6 ký tự, không hiện khi gõ): " k; echo
           [ ${#k} -ge 6 ] || { err "Mật khẩu quá ngắn."; return; }
           printf '%s\n' "$k" > backup.key; chmod 600 backup.key; ok "Đã lưu backup.key. Máy khác đặt đúng mật khẩu này để nạp." ;;
        2) [ -f backup.key ] || { err "Chưa đặt mật khẩu (mục 1)."; return; }
           ensure_db >/dev/null 2>&1; spin "Xuất database mã hoá + đẩy GitHub" $SB export push && ok "Đã đẩy." ;;
        3) [ -f backup.key ] || { err "Chưa đặt mật khẩu (mục 1)."; return; }
           printf "  ${Y}Ghi đè dữ liệu máy này? Bấm ${B}y${C0}${Y}:${C0} "; read -rsn1 k; echo
           [ "$k" = y ] || { echo "  Huỷ."; return; }
           local was=0; running && was=1 && stop
           conf_save; git checkout -- Config.properties data/update_data/part 2>/dev/null # part: server ghi lại mỗi lần bật
           spin "Tải bản mới từ GitHub" git pull --ff-only
           config_db
           [ -f sql/team2026.sql.enc ] || { err "GitHub chưa có sql/team2026.sql.enc."; return; }
           row "Bản trên GitHub:" "$(git log -1 --format='%cd' --date=format:'%d/%m/%Y %H:%M' -- sql/team2026.sql.enc)"
           import_retry && ok "Đã nạp dữ liệu từ GitHub."
           [ $was = 1 ] && start ;;
        4) echo "  Tạo token: github.com > Settings > Developer settings > Personal access tokens"
           echo "  (quyền Contents: Read and write cho repo này)."
           read -rp "  Tên GitHub: " u; read -rsp "  Token (không hiện khi gõ): " t; echo
           [ -n "$u" ] && [ -n "$t" ] || { echo "  Huỷ."; return; }
           git config credential.helper store
           printf 'https://%s:%s@github.com\n' "$u" "$t" > "$HOME/.git-credentials"; chmod 600 "$HOME/.git-credentials"
           ok "Đã lưu token (chỉ trên máy này)." ;;
        5) # mật khẩu không khôi phục được từ file mã hoá: xem lại trên máy đã lưu, hoặc đặt mật khẩu mới rồi mã hoá lại từ database máy này
           if [ -f backup.key ]; then
               printf "  Máy này đang lưu mật khẩu. Bấm ${B}y${C0} để hiện: "; read -rsn1 k; echo
               [ "$k" = y ] && echo "  Mật khẩu: ${Y}$(head -1 backup.key)${C0}"
               echo
           fi
           echo "  ${DIM}Không nhớ mật khẩu thì bản trên GitHub không giải mã được nữa.${C0}"
           echo "  ${DIM}Đặt mật khẩu mới: mã hoá lại database ĐANG CHẠY trên máy này rồi đẩy đè lên GitHub.${C0}"
           printf "  Đặt mật khẩu mới? Bấm ${B}y${C0}: "; read -rsn1 k; echo
           [ "$k" = y ] || { echo "  Huỷ."; return; }
           read -rsp "  Mật khẩu mới (từ 6 ký tự, không hiện khi gõ): " k; echo
           [ ${#k} -ge 6 ] || { err "Mật khẩu quá ngắn."; return; }
           read -rsp "  Nhập lại: " u; echo
           [ "$k" = "$u" ] || { err "Hai lần nhập không khớp."; return; }
           [ -f backup.key ] && cp backup.key backup.key.old
           printf '%s\n' "$k" > backup.key; chmod 600 backup.key
           ensure_db >/dev/null 2>&1
           if spin "Mã hoá lại database bằng mật khẩu mới + đẩy GitHub" $SB export push; then
               ok "Xong. Máy khác (VPS) đặt mật khẩu mới này ở mục 1 để nạp."
           else
               [ -f backup.key.old ] && mv backup.key.old backup.key
               err "Chưa đẩy được (kiểm tra token mục 4). Đã giữ lại mật khẩu cũ."
           fi ;;
        *) echo "  Huỷ." ;;
    esac
}

view_log() {
    echo "  ${DIM}Đang xem log · chạm Ctrl rồi C để thoát${C0}"; echo
    trap 'true' INT
    tail -n 40 -f "$LOG" | sed -u -e "s/.*\(Exception\|ERROR\|Error\|lỗi\).*/${R}&${C0}/" -e "s/.*Login.*/${CY}&${C0}/"
    trap - INT
}

lag_help() {
    cat <<EOF
  ${Y}${B}Chơi trên chính điện thoại chạy server bị lag / đứng${C0}
  Android tự tạm dừng Termux khi mở app khác (game),
  server đứng theo. Làm đủ các bước:

  ${G}1${C0} Kéo thanh thông báo, ở Termux bấm ${B}Acquire wakelock${C0}
  ${G}2${C0} Cài đặt > Ứng dụng > Termux > Pin: ${B}Không hạn chế${C0}
  ${G}3${C0} Tuỳ chọn nhà phát triển (bấm 7 lần Số hiệu bản dựng):
     - ${B}Tạm ngưng thực thi ứng dụng trong bộ nhớ đệm${C0}
       (Suspend execution for cached apps): ${B}Tắt${C0}
     - ${B}Tắt hạn chế tiến trình con${C0} (Disable child
       process restrictions, Android 14+): ${B}Bật${C0}
  ${G}4${C0} Xiaomi / Oppo / Vivo: Tự khởi chạy Termux = Bật,
     khoá Termux trong đa nhiệm (biểu tượng ổ khoá)
  ${G}5${C0} Chắc chắn nhất, không cần cửa sổ nổi: phím ${B}N${C0} Chạy ngầm
     (tự làm bước 3 + bỏ tối ưu pin qua Gỡ lỗi không dây, 1 lần)

  Làm xong khởi động lại server (phím 3).
EOF
}

# Chạy ngầm không cần cửa sổ nổi / chia đôi màn hình: Termux tự nối ADB qua "Gỡ lỗi không dây" của chính máy (Android 11+,
# không cần root / máy tính) rồi gỡ các giới hạn làm Android dừng / giết server khi Termux ở nền:
# tắt đóng băng app nền, tắt giới hạn tiến trình con (phantom process killer, Android 12+), bỏ tối ưu pin, cho chạy nền.
# Cài đặt giữ sau khi khởi động lại máy, làm 1 lần là đủ.
adb_dev() { adb devices 2>/dev/null | awk 'NR>1 && $2=="device"{print $1; exit}'; }
ngam_cmds() {  # ngam_cmds <serial>: trả về lỗi nếu không lệnh nào chạy được
    local d=$1 c okc=0
    for c in \
        "device_config set_sync_disabled_for_tests persistent" \
        "device_config put activity_manager max_phantom_processes 2147483647" \
        "settings put global settings_enable_monitor_phantom_procs false" \
        "settings put global cached_apps_freezer disabled" \
        "dumpsys deviceidle whitelist +com.termux" \
        "cmd appops set com.termux RUN_IN_BACKGROUND allow" \
        "cmd appops set com.termux RUN_ANY_IN_BACKGROUND allow" \
        "cmd appops set com.termux WAKE_LOCK allow" \
        "am set-standby-bucket com.termux active"; do
        if adb -s "$d" shell "$c" >/dev/null 2>&1; then okc=$((okc + 1)); else row "  bỏ qua (máy không hỗ trợ):" "${DIM}$c${C0}"; fi
    done
    [ $okc -gt 0 ]
}
ngam() {
    local sdk d pp code cp
    sdk=$(getprop ro.build.version.sdk 2>/dev/null); sdk=${sdk:-0}
    command -v termux-wake-lock >/dev/null && termux-wake-lock
    if [ "$sdk" -lt 30 ]; then
        warn "Android dưới 11 không có Gỡ lỗi không dây, cũng không có giới hạn tiến trình con:"
        warn "chỉ cần wakelock (đã bật) + Pin: Không hạn chế cho Termux (phím L)."; return
    fi
    command -v adb >/dev/null || spin "Cài android-tools (adb)" pkg install -y android-tools \
        || { err "Không cài được android-tools."; return 1; }
    d=$(adb_dev)
    if [ -z "$d" ]; then
        printf '%s\n' \
            "  ${Y}${B}Nối ADB lần đầu (chỉ làm 1 lần)${C0}" \
            "  ${G}1${C0} Cài đặt > Tuỳ chọn nhà phát triển > ${B}Gỡ lỗi không dây${C0}: Bật (phải đang nối wifi)" \
            "  ${G}2${C0} Bấm ${B}Ghép nối thiết bị bằng mã ghép nối${C0}" \
            "     ${DIM}(bảng mã tự đóng khi rời Cài đặt: chỉ lúc ghép nối này chia đôi màn hình Cài đặt + Termux)${C0}" \
            "  ${G}3${C0} Nhập cổng và mã 6 số trong bảng đó:"
        read -rp "     Cổng ghép nối (số sau dấu : ): " pp
        read -rp "     Mã ghép nối 6 số: " code
        [[ $pp =~ ^[0-9]+$ && $code =~ ^[0-9]{6}$ ]] || { err "Cổng / mã không đúng."; return 1; }
        adb pair "127.0.0.1:$pp" "$code" 2>&1 | grep -qi "success" || { err "Ghép nối lỗi (mã hết hạn? làm lại bước 2)."; return 1; }
        ok "Đã ghép nối"
        sleep 2
        d=$(adb_dev)  # adb mới tự nối sau khi ghép
        if [ -z "$d" ]; then
            cp=$(adb mdns services 2>/dev/null | awk '/_adb-tls-connect/{print $NF; exit}'); cp=${cp##*:}
            if [ -z "$cp" ]; then
                echo "  ${G}4${C0} Ở màn hình Gỡ lỗi không dây, nhập cổng trong ${B}Địa chỉ IP và cổng${C0} (số sau dấu :)"
                read -rp "     Cổng: " cp
            fi
            [[ $cp =~ ^[0-9]+$ ]] || { err "Cổng không đúng."; return 1; }
            adb connect "127.0.0.1:$cp" >/dev/null 2>&1
            d=$(adb_dev)
        fi
        [ -n "$d" ] || { err "Không nối được ADB, thử lại phím N."; return 1; }
    fi
    ok "Đã nối ADB ($d)"
    if ngam_cmds "$d"; then
        date +%F > "$DIR/.termux_ngam"
        ok "Đã gỡ giới hạn chạy nền cho Termux, không cần cửa sổ nổi nữa."
        warn "Khởi động lại điện thoại 1 lần để tắt hẳn đóng băng app nền, rồi tắt Gỡ lỗi không dây."
        warn "Xiaomi / Oppo / Vivo: vẫn bật Tự khởi chạy + khoá Termux trong đa nhiệm (phím L, bước 4)."
    else
        err "Không chạy được lệnh nào qua ADB."
    fi
    adb disconnect >/dev/null 2>&1
}

mi() {  # mi <phím> <nhãn> [mờ]: 1 ô của menu chính
    if [ "$3" ]; then printf "\e[48;5;235m${LN} %s ${C0} ${LN}%s${C0}" "$1" "$2"; else printf "%s ${TX}%s${C0}" "$(chip "$1")" "$2"; fi
}
two() { printf "  %s%s\n" "$(pad "$1" $(( (IW + 2) / 2 )))" "$2"; }
sec() { printf "\n  ${GR}${B}%s${C0}\n" "$1"; }

menu() {
    local c on off
    while :; do
        status
        if running; then on=1; off=; else on=; off=1; fi  # nút không dùng được thì làm mờ
        sec "SERVER"
        two "$(mi 1 'Bật server' $on)" "$(mi 2 'Tắt server' $off)"
        two "$(mi 3 'Khởi động lại')" "$(mi 4 'Xem log')"
        sec "DỮ LIỆU"
        two "$(mi 5 'Cập nhật')" "$(mi 6 'Sao lưu')"
        two "$(mi 7 'Khôi phục')" "$(mi G 'GitHub')"
        sec "HỆ THỐNG"
        two "$(mi 8 'Đổi RAM')" "$(mi 9 'Mật khẩu')"
        two "$(mi L 'Hết lag')" "$(mi N 'Chạy ngầm')"
        two "$(mi W 'Web nạp')" "$(mi O 'Mở ra ngoài')"
        two "$(mi A 'AI cho bot')" "$(mi 0 'Thoát')"
        printf "\n  ${LN}%s${C0}\n" "$(rep ─ $((IW + 2)))"
        printf "  ${GR}Chọn phím · tự làm mới sau 15 giây${C0} "; read -rsn1 -t 15 c || continue
        printf '\r\e[K'; echo
        case $c in
            1) title "Bật server"; start; pause ;;
            2) title "Tắt server"; stop; pause ;;
            3) title "Khởi động lại"; stop; start; pause ;;
            4) title "Log server"; view_log ;;
            5) title "Cập nhật"; update ;;
            6) title "Sao lưu"; backup; pause ;;
            7) title "Khôi phục"; restore; pause ;;
            8) title "RAM cho server"; ram; pause ;;
            9) title "Mật khẩu panel"; set_pass; pause ;;
            l|L) title "Hết lag"; lag_help; pause ;;
            n|N) title "Chạy ngầm"; ngam; pause ;;
            g|G) title "Dữ liệu GitHub"; gh_menu; pause ;;
            w|W) title "Web nạp qua Cloudflare"; web_menu; pause ;;
            o|O) title "Mở server cho người chơi ngoài"; game_menu; pause ;;
            a|A) title "AI cho bot"; ai_menu; pause ;;
            0) printf '\e[H\e[2J\e[3J'; echo; hdr; echo; ok "Server vẫn chạy nền. Gõ ${B}nro${C0} để mở lại menu."; echo; exit 0 ;;
        esac
    done
}

case "$1" in
    setup) setup ;; start) start ;; stop) stop ;; restart) stop; start ;;
    log) view_log ;; update) update ;; backup) backup ;; restore) restore ;;
    ram) ram ;; ip) ip_info ;; pass) set_pass ;; github) gh_menu ;; ngam) ngam ;; web) web_menu ;; mo) game_menu ;; ai) ai_menu ;; tunnel) tunnel_start ;; start-menu) start; menu ;; *) menu ;;
esac
