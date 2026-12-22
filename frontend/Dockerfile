# --- Étape 1 : build Vite (tsc + vite build → dist/) ---
FROM node:20-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
# Optimisation images (WebP responsives) en couche dédiée : ré-exécutée uniquement si les
# scripts ou les images changent — évite de regénérer ~2300 images à chaque build de code.
COPY scripts ./scripts
COPY public/images ./public/images
RUN node scripts/optimize-images.mjs
COPY . .
# ID client Google OAuth injecté au build (Vite inline les variables VITE_* dans le bundle).
ARG VITE_GOOGLE_CLIENT_ID=""
ENV VITE_GOOGLE_CLIENT_ID=$VITE_GOOGLE_CLIENT_ID
RUN npm run build

# --- Étape 2 : service statique Nginx (SPA + proxy /api vers le backend) ---
FROM nginx:1.27-alpine AS runtime
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
