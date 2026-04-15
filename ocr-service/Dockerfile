FROM python:3.10-slim

WORKDIR /app

# 安装系统依赖
RUN apt-get update && apt-get install -y \
    libgl1 \
    libglib2.0-0 \
    libsm6 \
    libxrender1 \
    libxext6 \
    libgomp1 \
    wget \
    && rm -rf /var/lib/apt/lists/*

# 设置时区
ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# 安装Python依赖
COPY requirements.txt .
RUN pip install --no-cache-dir --timeout=300 -r requirements.txt

# 设置SSL环境变量避免证书问题
ENV PYTHONHTTPSVERIFY=0
ENV CURL_CA_BUNDLE=""

# 预下载EasyOCR模型（在构建时完成）
RUN python -c "import ssl; ssl._create_default_https_context = ssl._create_unverified_context; import easyocr; easyocr.Reader(['ch_sim', 'en'], gpu=False)" || echo "模型下载失败，将在运行时下载"

COPY app.py .

EXPOSE 5000

CMD ["python", "app.py"]
