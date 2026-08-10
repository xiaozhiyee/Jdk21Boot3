package com.jdk21.config.aop;

import cn.hutool.core.lang.Validator;
import com.alibaba.fastjson2.JSON;
import com.jdk21.comment.annotation.ApiLog;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

/**
 * 操作日志记录处理
 *
 * @author skeqi
 */
@Aspect
@Component
@Slf4j(topic = "api-log")
public class LogAspect {

//    @AfterReturning(value = "ApilogPointCut()", returning = "var")
//    public void afterReturning(JoinPoint joinPoint, Object var) {
//        apiLog(joinPoint, null, var);
//    }
//
//    @AfterThrowing(pointcut = "ApilogPointCut()", throwing = "e")
//    public void afterThrowing(JoinPoint joinPoint, Exception e) {
//        apiLog(joinPoint, e, null);
//    }

    @Pointcut("@annotation(com.jdk21.comment.annotation.ApiLog)")
    public void apiLogPointcut() {
    }


    @Around("apiLogPointcut()")
    public Object aroundApiLog(ProceedingJoinPoint joinPoint) throws Throwable {
        // 1. 初始化日志实体
        ApiInfoLog apiLog = new ApiInfoLog();
        apiLog.setRequestTime(LocalDateTime.now());
        apiLog.setStatus("SUCCESS");
        try {
            // 2. 获取请求上下文，封装基础请求信息
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                // 接口路径
                apiLog.setRequestUrl(request.getRequestURI());
                // 请求方式（GET/POST 等）
                apiLog.setRequestMethod(request.getMethod());
                // 请求IP
                apiLog.setRequestIp(getClientIp(request));
                // 请求参数（区分 GET/POST 方式）
                apiLog.setRequestParams(getRequestParams(joinPoint, request));
            }
            // 3. 记录接口执行前信息
            String methodName = joinPoint.getSignature().getDeclaringTypeName() + "." + joinPoint.getSignature().getName();
            apiLog.setMethodName(methodName);
            log.info("【接口请求】{} - {} - 请求参数：{}", apiLog.getRequestMethod(), apiLog.getRequestUrl(), apiLog.getRequestParams());
            // 4. 执行目标接口方法，记录耗时
            long startTime = System.currentTimeMillis();
            Object result = joinPoint.proceed(); // 执行接口核心逻辑
            long endTime = System.currentTimeMillis();
            apiLog.setElapsedTime(endTime - startTime);
            // 5. 封装响应结果
            apiLog.setResponseResult(JSON.toJSONString(result));
            // 6. 记录接口成功日志
            log.info("【接口响应】{} - {} - 耗时：{}ms - 响应结果：{}",
                    apiLog.getRequestMethod(), apiLog.getRequestUrl(), apiLog.getElapsedTime(), apiLog.getResponseResult());
            return result;
        } catch (Throwable e) {
            // 7. 捕获异常，封装异常信息
            apiLog.setStatus("FAIL");
            apiLog.setExceptionMsg(e.getMessage());
            log.error("【接口异常】{} - {} - 异常信息：{}",
                    apiLog.getRequestMethod(), apiLog.getRequestUrl(), e.getMessage(), e);
            throw e; // 抛出异常，不影响业务层处理
        } finally {
            // 8. 可选：将日志存入数据库/ES 等（此处仅打印，可扩展）
            log.info("【接口日志全量】{} \n", JSON.toJSONString(apiLog));
        }
    }

    /**
     * 工具方法：获取请求参数（兼容 GET 请求带 Body、POST 表单/JSON、常规 GET QueryString）
     * 优先级：先解析请求体 → 再解析 QueryString → 最后解析方法参数
     */
    private String getRequestParams(ProceedingJoinPoint joinPoint, HttpServletRequest request) {
        try {
            // 1. 先尝试读取请求体（兼容 GET/POST 带 Body 的场景）
            String bodyParams = readRequestBody(request);
            if (bodyParams != null && !bodyParams.isEmpty() && !"{}".equals(bodyParams) && !"[]".equals(bodyParams)) {
                return bodyParams; // 有 Body 参数则优先返回
            }

            // 2. 无 Body 参数时，解析 QueryString（常规 GET 参数）
            Map<String, String> queryParams = new HashMap<>();
            Enumeration<String> paramNames = request.getParameterNames();
            while (paramNames.hasMoreElements()) {
                String paramName = paramNames.nextElement();
                queryParams.put(paramName, request.getParameter(paramName));
            }
            if (!queryParams.isEmpty()) {
                return JSON.toJSONString(queryParams);
            }

            // 3. 最后解析方法参数（过滤非业务参数）
            Object[] args = joinPoint.getArgs();
            Object[] realArgs = new Object[args.length];
            int realArgIndex = 0;
            for (Object arg : args) {
                if (!(arg instanceof HttpServletRequest) && !(arg instanceof jakarta.servlet.http.HttpServletResponse)) {
                    realArgs[realArgIndex++] = arg;
                }
            }
            // 截取有效参数（排除空占位）
            Object[] finalArgs = new Object[realArgIndex];
            System.arraycopy(realArgs, 0, finalArgs, 0, realArgIndex);

            return finalArgs.length > 0 ? JSON.toJSONString(finalArgs) : "{}";
        } catch (Exception e) {
            log.warn("【参数解析失败】请求方式：{}，路径：{}，异常：{}",
                    request.getMethod(), request.getRequestURI(), e.getMessage());
            return "参数解析失败";
        }
    }

    /**
     * 核心工具：读取请求体（兼容重复读取，避免流关闭问题）
     */
    private String readRequestBody(HttpServletRequest request) throws IOException {
        // 1. 先检查是否已读取过请求体（通过包装类标记）
        if (request instanceof RequestBodyWrapper) {
            return ((RequestBodyWrapper) request).getRequestBody();
        }

        // 2. 读取原始请求体
        ServletInputStream inputStream = request.getInputStream();
        if (inputStream == null) {
            return "";
        }

        // 3. 读取流并转换为字符串
        byte[] bodyBytes = StreamUtils.copyToByteArray(inputStream);
        String body = new String(bodyBytes, StandardCharsets.UTF_8).trim();

        // 4. 包装请求，让流可重复读取（避免后续处理器读取失败）
        RequestBodyWrapper wrappedRequest = new RequestBodyWrapper(request, bodyBytes);
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(wrappedRequest)
        );

        return body;
    }


    /**
     * 自定义请求包装类：解决 ServletInputStream 只能读取一次的问题
     */
    private static class RequestBodyWrapper extends HttpServletRequestWrapper {
        private final byte[] bodyBytes;

        public RequestBodyWrapper(HttpServletRequest request, byte[] bodyBytes) {
            super(request);
            this.bodyBytes = bodyBytes;
        }

        @Override
        public ServletInputStream getInputStream() throws IOException {
            return new ServletInputStream() {
                private final ByteArrayInputStream inputStream = new ByteArrayInputStream(bodyBytes);

                @Override
                public boolean isFinished() {
                    return inputStream.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener readListener) {
                    // 无需实现，同步读取场景
                }

                @Override
                public int read() throws IOException {
                    return inputStream.read();
                }
            };
        }

        @Override
        public BufferedReader getReader() throws IOException {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }

        /**
         * 获取已读取的请求体字符串
         */
        public String getRequestBody() {
            return new String(bodyBytes, StandardCharsets.UTF_8).trim();
        }
    }

    /**
     * 工具方法：获取客户端真实IP（兼容反向代理/负载均衡场景）
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 处理多IP场景（X-Forwarded-For 可能返回多个IP，取第一个）
        return ip != null && ip.contains(",") ? ip.split(",")[0].trim() : ip;
    }


    /**
     * 是否存在注解，如果存在就获取
     */
    private ApiLog getAnnotationApiLog(JoinPoint joinPoint) throws Exception {
        Signature signature = joinPoint.getSignature();
        MethodSignature methodSignature = (MethodSignature) signature;
        Method method = methodSignature.getMethod();
        if (method != null) {
            return method.getAnnotation(ApiLog.class);
        }
        return null;
    }

    /**
     * 参数拼装
     */
    private String argsArrayToString(Object[] paramsArray) {
        StringBuilder params = new StringBuilder();
        if (paramsArray != null && paramsArray.length > 0) {
            for (Object o : paramsArray) {
                if (Validator.isNotNull(o) && !isFilterObject(o)) {
                    params.append(JSON.toJSONString(o)).append(" ");
                }
            }
        }
        return params.toString().trim();
    }

    /**
     * 判断是否需要过滤的对象。
     *
     * @param o 对象信息。
     * @return 如果是需要过滤的对象，则返回true；否则返回false。
     */
    @SuppressWarnings("rawtypes")
    public boolean isFilterObject(final Object o) {
        Class<?> clazz = o.getClass();
        if (clazz.isArray()) {
            return clazz.getComponentType().isAssignableFrom(MultipartFile.class);
        } else if (Collection.class.isAssignableFrom(clazz)) {
            Collection collection = (Collection) o;
            for (Object value : collection) {
                return value instanceof MultipartFile;
            }
        } else if (Map.class.isAssignableFrom(clazz)) {
            Map map = (Map) o;
            for (Object value : map.entrySet()) {
                Map.Entry entry = (Map.Entry) value;
                return entry.getValue() instanceof MultipartFile;
            }
        }
        return o instanceof MultipartFile || o instanceof HttpServletRequest || o instanceof HttpServletResponse
                || o instanceof BindingResult;
    }

}
