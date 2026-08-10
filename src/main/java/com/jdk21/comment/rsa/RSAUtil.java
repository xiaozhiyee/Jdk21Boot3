package com.jdk21.comment.rsa;

import lombok.extern.slf4j.Slf4j;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

@Slf4j
public class RSAUtil {

    private static final String key = "yrtyert35345sff+$%>?>79{ere34345";
    private static final String login_key = "ldjg0896903459035389&^%4234><?:";


    /**
     * 加密接口
     * @param data 数据 时间 yyyy-MM-dd HH:mm:ss
     * @return
     */
    public static String getEncrypt(String data){
        return encrypt(data, key);
    }


    /**
     * 解密接口
     * @param data 数据 时间 yyyy-MM-dd HH:mm:ss
     * @return
     */
    public static String getDecrypt(String data){
        return decrypt(data, key);
    }


    /**
     * 登录加密
     * @param data
     * @return
     */
    public static String loginEncrypt(String data){
        return encrypt(data, login_key);
    }

    /**
     * 登录解密
     * @param data
     * @return
     */
    public static String loginDecrypt(String data){
        return decrypt(data, login_key);
    }

    // 加密方法
    private static String encrypt(String data, String key) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] keyBytes = md.digest(key.getBytes(StandardCharsets.UTF_8));
            // 截取前 16 个字节以获取 128 位密钥
            byte[] truncatedKey = new byte[16];
            System.arraycopy(keyBytes, 0, truncatedKey, 0, 16);
            SecretKeySpec secretKey = new SecretKeySpec(truncatedKey, "AES");
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] encryptedBytes = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encryptedBytes);
        } catch (Exception e) {
            log.error("加密失败",e);
        }
        return null;
    }

    // 解密方法
    private static String decrypt(String encryptedData, String key) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] keyBytes = md.digest(key.getBytes(StandardCharsets.UTF_8));
            // 截取前 16 个字节以获取 128 位密钥
            byte[] truncatedKey = new byte[16];
            System.arraycopy(keyBytes, 0, truncatedKey, 0, 16);
            SecretKey secretKey = new SecretKeySpec(truncatedKey, "AES");
            // 创建 Cipher 实例，指定 AES 算法、ECB 模式和 PKCS5 填充
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey);
            byte[] decryptedBytes = cipher.doFinal(Base64.getDecoder().decode(encryptedData));
            return new String(decryptedBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("解密失败",e);
        }
        return null;
    }

    public static void main(String[] args) {
        System.out.println(loginEncrypt("123456"));
        System.out.println(loginDecrypt("HK/f8N90svapxcTd/71i+A=="));
    }
}
