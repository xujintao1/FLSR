FROM node:20-alpine AS build
WORKDIR /app

# 鍏堝鍒朵緷璧栨枃浠讹紝鍒╃敤灞傜紦瀛?
COPY package.json package-lock.json ./

# 璁剧疆闀滃儚婧愬苟瀹夎渚濊禆锛堝彧鏈塸ackage*.json鍙樺寲鎵嶉噸鏂版墽琛岋級
RUN npm config set registry https://registry.npmmirror.com \
    && npm install

# 鍐嶅鍒舵簮浠ｇ爜锛堟簮鐮佸彉鍖栦笉浼氳Е鍙憂pm install锛?
COPY . .

# 鏋勫缓
RUN npm run build

FROM nginx:alpine
COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 7800
CMD ["nginx", "-g", "daemon off;"]
