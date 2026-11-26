/**
 * 异常层：错误码、业务异常与全局异常收口。
 *
 * 原则：业务可预期错误抛 {@link com.ljw.common.exception.BusinessException}，系统异常交给全局处理器，禁止吞异常。
 */
package com.ljw.common.exception;
