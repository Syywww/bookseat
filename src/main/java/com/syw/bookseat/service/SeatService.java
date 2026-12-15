package com.syw.bookseat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.syw.bookseat.dto.SeatBatchRequest;
import com.syw.bookseat.entity.Area;
import com.syw.bookseat.entity.Seat;
import com.syw.bookseat.mapper.AreaMapper;
import com.syw.bookseat.mapper.SeatMapper;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class SeatService {

    private final SeatMapper seatMapper;
    private final AreaMapper areaMapper;

    public SeatService(SeatMapper seatMapper, AreaMapper areaMapper) {
        this.seatMapper = seatMapper;
        this.areaMapper = areaMapper;
    }

    public List<Seat> listByArea(Long areaId) {
        return seatMapper.selectList(
                new LambdaQueryWrapper<Seat>().eq(Seat::getAreaId, areaId)
                        .orderByAsc(Seat::getRowIdx).orderByAsc(Seat::getColIdx));
    }

    public int batchCreate(Long areaId, SeatBatchRequest req) {
        Area area = areaMapper.selectById(areaId);
        if (area == null) {
            throw new IllegalArgumentException("区域不存在");
        }
        Long existing = seatMapper.selectCount(
                new LambdaQueryWrapper<Seat>().eq(Seat::getAreaId, areaId));
        if (existing != null && existing > 0) {
            throw new IllegalArgumentException("该区域已有座位，请勿重复生成");
        }

        Set<Integer> exRows = new HashSet<>(req.getExcludeRows() == null ? List.of() : req.getExcludeRows());
        Set<Integer> exCols = new HashSet<>(req.getExcludeCols() == null ? List.of() : req.getExcludeCols());
        int type = req.getType() == null ? 1 : req.getType();

        int count = 0;
        for (int r = 1; r <= area.getRowCount(); r++) {
            if (exRows.contains(r)) {
                continue;
            }
            String rowLetter = String.valueOf((char) ('A' + r - 1));
            for (int c = 1; c <= area.getColCount(); c++) {
                if (exCols.contains(c)) {
                    continue;
                }
                Seat seat = new Seat();
                seat.setAreaId(areaId);
                seat.setSeatNo(rowLetter + c);
                seat.setRowIdx(r);
                seat.setColIdx(c);
                seat.setType(type);
                seat.setStatus(1);
                seatMapper.insert(seat);
                count++;
            }
        }
        return count;
    }

    public Seat updateSeat(Long seatId, Seat req) {
        Seat seat = seatMapper.selectById(seatId);
        if (seat == null) {
            throw new IllegalArgumentException("座位不存在");
        }
        if (req.getType() != null) {
            seat.setType(req.getType());
        }
        if (req.getStatus() != null) {
            seat.setStatus(req.getStatus());
        }
        seatMapper.updateById(seat);
        return seat;
    }
}
