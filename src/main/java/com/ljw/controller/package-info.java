/**
 * 控制层：REST 入口，只负责参数接收、参数校验与状态码，业务逻辑全部下沉到 Service。
 *
 * 【强制】禁止注入 Mapper，禁止 try-catch 后返回裸字符串；201 必须带 Location，204 必须无 body。
 */
package com.ljw.controller;
