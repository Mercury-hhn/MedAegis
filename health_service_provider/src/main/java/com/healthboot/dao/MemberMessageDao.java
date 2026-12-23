package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.pojo.MemberMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MemberMessageDao {

    Page<MemberMessage> findByPage(@Param("memberId") Integer memberId,
                                   @Param("onlyUnread") Boolean onlyUnread,
                                   @Param("category") String category);

    Integer unreadCount(@Param("memberId") Integer memberId,
                        @Param("category") String category);

    int markRead(@Param("memberId") Integer memberId,
                 @Param("messageId") Integer messageId);

    int markAllRead(@Param("memberId") Integer memberId,
                    @Param("category") String category);

    int deleteRead(@Param("memberId") Integer memberId,
                   @Param("category") String category);

    int existsByMemberAndLink(@Param("memberId") Integer memberId,
                              @Param("linkType") String linkType,
                              @Param("linkId") Integer linkId,
                              @Param("title") String title);

    int insert(MemberMessage message);
}
