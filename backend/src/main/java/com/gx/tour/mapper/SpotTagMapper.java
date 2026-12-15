package com.gx.tour.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gx.tour.entity.SpotTag;
import com.gx.tour.vo.TagRefVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;

@Mapper
public interface SpotTagMapper extends BaseMapper<SpotTag> {

    /** 批量查询多个景点各自的标签 */
    @Select("""
            <script>
            SELECT st.spot_id AS spotId, t.id AS tagId, t.name AS tagName
            FROM spot_tag st
            JOIN theme_tag t ON t.id = st.tag_id
            WHERE st.spot_id IN
            <foreach collection="spotIds" item="id" open="(" separator="," close=")">#{id}</foreach>
            ORDER BY t.sort, t.id
            </script>
            """)
    List<TagRefVO> selectTagsBySpotIds(@Param("spotIds") Collection<Integer> spotIds);
}
