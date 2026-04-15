package com.hr.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

public class QrCodeUtil {

    public static String generateWithLabel(Long assetId, String assetNo, String assetName) {
        try {
            // 二维码内容：只包含资产ID，扫码后通过API查询最新信息
            String content = "http://rlxz.ahzhongheng.com/asset/scan?id=" + assetId;
            
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 1);
            
            int qrSize = 200;
            BitMatrix bitMatrix = qrCodeWriter.encode(content.toString(), BarcodeFormat.QR_CODE, qrSize, qrSize, hints);
            BufferedImage qrImage = MatrixToImageWriter.toBufferedImage(bitMatrix);
            
            // 创建带标签的图片（只显示编号和名称）
            int labelHeight = 45;
            BufferedImage combined = new BufferedImage(qrSize, qrSize + labelHeight, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = combined.createGraphics();
            
            // 设置抗锯齿
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            
            // 填充白色背景
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, qrSize, qrSize + labelHeight);
            
            // 绘制二维码
            g.drawImage(qrImage, 0, 0, null);
            
            // 绘制底部标签（只显示资产编号和名称）
            g.setColor(Color.BLACK);
            g.setFont(new Font("WenQuanYi Micro Hei", Font.PLAIN, 11));
            
            g.drawString("资产编号：" + nullToEmpty(assetNo), 5, qrSize + 15);
            g.drawString("资产名称：" + nullToEmpty(assetName), 5, qrSize + 32);
            
            g.dispose();
            
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(combined, "PNG", baos);
            byte[] bytes = baos.toByteArray();
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    
    private static String nullToEmpty(String str) {
        return str == null ? "" : str;
    }
    
    private static String encode(String str) {
        try {
            return java.net.URLEncoder.encode(nullToEmpty(str), "UTF-8");
        } catch (Exception e) {
            return nullToEmpty(str);
        }
    }
}
