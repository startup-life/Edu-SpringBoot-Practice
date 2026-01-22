package kr.adapterz.springboot.interceptor;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kr.adapterz.springboot.exception.RateLimitException;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class UploadRateLimitInterceptor implements HandlerInterceptor {

    // Caffeine Cache 적용
    private final Cache<String, Bucket> cache = Caffeine.newBuilder()
            .expireAfterAccess(1, TimeUnit.HOURS)
            .maximumSize(10_000)
            .build();

    @Override
    public boolean preHandle(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull Object handler) throws Exception {

        String clientIp = getClientIP(request);

        // 업로드 전용 버킷 가져오기
        Bucket bucket = cache.get(clientIp, this::createUploadBucket);

        if (bucket.tryConsume(1)) {
            log.info("[Upload Interceptor] Upload Request GRANTED | IP: {} | Remaining Tokens: {}",
                    clientIp, bucket.getAvailableTokens());

            return true;
        }

        log.warn("[Upload Interceptor] Upload Request DENIED | IP: {} | Available: 0", clientIp);
        // 여기서 예외를 던지면 GlobalExceptionHandler가 처리함
        throw new RateLimitException("RATE_LIMIT_EXCEEDED");
    }

    private Bucket createUploadBucket(String key) {
        log.info("[Upload Interceptor] Creating New Bucket for IP: {} | Capacity: 5", key);

        // 파일 업로드: 1분에 5회 제한
        Bandwidth limit = Bandwidth.builder()
                .capacity(5)
                .refillGreedy(5, Duration.ofMinutes(1))
                .build();

        return Bucket.builder()
                .addLimit(limit)
                .build();
    }

    private String getClientIP(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty()) ip = request.getHeader("X-Real-IP");
        if (ip == null || ip.isEmpty()) ip = request.getRemoteAddr();
        return ip;
    }
}