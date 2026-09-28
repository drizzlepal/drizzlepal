# Build context: apps/med-go. h5 产物由 CI 阶段 pnpm --filter med-go build 产出 dist/
FROM nginx:stable-alpine
COPY med-go-nginx.conf /etc/nginx/conf.d/default.conf
COPY dist /usr/share/nginx/html
EXPOSE 13010
