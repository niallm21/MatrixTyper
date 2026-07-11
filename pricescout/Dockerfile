# PriceScout — no dependencies, no build step.
FROM node:22-alpine
WORKDIR /app
COPY server ./server
COPY public ./public
ENV PORT=4310
EXPOSE 4310
CMD ["node", "server/index.js"]
