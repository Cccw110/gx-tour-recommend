package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.gx.tour.common.BusinessException;
import com.gx.tour.entity.SignIn;
import com.gx.tour.entity.User;
import com.gx.tour.mapper.SignInMapper;
import com.gx.tour.mapper.UserMapper;
import com.gx.tour.vo.SigninVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 每日签到与积分服务
 */
@Service
public class SigninService {

    private static final int BASE_POINTS = 5;
    private static final int WEEK_BONUS = 5;

    private final SignInMapper signInMapper;
    private final UserMapper userMapper;

    public SigninService(SignInMapper signInMapper, UserMapper userMapper) {
        this.signInMapper = signInMapper;
        this.userMapper = userMapper;
    }

    /** 签到状态概览 */
    public SigninVO status(Integer userId) {
        LocalDate today = LocalDate.now();
        List<SignIn> all = signInMapper.selectList(new QueryWrapper<SignIn>()
                .eq("user_id", userId).orderByDesc("sign_date"));
        Set<LocalDate> dates = all.stream().map(SignIn::getSignDate).collect(Collectors.toSet());
        boolean signedToday = dates.contains(today);
        int continuous = countConsecutive(dates, signedToday ? today : today.minusDays(1));

        LocalDate monthStart = today.withDayOfMonth(1);
        List<String> days = all.stream()
                .map(SignIn::getSignDate)
                .filter(d -> !d.isBefore(monthStart) && !d.isAfter(today))
                .sorted()
                .map(d -> d.format(DateTimeFormatter.ISO_LOCAL_DATE))
                .toList();

        User user = userMapper.selectById(userId);
        SigninVO vo = new SigninVO();
        vo.setSignedToday(signedToday);
        vo.setContinuousDays(continuous);
        vo.setTotalPoints(user == null || user.getPoints() == null ? 0 : user.getPoints());
        vo.setMonthDays(days.size());
        vo.setDays(days);
        return vo;
    }

    /** 今日签到，返回本次积分、连续天数与总积分 */
    @Transactional
    public Map<String, Object> sign(Integer userId) {
        LocalDate today = LocalDate.now();
        long exists = signInMapper.selectCount(new QueryWrapper<SignIn>()
                .eq("user_id", userId).eq("sign_date", today));
        if (exists > 0) {
            throw new BusinessException("今日已签到，明天再来吧");
        }
        Set<LocalDate> dates = signInMapper.selectList(new QueryWrapper<SignIn>().eq("user_id", userId))
                .stream().map(SignIn::getSignDate).collect(Collectors.toSet());
        int continuous = countConsecutive(dates, today.minusDays(1)) + 1;
        int points = BASE_POINTS + (continuous % 7 == 0 ? WEEK_BONUS : 0);

        SignIn signIn = new SignIn();
        signIn.setUserId(userId);
        signIn.setSignDate(today);
        signIn.setPoints(points);
        signInMapper.insert(signIn);

        userMapper.update(null, new UpdateWrapper<User>()
                .eq("id", userId).setSql("points = points + " + points));
        User user = userMapper.selectById(userId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("points", points);
        result.put("continuousDays", continuous);
        result.put("totalPoints", user == null || user.getPoints() == null ? points : user.getPoints());
        return result;
    }

    private int countConsecutive(Set<LocalDate> dates, LocalDate end) {
        int count = 0;
        LocalDate cursor = end;
        while (dates.contains(cursor)) {
            count++;
            cursor = cursor.minusDays(1);
        }
        return count;
    }
}
