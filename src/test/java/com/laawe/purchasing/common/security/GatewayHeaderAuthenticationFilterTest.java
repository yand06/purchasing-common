package com.laawe.purchasing.common.security;

import com.laawe.purchasing.common.constant.GatewayHeaders;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GatewayHeaderAuthenticationFilterTest {

    private static final String SECRET = "s3cr3t";

    private GatewayHeaderAuthenticationFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockFilterChain filterChain;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        filter = new GatewayHeaderAuthenticationFilter(SECRET);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        filterChain = new MockFilterChain();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validSecretWithUserIdAndMultipleRolesAuthenticatesAndContinues() throws Exception {
        addGatewayHeaders(SECRET, "user-123", "ADMIN,ROLE_USER");

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(filterChain.getRequest()).isNotNull();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.getPrincipal()).isEqualTo("user-123");
        assertThat(authentication.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN", "ROLE_USER");
    }

    @Test
    void validSecretWithUserIdAndNoRolesAuthenticatesWithEmptyAuthorities() throws Exception {
        addGatewayHeaders(SECRET, "user-123", null);

        filter.doFilter(request, response, filterChain);

        assertThat(filterChain.getRequest()).isNotNull();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.getPrincipal()).isEqualTo("user-123");
        assertThat(authentication.getAuthorities()).isEmpty();
    }

    @Test
    void invalidSecretReturnsUnauthorizedAndDoesNotContinue() throws Exception {
        addGatewayHeaders("wrong-secret", "user-123", "ADMIN");

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(filterChain.getRequest()).isNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void missingSecretWithIdentityHeadersReturnsUnauthorizedAndDoesNotContinue() throws Exception {
        request.addHeader(GatewayHeaders.USER_ID, "user-123");
        request.addHeader(GatewayHeaders.USER_ROLES, "ADMIN");

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(filterChain.getRequest()).isNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void noGatewayHeadersContinuesUnauthenticated() throws Exception {
        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(filterChain.getRequest()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void validSecretWithBlankUserIdContinuesUnauthenticated() throws Exception {
        request.addHeader(GatewayHeaders.GATEWAY_SECRET, SECRET);
        request.addHeader(GatewayHeaders.USER_ID, "   ");

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(filterChain.getRequest()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void existingAuthenticationIsNotOverwritten() throws Exception {
        UsernamePasswordAuthenticationToken existing = new UsernamePasswordAuthenticationToken(
                "existing-user", null, List.of(new SimpleGrantedAuthority("ROLE_OTHER")));
        SecurityContextHolder.getContext().setAuthentication(existing);
        addGatewayHeaders(SECRET, "user-123", "ADMIN");
        request.addHeader(GatewayHeaders.USER_NAME, "existing-name");

        filter.doFilter(request, response, filterChain);

        assertThat(filterChain.getRequest()).isNotNull();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isSameAs(existing);
        assertThat(authentication.getPrincipal()).isEqualTo("existing-user");
        assertThat(authentication.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_OTHER");
        HttpServletRequest chained = chainedRequest();
        assertThat(chained.getHeader(GatewayHeaders.GATEWAY_SECRET)).isNull();
        assertThat(chained.getHeader(GatewayHeaders.USER_ID)).isNull();
        assertThat(chained.getHeader(GatewayHeaders.USER_NAME)).isNull();
        assertThat(chained.getHeader(GatewayHeaders.USER_ROLES)).isNull();
        assertThat(Collections.list(chained.getHeaderNames()))
                .doesNotContain(
                        GatewayHeaders.GATEWAY_SECRET,
                        GatewayHeaders.USER_ID,
                        GatewayHeaders.USER_NAME,
                        GatewayHeaders.USER_ROLES);
    }

    @Test
    void nestedErrorDispatchStripsGatewaySecretBeforeTheChain() throws Exception {
        request.setDispatcherType(DispatcherType.ERROR);
        request.setAttribute(RequestDispatcher.ERROR_REQUEST_URI, "/boom");
        request.setAttribute(
                GatewayHeaderAuthenticationFilter.class.getName() + ".FILTERED", Boolean.TRUE);
        addGatewayHeaders(SECRET, "user-123", "ADMIN");

        filter.doFilter(request, response, filterChain);

        assertThat(filterChain.getRequest()).isNotNull();
        HttpServletRequest chained = chainedRequest();
        assertThat(chained.getHeader(GatewayHeaders.GATEWAY_SECRET)).isNull();
        assertThat(chained.getHeaders(GatewayHeaders.GATEWAY_SECRET).hasMoreElements()).isFalse();
        assertThat(Collections.list(chained.getHeaderNames()))
                .doesNotContain(GatewayHeaders.GATEWAY_SECRET);
    }

    @Test
    void asyncDispatchStripsGatewaySecretBeforeTheChain() throws Exception {
        request.setDispatcherType(DispatcherType.ASYNC);
        addGatewayHeaders(SECRET, "user-123", "ADMIN");

        filter.doFilter(request, response, filterChain);

        assertThat(filterChain.getRequest()).isNotNull();
        HttpServletRequest chained = chainedRequest();
        assertThat(chained.getHeader(GatewayHeaders.GATEWAY_SECRET)).isNull();
        assertThat(Collections.list(chained.getHeaderNames()))
                .doesNotContain(GatewayHeaders.GATEWAY_SECRET);
    }

    @Test
    void anonymousAuthenticationIsReplacedByGatewayAuthentication() throws Exception {
        AnonymousAuthenticationToken anonymous = new AnonymousAuthenticationToken(
                "anonymous-key",
                "anonymousUser",
                List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS")));
        SecurityContextHolder.getContext().setAuthentication(anonymous);
        addGatewayHeaders(SECRET, "user-123", "ADMIN");

        filter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotSameAs(anonymous);
        assertThat(authentication).isInstanceOf(UsernamePasswordAuthenticationToken.class);
        assertThat(authentication.getPrincipal()).isEqualTo("user-123");
        assertThat(authentication.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void nonAnonymousAuthenticationWithMissingSecretReturnsUnauthorized() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(authenticatedUser("existing-user"));

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(filterChain.getRequest()).isNull();
    }

    @Test
    void nonAnonymousAuthenticationWithValidSecretAndNoUserIdReturnsUnauthorized() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(authenticatedUser("existing-user"));
        request.addHeader(GatewayHeaders.GATEWAY_SECRET, SECRET);

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(filterChain.getRequest()).isNull();
    }

    @Test
    void duplicateUserIdHeaderReturnsUnauthorized() throws Exception {
        request.addHeader(GatewayHeaders.GATEWAY_SECRET, SECRET);
        request.addHeader(GatewayHeaders.USER_ID, "user-123");
        request.addHeader(GatewayHeaders.USER_ID, "user-456");

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(filterChain.getRequest()).isNull();
    }

    @Test
    void duplicateGatewaySecretHeaderReturnsUnauthorized() throws Exception {
        request.addHeader(GatewayHeaders.GATEWAY_SECRET, SECRET);
        request.addHeader(GatewayHeaders.GATEWAY_SECRET, SECRET);
        request.addHeader(GatewayHeaders.USER_ID, "user-123");

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(filterChain.getRequest()).isNull();
    }

    @Test
    void userNameOnlyWithoutSecretReturnsUnauthorized() throws Exception {
        request.addHeader(GatewayHeaders.USER_NAME, "alice");

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(filterChain.getRequest()).isNull();
    }

    @Test
    void wrongSecretWithNoIdentityHeadersReturnsUnauthorized() throws Exception {
        request.addHeader(GatewayHeaders.GATEWAY_SECRET, "wrong-secret");

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(filterChain.getRequest()).isNull();
    }

    @Test
    void validRequestDoesNotExposeGatewaySecretToTheChain() throws Exception {
        addGatewayHeaders(SECRET, "user-123", "ADMIN");

        filter.doFilter(request, response, filterChain);

        HttpServletRequest chained = chainedRequest();
        assertThat(chained.getHeader(GatewayHeaders.GATEWAY_SECRET)).isNull();
        assertThat(chained.getHeaders(GatewayHeaders.GATEWAY_SECRET).hasMoreElements()).isFalse();
        assertThat(Collections.list(chained.getHeaderNames()))
                .doesNotContain(GatewayHeaders.GATEWAY_SECRET);
    }

    @Test
    void lowercaseGatewaySecretHeaderIsStrippedCaseInsensitively() throws Exception {
        request.addHeader("x-gateway-secret", SECRET);
        request.addHeader(GatewayHeaders.USER_ID, "user-123");

        filter.doFilter(request, response, filterChain);

        HttpServletRequest chained = chainedRequest();
        assertThat(chained.getHeader("x-gateway-secret")).isNull();
        assertThat(chained.getHeader(GatewayHeaders.GATEWAY_SECRET)).isNull();
        assertThat(Collections.list(chained.getHeaderNames()))
                .doesNotContain("x-gateway-secret", GatewayHeaders.GATEWAY_SECRET);
    }

    @Test
    void unauthenticatedRequestDoesNotExposeIdentityHeadersToTheChain() throws Exception {
        request.addHeader(GatewayHeaders.GATEWAY_SECRET, SECRET);
        request.addHeader(GatewayHeaders.USER_ID, "   ");
        request.addHeader(GatewayHeaders.USER_NAME, "alice");
        request.addHeader(GatewayHeaders.USER_ROLES, "ADMIN");

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(200);
        HttpServletRequest chained = chainedRequest();
        assertThat(chained.getHeader(GatewayHeaders.GATEWAY_SECRET)).isNull();
        assertThat(chained.getHeader(GatewayHeaders.USER_ID)).isNull();
        assertThat(chained.getHeader(GatewayHeaders.USER_NAME)).isNull();
        assertThat(chained.getHeader(GatewayHeaders.USER_ROLES)).isNull();
        assertThat(Collections.list(chained.getHeaderNames()))
                .doesNotContain(GatewayHeaders.USER_ID, GatewayHeaders.USER_NAME, GatewayHeaders.USER_ROLES);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void lowercaseRolePrefixIsUppercasedBeforeStrippingToAvoidDuplicatePrefix() throws Exception {
        addGatewayHeaders(SECRET, "user-123", "role_admin");

        filter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void rolesAreNormalizedWithAndWithoutRolePrefix() throws Exception {
        addGatewayHeaders(SECRET, "user-123", "admin, ROLE_editor , ,ROLE_MANAGER");

        filter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN", "ROLE_EDITOR", "ROLE_MANAGER");
    }

    @Test
    void constructorRejectsNullSecret() {
        assertThatThrownBy(() -> new GatewayHeaderAuthenticationFilter(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("gatewaySecret");
    }

    @Test
    void constructorRejectsBlankSecret() {
        assertThatThrownBy(() -> new GatewayHeaderAuthenticationFilter("   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("gatewaySecret");
    }

    private UsernamePasswordAuthenticationToken authenticatedUser(String name) {
        return new UsernamePasswordAuthenticationToken(
                name, null, List.of(new SimpleGrantedAuthority("ROLE_OTHER")));
    }

    private HttpServletRequest chainedRequest() {
        return (HttpServletRequest) filterChain.getRequest();
    }

    private void addGatewayHeaders(String secret, String userId, String roles) {
        request.addHeader(GatewayHeaders.GATEWAY_SECRET, secret);
        request.addHeader(GatewayHeaders.USER_ID, userId);
        if (roles != null) {
            request.addHeader(GatewayHeaders.USER_ROLES, roles);
        }
    }
}
