# Build context: apps/ui-docs. monorepo 下 Next.js `output: standalone` 的 tracing root 是仓库根，
# 因此 standalone 产物里 server.js / .next / public 位于 apps/ui-docs 子路径下，
# 直接 `node server.js` 会报 MODULE_NOT_FOUND。
FROM node:22-alpine AS runner
WORKDIR /app
ENV NODE_ENV=production
ENV PORT=3000
ENV HOSTNAME=0.0.0.0
COPY .next/standalone ./
COPY .next/static ./apps/ui-docs/.next/static
COPY public ./apps/ui-docs/public
EXPOSE 3000
USER node
CMD ["node", "apps/ui-docs/server.js"]
