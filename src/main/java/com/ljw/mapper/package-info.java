/**
 * 数据访问层：MyBatis Mapper 接口，SQL 写在 resources/mapper 下同名 XML。
 *
 * 【强制】参数一律 #{}（禁止 ${} 拼接），禁止 SELECT *，禁止三表以上 JOIN，排序字段走白名单。
 *
 * 【强制】Mapper 接口需被 @MapperScan("com.ljw.mapper") 扫描，否则启动报未注册。
 */
package com.ljw.mapper;
