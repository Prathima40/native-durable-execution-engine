package com.zeotap.engine;

@FunctionalInterface
public interface StepFunction<T> {
    T execute() throws Exception;
}
