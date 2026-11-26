/**
 * 转换层：DO ↔ VO / Command 的映射，集中管理字段裁剪与格式化。
 *
 * 【建议】无状态，全项目统一实现方式（纯静态方法或 Spring Bean 二选一），禁止在 Controller 里手写 set。
 */
package com.ljw.converter;
