package com.javaboard.security.menu;

import com.javaboard.domain.security.AclPermission;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

/**
 * Checks every admin page and admin API request against its controller's {@link AdminMenu}: READ for GET and HEAD,
 * MANAGE for the rest. A controller without the annotation is refused, so a new screen cannot be left open by
 * mistake. Refusals are 403s, handled and audited by Spring Security like any other. A read also notes whether the
 * administrator may only look ({@link #READ_ONLY}).
 */
public class AdminMenuInterceptor implements HandlerInterceptor {

    /**
     * Request attribute: {@code true} when the administrator may only look at the menu being read (READ without
     * MANAGE), so its page hides the buttons that change things ({@code data-manage}).
     */
    public static final String READ_ONLY = AdminMenuInterceptor.class.getName() + ".readOnly";

    private static final Set<String> READING = Set.of(HttpMethod.GET.name(), HttpMethod.HEAD.name());

    private final AdminMenuAccess access;
    private final AdminMenuRegistry menus;

    public AdminMenuInterceptor(AdminMenuAccess access, AdminMenuRegistry menus) {
        this.access = access;
        this.menus = menus;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) {
            return true;
        }
        var menu = menus.menuOf(method.getBeanType()).orElseThrow(() ->
                new AccessDeniedException("No admin menu declared for " + method.getBeanType().getSimpleName()));
        if (!AdminMenu.CHECKED_BY_SERVICE.equals(menu.value())) {
            boolean reading = READING.contains(request.getMethod());
            access.require(menu.value(), reading ? AclPermission.READ : AclPermission.MANAGE);
            if (reading) {
                request.setAttribute(READ_ONLY, !access.canManage(menu.value()));
            }
        }
        return true;
    }
}
