package org.eagle.common.error;

public class UserHasAccountsException extends RuntimeException {
    public UserHasAccountsException() {
        super("User cannot be deleted while associated with bank accounts");
    }
}
