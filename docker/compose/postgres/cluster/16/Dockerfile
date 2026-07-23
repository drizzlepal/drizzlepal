FROM postgres:16-bookworm

ENV PATRONI_VERSION=3.3.1

RUN apt-get update && apt-get install -y --no-install-recommends \
    python3 python3-pip python3-venv gettext-base curl \
    && rm -rf /var/lib/apt/lists/*

RUN pip3 install --no-cache-dir --break-system-packages \
    "patroni[etcd3]==${PATRONI_VERSION}" \
    psycopg2-binary

COPY entrypoint.sh /entrypoint.sh
RUN chmod +x /entrypoint.sh

EXPOSE 5432 8008
ENTRYPOINT ["/entrypoint.sh"]