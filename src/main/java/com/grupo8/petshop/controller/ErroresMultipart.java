package com.grupo8.petshop.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

@RestControllerAdvice
public class ErroresMultipart {
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail demasiadoGrande() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE, "El archivo supera 5 MB.");
    }

    @ExceptionHandler(MultipartException.class)
    public ProblemDetail formularioInvalido() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "No se pudo leer el archivo enviado.");
    }
}
