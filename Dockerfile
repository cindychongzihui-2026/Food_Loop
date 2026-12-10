FROM node:22 AS frontend-build
WORKDIR /frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:25-jdk AS backend-build
WORKDIR /backend
COPY backend/src ./src
COPY backend/lib ./lib
RUN mkdir -p out && find src -name "*.java" > sources.txt && javac -encoding UTF-8 -cp "lib/*" -d out @sources.txt

FROM eclipse-temurin:25-jre
RUN apt-get update && apt-get install -y nginx && rm -rf /var/lib/apt/lists/*
WORKDIR /app/backend
COPY --from=backend-build /backend/out ./out
COPY --from=backend-build /backend/lib ./lib
COPY --from=frontend-build /frontend/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/sites-available/default
COPY demo-seed /app/demo-seed
COPY start.sh /app/start.sh
RUN sed -i 's/\r$//' /app/start.sh && chmod +x /app/start.sh
EXPOSE 10000
CMD ["/bin/sh", "/app/start.sh"]
