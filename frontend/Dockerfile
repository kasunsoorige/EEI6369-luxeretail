# The web page + API gateway: just nginx (a small, fast web server) and two files.
FROM nginx:1.27-alpine

# The shop web page
COPY index.html /usr/share/nginx/html/index.html

# The routing rules. The nginx image automatically fills in ${...} from
# environment variables for every file in /etc/nginx/templates when it starts.
COPY templates/default.conf.template /etc/nginx/templates/default.conf.template

EXPOSE 80

# Docker (and the cloud's load balancer) check that nginx answers
HEALTHCHECK --interval=15s --timeout=5s --start-period=10s --retries=3 \
  CMD wget -qO- http://localhost/ > /dev/null || exit 1
