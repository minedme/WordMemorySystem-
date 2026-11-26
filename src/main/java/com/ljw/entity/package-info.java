/**
 * 实体层：与数据库表一一对应（DO），禁止加入业务计算字段。
 *
 * <p>【禁止】实体不得作为接口返回值直接输出（会泄露 is_deleted、password 等），
 * 必须经 converter 包转为 VO。</p>
 *
 * <p>【约定】</p>
 * <ul>
 *   <li>时间字段统一 {@code LocalDateTime} / {@code LocalDate}，禁用 {@code java.util.Date}；</li>
 *   <li>布尔字段：列名 {@code is_xxx}，属性为对应的驼峰形式 {@code isXxx}
 *       （is_deleted → isDeleted、is_public → isPublic、is_correct → isCorrect），
 *       依赖 {@code map-underscore-to-camel-case} 自动映射，resultMap 不必逐列声明。
 *       注意用包装类型 {@code Boolean} 而非 {@code boolean}：与"POJO 不设默认值"
 *       的约定一致，也能表达"库里没查出来"这种未知态；</li>
 *   <li>数值包装类型：计数、限额用 {@code Integer}，主键与外键用 {@code Long}，
 *       {@code ease_factor} 用 {@code BigDecimal}。</li>
 * </ul>
 */
package com.ljw.entity;
