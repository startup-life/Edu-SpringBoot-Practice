package kr.adapterz.springboot.filter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kr.adapterz.springboot.response.ApiResponse; // ApiResponse 임포트
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper; // ObjectMapper 임포트

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Slf4j
@RequiredArgsConstructor // final 필드 생성자 자동 주입
public class GlobalRateLimitFilter extends OncePerRequestFilter {

    private final ObjectMapper objectMapper; // JSON 변환기 주입

    private final Cache<String, Bucket> bucketCache = Caffeine.newBuilder()
            .expireAfterAccess(1, TimeUnit.HOURS)
            .maximumSize(100_000)
            .build();

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        // 1. 로그인 유저 통과
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientIp = getClientIP(request);
        Bucket bucket = bucketCache.get(clientIp, this::createNewBucket);

        // 2. 비로그인 유저 체크
        if (bucket.tryConsume(1)) {
            log.info("[Global Filter] Access GRANTED | IP: {} | Remaining Tokens: {}",
                    clientIp, bucket.getAvailableTokens());

            filterChain.doFilter(request, response);
        } else {
            // [중요] 예외를 던지지 않고 직접 응답을 작성합니다.
            log.warn("[Global Filter] Access DENIED (Rate Limit) | IP: {} | Remaining Tokens: {}",
                    clientIp, bucket.getAvailableTokens());

            setErrorResponse(response);
        }
    }

    private void setErrorResponse(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value()); // 429
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        // ApiResponse 양식에 맞춰 객체 생성
        ApiResponse<Void> apiResponse = ApiResponse.of(
                "RATE_LIMIT_EXCEEDED",
                null
        );

        // JSON으로 변환하여 쓰기
        response.getWriter().write(objectMapper.writeValueAsString(apiResponse));
    }

    private Bucket createNewBucket(String key) {
        log.info("[Global Filter] Creating New Bucket for IP: {} | Capacity: 3", key);

        Bandwidth limit = Bandwidth.builder()
                .capacity(3)
                .refillGreedy(3, Duration.ofMinutes(1))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private String getClientIP(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty()) ip = request.getHeader("X-Real-IP");
        if (ip == null || ip.isEmpty()) ip = request.getRemoteAddr();
        return ip;
    }
}