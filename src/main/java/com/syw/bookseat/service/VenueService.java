package com.syw.bookseat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.syw.bookseat.dto.AreaCreateRequest;
import com.syw.bookseat.entity.Area;
import com.syw.bookseat.entity.Venue;
import com.syw.bookseat.mapper.AreaMapper;
import com.syw.bookseat.mapper.VenueMapper;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.List;

@Service
public class VenueService {

    private final VenueMapper venueMapper;
    private final AreaMapper areaMapper;

    public VenueService(VenueMapper venueMapper, AreaMapper areaMapper) {
        this.venueMapper = venueMapper;
        this.areaMapper = areaMapper;
    }

    public List<Venue> list() {
        return venueMapper.selectList(
                new LambdaQueryWrapper<Venue>().eq(Venue::getStatus, 1).orderByAsc(Venue::getId));
    }

    public Venue get(Long id) {
        Venue v = venueMapper.selectById(id);
        if (v == null) {
            throw new IllegalArgumentException("场馆不存在");
        }
        return v;
    }

    public Venue create(Venue req) {
        if (req.getName() == null || req.getName().isBlank()) {
            throw new IllegalArgumentException("场馆名称不能为空");
        }
        req.setId(null);
        req.setOpenTime(req.getOpenTime() == null ? LocalTime.of(8, 0) : req.getOpenTime());
        req.setCloseTime(req.getCloseTime() == null ? LocalTime.of(22, 0) : req.getCloseTime());
        req.setStatus(1);
        venueMapper.insert(req);
        return req;
    }

    public Venue update(Long id, Venue req) {
        Venue exist = get(id);
        exist.setName(req.getName());
        exist.setAddress(req.getAddress());
        if (req.getOpenTime() != null) {
            exist.setOpenTime(req.getOpenTime());
        }
        if (req.getCloseTime() != null) {
            exist.setCloseTime(req.getCloseTime());
        }
        venueMapper.updateById(exist);
        return exist;
    }

    public void disable(Long id) {
        Venue exist = get(id);
        exist.setStatus(0);
        venueMapper.updateById(exist);
    }

    public List<Area> listAreas(Long venueId) {
        get(venueId);
        return areaMapper.selectList(
                new LambdaQueryWrapper<Area>().eq(Area::getVenueId, venueId).orderByAsc(Area::getId));
    }

    public Area createArea(Long venueId, AreaCreateRequest req) {
        get(venueId);
        if (req.getName() == null || req.getName().isBlank()) {
            throw new IllegalArgumentException("区域名称不能为空");
        }
        if (req.getRowCount() == null || req.getColCount() == null
                || req.getRowCount() < 1 || req.getColCount() < 1
                || req.getRowCount() > 26 || req.getColCount() > 50) {
            throw new IllegalArgumentException("行列数需在 1-26 行、1-50 列之间");
        }
        Area area = new Area();
        area.setVenueId(venueId);
        area.setName(req.getName());
        area.setRowCount(req.getRowCount());
        area.setColCount(req.getColCount());
        areaMapper.insert(area);
        return area;
    }

    public Area updateArea(Long areaId, AreaCreateRequest req) {
        Area area = areaMapper.selectById(areaId);
        if (area == null) {
            throw new IllegalArgumentException("区域不存在");
        }
        if (req.getName() != null && !req.getName().isBlank()) {
            area.setName(req.getName());
        }
        if (req.getRowCount() != null && req.getRowCount() >= 1 && req.getRowCount() <= 26) {
            area.setRowCount(req.getRowCount());
        }
        if (req.getColCount() != null && req.getColCount() >= 1 && req.getColCount() <= 50) {
            area.setColCount(req.getColCount());
        }
        areaMapper.updateById(area);
        return area;
    }
}
