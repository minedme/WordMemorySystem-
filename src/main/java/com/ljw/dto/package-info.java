/**
 * 入参层：Command 用于写操作，Query 用于查操作。
 *
 * 【强制】Command 中不得出现 userId（从 UserContext 取），避免越权；校验注解写在此层，Service 只做业务规则校验。
 *
 * 【禁止】POJO 属性设默认值（默认值在 Service 或数据库层给）。
 */
package com.ljw.dto;
