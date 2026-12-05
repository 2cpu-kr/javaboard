package com.javaboard.security;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.function.Supplier;

/**
 * A value worked out once per HTTP request and reused for the rest of it (e.g. an administrator's menu rules, read
 * by the request check and by every sidebar item). Outside a request it is worked out on every call. Values live
 * only as long as the request, so a change saved by another request applies from the next one.
 */
public final class RequestMemo {

    private RequestMemo() {
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(String key, Supplier<T> supplier) {
        var attributes = RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return supplier.get();
        }
        var value = (T) attributes.getAttribute(key, RequestAttributes.SCOPE_REQUEST);
        if (value == null) {
            value = supplier.get();
            attributes.setAttribute(key, value, RequestAttributes.SCOPE_REQUEST);
        }
        return value;
    }
}
