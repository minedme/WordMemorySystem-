/**
 * 服务实现层：业务逻辑与事务边界的唯一归属地。
 *
 * 【强制】@Transactional(rollbackFor = Exception.class)；事务内禁止远程调用、文件读写、大批量 Redis 写；
 *
 * 事务方法必须 public 且由外部调用。缓存/统计/队列等副作用放在事务提交之后执行。
 */
package com.ljw.service.impl;
