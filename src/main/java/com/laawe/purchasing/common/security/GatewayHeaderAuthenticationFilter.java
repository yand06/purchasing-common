package com.laawe.purchasing.common.security;

import com.laawe.purchasing.common.constant.GatewayHeaders;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

public class GatewayHeaderAuthenticationFilter extends OncePerRequestFilter {

    private static final String ROLE_PREFIX = "ROLE_";

    private static final Set<String> SECRET_HEADERS = Set.of(GatewayHeaders.GATEWAY_SECRET);

    private static final Set<String> IDENTITY_HEADERS = Set.of(
            GatewayHeaders.GATEWAY_SECRET,
            GatewayHeaders.USER_ID,
            GatewayHeaders.USER_NAME,
            GatewayHeaders.USER_ROLES
    );

    private final byte[] gatewaySecret;

    public GatewayHeaderAuthenticationFilter(String gatewaySecret) {
        if (!StringUtils.hasText(gatewaySecret)) {
            throw new IllegalArgumentException("gatewaySecret must not be null or blank");
        }
        this.gatewaySecret = gatewaySecret.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        if (hasDuplicateGatewayHeaders(request)) {
            reject(response);
            return;
        }

        String presentedSecret = request.getHeader(GatewayHeaders.GATEWAY_SECRET);
        String userId = request.getHeader(GatewayHeaders.USER_ID);
        String userName = request.getHeader(GatewayHeaders.USER_NAME);
        String userRoles = request.getHeader(GatewayHeaders.USER_ROLES);

        Authentication existing = SecurityContextHolder.getContext().getAuthentication();
        boolean hasNonAnonymousAuthentication = existing != null
                && !(existing instanceof AnonymousAuthenticationToken);

        boolean hasIdentity = StringUtils.hasText(userId)
                || StringUtils.hasText(userName)
                || StringUtils.hasText(userRoles);

        if (!StringUtils.hasText(presentedSecret)) {
            if (hasIdentity || hasNonAnonymousAuthentication) {
                reject(response);
                return;
            }
            filterChain.doFilter(stripHeaders(request, IDENTITY_HEADERS), response);
            return;
        }

        if (!secretsMatch(presentedSecret)) {
            reject(response);
            return;
        }

        if (!StringUtils.hasText(userId)) {
            if (hasNonAnonymousAuthentication) {
                reject(response);
                return;
            }
            filterChain.doFilter(stripHeaders(request, IDENTITY_HEADERS), response);
            return;
        }

        if (hasNonAnonymousAuthentication) {
            filterChain.doFilter(stripHeaders(request, IDENTITY_HEADERS), response);
            return;
        }

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(userId, null, parseAuthorities(userRoles));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(stripHeaders(request, SECRET_HEADERS), response);
    }

    @Override
    protected boolean shouldNotFilterAsyncDispatch() {
        return false;
    }

    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    @Override
    protected void doFilterNestedErrorDispatch(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        doFilterInternal(request, response, filterChain);
    }

    private boolean hasDuplicateGatewayHeaders(HttpServletRequest request) {
        return hasDuplicateHeader(request, GatewayHeaders.GATEWAY_SECRET)
                || hasDuplicateHeader(request, GatewayHeaders.USER_ID)
                || hasDuplicateHeader(request, GatewayHeaders.USER_NAME)
                || hasDuplicateHeader(request, GatewayHeaders.USER_ROLES);
    }

    private boolean hasDuplicateHeader(HttpServletRequest request, String name) {
        return Collections.list(request.getHeaders(name)).size() > 1;
    }

    private HttpServletRequest stripHeaders(HttpServletRequest request, Set<String> headerNames) {
        return new HeaderStrippingRequestWrapper(request, headerNames);
    }

    private void reject(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }

    private boolean secretsMatch(String presentedSecret) {
        return MessageDigest.isEqual(
                gatewaySecret,
                presentedSecret.getBytes(StandardCharsets.UTF_8)
        );
    }

    private List<SimpleGrantedAuthority> parseAuthorities(String userRoles) {
        if (!StringUtils.hasText(userRoles)) {
            return List.of();
        }
        return Arrays.stream(userRoles.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .map(this::normalizeRole)
                .map(SimpleGrantedAuthority::new)
                .toList();
    }

    private String normalizeRole(String role) {
        String normalized = role.toUpperCase(Locale.ROOT);
        if (normalized.startsWith(ROLE_PREFIX)) {
            normalized = normalized.substring(ROLE_PREFIX.length());
        }
        return ROLE_PREFIX + normalized;
    }

    private static final class HeaderStrippingRequestWrapper extends HttpServletRequestWrapper {

        private final Set<String> strippedHeaders;

        HeaderStrippingRequestWrapper(HttpServletRequest request, Set<String> strippedHeaders) {
            super(request);
            this.strippedHeaders = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            this.strippedHeaders.addAll(strippedHeaders);
        }

        @Override
        public String getHeader(String name) {
            if (isStripped(name)) {
                return null;
            }
            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (isStripped(name)) {
                return Collections.emptyEnumeration();
            }
            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            List<String> names = new ArrayList<>(Collections.list(super.getHeaderNames()));
            names.removeIf(this::isStripped);
            return Collections.enumeration(names);
        }

        private boolean isStripped(String name) {
            return name != null && strippedHeaders.contains(name);
        }
    }
}
