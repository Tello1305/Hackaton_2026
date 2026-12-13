package com.uai.hackaton_base.shared.exception;

/** Un servicio externo (por ejemplo, el modelo de IA) no está configurado o no responde. Se traduce a HTTP 503. */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }

    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
