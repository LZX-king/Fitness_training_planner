package com.fitnessplanner.exception;

/**
 * 数据不满足模型约束时抛出，例如每周训练天数超出 1-7。
 * CUI 层在构造前会先做校验，所以正常使用流程中不会触发；
 * 抛出它是为了让模型守住自身不变量，防止绕过界面的错误数据进入系统。
 */
public class InvalidInputException extends RuntimeException {

    public InvalidInputException(String message) {
        super(message);
    }
}
