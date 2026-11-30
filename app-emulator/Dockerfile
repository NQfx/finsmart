FROM budtmo/docker-android:emulator_11.0

USER root

COPY app-debug.apk /opt/finsmart/app-debug.apk
COPY statement.pdf /opt/finsmart/statement.pdf
COPY install_and_run.sh /usr/local/bin/install_and_run.sh
RUN chmod +x /usr/local/bin/install_and_run.sh

USER androidusr

ENTRYPOINT ["/usr/local/bin/install_and_run.sh"]
