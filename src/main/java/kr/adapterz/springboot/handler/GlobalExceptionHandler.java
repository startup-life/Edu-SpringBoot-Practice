package kr.adapterz.springboot.handler;

import kr.adapterz.springboot.exception.BusinessException;
import kr.adapterz.springboot.exception.NotFoundException;
import kr.adapterz.springboot.response.ApiResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ApiResponse<Void> handleNotFound(
            NotFoundException exception) {

        return ApiResponse.of(exception.getCode(), null);
    }

    @ExceptionHandler(BusinessException.class)
    public ApiResponse<Void> handleBusiness(
            BusinessException exception) {

        return ApiResponse.of(exception.getCode(), null);
    }
}