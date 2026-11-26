/**
 * 服务层接口：定义业务能力边界，Controller 只依赖本层接口，不依赖实现类。
 *
 * 【强制】事务注解写在实现类的 public 方法上（自调用不走代理），并指定 rollbackFor = Exception.class。
 */
package com.ljw.service;
