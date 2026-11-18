package com.pig4cloud.pig.common.core.filter;

import com.pig4cloud.pig.common.core.constant.SecurityConstants;
import com.pig4cloud.pig.common.core.context.TenantContextHolder;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class TenantContextHolderFilter extends OncePerRequestFilter {

    // public static final String TENANT_HEADER = "TENANT-ID";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            String tenantId = request.getHeader(SecurityConstants.TENANT_ID);
            if (tenantId != null && !tenantId.isEmpty()) {
                TenantContextHolder.setTenantId(Long.parseLong(tenantId));
            }
            filterChain.doFilter(request, response);
        } finally {
            TenantContextHolder.clear();   // 绝对不能漏
        }
    }
}