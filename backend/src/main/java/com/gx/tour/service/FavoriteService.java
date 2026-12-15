package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.gx.tour.common.BusinessException;
import com.gx.tour.entity.Favorite;
import com.gx.tour.entity.ScenicSpot;
import com.gx.tour.mapper.FavoriteMapper;
import com.gx.tour.mapper.ScenicSpotMapper;
import com.gx.tour.vo.SpotCardVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 收藏服务
 */
@Service
public class FavoriteService {

    private final FavoriteMapper favoriteMapper;
    private final ScenicSpotMapper spotMapper;
    private final SpotAssembler assembler;

    public FavoriteService(FavoriteMapper favoriteMapper, ScenicSpotMapper spotMapper, SpotAssembler assembler) {
        this.favoriteMapper = favoriteMapper;
        this.spotMapper = spotMapper;
        this.assembler = assembler;
    }

    /** 切换收藏状态，返回切换后是否已收藏 */
    @Transactional
    public boolean toggle(Integer userId, Integer spotId) {
        ScenicSpot spot = spotMapper.selectById(spotId);
        if (spot == null) {
            throw BusinessException.notFound("景点不存在");
        }
        QueryWrapper<Favorite> wrapper = new QueryWrapper<Favorite>().eq("user_id", userId).eq("spot_id", spotId);
        Favorite exists = favoriteMapper.selectOne(wrapper.last("LIMIT 1"));
        if (exists != null) {
            favoriteMapper.deleteById(exists.getId());
            spotMapper.update(null, new UpdateWrapper<ScenicSpot>()
                    .eq("id", spotId).setSql("favorite_count = GREATEST(favorite_count - 1, 0)"));
            return false;
        }
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setSpotId(spotId);
        favoriteMapper.insert(favorite);
        spotMapper.update(null, new UpdateWrapper<ScenicSpot>()
                .eq("id", spotId).setSql("favorite_count = favorite_count + 1"));
        return true;
    }

    @Transactional
    public void remove(Integer userId, Integer spotId) {
        if (favoriteMapper.delete(new QueryWrapper<Favorite>().eq("user_id", userId).eq("spot_id", spotId)) > 0) {
            spotMapper.update(null, new UpdateWrapper<ScenicSpot>()
                    .eq("id", spotId).setSql("favorite_count = GREATEST(favorite_count - 1, 0)"));
        }
    }

    public List<SpotCardVO> listByUser(Integer userId) {
        List<Integer> spotIds = favoriteMapper.selectList(new QueryWrapper<Favorite>()
                        .eq("user_id", userId).orderByDesc("created_at"))
                .stream().map(Favorite::getSpotId).toList();
        if (spotIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<ScenicSpot> spots = spotMapper.selectList(new QueryWrapper<ScenicSpot>()
                .eq("status", 1).in("id", spotIds));
        // 保持收藏时间顺序
        spots.sort((a, b) -> Integer.compare(spotIds.indexOf(a.getId()), spotIds.indexOf(b.getId())));
        return assembler.toCards(spots);
    }
}
