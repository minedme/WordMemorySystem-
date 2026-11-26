package com.ljw.util;

import com.github.pagehelper.PageInfo;
import com.ljw.common.exception.BusinessException;
import com.ljw.common.exception.ResultCode;
import com.ljw.common.result.PageResult;
import com.ljw.config.PageProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

/**
 * 分页参数规整与结果转换。
 *
 * <p>【强制】所有列表接口统一从这里出 {@link PageResult}：
 * ① 分页参数只校验一次，避免每个 Controller 各写一遍；
 * ② {@code size} 超过 {@code app.page.max-size} 直接 400，
 * <b>不做静默截断</b>——截断会让调用方以为拿到了全量数据。</p>
 *
 * <p>用法：{@code int size = pageUtils.resolveSize(q.getSize());}
 * 之后 {@code PageHelper.startPage(page, size)} 再查 Mapper，
 * 最后 {@code pageUtils.of(page, size, rows, converter::toVO)}。</p>
 */
@Component
@RequiredArgsConstructor
public class PageUtils {

    private final PageProperties pageProperties;

    /** 页码规整：null 或 <1 一律按第 1 页 */
    public int resolvePage(Integer page) {
        return (page == null || page < 1) ? 1 : page;
    }

    /** 每页条数规整：超上限抛 400，不做截断 */
    public int resolveSize(Integer size) {
        if (size == null) {
            return pageProperties.getDefaultSize();
        }
        if (size < 1) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "size 必须大于 0");
        }
        if (size > pageProperties.getMaxSize()) {
            throw new BusinessException(ResultCode.PARAM_INVALID,
                    "size 不能超过 " + pageProperties.getMaxSize());
        }
        return size;
    }

    /** 直接转换：出参类型与 Mapper 返回类型一致时使用 */
    public <T> PageResult<T> of(int page, int size, List<T> rows) {
        PageInfo<T> info = new PageInfo<>(rows);
        return PageResult.of(page, size, info.getTotal(), info.getList());
    }

    /** 带转换：Mapper 返回 DO / 投影，出参是 VO 时使用 */
    public <S, T> PageResult<T> of(int page, int size, List<S> rows, Function<S, T> mapper) {
        PageInfo<S> info = new PageInfo<>(rows);
        List<T> records = info.getList().stream().map(mapper).toList();
        return PageResult.of(page, size, info.getTotal(), records);
    }
}
