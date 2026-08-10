package com.jdk21.filter;


import com.alibaba.fastjson2.JSONObject;
import com.jdk21.comment.enums.MsgCodeEnum;
import com.jdk21.comment.result.CustomException;
import com.jdk21.comment.result.JsonResult;
import jakarta.annotation.Resource;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

/**
 * 前置过滤器，处理每一次请求
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthenticationFilter extends OncePerRequestFilter {


    @Resource
    private WhiteProperties whiteProperties;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        try {
            //白名单
            String uri = request.getRequestURI();
            boolean whiteCall = whiteCall(uri);
            if (whiteCall) {
                filterChain.doFilter(request, response);
                return;
            }
            //业务校验

            filterChain.doFilter(request, response);
        } catch (CustomException e) {
            log.error(e.getMsgCodeEnum().getMsg(), e);
            responseError(request, response, e.getMsgCodeEnum());
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            responseError(request, response, MsgCodeEnum.Code_500);
        }
    }

    /**
     * 白名单
     * @param uri
     * @return
     */
    private boolean whiteCall(String uri) {
        PathMatcher pathMatcher = new AntPathMatcher();
        List<String> white = whiteProperties.getWhite();
        for (String excludePath : white) {
            if (pathMatcher.match(excludePath, uri)) {
                return true;
            }
        }
        return false;
    }


    protected void responseError(ServletRequest req, ServletResponse resp, MsgCodeEnum error) {
        HttpServletResponse httpServletResponse = (HttpServletResponse) resp;
        httpServletResponse.setStatus(HttpStatus.OK.value());
        httpServletResponse.setCharacterEncoding("UTF-8");
        httpServletResponse.setContentType("application/json; charset=utf-8");

        try (PrintWriter out = httpServletResponse.getWriter()) {
            JsonResult<Object> result = JsonResult.error(error.getCode(), error.getMsg());
            out.append(JSONObject.toJSONString(result));
        } catch (IOException e) {
            log.error("返回Response信息出现IOException异常:{}", e.getMessage());
        }
    }


}
