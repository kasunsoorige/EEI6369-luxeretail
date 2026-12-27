
# Nginx running as an unprivileged user
FROM nginxinc/nginx-unprivileged:1-alpine3.24

# Temporarily use root to update Alpine packages
USER root
RUN apk upgrade --no-cache

# Run Nginx as non-root (UID 101)
USER 101

# The shop web page
COPY index.html /usr/share/nginx/html/index.html

# API gateway routing rules
COPY templates/default.conf.template /etc/nginx/templates/default.conf.template

# Nginx listens on an unprivileged port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=15s --timeout=5s --start-period=10s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/ > /dev/null || exit 1
