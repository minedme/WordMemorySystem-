/**
 * 常量层：全局常量与 Redis Key 生成器。
 *
 * 此处只放不会随业务变化的常量；凡是枚举能表达的状态一律放 {@code common.enums}。
 *
 * 【强制】业务代码禁止出现魔法值，分页大小、SM-2 参数、超时时间等必须引用本包常量。
 */
package com.ljw.common.constant;
