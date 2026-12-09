package com.javaboard.service.notification;

import com.javaboard.domain.notification.NotificationType;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Names the post a kind of notification is about, so the notifications page can show it: a module that sends
 * notifications about posts provides one bean per kind it knows (the board module: comments, replies to comments,
 * reply posts). Kinds no bean handles show no post.
 */
public interface NotificationPosts {

    /** The kinds of notification this bean names posts for. */
    Set<NotificationType> types();

    /**
     * The post titles for these targets ({@code notifications.target_id}), by target; a target whose post is gone is
     * left out. One query for the whole page.
     */
    Map<Long, String> titles(Collection<Long> targetIds);

    /** {@link #titles} from query rows of [target id, title]. */
    static Map<Long, String> byTarget(List<Object[]> rows) {
        var titles = new HashMap<Long, String>();
        rows.forEach(row -> titles.put((Long) row[0], (String) row[1]));
        return titles;
    }
}
