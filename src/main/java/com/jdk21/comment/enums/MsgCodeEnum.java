package com.jdk21.comment.enums;


import java.util.HashMap;
import java.util.Map;

/**
 * Created by hsw on 16/5/13.
 */
public enum MsgCodeEnum {
    Code_500("系统错误", 500)
    ,Code_501("用户未登录", 501)
    ,Code_502("用户没有访问权限", 502)
    ,Code_503("参数错误", 503)
    ,Code_504("该功能暂不支持", 504)
    ,Code_505("请先登录!", 505)
    ,Code_506("您暂无权限，请联系管理员!!!", 506)
    ,Code_507("用户名或密码不正确!", 507)
    ,Code_508("原密码不正确!", 508)
    ,Code_509("账号已被禁用,请联系管理员!", 509)
    ,Code_510("余额不足!", 510)

    ;



    // 成员变量
    private String msg;
    private int code;

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }


    // 构造方法
    private MsgCodeEnum(String msg, int code) {
        this.msg = msg;
        this.code = code;
    }
    // 普通方法
    public static String getName(int code) {
        for (MsgCodeEnum c : MsgCodeEnum.values()) {
            if (c.getCode() == code) {
                return c.msg;
            }
        }
        return null;
    }

    public  Map<Integer,String> getMap(){
        Map<Integer,String> result = new HashMap<>();
        result.put(this.code,this.msg);
        return result;

    }
    // get set 方法


}
