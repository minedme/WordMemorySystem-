/**
 * 上下文层：当前登录用户的线程内传递。
 *
 * 【强制】由 JWT 过滤器写入，必须在 finally 中清理，Tomcat 线程复用会导致用户数据串号。
 */
package com.ljw.common.context;
