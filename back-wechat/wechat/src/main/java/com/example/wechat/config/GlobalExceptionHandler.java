package com.example.wechat.config;


import com.example.wechat.exception.BizException;
import com.example.wechat.exception.Resp;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.context.request.WebRequest;

import java.sql.SQLException;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {


    //@ExceptionHandler(Exception.class)
    //@ResponseBody
    //public ResponseEntity<?> error(Exception e){
    //    e.printStackTrace();
    //    return Resp.fail(401,"未知异常",0);
    //}


    @ExceptionHandler(value = {BizException.class})
    @ResponseBody
    public ResponseEntity<?> error(BizException e) {
        //BadRequestParamException rnfe = (BadRequestParamException) e;
        log.error("error: ", e);
        return Resp.fail(e.getCode(), e.getMsg());
    }

    @ExceptionHandler(value = {HttpMessageNotReadableException.class})
    public ResponseEntity<?> HttpMessageNotReadableException(HttpMessageNotReadableException e) {
        log.error("HttpMessageNotReadableException: ", e);
        return Resp.fail(400, "请输入正确的格式");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handlenException(Exception e, WebRequest request) {
        log.error("GlobalExceptionHandler: ", e);
        return Resp.fail(106, e.getMessage());
    }

    @ExceptionHandler(SQLException.class)
    public ResponseEntity<?> handleSQLException(SQLException e, WebRequest request) {
        log.error("handleSQLException: {}", e.getMessage(), e);
        return Resp.fail(106, "服务异常");
    }

}


