#!/bin/bash
# Запуск эмулятора из образа + установка APK после старта.
# Эмулятор поднимается через штатный supervisord образа, мы параллельно
# ждём adb и ставим приложение.

APP_PATH="${APP_PATH:-/home/androidusr/docker-android}"

# Эмулятор видит 10.0.2.2 как сам контейнер. Поднимаем локальный proxy
# 8000 -> core-backend:8000, чтобы приложение ходило на бэкенд по имени сервиса.
start_proxy() {
  if command -v socat >/dev/null 2>&1; then
    socat TCP-LISTEN:8000,fork,reuseaddr TCP:core-backend:8000
  else
    # fallback: Python-прокси без зависимостей
    python3 - <<'PY'
import socket, threading
def handle(c):
    try:
        s = socket.create_connection(("core-backend", 8000), timeout=10)
        c.settimeout(10)
        def pipe(a, b):
            try:
                while True:
                    d = a.recv(65536)
                    if not d: break
                    b.sendall(d)
            except Exception:
                pass
        t = threading.Thread(target=pipe, args=(c, s)); t.start()
        pipe(s, c)
        t.join()
    except Exception:
        pass
    finally:
        c.close()
srv = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
srv.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
srv.bind(("0.0.0.0", 8000))
srv.listen(50)
while True:
    c, _ = srv.accept()
    threading.Thread(target=handle, args=(c,), daemon=True).start()
PY
  fi
}

start_emulator() {
  ${APP_PATH}/mixins/scripts/run.sh
}

install_apk() {
  echo "[finsmart] ждём adb..."
  for i in $(seq 1 120); do
    /opt/android/platform-tools/adb wait-for-device 2>/dev/null && break
    sleep 2
  done
  # ждём полной загрузки системы
  for i in $(seq 1 180); do
    boot=$(/opt/android/platform-tools/adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')
    [ "$boot" = "1" ] && break
    sleep 2
  done
  echo "[finsmart] устанавливаем APK..."
  /opt/android/platform-tools/adb install -r /opt/finsmart/app-debug.apk
  echo "[finsmart] кладём тестовую выписку в /sdcard/Download..."
  /opt/android/platform-tools/adb shell mkdir -p /sdcard/Download
  /opt/android/platform-tools/adb push /opt/finsmart/statement.pdf /sdcard/Download/
  echo "[finsmart] готово"
}

start_proxy &
start_emulator &
install_apk &
wait
