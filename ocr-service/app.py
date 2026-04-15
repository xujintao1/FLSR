from flask import Flask, request, jsonify
import easyocr
from PIL import Image
import io
import re
import logging
import numpy as np
import cv2
import ssl
import os

# 修复SSL证书问题
ssl._create_default_https_context = ssl._create_unverified_context
os.environ['PYTHONHTTPSVERIFY'] = '0'

app = Flask(__name__)
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

# 延迟加载OCR
reader = None

def get_reader():
    global reader
    if reader is None:
        logger.info("初始化EasyOCR...")
        try:
            reader = easyocr.Reader(['ch_sim', 'en'], gpu=False, download_enabled=True)
            logger.info("EasyOCR初始化完成")
        except Exception as e:
            logger.error(f"EasyOCR初始化失败: {e}")
            raise
    return reader

def crop_id_card(img_array):
    """自动检测并裁剪身份证区域"""
    try:
        img_bgr = cv2.cvtColor(img_array, cv2.COLOR_RGB2BGR)
        orig_h, orig_w = img_bgr.shape[:2]
        
        # 缩放处理
        scale = min(1.0, 1000.0 / max(orig_h, orig_w))
        img_small = cv2.resize(img_bgr, None, fx=scale, fy=scale) if scale < 1 else img_bgr
        
        # 灰度+模糊+边缘检测
        gray = cv2.cvtColor(img_small, cv2.COLOR_BGR2GRAY)
        blurred = cv2.GaussianBlur(gray, (5, 5), 0)
        edges = cv2.Canny(blurred, 50, 150)
        edges = cv2.dilate(edges, np.ones((3, 3), np.uint8), iterations=2)
        
        # 查找轮廓
        contours, _ = cv2.findContours(edges, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
        if not contours:
            return None
        
        # 找最大四边形轮廓
        img_area = img_small.shape[0] * img_small.shape[1]
        best_rect = None
        max_area = 0
        
        for contour in contours:
            area = cv2.contourArea(contour)
            if area < img_area * 0.1:
                continue
            peri = cv2.arcLength(contour, True)
            approx = cv2.approxPolyDP(contour, 0.02 * peri, True)
            if len(approx) >= 4 and area > max_area:
                max_area = area
                best_rect = cv2.boundingRect(contour)
        
        if best_rect is None:
            return None
        
        # 还原到原始尺寸并裁剪
        x, y, w, h = best_rect
        x, y, w, h = int(x/scale), int(y/scale), int(w/scale), int(h/scale)
        
        # 添加边距
        pad = 10
        x, y = max(0, x - pad), max(0, y - pad)
        w, h = min(orig_w - x, w + 2*pad), min(orig_h - y, h + 2*pad)
        
        # 检查宽高比(身份证约1.58:1)
        ratio = w / h if h > 0 else 0
        if 1.2 < ratio < 2.0:
            cropped = img_array[y:y+h, x:x+w]
            logger.info(f"裁剪区域: x={x}, y={y}, w={w}, h={h}")
            return cropped
        return None
    except Exception as e:
        logger.error(f"裁剪失败: {e}")
        return None

@app.route('/health', methods=['GET'])
def health():
    return jsonify({'status': 'ok'})

@app.route('/ocr/idcard', methods=['POST'])
def ocr_idcard():
    """身份证OCR识别"""
    try:
        if 'file' not in request.files:
            return jsonify({'code': 400, 'message': '请上传文件'})
        
        file = request.files['file']
        side = request.form.get('side', 'front')
        
        # 读取图片
        img = Image.open(io.BytesIO(file.read()))
        img_array = np.array(img.convert('RGB'))
        
        # 裁剪身份证区域
        cropped = crop_id_card(img_array)
        if cropped is not None:
            img_array = cropped
            logger.info("身份证裁剪成功")
        
        # OCR识别
        result = get_reader().readtext(img_array)
        
        if not result:
            return jsonify({'code': 200, 'data': {'message': '未识别到文字'}})
        
        # 提取所有文本
        texts = [item[1] for item in result]
        full_text = '\n'.join(texts)
        logger.info(f"OCR识别结果: {full_text}")
        
        # 解析身份证信息
        if side == 'front':
            data = parse_id_card_front(texts, full_text)
        else:
            data = parse_id_card_back(texts, full_text)
        
        data['message'] = '识别成功' if data else '识别失败，请手动输入'
        return jsonify({'code': 200, 'data': data})
        
    except Exception as e:
        logger.error(f"OCR识别错误: {str(e)}")
        return jsonify({'code': 500, 'message': str(e)})

def parse_id_card_front(texts, full_text):
    """解析身份证正面"""
    result = {}
    clean_text = full_text.replace(' ', '').replace('\n', '')
    
    # 提取姓名
    for i, text in enumerate(texts):
        clean = text.replace(' ', '')
        if '姓名' in clean or '姓' in clean[:2]:
            name = re.sub(r'[姓名\s:：]', '', clean)
            if not name and i + 1 < len(texts):
                name = texts[i + 1].replace(' ', '')
            if name and 2 <= len(name) <= 4 and re.match(r'^[\u4e00-\u9fa5]+$', name):
                result['name'] = name
            break
    
    # 提取性别
    for text in texts:
        if '男' in text:
            result['gender'] = 'M'
            break
        elif '女' in text:
            result['gender'] = 'F'
            break
    
    # 提取民族
    ethnic_names = ['汉', '蒙古', '回', '藏', '维吾尔', '苗', '彝', '壮', '满', '朝鲜', '土家', '哈尼']
    for text in texts:
        for e in ethnic_names:
            if e in text:
                result['ethnicity'] = e + '族'
                break
        if 'ethnicity' in result:
            break
    
    # 提取身份证号
    for text in texts:
        clean = text.replace(' ', '')
        match = re.search(r'(\d{17}[\dXx])', clean)
        if match:
            id_card = match.group(1).upper()
            result['idCard'] = id_card
            # 从身份证号提取信息
            result['birthday'] = f"{id_card[6:10]}-{id_card[10:12]}-{id_card[12:14]}"
            if 'gender' not in result:
                result['gender'] = 'M' if int(id_card[16]) % 2 == 1 else 'F'
            break
    
    # 提取地址
    address_parts = []
    collecting = False
    for text in texts:
        clean = text.replace(' ', '')
        if '住址' in clean or '址' in clean[:2]:
            addr = re.sub(r'[住址\s:：]', '', clean)
            if addr:
                address_parts.append(addr)
            collecting = True
        elif collecting:
            if '公民' in clean or '身份' in clean or re.search(r'\d{17}', clean):
                break
            address_parts.append(clean)
    
    if address_parts:
        result['idCardAddress'] = ''.join(address_parts)
    
    return result

def parse_id_card_back(texts, full_text):
    """解析身份证反面"""
    result = {}
    
    for text in texts:
        clean = text.replace(' ', '')
        # 格式：2020.01.01-2040.01.01
        match = re.search(r'(\d{4})\.(\d{2})\.(\d{2})\s*[-一]\s*(\d{4})\.(\d{2})\.(\d{2})', clean)
        if match:
            result['idCardExpiry'] = f"{match.group(4)}-{match.group(5)}-{match.group(6)}"
            break
        elif '长期' in clean:
            result['idCardExpiry'] = '2099-12-31'
            break
    
    return result

if __name__ == '__main__':
    logger.info("EasyOCR服务启动中...")
    app.run(host='0.0.0.0', port=5000)
