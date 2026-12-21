package com.pereira_a.sky.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.context.request.NativeWebRequest;

@ExtendWith(MockitoExtension.class)
class CallerArgumentResolverTest {

    @Mock
    private NativeWebRequest webRequest;

    private CallerArgumentResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new CallerArgumentResolver();
    }

    @Test
    void supportsParameter_withCallerParameter_returnsTrue() throws NoSuchMethodException {
        MethodParameter parameter = parameterOf("callerParameter", Caller.class);

        assertThat(resolver.supportsParameter(parameter)).isTrue();
    }

    @Test
    void supportsParameter_withOtherParameter_returnsFalse() throws NoSuchMethodException {
        MethodParameter parameter = parameterOf("otherParameter", String.class);

        assertThat(resolver.supportsParameter(parameter)).isFalse();
    }

    @Test
    void resolveArgument_withAdminRole_returnsAdminCaller() throws NoSuchMethodException {
        when(webRequest.getUserPrincipal())
                .thenReturn(UsernamePasswordAuthenticationToken.authenticated(
                        "admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));

        Caller caller = resolver.resolveArgument(parameterOf("callerParameter", Caller.class), null, webRequest, null);

        assertThat(caller).isEqualTo(new Caller("admin", true));
    }

    @Test
    void resolveArgument_withUserRole_returnsRegularCaller() throws NoSuchMethodException {
        when(webRequest.getUserPrincipal())
                .thenReturn(UsernamePasswordAuthenticationToken.authenticated(
                        "alice", null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));

        Caller caller = resolver.resolveArgument(parameterOf("callerParameter", Caller.class), null, webRequest, null);

        assertThat(caller).isEqualTo(new Caller("alice", false));
    }

    @Test
    void resolveArgument_withoutPrincipal_throwsIllegalStateException() throws NoSuchMethodException {
        MethodParameter parameter = parameterOf("callerParameter", Caller.class);

        assertThatThrownBy(() -> resolver.resolveArgument(parameter, null, webRequest, null))
                .isInstanceOf(IllegalStateException.class);
    }

    private static MethodParameter parameterOf(String methodName, Class<?> parameterType) throws NoSuchMethodException {
        Method method = CallerArgumentResolverTest.class.getDeclaredMethod(methodName, parameterType);
        return new MethodParameter(method, 0);
    }

    void callerParameter(Caller caller) {}

    void otherParameter(String value) {}
}
