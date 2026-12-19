# build from the repository root
FROM --platform=$BUILDPLATFORM node:22-alpine AS build
WORKDIR /app
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ .
RUN npm run build -- --configuration production,server

FROM caddy:2-alpine
COPY --from=build /app/dist/*/browser /srv
COPY infrastructure/aws/Caddyfile /etc/caddy/Caddyfile
