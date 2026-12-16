package com.syw.bookseat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.syw.bookseat.entity.Area;
import com.syw.bookseat.entity.Seat;
import com.syw.bookseat.entity.SeatSlot;
import com.syw.bookseat.entity.TimeSlot;
import com.syw.bookseat.mapper.AreaMapper;
import com.syw.bookseat.mapper.SeatMapper;
import com.syw.bookseat.mapper.SeatSlotMapper;
import com.syw.bookseat.mapper.TimeSlotMapper;
import com.syw.bookseat.vo.SeatCellVO;
import com.syw.bookseat.vo.SeatMapVO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SeatMapService {

    private final AreaMapper areaMapper;
    private final SeatMapper seatMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final SeatSlotMapper seatSlotMapper;

    public SeatMapService(AreaMapper areaMapper, SeatMapper seatMapper,
                          TimeSlotMapper timeSlotMapper, SeatSlotMapper seatSlotMapper) {
        this.areaMapper = areaMapper;
        this.seatMapper = seatMapper;
        this.timeSlotMapper = timeSlotMapper;
        this.seatSlotMapper = seatSlotMapper;
    }

    public SeatMapVO getMap(Long areaId, Long slotId) {
        Area area = areaMapper.selectById(areaId);
        if (area == null) {
            throw new IllegalArgumentException("区域不存在");
        }
        TimeSlot slot = timeSlotMapper.selectById(slotId);
        if (slot == null) {
            throw new IllegalArgumentException("时段不存在");
        }

        List<Seat> seats = seatMapper.selectList(new LambdaQueryWrapper<Seat>()
                .eq(Seat::getAreaId, areaId)
                .orderByAsc(Seat::getRowIdx).orderByAsc(Seat::getColIdx));

        List<SeatSlot> occupied = seatSlotMapper.selectList(new LambdaQueryWrapper<SeatSlot>()
                .eq(SeatSlot::getSlotId, slotId));
        Map<Long, String> statusMap = occupied.stream().collect(
                Collectors.toMap(SeatSlot::getSeatId, SeatSlot::getStatus, (a, b) -> a));

        List<SeatCellVO> cells = new ArrayList<>();
        for (Seat seat : seats) {
            SeatCellVO cell = new SeatCellVO();
            cell.setSeatId(seat.getId());
            cell.setSeatNo(seat.getSeatNo());
            cell.setRowIdx(seat.getRowIdx());
            cell.setColIdx(seat.getColIdx());
            cell.setType(seat.getType());
            if (seat.getStatus() != null && seat.getStatus() == 0) {
                cell.setStatus("DISABLED");
            } else {
                cell.setStatus(statusMap.getOrDefault(seat.getId(), "AVAILABLE"));
            }
            cells.add(cell);
        }

        SeatMapVO vo = new SeatMapVO();
        vo.setAreaId(areaId);
        vo.setAreaName(area.getName());
        vo.setRowCount(area.getRowCount());
        vo.setColCount(area.getColCount());
        vo.setSlotId(slotId);
        vo.setCells(cells);
        return vo;
    }
}
