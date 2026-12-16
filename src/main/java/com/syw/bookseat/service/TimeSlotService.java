package com.syw.bookseat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.syw.bookseat.entity.TimeSlot;
import com.syw.bookseat.entity.Venue;
import com.syw.bookseat.mapper.TimeSlotMapper;
import com.syw.bookseat.mapper.VenueMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class TimeSlotService {

    private final TimeSlotMapper timeSlotMapper;
    private final VenueMapper venueMapper;

    public TimeSlotService(TimeSlotMapper timeSlotMapper, VenueMapper venueMapper) {
        this.timeSlotMapper = timeSlotMapper;
        this.venueMapper = venueMapper;
    }

    public int generate(Long venueId, LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("日期不能为空");
        }
        Venue venue = venueMapper.selectById(venueId);
        if (venue == null) {
            throw new IllegalArgumentException("场馆不存在");
        }
        Long existing = timeSlotMapper.selectCount(new LambdaQueryWrapper<TimeSlot>()
                .eq(TimeSlot::getVenueId, venueId).eq(TimeSlot::getSlotDate, date));
        if (existing != null && existing > 0) {
            throw new IllegalArgumentException("该日期时段已生成，请勿重复生成");
        }

        LocalTime open = venue.getOpenTime() == null ? LocalTime.of(8, 0) : venue.getOpenTime();
        LocalTime close = venue.getCloseTime() == null ? LocalTime.of(22, 0) : venue.getCloseTime();

        int count = 0;
        LocalTime start = open;
        while (start.isBefore(close) && count < 200) {
            LocalTime end = start.plusMinutes(30);
            if (end.isAfter(close)) {
                end = close;
            }
            if (!start.isBefore(end)) {
                break;
            }
            TimeSlot slot = new TimeSlot();
            slot.setVenueId(venueId);
            slot.setSlotDate(date);
            slot.setStartTime(start);
            slot.setEndTime(end);
            timeSlotMapper.insert(slot);
            count++;
            start = end;
        }
        return count;
    }

    public List<TimeSlot> list(Long venueId, LocalDate date) {
        return timeSlotMapper.selectList(new LambdaQueryWrapper<TimeSlot>()
                .eq(TimeSlot::getVenueId, venueId)
                .eq(TimeSlot::getSlotDate, date)
                .orderByAsc(TimeSlot::getStartTime));
    }
}
