/**
 * 枚举层：业务状态与类型。
 *
 * 【强制】数据库存 {@code name()} 字符串，禁止存 {@code ordinal()}，否则新增枚举值会错位。
 *
 * 【建议】每个枚举提供静态解析方法，解析失败抛业务异常而不是返回 null。
 */
package com.ljw.common.enums;
