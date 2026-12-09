# Multi-stage Flutter WebAssembly PWA + lean Nginx gateway image
FROM ghcr.io/cirruslabs/flutter:stable AS builder
WORKDIR /app

# Upgrade cached base Flutter SDK cleanly to match project Dart >=3.13 / Flutter 3.50.2
ARG FLUTTER_TAG=3.50.2
RUN git -C /sdks/flutter fetch --depth 1 origin tag ${FLUTTER_TAG} \
    && git -C /sdks/flutter checkout -f FETCH_HEAD \
    && flutter --version

COPY apps/client/pubspec.yaml apps/client/pubspec.lock ./
RUN flutter pub get

COPY apps/client/ .
ARG LAPASSION_API_KEY=lp_demo_mob_key_2026
RUN flutter build web --wasm \
    --dart-define=LAPASSION_SAME_ORIGIN=true \
    --dart-define=LAPASSION_API_KEY=${LAPASSION_API_KEY}

FROM nginx:1.27-alpine
COPY infra/nginx/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /app/build/web /usr/share/nginx/html

EXPOSE 80
HEALTHCHECK --interval=5s --timeout=3s --start-period=5s --retries=6 \
    CMD wget -qO- http://127.0.0.1/ >/dev/null 2>&1 || exit 1
