package com.courseplatform.exception;

public sealed abstract class BusinessException extends RuntimeException
        permits NotFoundException, ConflictException, BusinessRuleException {

    protected BusinessException(String message) {
        super(message);
    }

    public static NotFoundException notFound(String entity, Object id) {
        return new NotFoundException("%s с идентификатором %s не найден".formatted(entity, id));
    }

    public static ConflictException conflict(String message) {
        return new ConflictException(message);
    }

    public static BusinessRuleException rule(String message) {
        return new BusinessRuleException(message);
    }
}
