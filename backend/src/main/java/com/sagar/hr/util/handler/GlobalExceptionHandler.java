package com.sagar.hr.util.handler;

import com.sagar.hr.leave.exception.InsufficientLeaveBalanceException;
import com.sagar.hr.util.exception.AlreadyInUseException;
import com.sagar.hr.util.exception.NotAbleToAssignException;
import com.sagar.hr.util.exception.NotFoundException;
import com.sagar.hr.util.pojo.response.GlobalApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

import static com.sagar.hr.util.util.CommonMessages.SOMETHING_WENT_WRONG;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<GlobalApiResponse> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(GlobalApiResponse
                .builder()
                .httpStatus(HttpStatus.BAD_REQUEST.value())
                .message(message)
                .data(null)
                .status(false)
                .build());
    }

    @ExceptionHandler(NullPointerException.class)
    public ResponseEntity<GlobalApiResponse> handleNullPointerException(NullPointerException ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(GlobalApiResponse
                .builder()
                .httpStatus(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .message(SOMETHING_WENT_WRONG)
                .data(null)
                .status(false)
                .build());
    }

    @ExceptionHandler(AlreadyInUseException.class)
    public ResponseEntity<GlobalApiResponse> handleAlreadyInUseException(AlreadyInUseException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(GlobalApiResponse
                .builder()
                .httpStatus(HttpStatus.CONFLICT.value())
                .message(ex.getMessage())
                .data(null)
                .status(false)
                .build());
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<GlobalApiResponse> handleNotFoundException(NotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(GlobalApiResponse
                .builder()
                .httpStatus(HttpStatus.NOT_FOUND.value())
                .message(ex.getMessage())
                .data(null)
                .status(false)
                .build());
    }

    @ExceptionHandler(NotAbleToAssignException.class)
    public ResponseEntity<GlobalApiResponse> handleNotAbleToAssignException(NotAbleToAssignException ex) {
        return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE).body(GlobalApiResponse
                .builder()
                .httpStatus(HttpStatus.NOT_ACCEPTABLE.value())
                .message(ex.getMessage())
                .data(null)
                .status(false)
                .build());
    }

    @ExceptionHandler(InsufficientLeaveBalanceException.class)
    public ResponseEntity<GlobalApiResponse> handleInsufficientLeaveBalanceException(InsufficientLeaveBalanceException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(GlobalApiResponse
                .builder()
                .httpStatus(HttpStatus.BAD_REQUEST.value())
                .message(ex.getMessage())
                .data(null)
                .status(false)
                .build());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<GlobalApiResponse> handleIllegalArgumentException(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(GlobalApiResponse
                .builder()
                .httpStatus(HttpStatus.BAD_REQUEST.value())
                .message(ex.getMessage())
                .data(null)
                .status(false)
                .build());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<GlobalApiResponse> handleIllegalStateException(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(GlobalApiResponse
                .builder()
                .httpStatus(HttpStatus.CONFLICT.value())
                .message(ex.getMessage())
                .data(null)
                .status(false)
                .build());
    }

}
