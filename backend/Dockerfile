FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# 配置阿里云镜像加速
RUN mkdir -p /root/.m2
COPY <<EOF /root/.m2/settings.xml
<settings>
  <mirrors>
    <mirror>
      <id>aliyun</id>
      <mirrorOf>central</mirrorOf>
      <url>https://maven.aliyun.com/repository/public</url>
    </mirror>
  </mirrors>
</settings>
EOF

# 先复制pom.xml，利用层缓存下载依赖
COPY pom.xml .
RUN mvn dependency:go-offline -B

# 再复制源代码（源码变化不会触发依赖下载）
COPY src ./src
RUN mvn clean package -DskipTests

FROM maven:3.9-eclipse-temurin-17 AS runtime
WORKDIR /app

# 设置时区为上海
ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# 创建上传目录
RUN mkdir -p /app/uploads

COPY --from=build /app/target/*.jar app.jar
EXPOSE 7801
ENTRYPOINT ["java", "-Duser.timezone=Asia/Shanghai", "-jar", "app.jar"]
