# Construction depuis le dossier web-client :
#   docker build -t web-client --build-arg VITE_API_URL=http://localhost:8080 web-client

# Étape 1 : construction des fichiers statiques
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
# L'adresse de la Gateway est celle que le NAVIGATEUR utilise : elle est écrite dans le code
ARG VITE_API_URL=http://localhost:8080
ENV VITE_API_URL=$VITE_API_URL
RUN npm run build

# Étape 2 : serveur de fichiers statiques, sans Node
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
