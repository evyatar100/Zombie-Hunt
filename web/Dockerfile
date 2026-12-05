# Static Zombie Hunt site: build the jar, then serve web/ with nginx.
#   docker compose -f web/docker-compose.yml up -d --build
FROM eclipse-temurin:17-jdk-jammy AS build

WORKDIR /src
COPY build.sh ./
COPY src ./src
COPY Zombie ./Zombie
COPY Gun ./Gun
COPY Obsticales ./Obsticales
COPY files ./files
COPY web/build-web.sh web/index.html web/
RUN chmod +x build.sh web/build-web.sh && ./web/build-web.sh

FROM nginx:alpine

COPY web/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /src/web/index.html /usr/share/nginx/html/index.html
COPY --from=build /src/web/zombie-hunt.jar /usr/share/nginx/html/zombie-hunt.jar
COPY --from=build /src/web/files /usr/share/nginx/html/files
EXPOSE 80
