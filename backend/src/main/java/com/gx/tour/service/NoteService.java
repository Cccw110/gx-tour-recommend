package com.gx.tour.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gx.tour.common.BusinessException;
import com.gx.tour.common.PageResult;
import com.gx.tour.dto.Requests;
import com.gx.tour.entity.NoteLike;
import com.gx.tour.entity.TravelNote;
import com.gx.tour.mapper.NoteLikeMapper;
import com.gx.tour.mapper.TravelNoteMapper;
import com.gx.tour.vo.TravelNoteVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 旅行笔记（游记）服务
 */
@Service
public class NoteService {

    private final TravelNoteMapper noteMapper;
    private final NoteLikeMapper noteLikeMapper;

    public NoteService(TravelNoteMapper noteMapper, NoteLikeMapper noteLikeMapper) {
        this.noteMapper = noteMapper;
        this.noteLikeMapper = noteLikeMapper;
    }

    /** 笔记分页：mine=true 只看我的 */
    public PageResult<TravelNoteVO> page(Integer viewerId, Integer spotId, boolean mine, int page, int size) {
        Page<TravelNoteVO> p = new Page<>(page, size);
        IPage<TravelNoteVO> result = noteMapper.selectNotePage(p, viewerId, mine ? viewerId : null, spotId);
        return PageResult.of(result);
    }

    /** 笔记详情，并累计浏览量 */
    @Transactional
    public TravelNoteVO detail(Integer id, Integer viewerId) {
        TravelNote note = noteMapper.selectById(id);
        if (note == null || note.getStatus() == null || note.getStatus() != 1) {
            throw BusinessException.notFound("笔记不存在或已隐藏");
        }
        noteMapper.update(null, new UpdateWrapper<TravelNote>().eq("id", id).setSql("views = views + 1"));
        return noteMapper.selectNoteDetail(id, viewerId);
    }

    @Transactional
    public Integer create(Integer userId, Requests.NoteSave req) {
        TravelNote note = new TravelNote();
        note.setUserId(userId);
        note.setSpotId(req.spotId());
        note.setTitle(req.title().trim());
        note.setContent(req.content());
        note.setCoverUrl(firstImage(req));
        note.setImages(joinImages(req.images()));
        note.setLikeCount(0);
        note.setViews(0);
        note.setStatus(1);
        noteMapper.insert(note);
        return note.getId();
    }

    @Transactional
    public void delete(Integer userId, Integer noteId) {
        TravelNote note = noteMapper.selectById(noteId);
        if (note == null) {
            throw BusinessException.notFound("笔记不存在");
        }
        if (!userId.equals(note.getUserId())) {
            throw BusinessException.forbidden("只能删除自己发布的笔记");
        }
        noteMapper.deleteById(noteId);
        noteLikeMapper.delete(new QueryWrapper<NoteLike>().eq("note_id", noteId));
    }

    /** 切换笔记点赞，返回切换后是否已点赞 */
    @Transactional
    public boolean toggleLike(Integer userId, Integer noteId) {
        TravelNote note = noteMapper.selectById(noteId);
        if (note == null || note.getStatus() == null || note.getStatus() != 1) {
            throw BusinessException.notFound("笔记不存在或已隐藏");
        }
        QueryWrapper<NoteLike> wrapper = new QueryWrapper<NoteLike>().eq("user_id", userId).eq("note_id", noteId);
        NoteLike exists = noteLikeMapper.selectOne(wrapper.last("LIMIT 1"));
        if (exists != null) {
            noteLikeMapper.deleteById(exists.getId());
            noteMapper.update(null, new UpdateWrapper<TravelNote>()
                    .eq("id", noteId).setSql("like_count = GREATEST(like_count - 1, 0)"));
            return false;
        }
        NoteLike like = new NoteLike();
        like.setUserId(userId);
        like.setNoteId(noteId);
        noteLikeMapper.insert(like);
        noteMapper.update(null, new UpdateWrapper<TravelNote>()
                .eq("id", noteId).setSql("like_count = like_count + 1"));
        return true;
    }

    private String firstImage(Requests.NoteSave req) {
        if (req.coverUrl() != null && !req.coverUrl().isBlank()) {
            return req.coverUrl().trim();
        }
        List<String> images = req.images();
        return images == null || images.isEmpty() ? null : images.get(0);
    }

    private String joinImages(List<String> images) {
        if (images == null || images.isEmpty()) {
            return null;
        }
        return images.stream().filter(u -> u != null && !u.isBlank()).map(String::trim)
                .reduce((a, b) -> a + "," + b).orElse(null);
    }
}
