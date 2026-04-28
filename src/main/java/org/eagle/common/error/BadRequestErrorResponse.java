package org.eagle.common.error;

import java.util.List;

public record BadRequestErrorResponse(String message, List<FieldError> details) {

    public record FieldError(String field, String message, String type) {
    }
}
