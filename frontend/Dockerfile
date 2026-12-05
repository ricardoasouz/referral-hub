# syntax=docker/dockerfile:1

# ---- build ----
FROM node:24-alpine AS build
WORKDIR /workspace
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY . .
RUN npm run build

# ---- serve (nginx as a non-root user, listening on 8080) ----
FROM nginxinc/nginx-unprivileged:1.31-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /workspace/dist/referral-hub-web/browser /usr/share/nginx/html
# The base image already runs as nginx (uid 101); saying so here keeps it explicit for scanners and reviewers.
USER 101
EXPOSE 8080
# 127.0.0.1, not localhost: in this image localhost resolves to ::1 first, and nginx listens on IPv4 only.
HEALTHCHECK --interval=15s --timeout=3s --retries=5 CMD wget -qO- http://127.0.0.1:8080/ > /dev/null || exit 1
