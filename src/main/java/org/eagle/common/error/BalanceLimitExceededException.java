package org.eagle.common.error;

public class BalanceLimitExceededException extends RuntimeException {
    public BalanceLimitExceededException() {
        super("Deposit would exceed account balance limit");
    }
}
