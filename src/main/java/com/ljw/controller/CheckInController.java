package com.ljw.controller;

import com.ljw.common.result.Result;
import com.ljw.dto.CalendarQuery;
import com.ljw.service.CheckInService;
import com.ljw.vo.CheckInCalendarVO;
import com.ljw.vo.CheckInSummaryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 打卡接口（#33-#35）。
 *
 * <p>打卡返回 <b>200 而非 201</b>：重复打卡也是成功（{@code alreadyChecked=true}），
 * 用 201 会让前端每次都要区分"新建"与"已存在"两种成功，而产品上它们没有区别。</p>
 */
@RestController
@RequestMapping("/api/check-ins")
@RequiredArgsConstructor
public class CheckInController {

    private final CheckInService checkInService;

    /** 打卡：幂等，重复打卡返回 {@code alreadyChecked=true} */
    @PostMapping
    public Result<CheckInSummaryVO> checkIn() {
        return Result.ok(checkInService.checkIn());
    }

    /** 月历：补全整月，未打卡的日期也有记录 */
    @GetMapping
    public Result<List<CheckInCalendarVO>> calendar(CalendarQuery query) {
        return Result.ok(checkInService.calendar(query));
    }

    /** 打卡汇总：连续天数 / 本月天数 / 总天数 */
    @GetMapping("/summary")
    public Result<CheckInSummaryVO> summary() {
        return Result.ok(checkInService.summary());
    }
}
