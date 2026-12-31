package org.example.ebankbot.credit;

// credit-service a repondu, mais il refuse l'operation : le message est destine au client
public class CreditRefuseException extends RuntimeException {
    public CreditRefuseException(String message) {
        super(message);
    }
}
